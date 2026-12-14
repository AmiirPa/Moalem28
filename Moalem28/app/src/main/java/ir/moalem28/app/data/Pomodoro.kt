package ir.moalem28.app.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ir.moalem28.app.MainActivity
import ir.moalem28.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Pomodoro timer that keeps running when the user leaves the screen or the app.
 *
 * Design: the timer is a pair of timestamps persisted in SharedPreferences (so it survives screen changes,
 * the app going to the background and even process death). An AlarmManager alarm wakes [PomodoroReceiver]
 * at the end of each phase; an ongoing notification shows a live countdown (system chronometer, no ticking
 * work needed). Whoever notices the phase end first (the screen's ticker, the alarm, or app start) performs
 * the transition under a lock, so a finished focus session is credited exactly once.
 *
 * Flow: focus → (minutes recorded) → break → stopped, ready for the next focus. The timer does not loop
 * forever on its own, so a forgotten timer cannot keep adding study minutes.
 */
object Pomodoro {
    val presets = listOf(25 to 5, 45 to 10, 60 to 10, 75 to 15)

    data class State(
        val running: Boolean = false,
        val onBreak: Boolean = false,
        /** Wall-clock end of the current phase (ms) while running. */
        val endAt: Long = 0L,
        /** Seconds left while paused / stopped. */
        val pausedLeft: Int = presets[1].first * 60,
        val preset: Int = 1,
        val subject: String = "",
        val subjectTitle: String = "",
    ) {
        val workMin get() = presets[preset.coerceIn(0, presets.size - 1)].first
        val breakMin get() = presets[preset.coerceIn(0, presets.size - 1)].second
        val phaseSeconds get() = (if (onBreak) breakMin else workMin) * 60
        fun left(now: Long = System.currentTimeMillis()): Int =
            if (running) ((endAt - now + 999) / 1000).toInt().coerceAtLeast(0) else pausedLeft
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val lock = Any()
    @Volatile private var loaded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private const val PREFS = "pomodoro"
    private const val CH_RUN = "pomodoro_run"
    private const val CH_ALERT = "pomodoro_alert"
    private const val NOTIF_RUN = 2801
    private const val NOTIF_ALERT = 2802
    const val ACTION_ALARM = "ir.moalem28.app.POMODORO_ALARM"
    const val ACTION_PAUSE = "ir.moalem28.app.POMODORO_PAUSE"
    const val ACTION_RESUME = "ir.moalem28.app.POMODORO_RESUME"
    const val ACTION_RESET = "ir.moalem28.app.POMODORO_RESET"
    /** Extra on the activity intent: route to open (the timer screen). */
    const val EXTRA_ROUTE = "route"

    /** A finished focus session to record. */
    data class Credit(val subject: String, val minutes: Int)

    fun init(ctx: Context) {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            _state.value = State(
                running = p.getBoolean("running", false),
                onBreak = p.getBoolean("onBreak", false),
                endAt = p.getLong("endAt", 0L),
                pausedLeft = p.getInt("pausedLeft", presets[1].first * 60),
                preset = p.getInt("preset", 1).coerceIn(0, presets.size - 1),
                subject = p.getString("subject", "") ?: "",
                subjectTitle = p.getString("subjectTitle", "") ?: "",
            )
            loaded = true
        }
    }

    private fun save(ctx: Context, s: State) {
        _state.value = s
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("running", s.running).putBoolean("onBreak", s.onBreak).putLong("endAt", s.endAt)
            .putInt("pausedLeft", s.pausedLeft).putInt("preset", s.preset)
            .putString("subject", s.subject).putString("subjectTitle", s.subjectTitle).apply()
    }

    // ------------------------------------------------------------------ user actions

    fun start(ctx: Context) = mutate(ctx) { s ->
        if (s.running) s else s.copy(running = true, endAt = System.currentTimeMillis() + s.pausedLeft.coerceAtLeast(1) * 1000L)
    }

    fun pause(ctx: Context) = mutate(ctx) { s -> if (!s.running) s else s.copy(running = false, pausedLeft = s.left()) }

    fun reset(ctx: Context) = mutate(ctx) { s -> s.copy(running = false, onBreak = false, pausedLeft = s.workMin * 60) }

    fun setPreset(ctx: Context, i: Int) = mutate(ctx) { s ->
        val n = s.copy(preset = i.coerceIn(0, presets.size - 1), running = false, onBreak = false)
        n.copy(pausedLeft = n.workMin * 60)
    }

    /** The subject can change mid-session; the whole session is credited to the subject chosen at its end. */
    fun setSubject(ctx: Context, id: String, title: String) = mutate(ctx, refresh = _state.value.running) { s -> s.copy(subject = id, subjectTitle = title) }

    private fun mutate(ctx: Context, refresh: Boolean = true, f: (State) -> State) {
        init(ctx)
        synchronized(lock) { save(ctx, f(_state.value)) }
        if (refresh) sync(ctx)
    }

    // ------------------------------------------------------------------ phase transitions

    /**
     * Performs any phase ends that are due. Returns the sessions to credit; the caller records them.
     * Alerts are posted only for a transition noticed within a few minutes of its time (not for a stale
     * catch-up after a reboot).
     */
    fun advance(ctx: Context): List<Credit> {
        init(ctx)
        val credits = ArrayList<Credit>()
        var alert: String? = null
        synchronized(lock) {
            var s = _state.value
            val now = System.currentTimeMillis()
            var guard = 0
            while (s.running && now >= s.endAt && guard++ < 4) {
                val fresh = now - s.endAt < 5 * 60_000L
                s = if (!s.onBreak) {
                    credits += Credit(s.subject.ifBlank { "free" }, s.workMin)
                    if (fresh) alert = "جلسه تمرکز تمام شد؛ ${fa(s.workMin)} دقیقه ثبت شد. وقت ${fa(s.breakMin)} دقیقه استراحت است."
                    s.copy(onBreak = true, endAt = s.endAt + s.breakMin * 60_000L)
                } else {
                    if (fresh) alert = "استراحت تمام شد. آماده جلسه بعدی هستی؟"
                    s.copy(running = false, onBreak = false, pausedLeft = s.workMin * 60)
                }
            }
            if (guard > 0) save(ctx, s)
        }
        if (credits.isNotEmpty() || alert != null) {
            sync(ctx)
            alert?.let { postAlert(ctx, it) }
        }
        return credits
    }

    /** Advance and record credits in the background (screen ticker, app start). */
    fun tick(ctx: Context) {
        val credits = advance(ctx)
        if (credits.isNotEmpty()) {
            val app = ctx.applicationContext
            scope.launch { credits.forEach { runCatching { recordStudyMinutes(app, it.subject, it.minutes) } } }
        }
    }

    // ------------------------------------------------------------------ alarm + notification

    /** Re-arms the alarm and redraws the ongoing notification to match the current state. */
    fun sync(ctx: Context) {
        val s = _state.value
        val app = ctx.applicationContext
        val am = app.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(app, 1, Intent(app, PomodoroReceiver::class.java).setAction(ACTION_ALARM), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        runCatching { am?.cancel(pi) }
        if (s.running && am != null) {
            runCatching {
                val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, s.endAt, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, s.endAt, pi)
            }
        }
        showOngoing(app, s)
    }

    fun canNotify(ctx: Context): Boolean =
        (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    private fun channels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CH_RUN, "تایمر در حال اجرا", NotificationManager.IMPORTANCE_LOW).apply {
            description = "شمارش معکوس تایمر پومودورو"; setShowBadge(false)
        })
        nm.createNotificationChannel(NotificationChannel(CH_ALERT, "پایان جلسه پومودورو", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "اعلان پایان تمرکز و پایان استراحت"
        })
    }

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).putExtra(EXTRA_ROUTE, "timer").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun action(ctx: Context, a: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(ctx, code, Intent(ctx, PomodoroReceiver::class.java).setAction(a), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun showOngoing(ctx: Context, s: State) {
        val nm = NotificationManagerCompat.from(ctx)
        val idle = !s.running && !s.onBreak && s.pausedLeft == s.workMin * 60
        if (idle) { nm.cancel(NOTIF_RUN); return }
        if (!canNotify(ctx)) return
        channels(ctx)
        val what = if (s.onBreak) "استراحت" else "تمرکز" + (if (s.subjectTitle.isNotBlank()) ": ${s.subjectTitle}" else "")
        val b = NotificationCompat.Builder(ctx, CH_RUN)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(what)
            .setContentIntent(openApp(ctx))
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (s.running) {
            b.setOngoing(true).setUsesChronometer(true).setChronometerCountDown(true).setWhen(s.endAt).setShowWhen(true)
                .setContentText(if (s.onBreak) "بعد از استراحت، تایمر منتظر جلسه بعدی می‌ماند" else "در پایان جلسه دقیقه‌ها خودکار ثبت می‌شود")
                .addAction(0, "توقف", action(ctx, ACTION_PAUSE, 2))
        } else {
            val left = s.pausedLeft
            b.setOngoing(false).setShowWhen(false)
                .setContentText("متوقف — ${fa(String.format(Locale.US, "%02d:%02d", left / 60, left % 60))} مانده")
                .addAction(0, "ادامه", action(ctx, ACTION_RESUME, 3))
        }
        b.addAction(0, "از نو", action(ctx, ACTION_RESET, 4))
        runCatching { nm.notify(NOTIF_RUN, b.build()) }
    }

    private fun postAlert(ctx: Context, text: String) {
        if (!canNotify(ctx)) return
        channels(ctx)
        val n = NotificationCompat.Builder(ctx, CH_ALERT)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle("تایمر پومودورو")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx))
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(NOTIF_ALERT, n) }
    }

    private fun fa(n: Int) = fa(n.toString())
    private fun fa(s: String) = buildString { for (c in s) append(if (c in '0'..'9') '۰' + (c - '0') else c) }
}

/** Phase-end alarms, notification buttons, and re-arming after reboot / app update. */
class PomodoroReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    Pomodoro.ACTION_PAUSE -> Pomodoro.pause(app)
                    Pomodoro.ACTION_RESUME -> Pomodoro.start(app)
                    Pomodoro.ACTION_RESET -> Pomodoro.reset(app)
                    else -> {
                        // ACTION_ALARM, BOOT_COMPLETED, MY_PACKAGE_REPLACED: finish due phases, then re-arm.
                        Pomodoro.advance(app).forEach { runCatching { recordStudyMinutes(app, it.subject, it.minutes) } }
                        Pomodoro.sync(app)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}

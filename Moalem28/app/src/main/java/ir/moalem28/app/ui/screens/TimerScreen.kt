package ir.moalem28.app.ui.screens

import ir.moalem28.app.ui.components.pulse
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.moalem28.app.data.Pomodoro
import androidx.compose.animation.core.tween

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledIconButton
import ir.moalem28.app.ui.components.AppChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ProgressRing
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.fa
import kotlinx.coroutines.delay
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.EmptyState
import ir.moalem28.app.ui.components.SmoothBar
import ir.moalem28.app.ui.components.subjectIcon
import ir.moalem28.app.ui.theme.subjectColor
import ir.moalem28.app.ui.theme.readableOn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity

@Composable
fun TimerScreen(c: Content, st: UserState, vm: AppViewModel, nav: NavHostController) {
    val view = LocalView.current
    // Keep the screen awake only while the timer is counting on this screen.
    val runningNow = Pomodoro.state.collectAsStateWithLifecycle().value.running
    DisposableEffect(runningNow) {
        view.keepScreenOn = runningNow
        onDispose { view.keepScreenOn = false }
    }
    val job = c.job(st.jobId)
    val subjects = c.domains.filter { it.id == "general" || it.id == "shared" || it.id == job?.domainId }.flatMap { it.subjects }
    val ctx = LocalContext.current.applicationContext
    remember { Pomodoro.init(ctx); Pomodoro.tick(ctx); 0 }
    val ps by Pomodoro.state.collectAsStateWithLifecycle()
    val presets = Pomodoro.presets
    val preset = ps.preset
    val workMin = ps.workMin
    val onBreak = ps.onBreak
    val running = ps.running
    // First visit: default to the first subject of the user's path; keep the stored one if it is still valid.
    val subject = ps.subject.takeIf { id -> id == "free" || subjects.any { it.id == id } } ?: subjects.firstOrNull()?.id ?: "free"
    LaunchedEffect(subject) { if (subject != ps.subject) Pomodoro.setSubject(ctx, subject, c.subject(subject)?.title ?: "") }
    var remaining by remember { mutableIntStateOf(ps.left()) }
    val total = ps.phaseSeconds

    // Notification permission (Android 13+), asked once when the user first starts the timer.
    var askedNotif by rememberSaveable { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { Pomodoro.sync(ctx) }
    val startOrPause = {
        if (running) Pomodoro.pause(ctx) else {
            Pomodoro.start(ctx)
            if (Build.VERSION.SDK_INT >= 33 && !askedNotif &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) { askedNotif = true; notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }

    // The screen only displays the timer; it runs in [Pomodoro] (timestamps + alarm), so leaving the screen or
    // the app does not stop it. Phase ends noticed here are performed by the same code the alarm uses.
    LaunchedEffect(ps) {
        remaining = ps.left()
        while (ps.running) {
            delay(200)
            val left = ps.left()
            if (left != remaining) remaining = left
            if (left == 0) { Pomodoro.tick(ctx); break }
        }
    }

    ScreenList(
        title = "تایمر پومودورو",
        subtitle = if (onBreak) "استراحت — بلند شو، آب بخور" else "تمرکز روی: ${c.subject(subject)?.title ?: "مطالعه آزاد"}",
        onBack = { nav.popBackStack() },
        header = {
            Spacer(Modifier.height(16.dp))
            // Ring sized from the screen width (160–260dp); the digits are sized from the ring in px,
            // so they never overflow it whatever the user's font scale is.
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val ring = (maxWidth * 0.62f).coerceIn(160.dp, 260.dp).coerceAtMost((androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.48f).dp.coerceAtLeast(140.dp))
                val ringCol = if (onBreak) MaterialTheme.colorScheme.secondary else subjectColor(subject)
                val digitSize = with(LocalDensity.current) { (ring * 0.22f).toPx().toSp() }
                // Each tick glides linearly over the full second, so the ring sweeps continuously instead of stepping.
                ProgressRing(remaining.toFloat() / total, modifier = Modifier.size(ring).pulse(running, 0.015f, 2000), stroke = ring * 0.07f, color = ringCol, durationMs = if (running) 1000 else 500, linear = running) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            String.format(java.util.Locale.US, "%02d:%02d", remaining / 60, remaining % 60).fa(),
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = digitSize, lineHeight = digitSize * 1.15f),
                            fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, color = ringCol,
                        )
                        Text(if (onBreak) "استراحت" else "تمرکز", maxLines = 1, style = MaterialTheme.typography.labelLarge.copy(fontSize = digitSize * 0.38f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                FilledIconButton(onClick = startOrPause, modifier = Modifier.size(64.dp).semantics { contentDescription = if (running) "توقف تایمر" else "شروع تایمر" }.pulse(!running, 0.06f), colors = IconButtonDefaults.filledIconButtonColors(containerColor = subjectColor(subject), contentColor = readableOn(subjectColor(subject)))) {
                    androidx.compose.animation.Crossfade(running, animationSpec = tween(ir.moalem28.app.ui.components.Motion.ms(220)), label = "pp") { r ->
                        Icon(if (r) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.width(16.dp))
                OutlinedIconButton(onClick = { Pomodoro.reset(ctx) }, modifier = Modifier.size(64.dp)) {
                    Icon(Icons.Rounded.Refresh, "شروع دوباره تایمر", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (onBreak) "بعد از استراحت، تایمر برای جلسه بعدی منتظر تو می‌ماند."
                else "می‌توانی از صفحه یا برنامه خارج شوی؛ تایمر ادامه می‌دهد و در پایان جلسه، دقیقه‌ها خودکار ثبت می‌شود.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
        },
    ) {
        item { SectionTitle("زمان‌بندی") }
        item {
            WrapRow(Modifier.padding(horizontal = 16.dp), spacing = 6.dp) {
                presets.forEachIndexed { i, (w, b) ->
                    AppChip(selected = preset == i, onClick = {
                        Pomodoro.setPreset(ctx, i)
                    }, label = { Text("${w.fa()}/${b.fa()} دقیقه") })
                }
            }
        }
        item { SectionTitle("درس در حال مطالعه") }
        item {
            WrapRow(Modifier.padding(horizontal = 16.dp), spacing = 6.dp) {
                subjects.forEach { s ->
                    val sc = subjectColor(s.id)
                    AppChip(
                        selected = subject == s.id, onClick = { Pomodoro.setSubject(ctx, s.id, s.title) }, color = sc,
                        label = { Row(verticalAlignment = Alignment.CenterVertically) { Icon(subjectIcon(s.id), null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(s.title.fa()) } },
                    )
                }
            }
        }
        item { SectionTitle("آمار مطالعه هر درس") }
        item {
            FancyCard {
                // Minutes of subjects no longer in the content are summed into one «سایر» row (each used to get its
                // own row, all mislabelled «مطالعه آزاد»).
                val entries = remember(c, st.subjectMinutes) {
                    val known = st.subjectMinutes.filterKeys { it == "free" || c.subject(it) != null }
                    val other = st.subjectMinutes.filterKeys { it != "free" && c.subject(it) == null }.values.sum()
                    (known + if (other > 0) mapOf("\u0000other" to other) else emptyMap()).entries.sortedByDescending { it.value }
                }
                if (entries.isEmpty()) EmptyState(Icons.Rounded.Timer, "هنوز جلسه‌ای ثبت نشده", "اولین پومودورو را شروع کن!")
                val maxV = (entries.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
                entries.forEach { (k, v) ->
                    val sc = subjectColor(k)
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.subject(k)?.title?.fa() ?: if (k == "free") "مطالعه آزاد" else "سایر دروس", Modifier.weight(1f))
                            Pill("${v.fa()} دقیقه", sc)
                        }
                        SmoothBar(v.toFloat() / maxV, color = sc, height = 5.dp, modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }
        }
    }
}

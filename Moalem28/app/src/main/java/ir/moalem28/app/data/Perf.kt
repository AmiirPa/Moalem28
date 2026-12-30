package ir.moalem28.app.data

import android.os.SystemClock
import android.util.Log

/**
 * Start-up timing marks (v2.5.2), logged as «M28Perf» (adb logcat -s M28Perf): how long each asset took to parse
 * and when the first frame / the full content were ready, counted from process start. Cheap (a clock read and one
 * log line per mark); the same numbers are kept in [marks] for the JVM perf tests.
 */
object Perf {
    private const val TAG = "M28Perf"
    /** Process start (class load of the app's first code), the base of every «at» value. */
    val t0: Long = SystemClock.elapsedRealtime()
    val marks = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun start(): Long = SystemClock.elapsedRealtime()

    fun end(what: String, startedAt: Long) {
        val ms = SystemClock.elapsedRealtime() - startedAt
        marks[what] = ms
        runCatching { Log.i(TAG, "$what: $ms ms") }
    }

    /** Records a moment, once (the first call wins), relative to [t0]. */
    fun mark(what: String) {
        if (marks.containsKey(what)) return
        val at = SystemClock.elapsedRealtime() - t0
        marks[what] = at
        runCatching { Log.i(TAG, "$what at +$at ms") }
    }
}

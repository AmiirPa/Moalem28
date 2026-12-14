package ir.moalem28.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import org.robolectric.Shadows
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import ir.moalem28.app.data.AppViewModel
import java.io.File

typealias MainRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

/** Shared steps for the JVM screenshot / smoke tests (Robolectric, native graphics). */
object ScreenHarness {
    /** Where PNGs go: -Pscreens.dir from tools/screens.sh, else build/screens. */
    val outDir: File by lazy {
        File(System.getProperty("screens.dir") ?: "build/screens").apply { mkdirs() }
    }

    /** Waits for content.json/notes.json to load, picks a job if the first-run picker shows, and lands on home. */
    fun boot(rule: MainRule, job: String = "primary") {
        rule.mainClock.autoAdvance = false
        val vm = ViewModelProvider(rule.activity)[AppViewModel::class.java]
        vm.setJob(job)
        settle(rule, 500)
        // Content is parsed on a background dispatcher: wait (real time) until the bottom bar exists.
        val deadline = System.currentTimeMillis() + 120_000
        while (rule.onAllNodesWithText("درسنامه").fetchSemanticsNodes().isEmpty()) {
            check(System.currentTimeMillis() < deadline) { "content never loaded (still on splash / job picker)" }
            Thread.sleep(200)
            settle(rule, 100)
        }
        settle(rule, 1500)
    }

    fun vm(rule: MainRule) = ViewModelProvider(rule.activity)[AppViewModel::class.java]

    /** Advance the Compose clock in frames (animations, staggered list entrances) and drain the main looper. */
    fun settle(rule: MainRule, ms: Long) {
        var left = ms
        while (left > 0) {
            val step = minOf(left, 100L)
            rule.mainClock.advanceTimeBy(step)
            left -= step
        }
        rule.waitForIdle()
    }

    fun go(rule: MainRule, route: String, settleMs: Long = 2500) {
        PendingRoute.value.value = route
        settle(rule, settleMs)
        // Screens that load on a background dispatcher (e.g. the planner) show «در حال بارگذاری…»: wait real time.
        val deadline = System.currentTimeMillis() + 60_000
        var waited = false
        while (rule.onAllNodesWithText("در حال بارگذاری", substring = true).fetchSemanticsNodes().isNotEmpty()) {
            if (System.currentTimeMillis() > deadline) { println("WARN $route still loading after 60 s"); break }
            waited = true
            Thread.sleep(200)
            settle(rule, 100)
        }
        if (waited) settle(rule, 2000)
    }

    /**
     * Screenshot of the whole window. Uses PixelCopy, which Robolectric renders through the real HardwareRenderer
     * (robolectric.pixelCopyRenderMode=hardware), so RenderNode layers (graphicsLayer, shadows, the mind map) draw
     * like on a phone. Falls back to a software View.draw if PixelCopy fails.
     */
    fun shot(rule: MainRule, name: String): File {
        val f = File(outDir, "$name.png")
        rule.waitForIdle()
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        var res = -1
        PixelCopy.request(rule.activity.window, bmp, { r -> res = r }, Handler(Looper.getMainLooper()))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        if (res != PixelCopy.SUCCESS) {
            println("PixelCopy result $res for $name; falling back to software View.draw")
            runCatching { v.draw(Canvas(bmp)) }.onFailure { println("View.draw failed too: $it") }
        }
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SCREEN ${f.absolutePath} ${bmp.width}x${bmp.height}")
        return f
    }
}

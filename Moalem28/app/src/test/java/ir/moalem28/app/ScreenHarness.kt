package ir.moalem28.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import org.robolectric.Shadows
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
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
        // Settings persist across test classes in one JVM (DataStore file): start every test from «خودکار».
        vm.setSmallMode(0)
        settle(rule, 500)
        // Content is parsed on a background dispatcher: wait (real time) until the bottom bar exists.
        val deadline = System.currentTimeMillis() + 120_000
        while (rule.onAllNodesWithText("درسنامه").fetchSemanticsNodes().isEmpty()) {
            check(System.currentTimeMillis() < deadline) { "content never loaded (still on splash / job picker)" }
            Thread.sleep(200)
            settle(rule, 100)
        }
        settle(rule, 1500)
        // Small-screen mode loads notes / past exams after the first screen: wait for them (real time).
        val d2 = System.currentTimeMillis() + 120_000
        // fullLoaded is a process-wide flag that stays true from an earlier test class in the same JVM: also wait until
        // this activity's view model has the notes (else the second small-mode class shot empty «درسنامه» screens).
        while ((!ir.moalem28.app.data.ContentRepo.fullLoaded.value || vm.content.value?.notes.isNullOrEmpty()) && System.currentTimeMillis() < d2) { Thread.sleep(200); settle(rule, 100) }
        settle(rule, 500)
    }

    /** Sends a hardware key press (down + up) through the activity, like a keypad phone. */
    fun key(rule: MainRule, code: Int, settleMs: Long = 400) {
        rule.runOnUiThread {
            rule.activity.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code))
            rule.activity.dispatchKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code))
        }
        settle(rule, settleMs)
    }

    /**
     * D-pad presses like a keypad phone. Robolectric starts in touch mode with no view focus (a real phone leaves
     * touch mode on the first D-pad press in ViewRootImpl), so the Compose view takes focus from touch first and the
     * first focusable element below the header gets focus; then [key] is sent [times] times through the activity.
     */
    fun dpad(rule: MainRule, key: Int, times: Int) {
        rule.runOnUiThread {
            rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0).requestFocusFromTouch()
        }
        settle(rule, 200)
        val isF = androidx.compose.ui.test.isFocused()
        if (rule.onAllNodes(isF, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) {
            val canFocus = androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
            val h = rule.activity.window.decorView.height
            val nodes = rule.onAllNodes(canFocus, useUnmergedTree = true)
            val list = nodes.fetchSemanticsNodes()
            val idx = list.indexOfFirst { it.boundsInWindow.top > h * 0.3f }.coerceAtLeast(0)
            println("DPAD focusable nodes: ${list.size}, tops=${list.take(12).map { it.boundsInWindow.top.toInt() }} h=$h")
            if (list.isNotEmpty()) nodes[idx].performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.RequestFocus)
            settle(rule, 200)
        }
        println("DPAD focus before keys: ${rule.onAllNodes(isF, useUnmergedTree = true).fetchSemanticsNodes().size} node(s), view=${rule.activity.currentFocus?.javaClass?.simpleName}")
        repeat(times) { key(rule, key, 300) }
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

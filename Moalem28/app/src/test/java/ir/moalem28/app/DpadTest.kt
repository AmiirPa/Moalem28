package ir.moalem28.app

import android.view.KeyEvent
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/**
 * Keypad phones (small keypad phone): D-pad focus movement in small-screen mode, through the real MainActivity key path
 * (Activity.dispatchKeyEvent → Compose focus search). Robolectric has no real touch-mode exit, so the first focus is
 * taken the way ScreenHarness.dpad does it; after that every move is a real KEYCODE_DPAD_DOWN / KEYCODE_DPAD_UP.
 * Checks: «down» moves the focus to another element that is lower on the screen (or scrolls the list to reveal it),
 * and the same number of «up» presses brings the focus back to the element it started on.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = SMALLPHONE_LIGHT)
class DpadSmallTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun focused(): SemanticsNode? =
        rule.onAllNodes(isFocused(), useUnmergedTree = true).fetchSemanticsNodes().lastOrNull()

    /** The first text or content description under a node (what the user sees / hears on it). */
    private fun name(n: SemanticsNode): String? {
        fun first(x: SemanticsNode): String? =
            x.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text
                ?: x.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
                ?: x.children.firstNotNullOfOrNull { first(it) }
        return first(n)
    }

    /** A short label for logs: name (else semantics id) and top in px. */
    private fun label(n: SemanticsNode?): String {
        if (n == null) return "<none>"
        return (name(n) ?: "#${n.id}").take(30) + " @${n.boundsInWindow.top.toInt()}"
    }

    private fun diag(): String {
        val a = rule.activity
        val cv = a.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
        return "[curFocus=${a.currentFocus?.javaClass?.simpleName} winFocus=${a.hasWindowFocus()} cv.focused=${cv.isFocused} cv.hasFocus=${cv.hasFocus()} touch=${cv.isInTouchMode}]"
    }

    private fun walk(route: String, downs: Int, tag: String) {
        ScreenHarness.go(rule, route)
        ScreenHarness.dpad(rule, KeyEvent.KEYCODE_DPAD_DOWN, 0)
        val start = focused()
        assertNotNull("$route: nothing took D-pad focus", start)
        println("DPAD $route start: ${label(start)} ${diag()}")
        val startName = name(start!!); val startTop = start.boundsInWindow.top; val startLabel = label(start)
        val seen = mutableListOf(start.id)
        var prevTop = start.boundsInWindow.top
        repeat(downs) { i ->
            ScreenHarness.key(rule, KeyEvent.KEYCODE_DPAD_DOWN, 400)
            val f = focused()
            println("DPAD $route down ${i + 1}: ${label(f)} ${diag()}")
            assertNotNull("$route: focus lost after DPAD_DOWN ${i + 1}", f)
            assertNotEquals("$route: DPAD_DOWN ${i + 1} did not move the focus", seen.last(), f!!.id)
            // Lower on screen, or the list scrolled so the next element sits where the previous one was (or above).
            assertTrue("$route: DPAD_DOWN ${i + 1} moved the focus up (${f.boundsInWindow.top} < $prevTop) without scrolling",
                f.boundsInWindow.top > prevTop - 1f || f.id !in seen)
            seen += f.id; prevTop = f.boundsInWindow.top
        }
        ScreenHarness.shot(rule, "d01_${tag}_after_down")
        repeat(downs) { i ->
            ScreenHarness.key(rule, KeyEvent.KEYCODE_DPAD_UP, 400)
            println("DPAD $route up ${i + 1}: ${label(focused())}")
        }
        val back = focused()
        assertNotNull("$route: focus lost after DPAD_UP", back)
        // Semantics ids are not stable once an item scrolled off screen and was composed again: compare what the
        // element shows (same name), and that it is on screen again (the list only scrolls as far as needed to
        // bring it into view, so it need not sit exactly where it started).
        assertEquals("$route: ${downs}× DPAD_UP did not return to the start element (start was «$startLabel»)", startName, name(back!!))
        val h = rule.activity.window.decorView.height
        assertTrue("$route: start element «${label(back)}» is focused but off screen (start top $startTop)",
            back.boundsInWindow.bottom > 0f && back.boundsInWindow.top < h)
        println("DPAD ok: $route ($downs down + $downs up)")
    }

    @Test fun dpadDownUpInSmallMode() {
        ScreenHarness.boot(rule)
        ScreenHarness.vm(rule).setSmallMode(1)
        ScreenHarness.settle(rule, 800)
        walk("notes/g_maaref", 4, "lessons")   // lesson cards (lazy list)
        walk("notes", 3, "subjects")           // subject tiles (lazy grid rows)
    }
}

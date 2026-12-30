package ir.moalem28.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.SemanticsMatcher
import ir.moalem28.app.data.Mnemonic
import ir.moalem28.app.ui.components.mindNumber
import ir.moalem28.app.ui.screens.groupCodes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A lesson's codes («کدینگ») and mind map show hierarchical numbers in the lesson's order: codes «۱»… or, grouped by
 * body section, «۱. بخش» / «۱-۱»; mind-map nodes «۱»، «۱-۱»، «۱-۱-۱» in the outline. Normal and small (Hanofer) mode.
 */
abstract class CodesMindBase(private val small: Boolean) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    /** Every visible text (merged and unmerged) on screen. */
    private fun texts(): List<String> =
        rule.onAllNodes(SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text.replace("\u2066", "").replace("\u2069", "") } }

    private val numbered = Regex("^[۱-۹][۰-۹]*(-[۱-۹][۰-۹]*)*(\\.|$)")

    @Test fun codesAndMindmapAreNumbered() {
        ScreenHarness.boot(rule)
        if (small) { ScreenHarness.vm(rule).setSmallMode(1); ScreenHarness.settle(rule, 800) }
        val tag = if (small) "small" else "normal"

        ScreenHarness.go(rule, "lessonm/g_maaref/0/1", 2000)
        val codeTexts = texts().filter { numbered.containsMatchIn(it.trim()) }
        println("CODES $tag numbered texts: ${codeTexts.take(6)}")
        assertTrue("codes screen shows no numbered code/section ($tag)", codeTexts.isNotEmpty())
        ScreenHarness.shot(rule, "codesmind_${tag}_codes")

        // A fresh destination (same-route re-navigation keeps the previous mode).
        ScreenHarness.go(rule, "notes", 1200)
        ScreenHarness.go(rule, "lessonm/g_maaref/0/2", 2000)
        // Normal mode opens the graphic tree: switch to the outline. Small mode opens the outline / Hanofer list.
        if (!small) {
            rule.onAllNodesWithText("نمای فهرستی").onFirst().performClick(); ScreenHarness.settle(rule, 800)
            rule.onAllNodesWithText("باز کردن همه").onFirst().performClick(); ScreenHarness.settle(rule, 800)
        }
        val mapTexts = texts().filter { numbered.containsMatchIn(it.trim()) }
        println("MAP $tag numbered texts: ${mapTexts.take(8)}")
        assertTrue("mind map outline shows no numbered node ($tag)", mapTexts.isNotEmpty())
        assertTrue("mind map has no second-level number «۱-۱» ($tag)", texts().any { it.contains("۱-۱") })
        ScreenHarness.shot(rule, "codesmind_${tag}_map")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE_LIGHT)
class CodesMindTest : CodesMindBase(small = false) {
    @Test fun grouping() {
        val flat = groupCodes(listOf(Mnemonic(title = "a"), Mnemonic(title = "b")))
        assertEquals(1, flat.size); assertEquals("", flat[0].title)
        assertEquals(listOf("۱", "۲"), flat[0].codes.map { it.num })
        val g = groupCodes(listOf(Mnemonic(title = "x", sec = 3, secT = "سه"), Mnemonic(title = "y", sec = 1, secT = "یک"), Mnemonic(title = "z"), Mnemonic(title = "w", sec = 3)))
        assertEquals(listOf("یک", "سه", "سایر کدها"), g.map { it.title })
        assertEquals(listOf("۲-۱", "۲-۲"), g[1].codes.map { it.num })
        assertEquals(listOf("x", "w"), g[1].codes.map { it.m.title })
        assertEquals("\u2066۱-۱\u2069. y", g[0].codes[0].numbered().title)
        assertEquals("۲-۱-۳", mindNumber("1/0/2")); assertEquals("", mindNumber("r"))
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = HANOFER_LIGHT)
class CodesMindSmallTest : CodesMindBase(small = true)

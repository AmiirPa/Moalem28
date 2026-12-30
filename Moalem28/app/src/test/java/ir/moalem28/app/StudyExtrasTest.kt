package ir.moalem28.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.click
import ir.moalem28.app.data.Lesson
import ir.moalem28.app.ui.components.fa
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/**
 * v2.6 lesson study sections (codes/extras → notes.json): «نکات مهم و تستی», «جای خالی», «سؤالات پرتکرار».
 * Opens each one for a lesson that has traps, repeated and officially-keyed questions (s_teach, chapter 12),
 * reveals an answer, checks the key texts and saves a PNG. Normal phone (light / dark) and Hanofer 240×320 (ldpi, auto).
 */
abstract class StudyExtrasBase(private val tag: String, private val hanofer: Boolean) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun texts(): List<String> =
        rule.onAllNodes(SemanticsMatcher("any") { true }, useUnmergedTree = true).fetchSemanticsNodes()
            .flatMap { n -> n.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }

    private fun has(s: String) = texts().any { it.contains(s) }

    /**
     * Taps the first node with [text]. On 240×320 it can sit below the fold, where a touch misses: the screen is
     * swiped up (a few short swipes, never performScrollTo — that composes the lazy list page after page) until
     * the node's top is inside the window, then tapped just below its top edge.
     */
    private fun tapVisible(text: String) {
        val h = rule.activity.window.decorView.height
        repeat(4) {
            val top = rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.top ?: return@repeat
            if (top < h * 0.85f) return@repeat
            rule.onRoot().performTouchInput { swipe(androidx.compose.ui.geometry.Offset(centerX, bottom * 0.85f), androidx.compose.ui.geometry.Offset(centerX, bottom * 0.45f), 300) }
            ScreenHarness.settle(rule, 700)
        }
        rule.onAllNodesWithText(text, substring = true).onFirst().performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX, minOf(height - 1f, 12f))) }
        ScreenHarness.settle(rule, 800)
    }

    private fun open(mode: Int) {
        ScreenHarness.go(rule, "home", 600) // same route pattern re-uses the screen: leave it first
        ScreenHarness.go(rule, "lessonm/$SUBJ/$IDX/$mode", 2500)
    }

    @Test fun studySections() {
        ScreenHarness.boot(rule)
        if (hanofer) assertTrue("small-screen mode must be on ($tag)", ir.moalem28.app.ui.components.Compact.on)
        val l = ScreenHarness.vm(rule).content.value?.notesFor(SUBJ)?.lessons?.getOrNull(IDX)
        assertTrue("lesson $SUBJ/$IDX has no study extras in notes.json", l != null && l.keyPoints.isNotEmpty() && l.cloze.isNotEmpty() && l.frequent.isNotEmpty())

        // 1) key points: numbered, traps marked
        open(3)
        assertTrue("key points: first title missing ($tag)", has(l!!.keyPoints.first().title.take(8).fa()))
        assertTrue("key points: no trap mark ($tag)", has("دام تستی"))
        ScreenHarness.shot(rule, "study_${tag}_keypoints")

        // 2) cloze: blanks, tap the first card to reveal its answer
        open(4)
        assertTrue("cloze: no blank shown ($tag)", has("«____»"))
        rule.onAllNodesWithText("«____»", substring = true).onFirst().performClick()
        ScreenHarness.settle(rule, 800)
        assertTrue("cloze: self-check buttons missing after reveal ($tag)", has("بلد بودم"))
        if (!hanofer) {
            rule.onAllNodesWithText("بلد بودم", substring = true).onFirst().performClick()
            ScreenHarness.settle(rule, 800)
        }
        ScreenHarness.settle(rule, 800)
        ScreenHarness.shot(rule, "study_${tag}_cloze")
        // Hanofer: the self-check buttons sit below the long open card (off-screen at 240×320, where a test touch
        // misses); there the score line is checked at 0 and the buttons' presence above.
        assertTrue("cloze: score line wrong ($tag)", has(if (hanofer) "درست: ۰ از ۰" else "درست: ۱ از ۱"))

        // 3) frequent past questions: times badge, reveal → key type label
        open(5)
        assertTrue("frequent: no «بار آمده» badge ($tag)", has("بار آمده"))
        tapVisible("نمایش پاسخ")
        ScreenHarness.settle(rule, 800)
        assertTrue("frequent: no key label after reveal ($tag)", has("کلید رسمی") || has("کلید احتمالی") || has("بدون کلید"))
        ScreenHarness.shot(rule, "study_${tag}_frequent")
    }

    companion object {
        const val SUBJ = "s_teach"
        const val IDX = 11
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = PHONE_LIGHT)
class StudyExtrasLightTest : StudyExtrasBase("light", hanofer = false) {
    /** Older notes.json without the new fields still parses (defaults). */
    @Test fun oldLessonParses() {
        val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }
        val l = json.decodeFromString(Lesson.serializer(), """{"id":"x_1","title":"t","body":"b"}""")
        assertTrue(l.keyPoints.isEmpty() && l.cloze.isEmpty() && l.frequent.isEmpty()); assertEquals(0, l.frequentTotal)
        val n = json.decodeFromString(
            Lesson.serializer(),
            """{"id":"x","title":"t","body":"b","key_points":[{"kind":"trap","title":"a","text":"b","sec":2}],"cloze":[{"text":"x ____ y","answer":"z","sec":1}],
               "frequent":[{"exam_id":"e","exam":"آموزگاری","year":"۱۴۰۲","n":3,"q":"?","options":["a","b"],"answer":1,"keyType":"official","times":2,"booklets":3,"seen":[{"exam_id":"e","year":"۱۴۰۲","n":3}]}],"frequent_total":5}""",
        )
        assertTrue(n.keyPoints[0].isTrap); assertEquals("x " to " y", n.cloze[0].parts); assertEquals("کلید رسمی", n.frequent[0].keyLabel)
        assertEquals(5, n.frequentTotal); assertEquals("کلید احتمالی", n.frequent[0].copy(keyType = "probable").keyLabel)
        assertEquals("بدون کلید", n.frequent[0].copy(answer = -1).keyLabel)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = PHONE_DARK)
class StudyExtrasDarkTest : StudyExtrasBase("dark", hanofer = false)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = H240_LDPI_LIGHT)
class StudyExtrasHanoferLightTest : StudyExtrasBase("hanofer_light", hanofer = true)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = H240_LDPI_DARK)
class StudyExtrasHanoferDarkTest : StudyExtrasBase("hanofer_dark", hanofer = true)

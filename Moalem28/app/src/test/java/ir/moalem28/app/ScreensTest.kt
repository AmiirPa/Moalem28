package ir.moalem28.app

import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performScrollToIndex

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/** Phone: 411x891dp at 420dpi (≈1080x2340 px, a typical Android phone), Persian locale (RTL). */
const val PHONE_LIGHT = "fa-rIR-ldrtl-w411dp-h891dp-port-notnight-420dpi"
const val PHONE_DARK = "fa-rIR-ldrtl-w411dp-h891dp-port-night-420dpi"

/** The screens we look at before every delivery. Name → route (see ui/AppRoot.kt). */
val SCREENS = listOf(
    "01_home" to "home",
    "02_subject_maaref" to "subject/g_maaref",
    "03_notes_maaref" to "notes/g_maaref",
    "04_lesson_maaref_1" to "lesson/g_maaref/0",
    "05_mindmap_maaref_1" to "lessonm/g_maaref/0/2",
    "06_planner" to "planner",
    "07_advice" to "advice",
    "08_quiz" to "quiz",
    "09_more" to "more",
    "10_notes_home" to "notes",
    "11_domains" to "domains",
    // v2.5 visuals: the lesson callouts further down («از صفر» … «اگر فقط ۱۰ دقیقه»). "@scrollN" = N swipes up.
    "12_lesson_callouts" to "lesson/g_maaref/0",
    "12b_lesson_traps" to "@find:دام‌های رایج",
    "12c_lesson_quick" to "@find:اگر فقط",
    "12d_lesson_summary" to "@find:جمع‌بندی در یک نگاه",
)

abstract class ScreensBase(private val theme: String) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun screens() {
        ScreenHarness.boot(rule)
        // v2.5 progress visuals: a little study history (minutes today, three lessons read) so rings and week bars show.
        ScreenHarness.vm(rule).apply {
            if ((state.value.dayMinutes[java.time.LocalDate.now().toString()] ?: 0) == 0) addMinutes("g_maaref", 40)
            listOf("g_maaref_2", "g_maaref_3", "g_info_1").forEach { markLesson(it, true) }
        }
        // DataStore writes on a real IO thread: wait (real time) until the state shows them.
        val until = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < until && ScreenHarness.vm(rule).state.value.planDone.size < 3) { ScreenHarness.settle(rule, 200); Thread.sleep(200) }
        ScreenHarness.settle(rule, 800)
        for ((name, route) in SCREENS) {
            if (route.startsWith("@find:")) {
                // Scroll the open lesson (g_maaref, chapter 1) so the block of that heading is at the top. performScrollToIndex
                // on the vertical lazy list only: scrolling «to a node» composed page after page and ran the JVM out of memory.
                val text = route.removePrefix("@find:")
                val body = ScreenHarness.vm(rule).content.value?.notesFor("g_maaref")?.lessons?.firstOrNull()?.body.orEmpty()
                val blocks = ir.moalem28.app.ui.screens.LessonBlocks.get(body)
                val idx = blocks.indexOfFirst { it is ir.moalem28.app.ui.screens.MdBlock.H && it.text.contains(text) }
                val list = rule.onAllNodes(
                    androidx.compose.ui.test.hasScrollToIndexAction() and
                        androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange),
                )
                if (idx >= 0 && list.fetchSemanticsNodes().isNotEmpty()) runCatching { list.onFirst().performScrollToIndex(idx) }.onFailure { println("WARN $route: $it") }
                ScreenHarness.settle(rule, 1500)
            } else if (route.startsWith("@scroll")) {
                repeat(route.removePrefix("@scroll").toInt()) {
                    rule.onRoot().performTouchInput { swipe(androidx.compose.ui.geometry.Offset(centerX, bottom * 0.85f), androidx.compose.ui.geometry.Offset(centerX, bottom * 0.30f), 350) }
                    ScreenHarness.settle(rule, 600)
                }
                ScreenHarness.settle(rule, 1200)
            } else ScreenHarness.go(rule, route)
            ScreenHarness.shot(rule, "${name}_$theme")
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = PHONE_LIGHT)
class ScreensLightTest : ScreensBase("light")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = PHONE_DARK)
class ScreensDarkTest : ScreensBase("dark")

/** Hanofer 5300 4G (primary small target): 2.8", 240×320 px at ldpi (120dpi) = 320×427dp. */
const val HANOFER_LIGHT = "fa-rIR-ldrtl-w320dp-h427dp-port-notnight-ldpi"
const val HANOFER_DARK = "fa-rIR-ldrtl-w320dp-h427dp-port-night-ldpi"
/** Secondary small target: 320×480 px at mdpi = 320×480dp. */
const val SMALL_MDPI = "fa-rIR-ldrtl-w320dp-h480dp-port-notnight-mdpi"

/** Small-screen mode screens. Name → route; "@map" opens the graphic map from the outline (chip «نقشه درختی»). */
val SMALL_SCREENS = listOf(
    "s01_home" to "home",
    "s02_subject_maaref" to "subject/g_maaref",
    "s03_notes_maaref" to "notes/g_maaref",
    "s04_lesson_maaref_1" to "lesson/g_maaref/0",
    "s05_mindmap_outline" to "lessonm/g_maaref/0/2",
    "s06_mindmap_graphic" to "@map",
    "s07_planner" to "planner",
    "s08_quiz" to "quiz",
    "s09_quizrun" to "quizrun/g_maaref/10",
    "s10_settings" to "settings",
    "s11_more" to "more",
)

/** Every other route, checked once on the primary target (Hanofer 5300, light). */
val SMALL_EXTRA = listOf(
    "x01_notes_home" to "notes",
    "x02_domains" to "domains",
    "x03_hourly" to "hourly",
    "x04_quizset" to "quizset/g_maaref",
    "x05_flash" to "flash/g_maaref",
    "x06_books" to "books",
    "x07_advice" to "advice",
    "x08_exams" to "exams",
    "x09_jobs" to "jobs",
    "x10_interview" to "interview",
    "x11_timer" to "timer",
    "x12_psych" to "psych",
    "x13_job_primary" to "job/primary",
    "x14_codes" to "codes/g_maaref",
    "x15_lesson_codes" to "lessonm/g_maaref/0/1",
    "x16_past_home" to "past",
    "x17_past_exam" to "past/ia_1707193375_amuzegari-tir-1401",
)

abstract class SmallScreensBase(private val tag: String, private val extra: Boolean = false) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun smallScreens() {
        ScreenHarness.boot(rule)
        ScreenHarness.vm(rule).setSmallMode(1)
        ScreenHarness.settle(rule, 800)
        for ((name, route) in SMALL_SCREENS) {
            if (route == "@map") {
                rule.onAllNodesWithText("نقشه درختی").onFirst().performClick()
                ScreenHarness.settle(rule, 2500)
            } else ScreenHarness.go(rule, route)
            ScreenHarness.shot(rule, "${name}_$tag")
        }
        if (extra) for ((name, route) in SMALL_EXTRA) { ScreenHarness.go(rule, route); ScreenHarness.shot(rule, "${name}_$tag") }
        // Keypad: the first focusable element below the header takes focus (visible ring), then D-pad down.
        ScreenHarness.go(rule, "lesson/g_maaref/0")
        ScreenHarness.dpad(rule, android.view.KeyEvent.KEYCODE_DPAD_DOWN, 0)
        ScreenHarness.shot(rule, "s12_lesson_focus_$tag")
        ScreenHarness.go(rule, "home")
        ScreenHarness.dpad(rule, android.view.KeyEvent.KEYCODE_DPAD_DOWN, 0)
        ScreenHarness.shot(rule, "s12b_home_focus_$tag")
        // Number key 2 → «درسنامه» tab.
        ScreenHarness.go(rule, "home")
        ScreenHarness.key(rule, android.view.KeyEvent.KEYCODE_2)
        ScreenHarness.shot(rule, "s13_key2_tab_$tag")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = HANOFER_LIGHT)
class ScreensHanoferTest : SmallScreensBase("hanofer_light", extra = true)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = HANOFER_DARK)
class ScreensHanoferDarkTest : SmallScreensBase("hanofer_dark")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = SMALL_MDPI)
class ScreensSmallMdpiTest : SmallScreensBase("mdpi320x480")

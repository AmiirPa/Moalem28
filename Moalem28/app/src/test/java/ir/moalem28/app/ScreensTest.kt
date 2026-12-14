package ir.moalem28.app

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
)

abstract class ScreensBase(private val theme: String) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun screens() {
        ScreenHarness.boot(rule)
        for ((name, route) in SCREENS) {
            ScreenHarness.go(rule, route)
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

/** small keypad phone (primary small target): 2.8", 240×320 px at ldpi (120dpi) = 320×427dp. */
const val SMALLPHONE_LIGHT = "fa-rIR-ldrtl-w320dp-h427dp-port-notnight-ldpi"
const val SMALLPHONE_DARK = "fa-rIR-ldrtl-w320dp-h427dp-port-night-ldpi"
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

/** Every other route, checked once on the primary target (small keypad phone, light). */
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
@Config(sdk = [35], qualifiers = SMALLPHONE_LIGHT)
class ScreensSmallPhoneTest : SmallScreensBase("smallphone_light", extra = true)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = SMALLPHONE_DARK)
class ScreensSmallPhoneDarkTest : SmallScreensBase("smallphone_dark")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = SMALL_MDPI)
class ScreensSmallMdpiTest : SmallScreensBase("mdpi320x480")

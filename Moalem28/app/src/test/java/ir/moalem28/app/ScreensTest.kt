package ir.moalem28.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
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

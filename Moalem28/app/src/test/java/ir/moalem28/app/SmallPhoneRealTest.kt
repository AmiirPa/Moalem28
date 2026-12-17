package ir.moalem28.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/**
 * small keypad phone at its REAL pixel size: 240×320 px. The panel is ~143 dpi, so Android reports either
 * ldpi (120 dpi → 320×427dp) or mdpi (160 dpi → 240×320dp); both are checked, light and dark.
 * The setting stays on «خودکار»: small-screen mode must switch itself on (asserted), never forced here.
 */
const val H240_LDPI_LIGHT = "fa-rIR-ldrtl-w320dp-h427dp-port-notnight-ldpi"
const val H240_LDPI_DARK = "fa-rIR-ldrtl-w320dp-h427dp-port-night-ldpi"
const val H240_MDPI_LIGHT = "fa-rIR-ldrtl-w240dp-h320dp-port-notnight-mdpi"
const val H240_MDPI_DARK = "fa-rIR-ldrtl-w240dp-h320dp-port-night-mdpi"

/** name → route. "@map" = open the graphic map from the outline; "@down3" = three D-pad page-downs in the current screen. */
val H240_SCREENS = listOf(
    "h01_home" to "home",
    "h02_subjects" to "notes",
    "h03_subject_lessons" to "notes/g_maaref",
    "h04_lesson" to "lesson/g_maaref/0",
    "h05_lesson_scrolled" to "@down3",
    "h06_codes" to "lessonm/g_maaref/0/1",
    "h07_mindmap_list" to "lessonm/g_maaref/0/2",
    "h08_mindmap_graphic" to "@map",
    "h09_quiz_home" to "quiz",
    "h10_quiz_question" to "quizrun/g_maaref/10",
    "h11_flashcard" to "flash/g_maaref",
    "h12_past_exam" to "past/ia_1707193375_amuzegari-tir-1401",
    "h13_settings" to "settings",
    "h14_more" to "more",
)

abstract class H240Base(private val tag: String) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun smallphoneRealPixels() {
        ScreenHarness.boot(rule)
        val dm = rule.activity.resources.displayMetrics
        println("H240 $tag display ${dm.widthPixels}x${dm.heightPixels} px, densityDpi=${dm.densityDpi}, sw=${rule.activity.resources.configuration.smallestScreenWidthDp}dp, compact=${ir.moalem28.app.ui.components.Compact.on}")
        assertTrue("small-screen mode must switch on by itself at 240×320 px ($tag)", ir.moalem28.app.ui.components.Compact.on)
        for ((name, route) in H240_SCREENS) {
            when (route) {
                "@map" -> {
                    val chip = rule.onAllNodesWithText("نقشه درختی")
                    if (chip.fetchSemanticsNodes().isNotEmpty()) chip.onFirst().performClick()
                    ScreenHarness.settle(rule, 2500)
                }
                "@down3" -> repeat(3) { ScreenHarness.key(rule, android.view.KeyEvent.KEYCODE_DPAD_DOWN, 500) }
                else -> {
                    // Same route pattern with other arguments re-uses the screen (launchSingleTop): leave it first.
                    if (route.startsWith("lessonm/")) ScreenHarness.go(rule, "home", 600)
                    ScreenHarness.go(rule, route)
                }
            }
            ScreenHarness.shot(rule, "${name}_$tag")
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = H240_LDPI_LIGHT)
class SmallPhoneLdpiLightTest : H240Base("ldpi_light")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = H240_LDPI_DARK)
class SmallPhoneLdpiDarkTest : H240Base("ldpi_dark")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = H240_MDPI_LIGHT)
class SmallPhoneMdpiLightTest : H240Base("mdpi_light")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = H240_MDPI_DARK)
class SmallPhoneMdpiDarkTest : H240Base("mdpi_dark")

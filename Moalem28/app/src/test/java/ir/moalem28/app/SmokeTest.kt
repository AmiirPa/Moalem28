package ir.moalem28.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Launches the real MainActivity with the real assets, taps every bottom tab, then opens every route of the
 * NavHost once. Any exception thrown while composing/drawing a screen fails the test.
 */
abstract class SmokeBase(private val small: Boolean) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun tabsAndAllRoutes() {
        ScreenHarness.boot(rule)
        if (small) { ScreenHarness.vm(rule).setSmallMode(1); ScreenHarness.settle(rule, 800) }
        for (tab in listOf("درسنامه", "آزمون", "بیشتر", "خانه")) {
            rule.onAllNodesWithContentDescription(tab, useUnmergedTree = true).onFirst().performClick()
            ScreenHarness.settle(rule, 1200)
            println("TAB ok: $tab")
        }
        val routes = listOf(
            "domains", "planner", "hourly", "quiz", "quizset/g_maaref", "more", "subject/g_maaref", "flash/g_maaref",
            "quizrun/g_maaref/10", "books", "books/tarh", "advice", "exams", "jobs", "interview", "timer", "psych",
            "job/primary", "notes", "notes/g_maaref", "codes/g_maaref", "lesson/g_maaref/0", "lessonm/g_maaref/0/1",
            "lessonm/g_maaref/0/2", "past", "past/ia_1707193375_amuzegari-tir-1401", "settings", "home",
        )
        val notFound = mutableListOf<String>()
        for (r in routes) {
            ScreenHarness.go(rule, r, 1500)
            // NotFoundScreen («… پیدا نشد») means a route argument no longer matches the content.
            if (rule.onAllNodesWithText("پیدا نشد", substring = true).fetchSemanticsNodes().isNotEmpty()) notFound += r
            println("ROUTE ok: $r")
        }
        assertTrue("screens showing «پیدا نشد»: $notFound", notFound.isEmpty())
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE_LIGHT)
class SmokeTest : SmokeBase(small = false)

/** Same walk in small-screen mode on the small keypad phone screen (240×320 px, ldpi). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = SMALLPHONE_LIGHT)
class SmokeSmallTest : SmokeBase(small = true)

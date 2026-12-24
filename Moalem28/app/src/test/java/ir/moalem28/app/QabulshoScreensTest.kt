package ir.moalem28.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.LooperMode

/** «اپ‌های قبول شو»: the hub, each app's home, a subject, a lesson, its quiz and the interview guide. */
val QABUL_SCREENS = listOf(
    "q01_home" to "home",
    "q03_hub" to "qhub",
    "q04_app_ap1406" to "qapp/ap1406",
    "q05_app_dastgahejraei" to "qapp/dastgahejraei",
    "q06_app_amoozegari" to "qapp/amoozegari",
    "q07_subject_law" to "qsub/ap1406/law",
    "q08_lesson_math" to "qles/ap1406/math/0/0",
    "q09_quiz_law" to "qquiz/ap1406/law/0/0",
    "q10_subject_zaban" to "qsub/ap1406/zaban_kamel",
    "q11_lesson_zaban" to "qles/ap1406/zaban_kamel/10/0",
    "q12_past_1404" to "qsub/amoozegari/previous_year_questions",
    "q13_interview" to "qdocs/ap1406/iv",
    "q14_resources" to "qdocs/dastgahejraei/res",
    "q15_subject_general_dast" to "qsub/dastgahejraei/general_knowledge",
    "q16_chapter_maaref" to "qch/ap1406/islamic_knowledge/0",
    "q17_quiz_amoozegari" to "qquiz/amoozegari/amoozegari_riazi/0/0",
)

abstract class QabulshoScreensBase(private val theme: String) {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun qabulsho() {
        ScreenHarness.boot(rule)
        for ((name, route) in QABUL_SCREENS) {
            ScreenHarness.go(rule, route, 4000)
            ScreenHarness.shot(rule, "${name}_$theme")
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = PHONE_LIGHT)
class QabulshoLightTest : QabulshoScreensBase("light")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
@Config(sdk = [35], qualifiers = PHONE_DARK)
class QabulshoDarkTest : QabulshoScreensBase("dark")

package ir.moalem28.app

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ApplicationProvider
import ir.moalem28.app.data.ContentRepo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Performance measurements (tools/screens.sh perf). JVM/Robolectric numbers: not phone milliseconds, but the same
 * work measured the same way before and after a change, so the ratios are meaningful. Every line is printed as
 * «PERF key value» and appended to <screens.dir>/perf.txt.
 */
object PerfLog {
    private val file: File by lazy { File(System.getProperty("screens.dir") ?: "build/screens", "perf.txt").apply { parentFile?.mkdirs() } }
    fun put(key: String, value: Any) {
        val line = "PERF $key ${if (value is Double) String.format(java.util.Locale.US, "%.1f", value) else value}"
        println(line); file.appendText(line + "\n")
    }
    fun usedMb(): Double {
        val r = Runtime.getRuntime()
        repeat(3) { System.gc(); Thread.sleep(60) }
        return (r.totalMemory() - r.freeMemory()) / 1048576.0
    }
    inline fun ms(block: () -> Unit): Double { val t = System.nanoTime(); block(); return (System.nanoTime() - t) / 1e6 }

    /**
     * Poor man's sampling profiler: samples [target]'s stack every 2 ms while [block] runs and writes the most
     * frequent app frames (ir.moalem28.*, self + inclusive) to <screens.dir>/perf_profile.txt under [name].
     */
    fun <T> profile(name: String, target: Thread = Thread.currentThread(), block: () -> T): T {
        if (System.getenv("PERF_PROFILE") != "1") return block()
        val incl = HashMap<String, Int>(); val self = HashMap<String, Int>(); var n = 0
        val on = java.util.concurrent.atomic.AtomicBoolean(true)
        val th = Thread {
            while (on.get()) {
                val st = target.stackTrace
                n++
                val app = st.filter { it.className.startsWith("ir.moalem28") && !it.className.startsWith("ir.moalem28.app.Perf") && !it.className.startsWith("ir.moalem28.app.ScreenHarness") }
                // self: the 3 deepest frames outside the JDK (where the time really goes, any library)
                val top = st.filter { f -> listOf("java.", "jdk.", "sun.", "kotlin.coroutines").none { f.className.startsWith(it) } }.take(3)
                    .joinToString(" < ") { "${it.className.substringAfterLast('.')}.${it.methodName}:${it.lineNumber}" }
                self[top] = (self[top] ?: 0) + 1
                (app.map { "${it.className}.${it.methodName}" } + st.filter { it.className.startsWith("androidx.compose") || it.className.startsWith("org.robolectric") }.map { "${it.className.substringAfterLast('.')}.${it.methodName}" })
                    .toSet().forEach { incl[it] = (incl[it] ?: 0) + 1 }
                Thread.sleep(2)
            }
        }
        th.isDaemon = true; th.start()
        try { return block() } finally {
            on.set(false); th.join()
            val f = File(file.parentFile, "perf_profile.txt")
            f.appendText("== $name ($n samples)\n  top app frame (self):\n" +
                self.entries.sortedByDescending { it.value }.take(15).joinToString("") { "    ${it.value}  ${it.key}\n" } +
                "  inclusive:\n" + incl.entries.sortedByDescending { it.value }.take(40).joinToString("") { "    ${it.value}  ${it.key}\n" })
        }
    }
}

/** Cold data load: parsing content / notes / past, and what touching every lesson body costs. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = PHONE_LIGHT)
class PerfDataTest {
    @Test fun dataLoad() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val m0 = PerfLog.usedMb()
        // Optional quick phase (content.json + lesson index), when this build has one.
        val quick = runCatching { ContentRepo::class.java.getMethod("loadQuick", android.content.Context::class.java) }.getOrNull()
        for (run in 1..3) {
            PerfLog.put("data.base.run$run.ms", PerfLog.ms { ContentRepo.loadBase(app) })
            if (quick != null) PerfLog.put("data.quick.run$run.ms", PerfLog.ms { quick.invoke(ContentRepo, app) })
            var c: ir.moalem28.app.data.Content? = null
            PerfLog.put("data.full.run$run.ms", PerfLog.ms { c = ContentRepo.load(app) })
            if (run == 3) {
                val held = PerfLog.usedMb() - m0
                PerfLog.put("mem.fullContent.heldMb", held)
                // Everything the old design parsed at start-up: every body, code list and mind map.
                PerfLog.put("data.touchAllLessons.ms", PerfLog.ms {
                    var n = 0L
                    c!!.notes.forEach { sn -> sn.lessons.forEach { l -> n += l.body.length + l.codes.size + (l.mindmap?.c?.size ?: 0) + l.keyPoints.size } }
                    PerfLog.put("data.bodyChars", n)
                })
                PerfLog.put("mem.afterTouchAll.heldMb", PerfLog.usedMb() - m0)
                // One lesson, as when the user opens it.
                val l = c!!.notes.first { it.subjectId == "s_teach" }.lessons[11]
                PerfLog.put("data.oneLesson.ms", PerfLog.ms { l.body.length; l.codes.size; l.frequent.size })
            }
            c = null
        }
    }
}

abstract class PerfUiBase(private val tag: String, private val small: Boolean) {
    private val t0 = System.nanoTime()
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun since() = (System.nanoTime() - t0) / 1e6

    private fun swipes(name: String, n: Int, horizontal: Boolean = false) {
        ScreenHarness.settle(rule, 300)
        val per = PerfLog.ms { PerfLog.profile("$tag/$name") {
            repeat(n) {
                rule.onRoot().performTouchInput {
                    if (horizontal) swipe(Offset(centerX * 1.5f, centerY), Offset(centerX * 0.5f, centerY), 250)
                    else swipe(Offset(centerX, bottom * 0.80f), Offset(centerX, bottom * 0.35f), 250)
                }
                ScreenHarness.settle(rule, 200)
            }
        } } / n
        PerfLog.put("ui.$tag.scroll.$name.msPerSwipe", per)
    }

    private fun open(name: String, route: String) {
        ScreenHarness.go(rule, "home", 400)
        val t = PerfLog.ms { PerfLog.profile("$tag/open $name") { ScreenHarness.go(rule, route, 600) } }
        PerfLog.put("ui.$tag.open.$name.ms", t)
    }

    @Test fun ui() {
        val vm = ScreenHarness.vm(rule)
        rule.mainClock.autoAdvance = false
        vm.setJob("primary"); vm.setSmallMode(0)
        var tContent = -1.0
        val deadline = System.currentTimeMillis() + 180_000
        val barText = if (small) "درسنامه" else "درسنامه"
        while (rule.onAllNodesWithText(barText, substring = true).fetchSemanticsNodes().isEmpty() && System.currentTimeMillis() < deadline) {
            if (tContent < 0 && vm.content.value != null) tContent = since()
            Thread.sleep(20); ScreenHarness.settle(rule, 16)
        }
        if (tContent < 0) tContent = since()
        PerfLog.put("ui.$tag.firstContent.ms", tContent)
        PerfLog.put("ui.$tag.firstHomeFrame.ms", since())
        while ((!ContentRepo.fullLoaded.value || vm.content.value?.past.isNullOrEmpty()) && System.currentTimeMillis() < deadline) { Thread.sleep(20); ScreenHarness.settle(rule, 16) }
        PerfLog.put("ui.$tag.fullLoaded.ms", since())
        ScreenHarness.settle(rule, 1500)
        PerfLog.put("ui.$tag.mem.afterBootMb", PerfLog.usedMb())

        // The very first touch gesture in the JVM costs Robolectric ~2-2.6 s of vsync emulation in waitForIdle, whatever
        // the screen (measured: same cost when the first swipe was on past / quiz). Charge it to its own line instead of
        // to the first measured list (it used to land on notesHome and made that grid look 5-10x slower than it is).
        ScreenHarness.go(rule, "home", 400)
        PerfLog.put("ui.$tag.firstGesture.ms", PerfLog.ms {
            rule.onRoot().performTouchInput { swipe(Offset(centerX, bottom * 0.80f), Offset(centerX, bottom * 0.35f), 250) }
            ScreenHarness.settle(rule, 200)
        })
        open("home", "home"); swipes("home", 5)
        open("notesHome", "notes"); swipes("notesHome", 6)
        open("lesson", "lesson/g_maaref/0"); swipes("lessonBody", 10)
        swipes("lessonPager", 3, horizontal = true)
        open("lessonCodes", "lessonm/g_maaref/0/1"); swipes("lessonCodes", 8)
        open("mindmap", "lessonm/g_maaref/0/2"); swipes("mindmapPan", 4)
        open("subjectCodes", "codes/g_maaref"); swipes("subjectCodes", 8)
        open("frequent", "lessonm/s_teach/11/5"); swipes("frequent", 8)
        open("pastHome", "past"); swipes("pastHome", 5)
        open("quizHome", "quiz"); swipes("quizHome", 4)
        open("planner", "planner"); swipes("planner", 5)
        PerfLog.put("ui.$tag.mem.afterTourMb", PerfLog.usedMb())
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = PHONE_LIGHT)
class PerfPhoneTest : PerfUiBase("phone", small = false)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = HANOFER_LIGHT)
class PerfHanoferTest : PerfUiBase("hanofer", small = true)

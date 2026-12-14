package ir.moalem28.app.data

import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

enum class TaskKind { LESSON, TEST, REVIEW, MOCK, SUMMARY }

data class PlanUnit(
    val lessonId: String, val subjectId: String, val subjectTitle: String, val index: Int,
    val title: String, val minutes: Int, val weight: Int, val domain: String,
)

data class PlanTask(
    val key: String, val kind: TaskKind, val unit: PlanUnit?, val title: String, val detail: String,
    val minutes: Int, val subjectId: String = unit?.subjectId ?: "", val overdue: Boolean = false,
)

data class PlanDay(val date: LocalDate, val capacity: Int, val tasks: List<PlanTask>) {
    val used: Int get() = tasks.sumOf { it.minutes }
}

data class PlanResult(
    val days: List<PlanDay>,
    val units: List<PlanUnit>,
    val remaining: Int,
    val unscheduled: Int,
    val finishNew: LocalDate?,
    val finalPhaseStart: LocalDate,
    val exam: LocalDate,
    val extraPerDayNeeded: Int,
)

data class PlanSettings(
    val capacity: List<Int> = listOf(150, 150, 150, 150, 150, 240, 180), // Sat..Fri minutes
    val testAfterLesson: Boolean = true,
    val weeklyMock: Boolean = true,
    val finalWeeks: Int = 4,
    val intervals: List<Int> = listOf(1, 3, 7, 21),
    val wpm: Int = 110,
)

/**
 * Advanced study planner: weighted interleaving of all lessons of the user's track, spaced reviews,
 * per-lesson tests, weekly mock exams, a final consolidation phase, and automatic catch-up
 * (everything not done is re-planned from today).
 */
object StudyPlan {
    /** Word counts per lesson body: splitting ~9 MB of notes with a regex on every rebuild froze the UI. */
    private val wordCache = java.util.concurrent.ConcurrentHashMap<String, Int>()

    private fun wordCount(key: String, body: String): Int = wordCache.getOrPut(key + "#" + body.length) {
        var n = 0; var inWord = false
        for (ch in body) { val ws = ch.isWhitespace(); if (!ws && !inWord) n++; inWord = !ws }
        n
    }

    fun units(c: Content, jobId: String, wpm: Int): List<PlanUnit> = c.domainsFor(jobId).flatMap { d ->
        d.subjects.flatMap { s ->
            val n = c.notesFor(s.id) ?: return@flatMap emptyList()
            n.lessons.mapIndexed { i, l ->
                val words = wordCount("${s.id}/${l.id}/$i", l.body)
                val m = (words.toFloat() / wpm.coerceAtLeast(1) * 1.6f).roundToInt().coerceIn(20, 120)
                PlanUnit(l.id.ifBlank { "${s.id}_$i" }, s.id, s.title, i, l.title, m, max(1, s.questions), d.id)
            }
        }
    }.distinctBy { it.lessonId } // task keys ("les:<id>") are LazyColumn keys: a duplicated lesson id would crash the planner

    fun reviewMinutes(u: PlanUnit, k: Int) = max(8, (u.minutes * (if (k == 0) 0.3f else 0.2f)).roundToInt())

    fun build(
        c: Content, jobId: String, exam: LocalDate, today: LocalDate, s: PlanSettings,
        done: Map<String, Long>, reviewsDone: Set<String>, tasksDone: Set<String>,
    ): PlanResult {
        val all = units(c, jobId, s.wpm)
        val pending = all.filter { it.lessonId !in done }
        // Weighted interleave: each subject gets "credit" proportional to its exam weight / its total minutes.
        val bySubject = pending.groupBy { it.subjectId }.mapValues { it.value.sortedBy { u -> u.index }.toMutableList() }
        val totalW = bySubject.keys.sumOf { sid -> all.first { it.subjectId == sid }.weight }.coerceAtLeast(1)
        val share = bySubject.mapValues { (sid, list) -> all.first { it.subjectId == sid }.weight.toDouble() / totalW }
        val served = bySubject.keys.associateWith { 0.0 }.toMutableMap()
        val queue = mutableListOf<PlanUnit>()
        val totalPendingMin = pending.sumOf { it.minutes }.coerceAtLeast(1)
        var lastSubject = ""
        while (bySubject.values.any { it.isNotEmpty() }) {
            val cand = bySubject.filter { it.value.isNotEmpty() }.keys
            val pick = cand.minByOrNull { sid ->
                val deficit = served[sid]!! / totalPendingMin - share[sid]!!
                deficit + if (sid == lastSubject && cand.size > 1) 0.05 else 0.0
            }!!
            val u = bySubject[pick]!!.removeAt(0)
            served[pick] = served[pick]!! + u.minutes
            lastSubject = pick
            queue += u
        }

        val finalStart = exam.minusWeeks(s.finalWeeks.toLong()).let { if (it.isBefore(today)) today else it }
        // Reviews due: from already-done lessons
        data class Rev(val u: PlanUnit, val k: Int, val due: LocalDate)
        val revs = mutableListOf<Rev>()
        all.filter { it.lessonId in done }.forEach { u ->
            val d0 = LocalDate.ofEpochDay(done[u.lessonId]!!)
            s.intervals.forEachIndexed { k, iv ->
                if ("${u.lessonId}#$k" !in reviewsDone) revs += Rev(u, k, d0.plusDays(iv.toLong()))
            }
        }
        val days = mutableListOf<PlanDay>()
        var qi = 0
        var finishNew: LocalDate? = if (queue.isEmpty()) today else null
        var d = today
        val horizon = exam.minusDays(1)
        val subs = all.map { it.subjectId to it.subjectTitle }.distinct()
        while (!d.isAfter(horizon)) {
            val wd = Jalali.weekIndex(d)
            val cap = s.capacity.getOrElse(wd) { 120 }
            var left = cap
            val tasks = mutableListOf<PlanTask>()
            // 1) reviews due (oldest first)
            revs.filter { !it.due.isAfter(d) }.sortedBy { it.due }.forEach { r ->
                val m = reviewMinutes(r.u, r.k)
                if (left >= m || tasks.isEmpty()) {
                    tasks += PlanTask("rev:${r.u.lessonId}#${r.k}", TaskKind.REVIEW, r.u, "مرور ${(r.k + 1)}: ${r.u.title}",
                        "${r.u.subjectTitle} • مرور فاصله‌دار (${s.intervals[r.k]} روزه)", m, overdue = r.due.isBefore(today))
                    left -= m; revs.remove(r)
                }
            }
            val isFinal = !d.isBefore(finalStart)
            // 2) weekly mock on Friday
            if (s.weeklyMock && wd == 6 && cap >= 90 && left >= 60) {
                tasks += PlanTask("mock:${d}", TaskKind.MOCK, null, "آزمون جامع زمان‌دار", "یک دفترچه ادوار یا ۴۰ تست ترکیبی + تحلیل غلط‌ها", 75.coerceAtMost(left))
                left -= 75.coerceAtMost(left)
            }
            // 3) new lessons (also allowed in final phase if still behind)
            while (qi < queue.size) {
                val u = queue[qi]
                val need = u.minutes + if (s.testAfterLesson) 15 else 0
                // A lesson longer than every day's free time must not block the whole queue forever:
                // the first lesson of a day may start when ~70% of it (or half the day's capacity) fits.
                val firstOfDay = tasks.none { it.kind == TaskKind.LESSON }
                if (left < need && !(firstOfDay && left >= minOf(u.minutes * 0.7, cap * 0.5))) break
                if (left <= 0) break
                tasks += PlanTask("les:${u.lessonId}", TaskKind.LESSON, u, u.title, "${u.subjectTitle} • فصل ${u.index + 1} • مطالعه + خلاصه‌نویسی", u.minutes)
                left -= u.minutes
                if (s.testAfterLesson) { tasks += PlanTask("tst:${u.lessonId}", TaskKind.TEST, u, "۱۰ تست: ${u.subjectTitle}", "بلافاصله بعد از فصل؛ غلط‌ها را علامت بزن", 15); left -= 15 }
                // schedule its reviews in the simulation
                s.intervals.forEachIndexed { k, iv -> revs += Rev(u, k, d.plusDays(iv.toLong())) }
                qi++
                if (qi == queue.size) finishNew = d
            }
            // 4) final phase: consolidation
            if (isFinal && left >= 30 && subs.isNotEmpty()) {
                val sub = subs[(d.toEpochDay() % subs.size).toInt()]
                tasks += PlanTask("sum:${d}", TaskKind.SUMMARY, null, "جمع‌بندی: ${sub.second}", "خلاصه‌ها + تست‌های غلط قبلی + نکات تستی", left.coerceAtMost(90), subjectId = sub.first)
                left -= left.coerceAtMost(90)
            }
            days += PlanDay(d, cap, tasks)
            d = d.plusDays(1)
        }
        val unscheduled = queue.size - qi
        val remainMin = queue.drop(qi).sumOf { it.minutes + if (s.testAfterLesson) 15 else 0 }
        val daysToFinal = max(1, (finalStart.toEpochDay() - today.toEpochDay()).toInt())
        return PlanResult(
            days = days, units = all, remaining = pending.size, unscheduled = unscheduled,
            finishNew = finishNew, finalPhaseStart = finalStart, exam = exam,
            extraPerDayNeeded = if (unscheduled > 0) ceil(remainMin.toDouble() / daysToFinal).toInt() else 0,
        )
    }
}

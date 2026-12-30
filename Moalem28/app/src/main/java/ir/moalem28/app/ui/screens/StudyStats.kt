package ir.moalem28.app.ui.screens

import ir.moalem28.app.data.Content
import ir.moalem28.app.data.UserState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/*
 * Study figures behind the v2.5 progress visuals (rings, week bars, streak). Everything is read from data the app
 * already keeps: lessons marked «خواندم» (planDone: lesson id → epoch day), topic ticks (done), study minutes per
 * day (dayMinutes, from the timer) and quiz results (with their time). Nothing new is stored.
 */

/** Share of a subject that is done: lessons marked read when it has notes, else ticked topics. */
fun subjectProgress(c: Content, st: UserState, id: String): Float {
    val n = c.notesFor(id)
    if (n != null && n.lessons.isNotEmpty()) {
        val read = n.lessons.withIndex().count { (i, l) -> l.id.ifBlank { "${id}_$i" } in st.planDone }
        return read.toFloat() / n.lessons.size
    }
    val s = c.subject(id) ?: return 0f
    if (s.topics.isEmpty()) return 0f
    return s.topics.count { it.id in st.done }.toFloat() / s.topics.size
}

/** The week (Saturday first) and the streak, for the home stats card. */
data class WeekStats(
    /** Study minutes, Saturday … Friday of this week. */
    val minutes: List<Int>,
    /** Index of today in [minutes]. */
    val today: Int,
    /** Days in a row (ending today, or yesterday when today has nothing yet) with any study activity. */
    val streak: Int,
    /** Lessons marked read in total, and this week. */
    val lessonsRead: Int,
    val lessonsWeek: Int,
    /** Quizzes taken this week. */
    val quizzesWeek: Int,
) {
    val weekMinutes: Int get() = minutes.sum()
    val empty: Boolean get() = weekMinutes == 0 && lessonsRead == 0 && quizzesWeek == 0 && streak == 0
}

fun weekStats(st: UserState, today: LocalDate, dayIdx: Int): WeekStats {
    val weekStart = today.minusDays(dayIdx.toLong())
    val minutes = (0..6).map { st.dayMinutes[weekStart.plusDays(it.toLong()).toString()] ?: 0 }
    val zone = ZoneId.systemDefault()
    val active = HashSet<Long>()
    st.dayMinutes.forEach { (k, v) -> if (v > 0) runCatching { active += LocalDate.parse(k).toEpochDay() } }
    st.planDone.values.forEach { active += it }
    st.quiz.forEach { q -> if (q.time > 0) active += Instant.ofEpochMilli(q.time).atZone(zone).toLocalDate().toEpochDay() }
    val t = today.toEpochDay()
    var d = if (t in active) t else t - 1
    var streak = 0
    while (d in active) { streak++; d-- }
    val ws = weekStart.toEpochDay()
    val lessonsWeek = st.planDone.values.count { it in ws..t }
    val quizzesWeek = st.quiz.count { q -> q.time > 0 && Instant.ofEpochMilli(q.time).atZone(zone).toLocalDate().toEpochDay() in ws..t }
    return WeekStats(minutes, dayIdx.coerceIn(0, 6), streak, st.planDone.size, lessonsWeek, quizzesWeek)
}

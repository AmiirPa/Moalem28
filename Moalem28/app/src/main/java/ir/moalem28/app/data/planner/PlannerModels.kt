package ir.moalem28.app.data.planner

import kotlinx.serialization.Serializable

/**
 * Persistent model of the flexible study planner (planner.json in filesDir).
 * Every field has a default so older / partial files always decode.
 * Times are minutes from midnight; dates are LocalDate.toEpochDay(); weekdays are Saturday = 0 … Friday = 6.
 */

@Serializable
data class TimeRange(val start: Int = 0, val end: Int = 0) {
    val length: Int get() = (end - start).coerceAtLeast(0)
}

@Serializable
enum class WindowKind { MORNING, AFTERNOON, EVENING, NIGHT }

@Serializable
data class StudyWindow(val kind: WindowKind = WindowKind.AFTERNOON, val start: Int = 0, val end: Int = 0, val enabled: Boolean = true) {
    val range: TimeRange get() = TimeRange(start, end)
}

@Serializable
data class DayProfile(
    /** Teaching at school on this weekday. */
    val school: Boolean = true,
    val schoolStart: Int = 7 * 60 + 30,
    val schoolEnd: Int = 12 * 60 + 30,
    /** Free periods / زنگ تفریح inside school hours, used for 10–25 minute sessions. */
    val gaps: List<TimeRange> = emptyList(),
    val windows: List<StudyWindow> = emptyList(),
    /** A weekly day off: no study at all. */
    val rest: Boolean = false,
)

@Serializable
enum class Intensity { LIGHT, NORMAL, INTENSE }

/** A Farhangian-konkur subject. The app has no lessons for these; the user edits the list to match their own booklet. */
@Serializable
data class FhSubject(val id: String = "", val title: String = "", val chapters: Int = 10, val weight: Int = 1)

@Serializable
data class PlannerConfig(
    val setupDone: Boolean = false,
    /** Exam date set by the user (Jalali "1406/05/02"); blank = not announced / unknown. */
    val examDate: String = "",
    /** Working date used while [examDate] is blank (also Jalali). Blank = today + 240 days. */
    val placeholderDate: String = "",
    val days: List<DayProfile> = PlannerDefaults.days(thursdaySchool = false),
    val sleepStart: Int = 23 * 60,
    val wakeTime: Int = 5 * 60 + 45,
    val intensity: Intensity = Intensity.NORMAL,
    /** Share of Article 28 (0..100); the rest goes to the Farhangian konkur. */
    val splitA28: Int = 70,
    /** Raise the Article 28 share automatically in the test and final phases. */
    val adaptSplit: Boolean = true,
    /** subjectId → -1 weak, 0 normal, 1 strong (Article 28 subjects and Farhangian subject ids). */
    val levels: Map<String, Int> = emptyMap(),
    val fhGroup: String = "custom",
    val fhSubjects: List<FhSubject> = PlannerDefaults.fhPreset("humanities"),
    val fhChapterMinutes: Int = 45,
    /** Weekday of the weekly test (monthly mock = last such day of each Jalali month). */
    val testDay: Int = 6,
    /** Weekday that gets a buffer / catch-up block. -1 = none. */
    val bufferDay: Int = 5,
    val bufferMinutes: Int = 40,
    val shortSessions: Boolean = true,
    val lessonTests: Boolean = true,
    val monthlyMock: Boolean = true,
    /** Minutes an «کلاس اضافه» adds after school. */
    val extraClassMinutes: Int = 90,
    val reviewIntervals: List<Int> = listOf(1, 3, 7, 21),
    val wpm: Int = 110,
    /** Epoch day the planner was first set up (used for phase logic). */
    val createdDay: Long = 0,
)

@Serializable
enum class DayFlag { BUSY, SICK, EXTRA_CLASS, SCHOOL_EXAM, OFF }

/** User edits to one block, keyed by the block key. */
@Serializable
data class BlockOverride(
    /** Pinned to this day (moved by the user or locked). */
    val date: Long? = null,
    /** Fixed start time (locked blocks). */
    val start: Int? = null,
    /** Duration chosen by the user. */
    val minutes: Int? = null,
    val locked: Boolean = false,
    /** Postponed: not scheduled before this day. */
    val notBefore: Long? = null,
    /** Removed from the plan (only for dated one-off blocks such as a weekly test). */
    val dropped: Boolean = false,
)

@Serializable
enum class LogStatus { DONE, PARTIAL }

@Serializable
data class LogEntry(
    val key: String = "",
    val date: Long = 0,
    val minutes: Int = 0,
    val planned: Int = 0,
    val status: LogStatus = LogStatus.DONE,
    val subjectId: String = "",
    val track: String = "A28",
    val kind: String = "",
    val start: Int = 0,
)

/** What the plan asked for on one day (frozen once the day is over) — base of the weekly report. */
@Serializable
data class DaySnap(val planned: Int = 0, val bySubject: Map<String, Int> = emptyMap(), val a28: Int = 0, val fh: Int = 0)

@Serializable
data class PlannerData(
    val config: PlannerConfig = PlannerConfig(),
    val overrides: Map<String, BlockOverride> = emptyMap(),
    /** epochDay (as string) → flag */
    val flags: Map<String, DayFlag> = emptyMap(),
    /** block key → progress */
    val log: Map<String, LogEntry> = emptyMap(),
    /** epochDay (as string) → manual order of block keys */
    val dayOrder: Map<String, List<String>> = emptyMap(),
    /** epochDay (as string) → planned minutes snapshot */
    val history: Map<String, DaySnap> = emptyMap(),
)

object PlannerDefaults {
    fun m(h: Int, min: Int = 0) = h * 60 + min

    private fun schoolDay() = DayProfile(
        school = true, schoolStart = m(7, 30), schoolEnd = m(12, 30),
        gaps = listOf(TimeRange(m(9, 45), m(10, 0))),
        windows = listOf(
            StudyWindow(WindowKind.MORNING, m(5, 50), m(6, 40), enabled = false),
            StudyWindow(WindowKind.AFTERNOON, m(14, 30), m(16, 30)),
            StudyWindow(WindowKind.EVENING, m(17, 0), m(19, 0)),
            StudyWindow(WindowKind.NIGHT, m(20, 30), m(22, 0)),
        ),
    )

    private fun freeDay() = DayProfile(
        school = false, gaps = emptyList(),
        windows = listOf(
            StudyWindow(WindowKind.MORNING, m(8, 0), m(12, 0)),
            StudyWindow(WindowKind.AFTERNOON, m(15, 30), m(18, 0)),
            StudyWindow(WindowKind.EVENING, m(18, 30), m(19, 30), enabled = false),
            StudyWindow(WindowKind.NIGHT, m(20, 30), m(22, 0)),
        ),
    )

    /** Saturday … Friday. School Saturday–Wednesday (+ Thursday if asked); Friday has no school. */
    fun days(thursdaySchool: Boolean): List<DayProfile> = List(7) { i ->
        when {
            i <= 4 -> schoolDay()
            i == 5 && thursdaySchool -> schoolDay()
            else -> freeDay()
        }
    }

    /**
     * Editable starting lists for the Farhangian konkur. They are only a starting point: the subjects, their
     * number and weight must be matched by the user to the official booklet of their own group/year.
     */
    fun fhPreset(group: String): List<FhSubject> = when (group) {
        "humanities" -> listOf(
            "ریاضی و آمار", "اقتصاد", "ادبیات اختصاصی", "عربی اختصاصی", "تاریخ", "جغرافیا",
            "جامعه‌شناسی", "فلسفه و منطق", "روان‌شناسی",
        )
        "experimental" -> listOf("زیست‌شناسی", "شیمی", "فیزیک", "ریاضی", "زمین‌شناسی")
        "math" -> listOf("ریاضیات", "فیزیک", "شیمی")
        else -> listOf("درس ۱", "درس ۲", "درس ۳")
    }.mapIndexed { i, t -> FhSubject("fh_${group}_$i", t, 10, 1) }
}

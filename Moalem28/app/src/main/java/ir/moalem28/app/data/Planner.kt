package ir.moalem28.app.data

enum class BlockKind { SCHOOL, REST, STUDY, TEST, REVIEW, LIFE, SLEEP }

/**
 * Today's blocks of the flexible planner, kept in memory so the Home card ("امروز") shows the same plan as the
 * planner screen. Empty until the planner has generated a plan in this process; the legacy template is used then.
 */
object PlannerCache {
    @Volatile private var day: Long = -1
    @Volatile private var blocks: List<Block> = emptyList()

    fun update(epochDay: Long, list: List<Block>) { blocks = list; day = epochDay }

    /** The cached plan if it is for today and [weekday] is today's weekday (Saturday = 0). */
    fun today(weekday: Int): List<Block>? {
        val now = java.time.LocalDate.now()
        if (day != now.toEpochDay() || Jalali.weekIndex(now) != weekday) return null
        return blocks
    }
}

data class Block(
    val start: Int, // minutes from midnight
    val end: Int,
    val title: String,
    val detail: String,
    val kind: BlockKind,
)

/**
 * Builds a realistic daily plan for a soldier-teacher whose school runs 05:00 to [schoolEnd].
 * Rotates the specialized parts of the target job, the shared (اختصاصی) subjects and the general subjects.
 */
object Planner {
    private val shared = listOf(
        "روانشناسی تربیتی", "سنجش و اندازه‌گیری", "روش‌ها و فنون تدریس",
        "اسناد بالادستی", "روانشناسی رشد و اختلالات یادگیری", "تربیت چندساحتی و فناوری‌های نوین",
    )
    private val general = listOf(
        "معارف اسلامی", "قانون اساسی و مقررات اداری", "اطلاعات عمومی و دانش اجتماعی",
        "فناوری اطلاعات (ICDL)", "زبان انگلیسی", "زبان و ادبیات فارسی", "ریاضی و آمار + هوش",
    )

    fun isSchoolDay(day: Int, thursdaySchool: Boolean): Boolean =
        day in 0..4 || (day == 5 && thursdaySchool)

    fun focus(day: Int, job: Job?): Triple<String, String, String> {
        val parts = job?.parts?.map { it.title }.orEmpty().ifEmpty { listOf("درس تخصصی شغل هدف") }
        return Triple(parts[day % parts.size], shared[day % shared.size], general[day % general.size])
    }

    fun generate(day: Int, schoolEnd: Int, thursdaySchool: Boolean, job: Job?): List<Block> {
        // The flexible planner (data/planner) publishes today's real plan; Home shows it once the planner has run.
        PlannerCache.today(day)?.let { return it }
        val (sp, sh, ge) = focus(day, job)
        val out = mutableListOf<Block>()
        if (isSchoolDay(day, thursdaySchool)) {
            val end = schoolEnd.coerceIn(12, 17) * 60
            out += Block(4 * 60 + 15, 5 * 60, "بیداری و صبحانه سبک", "یک لیوان آب، نماز، ۵ دقیقه مرور فلش‌کارت", BlockKind.LIFE)
            out += Block(5 * 60, end, "مدرسه", "زنگ‌های تفریح: ۱۰ کارت لایتنر", BlockKind.SCHOOL)
            val rest = when {
                schoolEnd <= 14 -> 90
                schoolEnd == 15 -> 75
                else -> 60
            }
            var t = end
            out += Block(t, t + rest, "ناهار و استراحت", "چرت ۲۰ دقیقه‌ای؛ موبایل کنار", BlockKind.REST); t += rest
            val b1 = 75
            out += Block(t, t + b1, "تخصصی: $sp", "مطالعه عمیق + خلاصه‌نویسی", BlockKind.STUDY); t += b1
            out += Block(t, t + 15, "استراحت کوتاه", "قدم زدن، آب", BlockKind.REST); t += 15
            val b2 = if (schoolEnd <= 15) 75 else 60
            out += Block(t, t + b2, "اختصاصی: $sh", "مطالعه + ۱۰ تست", BlockKind.STUDY); t += b2
            val meal = if (schoolEnd <= 15) 60 else 45
            out += Block(t, t + meal, "شام و خانواده", "زندگی هم بخشی از برنامه است", BlockKind.LIFE); t += meal
            val sleep = 21 * 60 + 30
            var b3 = if (schoolEnd <= 14) 60 else 45
            if (t + b3 + 25 > sleep) b3 = (sleep - t - 25).coerceAtLeast(20)
            out += Block(t, t + b3, "عمومی: $ge", "۲۰ تا ۳۰ تست زمان‌دار + تحلیل غلط‌ها", BlockKind.TEST); t += b3
            out += Block(t, t + 25, "مرور شبانه", "لایتنر و مرور خلاصه‌های امروز", BlockKind.REVIEW); t += 25
            out += Block(maxOf(t, sleep), maxOf(t, sleep) + 30, "خواب", "خواب کافی برای بیداری ۴:۱۵", BlockKind.SLEEP)
        } else {
            val friday = day == 6
            out += Block(7 * 60, 7 * 60 + 30, "صبحانه", "", BlockKind.LIFE)
            out += Block(7 * 60 + 30, 9 * 60, "تخصصی: $sp", "مطالعه عمیق", BlockKind.STUDY)
            out += Block(9 * 60, 9 * 60 + 15, "استراحت", "", BlockKind.REST)
            out += Block(9 * 60 + 15, 10 * 60 + 45, "اختصاصی: $sh", "مطالعه + تست", BlockKind.STUDY)
            out += Block(10 * 60 + 45, 11 * 60, "استراحت", "", BlockKind.REST)
            out += Block(11 * 60, 12 * 60 + 15, "عمومی: $ge", "مطالعه + تست", BlockKind.STUDY)
            out += Block(12 * 60 + 15, 16 * 60 + 30, "ناهار، استراحت، خانواده", "تعطیلی را زندگی کن", BlockKind.LIFE)
            if (friday) {
                out += Block(16 * 60 + 30, 18 * 60, "آزمون جامع هفتگی", "آزمون ۴۰ سؤالی در اپ + تحلیل", BlockKind.TEST)
                out += Block(18 * 60, 18 * 60 + 30, "مرور هفته", "برنامه هفته بعد را ببین", BlockKind.REVIEW)
            } else {
                out += Block(16 * 60 + 30, 17 * 60 + 30, "تست‌زنی", "۳۰ تست درس‌های هفته", BlockKind.TEST)
                out += Block(17 * 60 + 30, 18 * 60, "مرور لایتنر", "", BlockKind.REVIEW)
            }
            out += Block(22 * 60, 22 * 60 + 30, "خواب", "", BlockKind.SLEEP)
        }
        return out
    }

    fun studyMinutes(blocks: List<Block>): Int =
        blocks.filter { it.kind == BlockKind.STUDY || it.kind == BlockKind.TEST || it.kind == BlockKind.REVIEW }
            .sumOf { it.end - it.start }

    fun hhmm(min: Int): String = String.format(java.util.Locale.US, "%02d:%02d", (min / 60) % 24, min % 60)
}

package ir.moalem28.app.data.planner

import ir.moalem28.app.data.Jalali
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class Phase(val title: String, val hint: String) {
    FOUNDATION("پایه‌سازی", "خواندن اول همه فصل‌ها با خلاصه‌نویسی؛ تست کم، مرور فاصله‌دار"),
    DEEP("مطالعه عمیق", "ادامه فصل‌ها + تست بعد از هر فصل + تست موضوعی منظم"),
    TESTS("تست و مرور", "حدود نیمی از وقت تست زمان‌دار و تحلیل غلط‌ها؛ سهم ماده ۲۸ بیشتر می‌شود"),
    FINAL("جمع‌بندی نهایی", "۳۰ روز آخر: فقط جمع‌بندی، کدینگ، تست و آزمون جامع؛ فصل جدید نه"),
}

enum class PKind { STUDY, LESSON_TEST, REVIEW, QUICK, SUBJECT_TEST, WEEKLY_TEST, MOCK, BUFFER, SUMMARY, FH_STUDY, FH_TEST, FH_REVIEW }

enum class Track { A28, FH }

/** Where a block opens in the app; mapped to a navigation route by the UI. */
sealed class BlockLink {
    data class Lesson(val subjectId: String, val index: Int, val mode: Int = 0) : BlockLink()
    data class Quiz(val key: String, val n: Int) : BlockLink()
    data class Notes(val subjectId: String) : BlockLink()
    data class Flash(val subjectId: String) : BlockLink()
    object Past : BlockLink()
    object Timer : BlockLink()
}

data class PBlock(
    val key: String,
    val kind: PKind,
    val track: Track,
    val subjectId: String,
    val subjectTitle: String,
    val title: String,
    val detail: String,
    val date: Long,
    val start: Int,
    val minutes: Int,
    val lessonId: String = "",
    val short: Boolean = false,
    val locked: Boolean = false,
    val pinned: Boolean = false,
    val overdue: Boolean = false,
    val status: LogStatus? = null,
    val doneMinutes: Int = 0,
    val link: BlockLink? = null,
    /** Generic dated block (weekly test, buffer…): may be removed from the plan. */
    val generic: Boolean = false,
) {
    val end: Int get() = start + minutes
    val done: Boolean get() = status == LogStatus.DONE
}

data class PDay(
    val date: Long,
    val weekday: Int,
    val flag: DayFlag?,
    val rest: Boolean,
    val school: TimeRange?,
    val capacity: Int,
    val blocks: List<PBlock>,
    val phase: Phase,
) {
    val planned: Int get() = blocks.sumOf { it.minutes }
    val doneMinutes: Int get() = blocks.sumOf { if (it.done) it.minutes else it.doneMinutes }
}

data class SubjectInfo(
    val id: String, val title: String, val track: Track, val points: Double, val share: Double,
    val level: Int, val behind: Float, val total: Int, val done: Int, val minutesDone: Int,
)

data class WeekReport(
    val planned: Int, val done: Int, val percent: Int,
    val behind: List<Pair<String, Int>>, val a28Done: Int, val fhDone: Int,
    val dayBars: List<Pair<Long, Pair<Int, Int>>>,
)

data class Schedule(
    val today: Long,
    val days: List<PDay>,
    val phase: Phase,
    val exam: LocalDate,
    val examUserSet: Boolean,
    val daysLeft: Int,
    val splitEffective: Int,
    val subjects: List<SubjectInfo>,
    val lessonsTotal: Int,
    val lessonsDone: Int,
    val fhTotal: Int,
    val fhDone: Int,
    val newFinish: LocalDate?,
    val extraPerDay: Int,
    val warnings: List<String>,
    val streak: Int,
    val bestStreak: Int,
    val week: WeekReport,
    val reviewsDue: Int,
)

/** One lesson of the user's Article 28 path, prepared off the main thread from the app content. */
data class UnitInfo(
    val lessonId: String, val subjectId: String, val subjectTitle: String, val index: Int, val title: String,
    val minutes: Int, val hasQs: Boolean, val hasQuick: Boolean,
)

data class A28Subject(val id: String, val title: String, val domainId: String, val points: Double)

data class EngineInput(
    val data: PlannerData,
    val units: List<UnitInfo>,
    val subjects: List<A28Subject>,
    val externalDone: Map<String, Long>,
    val externalRev: Set<String>,
    val today: LocalDate,
    val exam: LocalDate,
    val examUserSet: Boolean,
    val jobId: String,
    val horizon: Int = 21,
)

/**
 * Deterministic schedule generator. Pure function of [EngineInput]; runs on a background dispatcher.
 *
 * Allocation: each subject's share = exam points × weakness factor × "behind" factor; tracks are split by the
 * user's Article 28 / Farhangian ratio (adapted by phase). Days are filled in this order: locked → done today →
 * pinned → due spaced reviews (gaps first) → weekly test / monthly mock → buffer → new lessons, tests and summaries
 * by weighted fair queueing. Whatever does not fit flows to the next day, so a reduced day rebalances the week.
 */
object PlanEngine {
    const val BREAK = 10

    /** Rest after a block: 5 minutes after a short one, 10 after a long one. */
    fun breakAfter(minutes: Int) = if (minutes <= 15) 5 else BREAK

    fun sessionLen(i: Intensity) = when (i) { Intensity.LIGHT -> 30; Intensity.NORMAL -> 45; Intensity.INTENSE -> 55 }
    fun factor(i: Intensity) = when (i) { Intensity.LIGHT -> 0.6; Intensity.NORMAL -> 0.8; Intensity.INTENSE -> 0.95 }
    fun levelMult(l: Int) = when { l < 0 -> 1.5; l > 0 -> 0.6; else -> 1.0 }

    /** "۲۱۰ امتیاز (۱۰۰ سؤال)" → 210; "۴ بخش × ۴۵ امتیاز" → 180; null when no points are stated. */
    fun domainPoints(share: String): Double? {
        val t = buildString { for (ch in share) append(when (ch) { in '۰'..'۹' -> '0' + (ch - '۰'); in '٠'..'٩' -> '0' + (ch - '٠'); else -> ch }) }
        if (t.contains('×') || t.contains(" x ")) {
            val nums = Regex("\\d+").findAll(t.substringBefore("امتیاز")).map { it.value.toDouble() }.toList()
            if (nums.size >= 2) return nums[0] * nums[1]
        }
        return Regex("(\\d+)\\s*امتیاز").find(t)?.groupValues?.get(1)?.toDoubleOrNull()
    }

    fun phaseFor(daysLeft: Int, lessonFrac: Double, elapsedFrac: Double): Phase = when {
        daysLeft <= 30 -> Phase.FINAL
        daysLeft <= 75 -> Phase.TESTS
        lessonFrac < 0.4 && elapsedFrac < 0.45 -> Phase.FOUNDATION
        else -> Phase.DEEP
    }

    fun effectiveSplit(cfg: PlannerConfig, phase: Phase): Int {
        if (cfg.fhSubjects.isEmpty()) return 100
        val b = cfg.splitA28.coerceIn(0, 100)
        if (!cfg.adaptSplit) return b
        return when (phase) {
            Phase.TESTS -> max(b, min(90, b + 10))
            Phase.FINAL -> max(b, min(95, b + 20))
            else -> b
        }
    }

    // ---------------------------------------------------------------- slots

    private class Win(var start: Int, var end: Int, val cap: Int, val gap: Boolean) {
        var cursor = start
        var used = 0
        fun room(): Int = min(end - cursor, cap - used).coerceAtLeast(0)
    }

    private fun subtract(ranges: List<TimeRange>, cut: TimeRange): List<TimeRange> = ranges.flatMap { r ->
        if (cut.end <= r.start || cut.start >= r.end) listOf(r)
        else listOfNotNull(
            if (cut.start > r.start) TimeRange(r.start, cut.start) else null,
            if (cut.end < r.end) TimeRange(cut.end, r.end) else null,
        )
    }

    private fun merge(ranges: List<TimeRange>): List<TimeRange> {
        val s = ranges.filter { it.length > 0 }.sortedBy { it.start }
        val out = mutableListOf<TimeRange>()
        for (r in s) {
            val last = out.lastOrNull()
            if (last != null && r.start <= last.end) out[out.size - 1] = TimeRange(last.start, max(last.end, r.end)) else out += r
        }
        return out
    }

    fun schoolRange(p: DayProfile, flag: DayFlag?, cfg: PlannerConfig): TimeRange? =
        if (!p.school) null else TimeRange(p.schoolStart, p.schoolEnd + if (flag == DayFlag.EXTRA_CLASS) cfg.extraClassMinutes else 0)

    /** Study windows of a day after removing school, sleep and the effect of a day flag. */
    fun windowsFor(p: DayProfile, flag: DayFlag?, cfg: PlannerConfig): List<TimeRange> {
        if (p.rest || flag == DayFlag.OFF || flag == DayFlag.SICK) return emptyList()
        var r = merge(p.windows.filter { it.enabled }.map { it.range })
        schoolRange(p, flag, cfg)?.let { r = subtract(r, it) }
        // sleep: [sleepStart, 24:00) and [00:00, wake)
        if (cfg.sleepStart > cfg.wakeTime) {
            r = subtract(r, TimeRange(cfg.sleepStart, 24 * 60))
            r = subtract(r, TimeRange(0, cfg.wakeTime))
        } else r = subtract(r, TimeRange(cfg.sleepStart, cfg.wakeTime))
        r = r.filter { it.length >= 15 }
        val keep = when (flag) { DayFlag.BUSY -> 0.5; DayFlag.SCHOOL_EXAM -> 0.6; else -> 1.0 }
        if (keep < 1.0) {
            var budget = (r.sumOf { it.length } * keep).roundToInt()
            r = r.mapNotNull { w -> if (budget <= 0) null else { val l = min(w.length, budget); budget -= l; TimeRange(w.start, w.start + l) } }
                .filter { it.length >= 15 }
        }
        return r
    }

    fun gapsFor(p: DayProfile, flag: DayFlag?, cfg: PlannerConfig): List<TimeRange> {
        if (!p.school || !cfg.shortSessions || p.rest) return emptyList()
        if (flag == DayFlag.OFF || flag == DayFlag.SICK || flag == DayFlag.SCHOOL_EXAM) return emptyList()
        return merge(p.gaps).filter { it.length >= 10 }
    }

    /** Study minutes the planner can use on a day (after intensity). */
    fun capacityOf(p: DayProfile, flag: DayFlag?, cfg: PlannerConfig): Int {
        val f = factor(cfg.intensity)
        return windowsFor(p, flag, cfg).sumOf { (it.length * f).roundToInt() } + gapsFor(p, flag, cfg).sumOf { min(it.length, 25) }
    }

    // ---------------------------------------------------------------- items

    private data class Item(
        val key: String, val kind: PKind, val track: Track, val sid: String, val stitle: String,
        val title: String, val detail: String, val minutes: Int,
        val lessonId: String = "", val link: BlockLink? = null, val short: Boolean = false,
        val lastPartOf: UnitInfo? = null, val generic: Boolean = false,
    )

    private data class Rev(val item: Item, val due: Long)

    private fun roundTo5(m: Int) = max(5, ((m + 4) / 5) * 5)

    fun generate(inp: EngineInput): Schedule {
        val d = inp.data
        val cfg = d.config
        val today = inp.today.toEpochDay()
        val examDay = inp.exam.toEpochDay()
        val sess = sessionLen(cfg.intensity)
        val f = factor(cfg.intensity)
        val ov = d.overrides
        val log = d.log

        fun doneBefore(key: String, day: Long) = log[key]?.let { it.status == LogStatus.DONE && it.date < day } ?: false
        fun pinnedElsewhere(key: String, day: Long) = ov[key]?.date?.let { it != day && it >= today } ?: false
        fun blockedBy(key: String, day: Long): Boolean {
            val o = ov[key] ?: return false
            if (o.dropped) return true
            if (o.notBefore != null && day < o.notBefore) return true
            return pinnedElsewhere(key, day)
        }

        // ---- lessons: parts + done state
        val unitsBySubject = inp.units.groupBy { it.subjectId }
        val parts = HashMap<String, List<Item>>()
        fun partsOf(u: UnitInfo): List<Item> = parts.getOrPut(u.lessonId) {
            val n = if (u.minutes <= sess * 1.25) 1 else ceil(u.minutes.toDouble() / sess).toInt()
            val pm = roundTo5(ceil(u.minutes.toDouble() / n).toInt())
            (1..n).map { k ->
                Item(
                    key = "les:${u.lessonId}:${k}of$n", kind = PKind.STUDY, track = Track.A28, sid = u.subjectId, stitle = u.subjectTitle,
                    title = u.title + if (n > 1) " (بخش $k از $n)" else "",
                    detail = "${u.subjectTitle} • فصل ${u.index + 1} • مطالعه + خلاصه‌نویسی",
                    minutes = pm, lessonId = u.lessonId, link = BlockLink.Lesson(u.subjectId, u.index),
                    lastPartOf = if (k == n) u else null,
                )
            }
        }
        val lessonDone = HashMap<String, Long>()
        inp.units.forEach { u ->
            inp.externalDone[u.lessonId]?.let { lessonDone[u.lessonId] = it; return@forEach }
            val ps = partsOf(u)
            val logs = ps.map { log[it.key] }
            if (logs.all { it?.status == LogStatus.DONE }) lessonDone[u.lessonId] = logs.maxOf { it!!.date }
        }
        fun remainingMinutes(it: Item): Int {
            val o = ov[it.key]?.minutes
            val l = log[it.key]
            val base = o ?: it.minutes
            return if (l != null && l.status == LogStatus.PARTIAL) max(10, base - l.minutes) else base
        }

        // ---- subject weights (exam points × weakness × behind)
        val behind = behindBySubject(d, today)
        val a28Info = inp.subjects.map { s ->
            val lvl = cfg.levels[s.id] ?: 0
            Triple(s, lvl, s.points * levelMult(lvl) * (1.0 + 0.6 * (behind[s.id] ?: 0f)))
        }
        val fhInfo = cfg.fhSubjects.map { s ->
            val lvl = cfg.levels[s.id] ?: 0
            Triple(s, lvl, s.weight.coerceAtLeast(1) * levelMult(lvl) * (1.0 + 0.6 * (behind[s.id] ?: 0f)))
        }
        val a28Eff = a28Info.associate { it.first.id to it.third }
        val fhEff = fhInfo.associate { it.first.id to it.third }
        val titles = HashMap<String, String>().apply {
            inp.subjects.forEach { put(it.id, it.title) }; cfg.fhSubjects.forEach { put(it.id, it.title) }
        }

        // ---- queues of pending first-pass work
        val a28Queue = LinkedHashMap<String, ArrayDeque<Item>>()
        inp.subjects.forEach { s ->
            val q = ArrayDeque<Item>()
            unitsBySubject[s.id].orEmpty().sortedBy { it.index }.forEach { u ->
                if (u.lessonId !in lessonDone) partsOf(u).forEach { p -> if (!doneBefore(p.key, today)) q += p }
            }
            a28Queue[s.id] = q
        }
        val fhDoneMap = HashMap<String, Long>()
        val fhQueue = LinkedHashMap<String, ArrayDeque<Item>>()
        cfg.fhSubjects.forEach { s ->
            val q = ArrayDeque<Item>()
            for (n in 1..s.chapters.coerceIn(1, 60)) {
                val key = "fh:${s.id}:$n"
                val l = log[key]
                if (l != null && l.status == LogStatus.DONE) { fhDoneMap[key] = l.date; if (l.date < today) continue }
                q += Item(key, PKind.FH_STUDY, Track.FH, s.id, s.title, "${s.title} — بخش $n", "کنکور فرهنگیان • مطالعه از کتاب/جزوه خودت + چند تست", cfg.fhChapterMinutes.coerceIn(20, 120), link = BlockLink.Timer)
            }
            fhQueue[s.id] = q
        }
        val lessonsTotal = inp.units.size
        val lessonsDone = lessonDone.size
        val fhTotal = cfg.fhSubjects.sumOf { it.chapters.coerceIn(1, 60) }

        // ---- spaced reviews
        val unitById = inp.units.associateBy { it.lessonId }
        val revs = mutableListOf<Rev>()
        fun reviewItem(u: UnitInfo, k: Int): Item {
            val m = max(10, min(25, (u.minutes * (if (k == 0) 0.3 else 0.2)).roundToInt()))
            return Item(
                "rev:${u.lessonId}#$k", PKind.REVIEW, Track.A28, u.subjectId, u.subjectTitle,
                "مرور ${k + 1}: ${u.title}", "${u.subjectTitle} • مرور فاصله‌دار ${cfg.reviewIntervals.getOrElse(k) { 0 }} روزه — «جمع‌بندی در یک نگاه» + کدینگ + نکات تستی",
                roundTo5(m), lessonId = u.lessonId, link = BlockLink.Lesson(u.subjectId, u.index, 1),
            )
        }
        fun fhReviewItem(key: String, sid: String, k: Int): Item {
            val t = titles[sid] ?: ""
            return Item("fhr:${key.removePrefix("fh:")}#$k", PKind.FH_REVIEW, Track.FH, sid, t, "مرور ${k + 1}: $t — بخش ${key.substringAfterLast(':')}", "کنکور فرهنگیان • مرور خلاصه و تست‌های غلط", 15, link = BlockLink.Timer)
        }
        fun revDone(key: String, day: Long) = doneBefore(key, day) || key.removePrefix("rev:") in inp.externalRev
        fun addReviews(item: (Int) -> Item, d0: Long) {
            cfg.reviewIntervals.forEachIndexed { k, iv ->
                val it = item(k)
                if (!revDone(it.key, today)) revs += Rev(it, d0 + iv)
            }
        }
        lessonDone.forEach { (lid, d0) -> unitById[lid]?.let { u -> addReviews({ k -> reviewItem(u, k) }, d0) } }
        fhDoneMap.forEach { (key, d0) -> addReviews({ k -> fhReviewItem(key, key.split(':')[1], k) }, d0) }
        // lesson tests owed for lessons finished recently (or outside the main fill)
        val ltPending = mutableListOf<Item>()
        if (cfg.lessonTests) lessonDone.filter { it.value >= today - 7 }.keys.mapNotNull { unitById[it] }.forEach { u ->
            val t = lessonTest(u)
            if (!doneBefore(t.key, today) && ov[t.key]?.dropped != true) ltPending += t
        }
        val reviewsDueToday = revs.count { it.due <= today && log[it.item.key]?.date != today }

        // ---- phase
        val created = if (cfg.createdDay > 0) cfg.createdDay else today
        val lessonFrac = if (lessonsTotal == 0) 1.0 else lessonsDone.toDouble() / lessonsTotal
        fun phaseOn(day: Long): Phase {
            val span = (examDay - created).coerceAtLeast(1)
            return phaseFor((examDay - day).toInt(), lessonFrac, (day - created).toDouble() / span)
        }

        // ---- fair-queue counters (minutes served in this simulation)
        val served = HashMap<String, Double>()
        var servedA28 = 0.0
        var servedFh = 0.0
        val sumServed = HashMap<String, Double>()
        val recentDone = inp.units.filter { it.lessonId in lessonDone }.sortedByDescending { lessonDone[it.lessonId] }.toMutableList()

        fun pickSubject(cands: Collection<String>, eff: Map<String, Double>, counter: Map<String, Double>, avoid: String?): String? {
            if (cands.isEmpty()) return null
            val tot = cands.sumOf { eff[it] ?: 0.0 }.takeIf { it > 0 } ?: cands.size.toDouble()
            return cands.minByOrNull { sid ->
                val share = ((eff[sid] ?: 0.0) / tot).coerceAtLeast(1e-4)
                (counter[sid] ?: 0.0) / share + if (sid == avoid && cands.size > 1) 30.0 / share else 0.0
            }
        }

        val days = ArrayList<PDay>()
        var newPlaced = 0
        val pendingStart = a28Queue.values.sumOf { q -> q.sumOf { it.minutes } }
        val horizonEnd = min(today + inp.horizon - 1, examDay - 1).coerceAtLeast(today)
        var genericCounter: Int

        for (day in today..horizonEnd) {
            val date = LocalDate.ofEpochDay(day)
            val wd = Jalali.weekIndex(date)
            val p = cfg.days.getOrElse(wd) { DayProfile() }
            val flag = d.flags[day.toString()]
            val phase = phaseOn(day)
            val split = effectiveSplit(cfg, phase) / 100.0
            genericCounter = 0
            val placed = mutableListOf<PBlock>()

            // locked blocks cut their time out of the windows
            var winRanges = windowsFor(p, flag, cfg)
            var gapRanges = gapsFor(p, flag, cfg)
            val lockedHere = ov.filter { (k, o) -> o.locked && o.date == day && o.start != null && !doneBefore(k, day) }
            lockedHere.forEach { (_, o) ->
                val cut = TimeRange(o.start!!, o.start + (o.minutes ?: 30) + BREAK)
                winRanges = subtract(winRanges, cut).filter { it.length >= 15 }
                gapRanges = subtract(gapRanges, cut).filter { it.length >= 10 }
            }
            val wins = winRanges.map { Win(it.start, it.end, (it.length * f).roundToInt(), false) }.toMutableList()
            val gaps = gapRanges.map { Win(it.start, it.end, min(it.length, 25), true) }
            val capacity = wins.sumOf { it.cap } + gaps.sumOf { it.cap }
            val used = HashSet<String>()

            fun place(it: Item, minutes: Int, gapOnly: Boolean = false, preferGap: Boolean = false, status: LogStatus? = null, doneMin: Int = 0, pinned: Boolean = false, overdue: Boolean = false, notBefore: Int = 0): Boolean {
                if (it.key in used) return true
                val order = when { gapOnly -> gaps; preferGap -> gaps + wins; else -> wins }
                val w = order.firstOrNull { w -> w.room() >= minutes && w.cursor >= notBefore } ?: return false
                placed += PBlock(
                    it.key, it.kind, it.track, it.sid, it.stitle, it.title, it.detail, day, w.cursor, minutes,
                    lessonId = it.lessonId, short = w.gap || it.short, pinned = pinned, overdue = overdue,
                    status = status, doneMinutes = doneMin, link = it.link, generic = it.generic,
                )
                w.cursor += minutes + if (w.gap) 0 else breakAfter(minutes)
                w.used += minutes
                used += it.key
                return true
            }
            fun forcePlace(it: Item, minutes: Int, status: LogStatus?, doneMin: Int, start: Int?) {
                if (it.key in used) return
                if (!place(it, minutes, preferGap = it.short, status = status, doneMin = doneMin)) {
                    // done / pinned work is always shown, even if the day has no room left
                    val s = start ?: (placed.maxOfOrNull { b -> b.end + BREAK } ?: (wins.firstOrNull()?.start ?: (18 * 60)))
                    placed += PBlock(it.key, it.kind, it.track, it.sid, it.stitle, it.title, it.detail, day, s, minutes, it.lessonId, status = status, doneMinutes = doneMin, link = it.link, generic = it.generic, pinned = true)
                    used += it.key
                }
            }

            // generic item factory (also used to rebuild pinned generic blocks from their key)
            fun generic(key: String): Item? {
                val parts2 = key.split(':')
                return when (parts2[0]) {
                    "wt" -> Item(key, PKind.WEEKLY_TEST, Track.A28, "", "آزمون هفتگی", "آزمون هفتگی زمان‌دار", "۴۰ تست ترکیبی از درس‌های هفته + تحلیل غلط‌ها (۲۰ دقیقه)", when (cfg.intensity) { Intensity.LIGHT -> 45; Intensity.NORMAL -> 60; Intensity.INTENSE -> 75 }, link = BlockLink.Quiz("all:${inp.jobId}", 40), generic = true)
                    "mock" -> Item(key, PKind.MOCK, Track.A28, "", "آزمون جامع", "آزمون جامع ماهانه (شبیه‌سازی جلسه)", "یک دفترچه کامل ادوار با زمان واقعی + تحلیل؛ تلفن خاموش", 150, link = BlockLink.Past, generic = true)
                    "fhwt" -> Item(key, PKind.FH_TEST, Track.FH, "", "کنکور فرهنگیان", "تست هفتگی کنکور فرهنگیان", "تست زمان‌دار از بخش‌های این هفته (از منبع تست خودت)", 30, link = BlockLink.Timer, generic = true)
                    "buf" -> Item(key, PKind.BUFFER, Track.A28, "", "جبرانی", "زمان جبرانی (بافر)", "برای کارهای عقب‌افتاده یا جابه‌جا‌شده؛ اگر چیزی عقب نیست، مرور آزاد یا استراحت", cfg.bufferMinutes.coerceIn(15, 120), generic = true)
                    "st" -> parts2.getOrNull(2)?.let { sid -> Item(key, PKind.SUBJECT_TEST, Track.A28, sid, titles[sid] ?: "", "تست موضوعی: ${titles[sid] ?: ""}", "۲۰ تست زمان‌دار (سؤالات ادوار + تألیفی) + علامت‌زدن غلط‌ها", 30, link = BlockLink.Quiz(sid, 20), generic = true) }
                    "sum" -> parts2.getOrNull(2)?.let { sid -> Item(key, PKind.SUMMARY, Track.A28, sid, titles[sid] ?: "", "جمع‌بندی: ${titles[sid] ?: ""}", "«جمع‌بندی در یک نگاه» و نکات تستی همه فصل‌ها + کدینگ‌ها", 45, link = BlockLink.Notes(sid), generic = true) }
                    "fht" -> parts2.getOrNull(2)?.let { sid -> Item(key, PKind.FH_TEST, Track.FH, sid, titles[sid] ?: "", "تست: ${titles[sid] ?: ""}", "کنکور فرهنگیان • تست زمان‌دار + تحلیل", 30, link = BlockLink.Timer, generic = true) }
                    "fhs" -> parts2.getOrNull(2)?.let { sid -> Item(key, PKind.FH_REVIEW, Track.FH, sid, titles[sid] ?: "", "جمع‌بندی: ${titles[sid] ?: ""}", "کنکور فرهنگیان • خلاصه‌ها و تست‌های غلط", 40, link = BlockLink.Timer, generic = true) }
                    else -> null
                }
            }
            fun gkey(prefix: String, sid: String): String { genericCounter++; return "$prefix:$day:$sid:$genericCounter" }

            // all known non-generic items by key, for pinned / done lookups
            fun findItem(key: String): Item? = when {
                key.startsWith("les:") -> unitById[key.removePrefix("les:").substringBefore(':')]?.let { u -> partsOf(u).firstOrNull { it.key == key } }
                key.startsWith("rev:") -> unitById[key.removePrefix("rev:").substringBefore('#')]?.let { u -> reviewItem(u, key.substringAfter('#').toIntOrNull() ?: 0) }
                key.startsWith("lt:") -> unitById[key.removePrefix("lt:")]?.let { u -> lessonTest(u) }
                key.startsWith("fh:") -> fhQueue[key.split(':').getOrElse(1) { "" }]?.firstOrNull { it.key == key }
                    ?: cfg.fhSubjects.firstOrNull { it.id == key.split(':').getOrElse(1) { "" } }?.let { s -> Item(key, PKind.FH_STUDY, Track.FH, s.id, s.title, "${s.title} — بخش ${key.substringAfterLast(':')}", "کنکور فرهنگیان", cfg.fhChapterMinutes, link = BlockLink.Timer) }
                key.startsWith("fhr:") -> { val sid = key.removePrefix("fhr:").substringBefore(':'); fhReviewItem("fh:" + key.removePrefix("fhr:").substringBefore('#'), sid, key.substringAfter('#').toIntOrNull() ?: 0) }
                else -> generic(key)
            }
            fun consume(key: String) {
                // remove from queues so it is not planned again later in the simulation
                a28Queue.values.forEach { q -> q.removeAll { it.key == key } }
                fhQueue.values.forEach { q -> q.removeAll { it.key == key } }
                revs.removeAll { it.item.key == key }
            }
            fun afterStudy(it: Item, onDay: Long, owesTest: Boolean = true) {
                it.lastPartOf?.let { u ->
                    recentDone.add(0, u)
                    addReviews({ k -> reviewItem(u, k) }, onDay)
                    if (owesTest && cfg.lessonTests && ltPending.none { t -> t.lessonId == u.lessonId }) ltPending += lessonTest(u)
                }
                if (it.kind == PKind.FH_STUDY) addReviews({ k -> fhReviewItem(it.key, it.sid, k) }, onDay)
            }
            fun credit(it: Item, minutes: Int) {
                if (it.track == Track.A28) servedA28 += minutes else servedFh += minutes
                if (it.kind == PKind.STUDY || it.kind == PKind.FH_STUDY) served[it.sid] = (served[it.sid] ?: 0.0) + minutes
                else if (it.sid.isNotEmpty()) sumServed[it.sid] = (sumServed[it.sid] ?: 0.0) + minutes
            }

            // 1) locked blocks at their fixed time
            lockedHere.forEach { (k, o) ->
                val it = findItem(k) ?: return@forEach
                val l = log[k]?.takeIf { it.date == day }
                placed += PBlock(k, it.kind, it.track, it.sid, it.stitle, it.title, it.detail, day, o.start!!, o.minutes ?: it.minutes, it.lessonId, short = it.short, locked = true, pinned = true, status = l?.status, doneMinutes = l?.minutes ?: 0, link = it.link, generic = it.generic)
                used += k; consume(k); credit(it, o.minutes ?: it.minutes)
                if (it.kind == PKind.STUDY || it.kind == PKind.FH_STUDY) afterStudy(it, day)
            }
            // 2) work already logged today stays on today
            if (day == today) {
                log.values.filter { it.date == day && it.key !in used }.sortedBy { it.start }.forEach { l ->
                    val it = findItem(l.key) ?: return@forEach
                    forcePlace(it, if (l.status == LogStatus.DONE) l.minutes.coerceAtLeast(5) else max(l.planned, l.minutes), l.status, l.minutes, null)
                    // a partly done block stays in its queue: the rest is planned from tomorrow
                    if (l.status == LogStatus.DONE) consume(l.key)
                    if (it.kind == PKind.LESSON_TEST) ltPending.removeAll { t -> t.key == l.key }
                    credit(it, l.minutes)
                    if (l.status == LogStatus.DONE && (it.kind == PKind.STUDY || it.kind == PKind.FH_STUDY)) afterStudy(it, day)
                }
            }
            // 3) blocks the user moved to this day
            ov.filter { (k, o) -> o.date == day && !o.locked && !o.dropped && k !in used && !doneBefore(k, day) }.keys.sorted().forEach { k ->
                val it = findItem(k) ?: return@forEach
                val m = remainingMinutes(it)
                forcePlace(it.copy(), m, null, 0, null)
                placed.lastOrNull { b -> b.key == k }?.let { b -> placed[placed.indexOf(b)] = b.copy(pinned = true) }
                consume(k); credit(it, m)
                if (it.kind == PKind.STUDY || it.kind == PKind.FH_STUDY) afterStudy(it, day)
            }

            val sick = flag == DayFlag.SICK
            if (sick && !p.rest) {
                revs.filter { it.due <= day && !blockedBy(it.item.key, day) }.minByOrNull { it.due }?.let { r ->
                    placed += PBlock(r.item.key, PKind.REVIEW, r.item.track, r.item.sid, r.item.stitle, "اختیاری: " + r.item.title, "فقط اگر حالت خوب بود؛ استراحت مهم‌تر است", day, p.windows.firstOrNull { it.enabled }?.start ?: (17 * 60), 10, r.item.lessonId, short = true, link = r.item.link)
                    used += r.item.key
                    revs.remove(r)
                }
            }

            if (wins.isNotEmpty() || gaps.isNotEmpty()) {
                // 4) weekly test / monthly mock (first, so a long mock gets a whole window)
                if (wd == cfg.testDay) {
                    val lastOfMonth = Jalali.of(date.plusDays(7))[1] != Jalali.of(date)[1]
                    val mock = cfg.monthlyMock && (lastOfMonth || phase == Phase.FINAL)
                    val k = if (mock) "mock:$day" else "wt:$day"
                    if (k !in used && !blockedBy(k, day) && !doneBefore(k, day)) {
                        val it = generic(k)!!
                        val m = ov[k]?.minutes ?: it.minutes
                        if (!place(it, m) && mock) generic("wt:$day")?.let { w -> if (!blockedBy(w.key, day)) place(w, ov[w.key]?.minutes ?: w.minutes) }
                        credit(it, m)
                    }
                    val fk = "fhwt:$day"
                    if (split < 1.0 && cfg.fhSubjects.isNotEmpty() && fk !in used && !blockedBy(fk, day) && !doneBefore(fk, day)) generic(fk)?.let { place(it, ov[fk]?.minutes ?: it.minutes); credit(it, it.minutes) }
                }

                // 5) due spaced reviews — at most ~40% of the day, short ones go to school gaps first
                var revBudget = (capacity * 0.4).roundToInt().coerceAtLeast(20)
                revs.filter { it.due <= day && it.item.key !in used && !blockedBy(it.item.key, day) }
                    .sortedWith(compareBy({ it.due }, { it.item.key })).forEach { r ->
                        val m = remainingMinutes(r.item)
                        if (m > revBudget) return@forEach
                        if (place(r.item, m, preferGap = true, overdue = r.due < today)) {
                            revBudget -= m; revs.remove(r); credit(r.item, m)
                        }
                    }

                // 6) buffer: reserved at the end of the last window
                if (wd == cfg.bufferDay) {
                    val k = "buf:$day"
                    val w = wins.lastOrNull()
                    if (w != null && k !in used && !blockedBy(k, day) && !doneBefore(k, day)) {
                        val it = generic(k)!!
                        val m = min(ov[k]?.minutes ?: it.minutes, w.room())
                        if (m >= 15) {
                            val behindTitles = revs.filter { it.due < day }.take(2).map { it.item.title } + ov.filter { it.value.notBefore != null && it.value.notBefore!! <= day }.keys.take(2).mapNotNull { findItem(it)?.title }
                            val detail = if (behindTitles.isEmpty()) it.detail else "عقب‌افتاده‌ها: " + behindTitles.joinToString("، ")
                            placed += PBlock(k, PKind.BUFFER, Track.A28, "", "جبرانی", it.title, detail, day, w.end - m, m, generic = true)
                            w.end -= m + BREAK; used += k
                        }
                    }
                }

                // 7) main work
                var studyMin = 0
                var testMin = 0
                var lastSid: String? = null
                var pendingTest: Item? = null
                fun avail(it: Item) = it.key !in used && !blockedBy(it.key, day)
                ltPending.filter { avail(it) }.take(2).forEach { t ->
                    val m = remainingMinutes(t)
                    if (place(t, m)) { testMin += m; credit(t, m); ltPending.remove(t) }
                }
                var guard = 0
                while (guard++ < 60) {
                    val room = wins.maxOfOrNull { it.room() } ?: 0
                    if (room < 15) break
                    val pt = pendingTest
                    if (pt != null) {
                        pendingTest = null
                        if (pt.key !in used && !blockedBy(pt.key, day) && !doneBefore(pt.key, day)) {
                            val m = remainingMinutes(pt)
                            // the lesson test always comes after its lesson (same window or a later one)
                            val after = placed.lastOrNull { b -> b.lessonId == pt.lessonId && b.kind == PKind.STUDY }?.end ?: 0
                            if (place(pt, m, notBefore = after)) { testMin += m; credit(pt, m) } else ltPending += pt
                        }
                        continue
                    }
                    val wantA28 = cfg.fhSubjects.isEmpty() || split >= 1.0 ||
                        (split > 0.0 && (if (servedA28 + servedFh == 0.0) split >= 0.5 else servedA28 / (servedA28 + servedFh) < split))
                    val track = if (wantA28) Track.A28 else Track.FH
                    val testShare = when (phase) { Phase.FOUNDATION -> 0.0; Phase.DEEP -> 0.2; Phase.TESTS -> 0.45; Phase.FINAL -> 0.5 }
                    val needTest = testShare > 0 && testMin < testShare * (studyMin + testMin + 1)
                    var item: Item? = null
                    if (track == Track.A28) {
                        // only a subject whose NEXT lesson part is available: parts and chapters keep their order
                        val withLessons = a28Queue.filter { (_, q) -> q.firstOrNull()?.let { avail(it) } == true }.keys
                        if (phase != Phase.FINAL && withLessons.isNotEmpty() && !needTest) {
                            val sid = pickSubject(withLessons, a28Eff, served, lastSid)!!
                            item = a28Queue[sid]!!.first()
                        } else {
                            val all = a28Eff.keys
                            val sid = pickSubject(all, a28Eff, sumServed, lastSid)
                            if (sid != null) {
                                val testTurn = needTest || phase != Phase.FINAL && withLessons.isEmpty() && (testMin <= studyMin)
                                val k = gkey(if (testTurn || unitsBySubject[sid].isNullOrEmpty()) "st" else "sum", sid)
                                item = if (blockedBy(k, day)) null else generic(k)
                            }
                        }
                    } else {
                        val withCh = fhQueue.filter { (_, q) -> q.firstOrNull()?.let { avail(it) } == true }.keys
                        if (phase != Phase.FINAL && withCh.isNotEmpty() && !needTest) {
                            val sid = pickSubject(withCh, fhEff, served, lastSid)!!
                            item = fhQueue[sid]!!.first()
                        } else {
                            val sid = pickSubject(fhEff.keys, fhEff, sumServed, lastSid)
                            if (sid != null) {
                                val k = gkey(if (needTest || testMin <= studyMin) "fht" else "fhs", sid)
                                item = if (blockedBy(k, day)) null else generic(k)
                            }
                        }
                    }
                    if (item == null) {
                        // nothing left on this track for today: let the other track have the time
                        if (track == Track.A28) servedA28 += 30.0 else servedFh += 30.0
                        if (a28Queue.values.all { it.isEmpty() } && fhQueue.values.all { it.isEmpty() } && a28Eff.isEmpty() && fhEff.isEmpty()) break
                        continue
                    }
                    var m = remainingMinutes(item)
                    if (m > room) {
                        if (item.kind == PKind.STUDY || item.kind == PKind.FH_STUDY) {
                            // does not fit any window today: fill the gap with a short test sized to the room, the part waits
                            val sid = item.sid
                            val k = gkey(if (item.track == Track.A28) "st" else "fht", sid)
                            val filler = generic(k)
                            if (filler == null || blockedBy(k, day)) break
                            m = (min(room, 30) / 5) * 5
                            if (m < 15 || !place(filler, m)) break
                            testMin += m; credit(filler, m); lastSid = sid
                            continue
                        } else m = (room / 5) * 5
                    }
                    if (!place(item, m)) break
                    credit(item, m)
                    lastSid = item.sid
                    when (item.kind) {
                        PKind.STUDY, PKind.FH_STUDY -> {
                            studyMin += m
                            consume(item.key)
                            if (item.kind == PKind.STUDY) newPlaced += m
                            afterStudy(item, day, owesTest = false)
                            val u = item.lastPartOf
                            if (u != null && cfg.lessonTests) pendingTest = lessonTest(u)
                        }
                        PKind.SUMMARY, PKind.FH_REVIEW -> studyMin += m
                        else -> testMin += m
                    }
                }

                // 8) school gaps: short sessions (reviews first, then quick look at a recent lesson's codes)
                gaps.forEach { g ->
                    var guard2 = 0
                    while (g.room() >= 10 && guard2++ < 4) {
                        val r = revs.filter { it.due <= day && it.item.key !in used && !blockedBy(it.item.key, day) }.minByOrNull { it.due }
                        if (r != null && remainingMinutes(r.item) <= g.room()) {
                            val m = remainingMinutes(r.item)
                            if (place(r.item, m, gapOnly = true, overdue = r.due < today)) { revs.remove(r); credit(r.item, m); continue }
                        }
                        val m = min(g.room(), 15)
                        val k = "q:$day:${g.start}:$guard2"
                        val u = recentDone.getOrNull(((day + guard2 + g.start) % max(1, min(recentDone.size, 8))).toInt())
                        val quick = if (u != null) Item(
                            k, PKind.QUICK, Track.A28, u.subjectId, u.subjectTitle, "مرور کوتاه: ${u.title}",
                            if (u.hasQuick) "بخش «اگر فقط ۱۰ دقیقه وقت داری» همین درس" else "${u.subjectTitle} • کدینگ‌ها + «جمع‌بندی در یک نگاه» (زنگ تفریح / ساعت خالی)",
                            m, lessonId = u.lessonId, link = BlockLink.Lesson(u.subjectId, u.index, 1), short = true, generic = true,
                        ) else {
                            val sid = pickSubject(a28Eff.keys, a28Eff, sumServed, null) ?: break
                            Item(k, PKind.QUICK, Track.A28, sid, titles[sid] ?: "", "فلش‌کارت: ${titles[sid] ?: ""}", "۱۰ کارت لایتنر در زنگ تفریح / ساعت خالی", m, link = BlockLink.Flash(sid), short = true, generic = true)
                        }
                        if (blockedBy(k, day) || !place(quick, m, gapOnly = true)) break
                    }
                }
            }

            // 9) manual order: re-lay the window blocks (not locked, not school gaps) in the user's order
            val order = d.dayOrder[day.toString()]
            val finalBlocks = if (order.isNullOrEmpty()) placed else relayout(placed, order, winRanges, f)
            days += PDay(day, wd, flag, p.rest, schoolRange(p, flag, cfg), capacity, finalBlocks.sortedBy { it.start }, phase)
        }

        // ---- forecast for the first pass of Article 28 lessons
        val leftMin = a28Queue.values.sumOf { q -> q.sumOf { it.minutes } }
        val simDays = days.size.coerceAtLeast(1)
        val perDay = newPlaced.toDouble() / simDays
        val finalStart = examDay - 30
        val newFinish: LocalDate? = when {
            leftMin == 0 -> LocalDate.ofEpochDay(days.lastOrNull { d2 -> d2.blocks.any { it.kind == PKind.STUDY } }?.date ?: today)
            perDay > 0 -> LocalDate.ofEpochDay(horizonEnd + ceil(leftMin / perDay).toLong())
            else -> null
        }
        val warnings = mutableListOf<String>()
        var extra = 0
        val daysAvail = finalStart - today
        if (leftMin > 0) {
            if (daysAvail <= 0) {
                warnings += "در ۳۰ روز آخر هستی و هنوز فصل خوانده‌نشده داری؛ برای آن‌ها فقط «جمع‌بندی در یک نگاه» و نکات تستی را بخوان."
            } else if (newFinish == null || newFinish.toEpochDay() > finalStart) {
                val need = ceil(pendingStart.toDouble() / daysAvail).toInt()
                extra = (need - perDay.roundToInt()).coerceAtLeast(0)
                warnings += "با وقت فعلی، خواندن اول همه فصل‌های ماده ۲۸ تا شروع جمع‌بندی (۳۰ روز آخر) تمام نمی‌شود."
            }
        }
        if (!inp.examUserSet) warnings += "تاریخ آزمون را هنوز وارد نکرده‌ای؛ برنامه با تاریخ فرضی چیده شده. وقتی تاریخ رسمی اعلام شد، در تنظیمات واردش کن."
        val totalCap = (0..6).sumOf { capacityOf(cfg.days.getOrElse(it) { DayProfile() }, null, cfg) }
        if (totalCap < 7 * 60) warnings += "وقت مطالعه هفتگی کمتر از ۷ ساعت است؛ اگر می‌توانی یک پنجره به روزها اضافه کن."

        val phaseNow = phaseOn(today)
        val subjInfo = a28Info.map { (s, lvl, e) ->
            val us = unitsBySubject[s.id].orEmpty()
            SubjectInfo(s.id, s.title, Track.A28, s.points, e, lvl, behind[s.id] ?: 0f, us.size, us.count { it.lessonId in lessonDone }, minutesFor(d, s.id))
        } + fhInfo.map { (s, lvl, e) ->
            SubjectInfo(s.id, s.title, Track.FH, s.weight.toDouble(), e, lvl, behind[s.id] ?: 0f, s.chapters, (1..s.chapters).count { "fh:${s.id}:$it" in fhDoneMap }, minutesFor(d, s.id))
        }
        val (streak, best) = streaks(d, today, days.firstOrNull())
        return Schedule(
            today = today, days = days, phase = phaseNow, exam = inp.exam, examUserSet = inp.examUserSet,
            daysLeft = (examDay - today).toInt(), splitEffective = effectiveSplit(cfg, phaseNow), subjects = subjInfo,
            lessonsTotal = lessonsTotal, lessonsDone = lessonsDone, fhTotal = fhTotal, fhDone = fhDoneMap.size,
            newFinish = newFinish, extraPerDay = extra, warnings = warnings, streak = streak, bestStreak = best,
            week = weekReport(d, today, days.firstOrNull(), titles), reviewsDue = reviewsDueToday,
        )
    }

    private fun lessonTest(u: UnitInfo) = Item(
        "lt:${u.lessonId}", PKind.LESSON_TEST, Track.A28, u.subjectId, u.subjectTitle, "۱۰ تست: ${u.title}",
        "بلافاصله بعد از فصل؛ غلط‌ها را علامت بزن و نکته‌اش را در خلاصه بنویس", 15, lessonId = u.lessonId,
        link = if (u.hasQs) BlockLink.Quiz("lesson:${u.lessonId}", 10) else BlockLink.Quiz(u.subjectId, 10),
    )

    /** Re-lays window blocks in the user's order; locked and school-gap blocks keep their time. */
    private fun relayout(placed: List<PBlock>, order: List<String>, wins: List<TimeRange>, f: Double): List<PBlock> {
        val fixed = placed.filter { it.locked || it.short || it.kind == PKind.BUFFER }
        val movable = placed.filter { it !in fixed }.sortedBy { it.start }
        val idx = order.withIndex().associate { it.value to it.index }
        val sorted = movable.withIndex().sortedWith(compareBy({ idx[it.value.key] ?: (1000 + it.index) }, { it.index })).map { it.value }
        val ws = wins.map { Win(it.start, it.end, (it.length * f).roundToInt() + 30, false) }
        val out = fixed.toMutableList()
        for (b in sorted) {
            val w = ws.firstOrNull { it.room() >= b.minutes && fixed.none { fb -> fb.kind == PKind.BUFFER && it.cursor + b.minutes > fb.start && it.cursor < fb.end } }
            if (w == null) { out += b.copy(start = (out.maxOfOrNull { it.end } ?: b.start) + BREAK); continue }
            out += b.copy(start = w.cursor)
            w.cursor += b.minutes + breakAfter(b.minutes); w.used += b.minutes
        }
        return out
    }

    // ---------------------------------------------------------------- tracking

    fun minutesFor(d: PlannerData, sid: String): Int = d.log.values.filter { it.subjectId == sid }.sumOf { it.minutes }

    /** 0..1 per subject: how far behind the plan the last 14 days were (planned ≥ 30 minutes only). */
    fun behindBySubject(d: PlannerData, today: Long): Map<String, Float> {
        val planned = HashMap<String, Int>()
        for (day in today - 14 until today) d.history[day.toString()]?.bySubject?.forEach { (k, v) -> planned[k] = (planned[k] ?: 0) + v }
        val done = HashMap<String, Int>()
        d.log.values.filter { it.date in (today - 14) until today }.forEach { done[it.subjectId] = (done[it.subjectId] ?: 0) + it.minutes }
        return planned.filter { it.value >= 30 }.mapValues { (k, v) -> (1f - (done[k] ?: 0).toFloat() / v).coerceIn(0f, 1f) }
    }

    private fun streaks(d: PlannerData, today: Long, todayPlan: PDay?): Pair<Int, Int> {
        val perDay = HashMap<Long, Int>()
        d.log.values.forEach { perDay[it.date] = (perDay[it.date] ?: 0) + it.minutes }
        fun excused(day: Long): Boolean {
            val wd = Jalali.weekIndex(LocalDate.ofEpochDay(day))
            val fl = d.flags[day.toString()]
            return d.config.days.getOrNull(wd)?.rest == true || fl == DayFlag.SICK || fl == DayFlag.OFF
        }
        fun ok(day: Long) = (perDay[day] ?: 0) >= 15
        var s = 0
        var day = if (ok(today)) today else today - 1
        var guard = 0
        while (guard++ < 1000) {
            when {
                ok(day) -> s++
                excused(day) -> {}
                else -> break
            }
            day--
        }
        // best streak over the logged history
        val first = perDay.keys.minOrNull() ?: return s to s
        var best = 0; var cur = 0
        for (x in first..today) {
            when { ok(x) -> { cur++; best = max(best, cur) }; excused(x) -> {}; else -> cur = 0 }
        }
        if (todayPlan == null) return s to max(best, s)
        return s to max(best, s)
    }

    private fun weekReport(d: PlannerData, today: Long, todayPlan: PDay?, titles: Map<String, String>): WeekReport {
        var planned = 0; var done = 0; var a28 = 0; var fh = 0
        val bars = mutableListOf<Pair<Long, Pair<Int, Int>>>()
        val plannedBy = HashMap<String, Int>()
        val doneBy = HashMap<String, Int>()
        for (day in today - 6..today) {
            val snap = if (day == today && todayPlan != null) snapOf(todayPlan) else d.history[day.toString()]
            val p = snap?.planned ?: 0
            snap?.bySubject?.forEach { (k, v) -> plannedBy[k] = (plannedBy[k] ?: 0) + v }
            val logs = d.log.values.filter { it.date == day }
            val dn = logs.sumOf { it.minutes }
            logs.forEach { l -> doneBy[l.subjectId] = (doneBy[l.subjectId] ?: 0) + l.minutes; if (l.track == "FH") fh += l.minutes else a28 += l.minutes }
            planned += p; done += dn
            bars += day to (p to dn)
        }
        val behind = plannedBy.filter { it.key.isNotEmpty() && it.value >= 30 }
            .map { (k, v) -> (titles[k] ?: k) to (((doneBy[k] ?: 0) * 100) / v).coerceAtMost(100) }
            .filter { it.second < 70 }.sortedBy { it.second }
        return WeekReport(planned, done, if (planned == 0) 0 else (done * 100 / planned).coerceAtMost(100), behind, a28, fh, bars)
    }

    fun snapOf(day: PDay): DaySnap {
        val by = HashMap<String, Int>()
        day.blocks.filter { it.subjectId.isNotEmpty() }.forEach { by[it.subjectId] = (by[it.subjectId] ?: 0) + it.minutes }
        return DaySnap(day.planned, by, day.blocks.filter { it.track == Track.A28 }.sumOf { it.minutes }, day.blocks.filter { it.track == Track.FH }.sumOf { it.minutes })
    }
}

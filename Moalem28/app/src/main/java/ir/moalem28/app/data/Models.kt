package ir.moalem28.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream

@Serializable
data class Content(
    val meta: Meta,
    val domains: List<Domain>,
    val books: List<Book> = emptyList(),
    val jobs: List<Job>,
    val exams: List<ExamYear> = emptyList(),
    val questions: List<Question> = emptyList(),
    val interview: List<TipSection> = emptyList(),
    val phases: List<TipSection> = emptyList(),
    val tips: List<String> = emptyList(),
    val notes: List<SubjectNotes> = emptyList(),
    val past: List<PastExam> = emptyList(),
    /** «مشاوره» screen: counselling sections (optional; older content has none). */
    val advice: List<AdviceSection> = emptyList(),
) {
    fun notesFor(id: String): SubjectNotes? = notes.firstOrNull { it.subjectId == id }
    fun pastExam(id: String): PastExam? = past.firstOrNull { it.id == id }
    val pastQuestionCount: Int get() = past.sumOf { it.questions.size }
    fun pastFor(subjectId: String): List<Question> = past.flatMap { e -> e.questions.filter { it.subjectId == subjectId }.map { it.toQuestion(e) } }

    /** Builds a question pool from a quiz route key. */
    fun pool(key: String, n: Int): List<Question> = when {
        key == "all" -> questions.shuffled().take(n)
        // "all:<jobId>" = the comprehensive quiz limited to the subjects of that job (general + shared + its own domain).
        key.startsWith("all:") -> jobQuestions(key.removePrefix("all:")).shuffled().take(n)
        // "pastall" = every booklet; "pastall:<jobId>" = only the booklets that fit that job (as listed on the past screen)
        key == "pastall" || key.startsWith("pastall:") -> key.substringAfter(':', "").let { job ->
            past.filter { job.isEmpty() || pastFits(job, it) }.flatMap { e -> e.questions.filter { it.answer >= 0 }.map { it.toQuestion(e) } }.shuffled().take(n)
        }
        key.startsWith("past:") -> pastExam(key.removePrefix("past:"))?.let { e -> e.questions.map { it.toQuestion(e) } } ?: emptyList()
        key.startsWith("pastsec:") -> {
            val (eid, sid) = key.removePrefix("pastsec:").split("|").let { it[0] to it.getOrElse(1) { "" } }
            pastExam(eid)?.let { e -> e.questions.filter { it.subjectId == sid }.map { it.toQuestion(e) } } ?: emptyList()
        }
        key.startsWith("pastsub:") -> pastFor(key.removePrefix("pastsub:")).filter { it.answer >= 0 }.shuffled().take(n)
        key.startsWith("sub:") -> {
            val f = QuizFilter.decode(key)
            subjectPool(f.subjectId, f.source, f.yearFrom, f.yearTo).let { if (f.random) it.shuffled() else it }.let { if (n <= 0) it else it.take(n) }
        }
        key.startsWith("lesson:") -> lessonPool(key.removePrefix("lesson:")).shuffled().let { if (n <= 0) it else it.take(n) }
        else -> subjectPool(key).shuffled().let { if (n <= 0) it else it.take(n) }
    }

    /** Memo for [pastKeyed]: the regex-based de-duplication is costly and was re-run on every screen. */
    @kotlinx.serialization.Transient
    private val keyedCache = java.util.concurrent.ConcurrentHashMap<String, List<Question>>()

    /** Keyed past questions of every exam, as quiz questions (deduplicated by text). */
    fun pastKeyed(subjectId: String? = null): List<Question> = keyedCache.getOrPut(subjectId ?: "\u0000all") {
        past.flatMap { e -> e.questions.filter { it.answer >= 0 && (subjectId == null || it.subjectId == subjectId) }.map { it.toQuestion(e) } }
            .distinctBy { normQ(it.q) + "|" + it.img + "|" + it.options.joinToString("|") { o -> normQ(o) } }
    }

    /**
     * Combined pool for a subject: authored (incl. lesson-tagged) + keyed past-exam questions.
     * [source] = "all" | "past" | "authored"; the year range applies to past questions only.
     * Ordered newest exam first, authored last.
     */
    fun subjectPool(subjectId: String, source: String = "all", yearFrom: Int = 0, yearTo: Int = 9999): List<Question> {
        val authored = if (source == "past") emptyList() else questions.filter { it.subjectId == subjectId }
        val pastQs = if (source == "authored") emptyList() else pastKeyed(subjectId).filter { it.year == 0 || it.year in yearFrom..yearTo }
        return pastQs.sortedByDescending { it.year } + authored
    }

    fun subjectPoolSize(subjectId: String): Int = subjectPool(subjectId).size

    /** Years that have keyed past questions for this subject (ascending). */
    fun pastYears(subjectId: String): List<Int> = pastKeyed(subjectId).map { it.year }.filter { it > 0 }.distinct().sorted()

    /** Questions tagged with a lesson: authored ones + past questions that reference it. */
    fun lessonPool(lessonId: String): List<Question> =
        questions.filter { it.lessonId == lessonId } +
            past.flatMap { e -> e.questions.filter { it.answer >= 0 && it.lessonId == lessonId }.map { it.toQuestion(e) } }

    /** Resolves question ids back to questions, keeping the given order (quiz state survives rotation). */
    fun questionsInOrder(ids: List<String>): List<Question> {
        if (ids.isEmpty()) return emptyList()
        val want = ids.toHashSet()
        val map = HashMap<String, Question>(ids.size * 2)
        questions.forEach { if (it.id in want) map.putIfAbsent(it.id, it) }
        past.forEach { e -> e.questions.forEach { q -> val id = "${e.id}_${q.n}"; if (id in want && id !in map) map[id] = q.toQuestion(e) } }
        return ids.mapNotNull { map[it] }
    }

    /** Every quiz question by id (authored + past) — for «سؤال‌های غلط من». */
    fun questionsByIds(ids: Set<String>): List<Question> {
        if (ids.isEmpty()) return emptyList()
        return questions.filter { it.id in ids } +
            past.flatMap { e -> e.questions.filter { "${e.id}_${it.n}" in ids }.map { it.toQuestion(e) } }
    }

    /** Authored questions of the subjects examined for [jobId]; every question if the job is unknown / has none. */
    fun jobQuestions(jobId: String): List<Question> {
        val ids = domainsFor(jobId).flatMapTo(HashSet()) { d -> d.subjects.map { it.id } }
        return questions.filter { it.subjectId in ids }.ifEmpty { questions }
    }

    fun poolTitle(key: String): String = when {
        key == "all" || key.startsWith("all:") -> "آزمون جامع"
        key == "pastall" || key.startsWith("pastall:") -> "ترکیبی از اصل سؤالات ادوار"
        key.startsWith("past:") -> pastExam(key.removePrefix("past:"))?.let { "${it.exam} ${it.year}" } ?: "ادوار"
        key.startsWith("pastsec:") -> key.removePrefix("pastsec:").split("|").let { p ->
            val e = pastExam(p[0]); val sid = p.getOrElse(1) { "" }
            // A section whose subject is not in the content (old / removed id): the booklet's own section name.
            val st = subject(sid)?.title ?: e?.questions?.firstOrNull { it.subjectId == sid }?.section?.takeIf { it.isNotBlank() } ?: "سایر"
            "$st — ${e?.exam ?: "دفترچه ادوار"} ${e?.year ?: ""}".trim()
        }
        key.startsWith("pastsub:") -> "ادوار: " + subjectTitle(key.removePrefix("pastsub:"))
        key.startsWith("sub:") -> QuizFilter.decode(key).let { f ->
            subjectTitle(f.subjectId) + when (f.source) { "past" -> " — ادوار"; "authored" -> " — تألیفی"; else -> "" }
        }
        key.startsWith("lesson:") -> key.removePrefix("lesson:").let { lid ->
            notes.firstNotNullOfOrNull { sn -> sn.lessons.firstOrNull { it.id == lid } }?.let { "تست فصل: ${it.title}" } ?: "تست این فصل"
        }
        key.startsWith("wrong:") -> key.removePrefix("wrong:").let { sid -> if (sid == "all") "سؤال‌های غلط من" else "غلط‌های من — ${subjectTitle(sid)}" }
        else -> subject(key)?.title ?: "آزمون درس حذف‌شده" // e.g. quiz history saved by an older version
    }

    /** A subject's title, or a readable label for an id that is not (any more) in the content — never blank. */
    fun subjectTitle(id: String): String = subject(id)?.title ?: if (id.isBlank()) "سایر" else "درس حذف‌شده از برنامه"

    // Cached (was re-flattened on every call; subject() runs inside list items and loops).
    // Delegated properties are not serialized, and copy() builds a new instance with fresh caches.
    val allSubjects: List<Subject> by lazy { domains.flatMap { it.subjects } }
    private val subjectById: Map<String, Subject> by lazy { allSubjects.associateBy { it.id } }
    fun subject(id: String): Subject? = subjectById[id]
    fun domainOf(subjectId: String): Domain? = domains.firstOrNull { d -> d.subjects.any { it.id == subjectId } }
    fun book(id: String): Book? = books.firstOrNull { it.id == id }
    fun job(id: String): Job? = jobs.firstOrNull { it.id == id }
    /**
     * A job id that exists in this content: [id] itself, else "primary", else the first job. A user upgrading
     * from a version that had more jobs may have a job saved that this content no longer contains.
     */
    fun validJobId(id: String): String = when {
        job(id) != null || jobs.isEmpty() -> id
        else -> (job("primary") ?: jobs.first()).id
    }
    /** general + shared + the chosen job's own domain, in that order */
    fun domainsFor(jobId: String): List<Domain> {
        val own = job(jobId)?.domainId
        return domains.filter { it.id in COMMON_DOMAINS || it.id == own }
    }

    /**
     * Domains some job is examined in: general + shared + every job's own domain (or one that names its jobs).
     * A specialised domain left behind after its job was removed from the content is hidden instead of being
     * mistaken for a domain common to every job.
     */
    val visibleDomains: List<Domain> by lazy {
        val own = jobs.mapTo(HashSet()) { it.domainId }
        val jobIds = jobs.mapTo(HashSet()) { it.id }
        domains.filter { d -> d.id in COMMON_DOMAINS || d.id in own || d.jobs.any { it.trim() in jobIds } }
    }
    fun pastFits(jobId: String, e: PastExam): Boolean {
        val t = normFa(e.exam)
        // The general «کیفیت‌بخشی» booklet names no job in its title; its specialised part decides who it is for:
        // show it only to jobs whose own specialised domain has questions in it (data-driven, no hard-coded list).
        if (normFa(e.group + " " + t).contains("کیفیت") && !t.contains("مربی") && !t.contains("مشاور")) {
            if (jobId.isEmpty()) return true
            val own = job(jobId)?.domainId ?: return false
            val ids = domains.firstOrNull { it.id == own }?.subjects?.mapTo(HashSet()) { it.id } ?: return false
            return e.questions.any { it.subjectId in ids }
        }
        // A booklet named for a track (آموزگار / مشاور / مربی) fits the jobs whose title names the same track.
        // Read from the job titles (no hard-coded job ids), so it keeps working when jobs are added or removed.
        val words = pastTrackWords.filter { t.contains(it) }
        if (words.isEmpty() || jobId.isEmpty()) return true
        val title = job(jobId)?.title?.let(::normFa) ?: return false
        return words.any { title.contains(it) }
    }
    val totalTopics: Int get() = allSubjects.sumOf { it.topics.size }

    companion object {
        /** Domains examined in every job. */
        val COMMON_DOMAINS = setOf("general", "shared")
    }
}

/** Track words that tie a past-exam booklet to jobs (matched against the booklet title and the job titles). */
private val pastTrackWords = listOf("آموزگار", "مشاور", "مربی")

/** How widely a subject is shared across jobs, computed at runtime from jobs + domains. Never mutated after creation. */
@androidx.compose.runtime.Immutable
data class SubjectShare(val jobs: List<Job>, val totalJobs: Int) {
    val count: Int get() = jobs.size
    val isAll: Boolean get() = totalJobs > 1 && count >= totalJobs
    val isSeveral: Boolean get() = count in 2 until totalJobs
    val label: String get() = when {
        isAll -> "مشترک در همه آزمون‌ها"
        isSeveral -> "مشترک در $count رشته"
        else -> ""
    }
    val names: String get() = jobs.joinToString("، ") { it.title }
}

object Sharing {
    private var key: Content? = null
    private var cache: Map<String, SubjectShare> = emptyMap()

    private fun matchJobs(c: Content, refs: Collection<String>): List<Job> =
        c.jobs.filter { j -> refs.any { r -> r.trim().let { it == j.id || it == j.title } } }

    private fun compute(c: Content): Map<String, SubjectShare> {
        val out = HashMap<String, SubjectShare>()
        for (d in c.domains) for (s in d.subjects) {
            var js: List<Job> = when {
                s.jobs.isNotEmpty() -> matchJobs(c, s.jobs)
                d.jobs.isNotEmpty() -> matchJobs(c, d.jobs)
                d.id in Content.COMMON_DOMAINS -> c.jobs // general / shared domains: every job
                // a job's own domain; an orphan domain (its job removed from the content) belongs to no job
                else -> c.jobs.filter { it.domainId == d.id }
            }
            if (s.sharedWith.isNotBlank()) {
                val extra = c.jobs.filter { j -> s.sharedWith.contains(j.id) || s.sharedWith.contains(j.title) }
                js = (js + extra).distinctBy { it.id }
            }
            out[s.id] = SubjectShare(c.jobs.filter { j -> js.any { it.id == j.id } }, c.jobs.size)
        }
        return out
    }

    fun of(c: Content, subjectId: String): SubjectShare {
        if (key !== c) { cache = compute(c); key = c }
        return cache[subjectId] ?: SubjectShare(emptyList(), c.jobs.size)
    }

    /** Subjects examined in every job, in content order. */
    fun commonToAll(c: Content): List<Subject> = c.allSubjects.filter { of(c, it.id).isAll }
}

@Serializable
data class Meta(val version: String = "", val updated: String = "", val disclaimer: String = "")

@Serializable
data class Domain(
    val id: String,
    val title: String,
    val icon: String = "",
    val description: String = "",
    val share: String = "",
    val subjects: List<Subject> = emptyList(),
    /** Optional: job ids this domain belongs to (overrides the inferred mapping). */
    val jobs: List<String> = emptyList(),
)

@Serializable
data class Subject(
    val id: String,
    val title: String,
    val questions: Int = 0,
    val priority: Int = 2,
    val bookIds: List<String> = emptyList(),
    val topics: List<Topic> = emptyList(),
    val note: String = "",
    val sharedWith: String = "",
    /** Optional: job ids this subject is examined in (overrides the inferred mapping). */
    val jobs: List<String> = emptyList(),
)

@Serializable
data class Topic(val id: String, val title: String, val points: List<String> = emptyList())

@Serializable
data class Book(
    val id: String,
    val title: String,
    val author: String = "",
    val publisher: String = "",
    val scope: String = "",
    val note: String = "",
    val verified: Boolean = true,
    // Optional bibliographic details; empty when unknown (shown only when present).
    val translator: String = "",
    val editor: String = "",
    val imprint: String = "",
    val city: String = "",
    @kotlinx.serialization.SerialName("first_year") val firstYear: String = "",
    @kotlinx.serialization.SerialName("latest_edition") val latestEdition: String = "",
    val isbn: String = "",
    val pages: String = "",
    @kotlinx.serialization.SerialName("original_title") val originalTitle: String = "",
    @kotlinx.serialization.SerialName("original_year") val originalYear: String = "",
    /** «نحوه خواندن این کتاب» (FactSheet markup); empty when not written. */
    @kotlinx.serialization.SerialName("how_to_study") val howToStudy: String = "",
)

@Serializable
data class Job(
    val id: String,
    val title: String,
    val group: String = "",
    val psychEligible: String = "",
    val note: String = "",
    val parts: List<JobPart> = emptyList(),
    val domainId: String = "",
)

/** How a psychology degree fits a job, read from the start of [Job.psychEligible] (data-driven). */
enum class PsychFit(val label: String) { SURE("قطعی"), CONDITIONAL("با شرط"), PROBABLE("احتمالی"), NO("خیر"), UNKNOWN("بررسی‌نشده") }

/** Normalises Persian text for matching: Arabic ي/ك → ی/ک, ZWNJ → space, tatweel and extra spaces removed. */
fun normFa(s: String): String = s.replace('\u064A', '\u06CC').replace('\u0649', '\u06CC').replace('\u0643', '\u06A9')
    .replace('\u200C', ' ').replace("\u0640", "").replace(Regex("\\s+"), " ").trim()

private val psychConditionWords = listOf("به شرط", "بشرط", "مشروط", "منوط", "به جز", "بجز", "فقط", "گرایش خاص", "گرایش های خاص")

val Job.psychFit: PsychFit
    get() {
        // psychEligible may be FactSheet markup («## …», «- …», «وضعیت: بله …»): look for the verdict at the
        // start of any line, or right after a «key:» label.
        val verdicts = listOf("خیر", "فقط", "احتمالا", "بله")
        val cands = psychEligible.split('\n').map { it.trim().trimStart('#', '-', '•', '*', '>', '!', '|', ' ').trim() }.filter { it.isNotEmpty() }
            .flatMap { l -> val i = l.indexOfFirst { it == ':' || it == '：' }; if (i in 1..40) listOf(l, l.substring(i + 1).trim()) else listOf(l) }
            .map { normFa(it) }
        val t = cands.firstOrNull { c -> verdicts.any { c.startsWith(it) } } ?: return PsychFit.UNKNOWN
        return when {
            t.startsWith("خیر") -> PsychFit.NO
            t.startsWith("فقط") -> PsychFit.CONDITIONAL
            t.startsWith("احتمالا") -> PsychFit.PROBABLE // also matches «احتمالاً»
            t.startsWith("بله") -> if (psychConditionWords.any { it in t }) PsychFit.CONDITIONAL else PsychFit.SURE
            else -> PsychFit.UNKNOWN
        }
    }

/**
 * The short verdict before «—» (e.g. «فقط با کارشناسی ارشد») and the explanation after it.
 * Multi-line (FactSheet) text: the first line is the verdict, the rest the explanation.
 */
val Job.psychParts: Pair<String, String>
    get() {
        val t = psychEligible.trim()
        if (t.contains('\n')) {
            val first = t.substringBefore('\n').trim()
            val rest = t.substringAfter('\n').trim()
            val plainFirst = !first.startsWith("|") && !first.startsWith("#") && first.length <= 80
            return if (plainFirst) first.trimStart('-', '•', '>', '!', ' ') to rest else "" to t
        }
        val i = t.indexOf('—')
        return if (i < 0) "" to t else t.substring(0, i).trim() to t.substring(i + 1).trim()
    }

@Serializable
data class JobPart(val title: String, val points: Int = 0)

@Serializable
data class ExamYear(
    val year: String,
    // Defaults: a year entry missing a field must not make the whole content.json unreadable.
    val organizer: String = "",
    val status: String = "",
    val dates: List<String> = emptyList(),
    val structure: List<String> = emptyList(),
    val changes: List<String> = emptyList(),
)

@Serializable
data class Question(
    val id: String,
    val subjectId: String,
    val q: String,
    val options: List<String>,
    val answer: Int,
    val explain: String = "",
    val img: String = "",
    val pimg: String = "",
    /** Optional: the notes lesson this question belongs to. */
    val lessonId: String = "",
    /** "authored" (تألیفی) or "past" (ادوار). */
    val source: String = "authored",
    /** Solar year for past-exam questions (e.g. 1402); 0 for authored. */
    val year: Int = 0,
) {
    val isPast: Boolean get() = source == "past"
}

/** Question attached to a lesson in notes.json (from notes/extras). */
@Serializable
data class LessonQ(val q: String = "", val options: List<String> = emptyList(), val answer: Int = -1, val explain: String = "", val img: String = "")

@Serializable
data class SubjectNotes(val subjectId: String, val title: String = "", val summary: String = "", val lessons: List<Lesson> = emptyList())

/**
 * One lesson («فصل»).
 *
 * Perf (v2.5.2): the lesson text and its study parts are ~22 MB of JSON in notes.json. The build splits that file
 * (app/build.gradle.kts, task splitNotes) into a small index (notes_idx.json: titles, counts, word counts), the
 * lesson questions (notes_q.json), one plain-text body per lesson (nb/<ref>.md) and one JSON file of codes / mind
 * map / key points / cloze / frequent questions per lesson (nx/<ref>.json). Start-up parses only the index;
 * a lesson's parts are read when a screen first uses them ([LessonStore], bounded caches).
 *
 * The public API is the same as before: [body], [codes], [mindmap], [keyPoints], [cloze], [frequent] read the
 * lesson's files on first use (a lesson decoded straight from an old-style notes.json carries them inline).
 * The list properties of an index lesson know their size from the index, so `codes.size` / `isNotEmpty()` in
 * list screens never load anything; reading an element loads the lesson's parts once.
 */
@Serializable
class Lesson(
    val id: String,
    val title: String,
    @kotlinx.serialization.SerialName("body") private val bodyInline: String? = null,
    /** Optional mnemonics («کدینگ») for this lesson. */
    @kotlinx.serialization.SerialName("codes") private val codesInline: List<Mnemonic>? = null,
    /** Optional mind map for this lesson (root node). */
    @kotlinx.serialization.SerialName("mindmap") private val mindInline: MindNode? = null,
    /** Optional lesson-tagged authored questions. */
    val questions: List<LessonQ> = emptyList(),
    /** Optional «نکات مهم و تستی» (codes/extras, see SCHEMA.md). Older notes.json without it still parses. */
    @kotlinx.serialization.SerialName("key_points") private val kpInline: List<KeyPoint>? = null,
    /** Optional «جای خالی» items. */
    @kotlinx.serialization.SerialName("cloze") private val clozeInline: List<Cloze>? = null,
    /** Optional «سؤالات پرتکرار»: past questions linked to this lesson, most repeated first. */
    @kotlinx.serialization.SerialName("frequent") private val freqInline: List<FrequentQ>? = null,
    /** How many past questions (all booklets) were linked to this lesson. */
    @kotlinx.serialization.SerialName("frequent_total") val frequentTotal: Int = 0,
    // ---- index-only fields (notes_idx.json) ----
    /** Number of the lesson's files (nb/<ref>.md, nx/<ref>.json); -1 = everything is inline. */
    @kotlinx.serialization.SerialName("ref") val ref: Int = -1,
    @kotlinx.serialization.SerialName("nc") private val nCodes: Int = 0,
    @kotlinx.serialization.SerialName("mm") private val mmFlag: Boolean = false,
    @kotlinx.serialization.SerialName("nk") private val nKeys: Int = 0,
    @kotlinx.serialization.SerialName("nz") private val nCloze: Int = 0,
    @kotlinx.serialization.SerialName("nf") private val nFreq: Int = 0,
    /** Word count of the body (planner reading time), -1 = unknown (counted from the body). */
    @kotlinx.serialization.SerialName("w") private val wordsIdx: Int = -1,
    /** The body has an «اگر فقط ۱۰ دقیقه» box (planner quick review). */
    @kotlinx.serialization.SerialName("q10") private val quickIdx: Boolean = false,
) {
    private val isSplit: Boolean get() = ref >= 0 && bodyInline == null

    private fun detail(): LessonDetail = LessonStore.detail(ref)

    val body: String get() = bodyInline ?: if (ref >= 0) LessonStore.body(ref) else ""

    private val codesL: List<Mnemonic> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        codesInline ?: if (ref >= 0) RefList(nCodes) { detail().codes } else emptyList()
    }
    private val kpL: List<KeyPoint> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        kpInline ?: if (ref >= 0) RefList(nKeys) { detail().keyPoints } else emptyList()
    }
    private val clozeL: List<Cloze> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        clozeInline ?: if (ref >= 0) RefList(nCloze) { detail().cloze } else emptyList()
    }
    private val freqL: List<FrequentQ> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        freqInline ?: if (ref >= 0) RefList(nFreq) { detail().frequent } else emptyList()
    }

    val codes: List<Mnemonic> get() = codesL
    val keyPoints: List<KeyPoint> get() = kpL
    val cloze: List<Cloze> get() = clozeL
    val frequent: List<FrequentQ> get() = freqL
    val mindmap: MindNode? get() = if (isSplit) (if (mmFlag) detail().mindmap else null) else mindInline

    val hasMindmap: Boolean get() = if (isSplit) mmFlag else mindInline != null && (mindInline.t.isNotBlank() || mindInline.c.isNotEmpty())
    val hasExtras: Boolean get() = keyPoints.isNotEmpty() || cloze.isNotEmpty() || frequent.isNotEmpty()

    /** Body word count (planner reading time); from the index when there is one. */
    val words: Int get() = if (wordsIdx >= 0) wordsIdx else countWords(body)

    /** The body has an «اگر فقط ۱۰ دقیقه» quick-review box. */
    val hasQuickBox: Boolean get() = if (isSplit) quickIdx else body.contains("اگر فقط ۱۰ دقیقه") || body.contains("اگر فقط 10 دقیقه")

    /** normFa(body).lowercase(), cached for full-text search (built once per lesson, on the first search). */
    val searchText: String get() = if (ref >= 0) LessonStore.searchText(ref) { normFa(body).lowercase() } else normFa(body).lowercase()

    /** Reads the lesson's files now (call off the main thread: pre-loading the lessons next to the open one). */
    fun warm() { if (isSplit) { LessonStore.body(ref); if (nCodes + nKeys + nCloze + nFreq > 0 || mmFlag) detail() } }

    override fun toString(): String = "Lesson($id, $title)"
}

/** Counts words the same way the build does (task splitNotes): runs of non-whitespace. */
fun countWords(body: String): Int {
    var n = 0; var inWord = false
    for (ch in body) { val ws = ch.isWhitespace(); if (!ws && !inWord) n++; inWord = !ws }
    return n
}

/** A list whose size is known up front and whose elements are read on first access (see [Lesson]). */
private class RefList<T>(override val size: Int, private val load: () -> List<T>) : AbstractList<T>() {
    override fun get(index: Int): T = load()[index]
    override fun iterator(): Iterator<T> = if (size == 0) emptyList<T>().iterator() else load().iterator()
}

/** The heavy parts of one lesson (nx/<ref>.json). */
@Serializable
class LessonDetail(
    val codes: List<Mnemonic> = emptyList(),
    val mindmap: MindNode? = null,
    @kotlinx.serialization.SerialName("key_points") val keyPoints: List<KeyPoint> = emptyList(),
    val cloze: List<Cloze> = emptyList(),
    val frequent: List<FrequentQ> = emptyList(),
)

/**
 * Lesson files read on demand (see [Lesson]). Bounded caches: a few dozen lessons stay parsed, so swiping back and
 * forth is instant while the 22 MB of lesson text is never all in memory. Thread-safe; the files are tiny
 * (≈35 KB of text, ≈15 KB of JSON on average), so even a first read on the main thread costs a few ms.
 */
object LessonStore {
    @Volatile var assets: android.content.res.AssetManager? = null
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }
    private val bodies = android.util.LruCache<Int, String>(48)
    private val details = android.util.LruCache<Int, LessonDetail>(40)
    private val search = java.util.concurrent.ConcurrentHashMap<Int, String>()
    private val empty = LessonDetail()

    fun body(ref: Int): String = bodies.get(ref) ?: (runCatching {
        assets!!.open("nb/$ref.md").use { String(it.readBytes(), Charsets.UTF_8) }
    }.getOrDefault("")).also { bodies.put(ref, it) }

    fun detail(ref: Int): LessonDetail = details.get(ref) ?: (runCatching {
        val bytes = assets!!.open("nx/$ref.json").use { it.readBytes() }
        json.decodeFromString(LessonDetail.serializer(), String(bytes, Charsets.UTF_8))
    }.getOrDefault(empty)).also { details.put(ref, it) }

    fun searchText(ref: Int, make: () -> String): String = search[ref] ?: make().also { search[ref] = it }
}

/** One «نکته مهم/تستی»: kind = "point" | "trap"; sec = lesson section number (0 = unknown). */
@Serializable
data class KeyPoint(val kind: String = "point", val title: String = "", val text: String = "", val sec: Int = 0) {
    val isTrap: Boolean get() = kind == "trap"
}

/** Fill-in-the-blank: text holds exactly one «____». hint = عدد / سال / «۲ کلمه» (optional). */
@Serializable
data class Cloze(val text: String = "", val answer: String = "", val hint: String = "", val sec: Int = 0) {
    /** Text before / after the blank. */
    val parts: Pair<String, String> get() {
        val i = text.indexOf("____")
        return if (i < 0) text to "" else text.substring(0, i) to text.substring(i + 4)
    }
}

@Serializable
data class SeenAt(@kotlinx.serialization.SerialName("exam_id") val examId: String = "", val year: String = "", val n: Int = 0)

/** A past question that keeps coming back (times = distinct exam sittings). */
@Serializable
data class FrequentQ(
    @kotlinx.serialization.SerialName("exam_id") val examId: String = "",
    val exam: String = "",
    val year: String = "",
    val n: Int = 0,
    val q: String = "",
    val options: List<String> = emptyList(),
    val answer: Int = -1,
    val keyType: String = "",
    val explain: String = "",
    val img: String = "",
    val pimg: String = "",
    val times: Int = 1,
    val booklets: Int = 1,
    val seen: List<SeenAt> = emptyList(),
) {
    val hasKey: Boolean get() = answer in options.indices
    /** «کلید رسمی» / «کلید احتمالی» / «بدون کلید». */
    val keyLabel: String get() = when {
        !hasKey || keyType == "none" -> "بدون کلید"
        keyType == "official" -> "کلید رسمی"
        else -> "کلید احتمالی"
    }
}

/** A memory code: what is memorised, the code phrase/acronym, and how it maps. */
@Serializable
data class Mnemonic(
    val title: String = "",
    val code: String = "",
    val explain: String = "",
    /** Optional label: جمله‌سازی / داستان / قافیه / سرواژه … */
    val kind: String = "",
    /** Optional cue → term pairs: [["تَ","تقوا"], …] or [{"cue":…,"term":…}, …]. Parsed leniently. */
    val keys: kotlinx.serialization.json.JsonElement? = null,
    val story: String = "",
    val emoji: String = "",
    /** Optional colour, "#RRGGBB" (string or number). */
    val color: kotlinx.serialization.json.JsonElement? = null,
    /** Optional 1-based index of the lesson body's «##» section this code belongs to (0 = unknown). */
    @kotlinx.serialization.SerialName("sec") val sec: Int = 0,
    /** Optional heading of that section. */
    @kotlinx.serialization.SerialName("sec_t") val secT: String = "",
)

/** Mind map node: t = text, c = children (any width, up to ~4 levels). */
@Serializable
data class MindNode(val t: String = "", val c: List<MindNode> = emptyList(), val e: String = "", val emoji: String = "")

@Serializable
data class PastExam(
    val id: String,
    val exam: String,
    val year: String,
    val sortKey: Int = 0,
    val organizer: String = "",
    val keyType: String = "probable",
    val group: String = "",
    val questions: List<PastQ>,
)

@Serializable
data class PastQ(val n: Int, val section: String = "", val subjectId: String = "", val q: String, val options: List<String>, val answer: Int = -1, val img: String = "", val pimg: String = "", val explain: String = "", val lessonId: String = "")

/** Solar year of a past exam (from sortKey, e.g. 14025 → 1402). */
val PastExam.solarYear: Int get() = sortKey / 10

fun PastQ.toQuestion(e: PastExam) = Question(
    id = "${e.id}_$n", subjectId = subjectId, q = q, options = options, answer = answer, img = img, pimg = pimg,
    lessonId = lessonId, source = "past", year = e.solarYear,
    explain = "اصل سؤال ${e.exam} ${e.year}" + (if (section.isNotBlank()) " • $section" else "") +
        when { answer < 0 -> " • کلید این سؤال در دسترس نیست"; e.keyType == "official" -> " • کلید رسمی"; else -> " • کلید احتمالی (غیررسمی)" } +
        (if (explain.isNotBlank()) "\n$explain" else ""),
)

/** One block of the «مشاوره» screen: FactSheet markup + optional book ids that link to «منابع و کتاب‌ها». */
@Serializable
data class AdviceBlock(val text: String = "", val books: List<String> = emptyList())

/** A section of the «مشاوره» screen; each block is rendered as its own lazy list item. */
@Serializable
data class AdviceSection(
    val id: String = "",
    val title: String = "",
    val emoji: String = "",
    val summary: String = "",
    val blocks: List<AdviceBlock> = emptyList(),
)

@Serializable
data class TipSection(val title: String, val items: List<String> = emptyList())

@Serializable
data class QuizResult(
    val subjectId: String,
    val total: Int,
    val correct: Int,
    val wrong: Int,
    val percent: Float,
    val time: Long,
)

/** content_books.json: the book list split off content.json at build time. */
@Serializable
private class BooksOnly(val books: List<Book> = emptyList())

object ContentRepo {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }
    private fun text(context: Context, name: String): String? = runCatching {
        context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    /**
     * Perf (v2.4): notes.json is ~16 MB. Reading it into one String first (UTF-16, plus StringBuilder growth)
     * allocated ~60-100 MB of garbage at start-up, and the GC pauses that followed stalled the UI thread for
     * seconds after launch. The big files are now decoded straight from the asset stream.
     */
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    private fun <T> stream(context: Context, name: String, ser: kotlinx.serialization.DeserializationStrategy<T>): Result<T>? {
        val input = runCatching { context.assets.open(name) }.getOrNull() ?: return null
        return runCatching { input.buffered(256 * 1024).use { json.decodeFromStream(ser, it) } }
    }

    /** Optional parts (notes / past) that failed to load; shown to the user instead of crashing. */
    var warnings: List<String> = emptyList()
        private set

    /**
     * true once notes.json / past.json are in the content. Small-screen mode shows the app after the small
     * content.json alone (≈0.7 MB instead of ≈20 MB on an MT6737 / 2 GB phone) and adds the rest in the background;
     * screens that need notes show «در حال بارگذاری…» until then.
     */
    val fullLoaded = kotlinx.coroutines.flow.MutableStateFlow(false)

    /** content.json only (jobs, subjects, authored questions, tips). */
    fun loadBase(context: Context): Content {
        val t = Perf.start()
        // content_core.json = content.json without the book list (build task splitNotes); books follow in [load].
        val raw = text(context, "content_core.json") ?: text(context, "content.json") ?: error("فایل content.json در برنامه پیدا نشد")
        val base = json.decodeFromString(Content.serializer(), raw)
        require(base.jobs.isNotEmpty()) { "فهرست رشته‌ها در content.json خالی است" }
        Perf.end("load.content", t)
        return base
    }

    /** true when the build split notes.json into the lesson index + per-lesson files (task splitNotes). */
    private fun hasIndex(context: Context): Boolean = runCatching { context.assets.open("notes_idx.json").close(); true }.getOrDefault(false)

    /**
     * Fast first screen (v2.5.2), in every mode: content.json + the lesson index (titles and counts, ≈0.2 MB instead
     * of ≈22 MB). Lesson texts are read per lesson when opened; past exams and lesson questions follow in [load].
     * Without an index (an old build) this is content.json alone and [load] parses notes.json as before.
     */
    fun loadQuick(context: Context): Content {
        val base = loadBase(context)
        if (!hasIndex(context)) return base
        LessonStore.assets = context.applicationContext.assets
        val t = Perf.start()
        val notes = stream(context, "notes_idx.json", ListSerializer(SubjectNotes.serializer()))?.getOrNull() ?: return base
        Perf.end("load.notes_idx.json", t)
        return base.copy(notes = notes)
    }

    private val lessonQsSer = kotlinx.serialization.builtins.MapSerializer(
        String.serializer(), ListSerializer(LessonQ.serializer()),
    )

    /** Everything: [loadQuick]'s content (or content.json) + past exams + lesson questions (+ notes.json without an index). */
    fun load(context: Context, preloaded: Content? = null): Content {
        val warn = mutableListOf<String>()
        val base = preloaded ?: loadQuick(context)
        val indexed = base.notes.isNotEmpty() && base.notes.first().lessons.firstOrNull()?.ref?.let { it >= 0 } == true
        var t = Perf.start()
        val notes = if (indexed) base.notes else stream(context, "notes.json", ListSerializer(SubjectNotes.serializer()))
            ?.onFailure { warn += "درسنامه‌ها بارگذاری نشد" }?.getOrNull() ?: emptyList()
        if (!indexed) Perf.end("load.notes.json(full)", t)
        // Lesson-tagged questions: inline in an old notes.json, else notes_q.json (lesson ref → questions).
        t = Perf.start()
        val qsByRef: Map<String, List<LessonQ>> = if (indexed) stream(context, "notes_q.json", lessonQsSer)
            ?.onFailure { warn += "سؤالات درسنامه‌ها بارگذاری نشد" }?.getOrNull() ?: emptyMap() else emptyMap()
        if (indexed) Perf.end("load.notes_q.json", t)
        t = Perf.start()
        val past = stream(context, "past.json", ListSerializer(PastExam.serializer()))
            ?.onFailure { warn += "سؤالات ادوار بارگذاری نشد" }?.getOrNull() ?: emptyList()
        Perf.end("load.past.json", t)
        val books = if (base.books.isEmpty()) stream(context, "content_books.json", BooksOnly.serializer())?.getOrNull()?.books.orEmpty() else base.books
        warnings = warn
        // Lesson-tagged questions from notes become part of the authored pool.
        val lessonQs = notes.flatMap { sn ->
            sn.lessons.flatMap { l ->
                val qs = if (l.ref >= 0 && l.questions.isEmpty()) qsByRef[l.ref.toString()].orEmpty() else l.questions
                qs.withIndex().filter { (_, x) -> x.q.isNotBlank() && x.options.size >= 2 && x.answer in x.options.indices }
                    .map { (i, x) ->
                        Question(
                            id = "${l.id}_q$i", subjectId = sn.subjectId, q = x.q, options = x.options, answer = x.answer,
                            explain = x.explain, img = x.img, lessonId = l.id, source = "authored",
                        )
                    }
            }
        }
        val known = base.questions.map { it.id }.toHashSet()
        return base.copy(
            questions = base.questions + lessonQs.filter { it.id !in known },
            notes = notes,
            past = past.sortedByDescending { it.sortKey },
            books = books,
        )
    }
}


private fun normQ(s: String): String = s.replace(Regex("[\\s\u200c\u200f\u200e]+"), "").take(120)

/** Quiz options packed into a route key: sub:<sid>|<source>|<from>|<to>|<r|o>. */
data class QuizFilter(
    val subjectId: String,
    val source: String = "all",
    val yearFrom: Int = 0,
    val yearTo: Int = 9999,
    val random: Boolean = true,
) {
    fun encode(): String = "sub:$subjectId|$source|$yearFrom|$yearTo|${if (random) "r" else "o"}"
    companion object {
        fun decode(key: String): QuizFilter {
            val p = key.removePrefix("sub:").split("|")
            return QuizFilter(
                subjectId = p.getOrElse(0) { "" },
                source = p.getOrElse(1) { "all" },
                yearFrom = p.getOrNull(2)?.toIntOrNull() ?: 0,
                yearTo = p.getOrNull(3)?.toIntOrNull() ?: 9999,
                random = p.getOrElse(4) { "r" } != "o",
            )
        }
    }
}

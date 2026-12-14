package ir.moalem28.app.data.planner

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ir.moalem28.app.data.Block
import ir.moalem28.app.data.BlockKind
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.PlannerCache
import ir.moalem28.app.data.StudyPlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

/** Inputs the planner takes from the rest of the app (content + the user's existing lesson ticks). */
data class PlannerInputs(
    val content: Content,
    val jobId: String,
    val planDone: Map<String, Long>,
    val planRev: Set<String>,
    val today: LocalDate,
)

private data class Prepared(val units: List<UnitInfo>, val subjects: List<A28Subject>)

/**
 * Owns the planner's data (planner.json in filesDir) and the generated [Schedule].
 * All file IO and generation run off the main thread; the screen only collects [schedule] / [data].
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class PlannerViewModel(private val app: Application) : AndroidViewModel(app) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
    private val file: File get() = File(app.filesDir, "planner.json")
    private val ioLock = Mutex()

    private val _data = MutableStateFlow<PlannerData?>(null)
    val data: StateFlow<PlannerData?> = _data.asStateFlow()

    private val _inputs = MutableStateFlow<PlannerInputs?>(null)
    private val _tick = MutableStateFlow(0)
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private var prepKey: Triple<Content, String, Int>? = null
    private var prep: Prepared? = null

    val schedule: StateFlow<Schedule?> = combine(_data.filterNotNull(), _inputs.filterNotNull(), _tick) { d, i, _ -> d to i }
        .debounce(40)
        .mapLatest { (d, i) ->
            _busy.value = true
            val s = withContext(Dispatchers.Default) { runCatching { build(d, i) }.getOrNull() }
            _busy.value = false
            s?.let { onGenerated(it, d) }
            s
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            val d = withContext(Dispatchers.IO) {
                runCatching { if (file.exists()) json.decodeFromString(PlannerData.serializer(), file.readText()) else null }.getOrNull()
            }
            _data.value = d ?: PlannerData()
        }
    }

    fun bind(i: PlannerInputs) {
        val cur = _inputs.value
        if (cur == null || cur.content !== i.content || cur.jobId != i.jobId || cur.planDone != i.planDone || cur.planRev != i.planRev || cur.today != i.today) _inputs.value = i
    }

    // ------------------------------------------------------------ generation

    private fun prepare(c: Content, jobId: String, wpm: Int): Prepared {
        val key = Triple(c, jobId, wpm)
        prep?.let { if (prepKey?.first === c && prepKey?.second == jobId && prepKey?.third == wpm) return it }
        val withQs = HashSet<String>()
        c.questions.forEach { if (it.lessonId.isNotBlank()) withQs += it.lessonId }
        c.past.forEach { e -> e.questions.forEach { if (it.lessonId.isNotBlank() && it.answer >= 0) withQs += it.lessonId } }
        val quick = HashSet<String>()
        c.notes.forEach { sn -> sn.lessons.forEach { l -> if (l.body.contains("اگر فقط ۱۰ دقیقه") || l.body.contains("اگر فقط 10 دقیقه")) quick += l.id } }
        val units = StudyPlan.units(c, jobId, wpm).map { u ->
            UnitInfo(u.lessonId, u.subjectId, u.subjectTitle, u.index, u.title, u.minutes, u.lessonId in withQs, u.lessonId in quick)
        }
        val subjects = c.domainsFor(jobId).flatMap { d ->
            val subs = d.subjects.filter { s -> units.any { it.subjectId == s.id } }
            val sumQ = subs.sumOf { it.questions }.coerceAtLeast(0)
            val pts = PlanEngine.domainPoints(d.share) ?: sumQ.toDouble().coerceAtLeast(subs.size.toDouble())
            subs.map { s ->
                val frac = if (sumQ > 0) s.questions.toDouble() / sumQ else 1.0 / subs.size.coerceAtLeast(1)
                A28Subject(s.id, s.title, d.id, (pts * frac).coerceAtLeast(1.0))
            }
        }
        return Prepared(units, subjects).also { prep = it; prepKey = key }
    }

    fun examOf(cfg: PlannerConfig, today: LocalDate): Pair<LocalDate, Boolean> {
        Jalali.parse(cfg.examDate)?.let { return it to true }
        Jalali.parse(cfg.placeholderDate)?.let { return it to false }
        return today.plusDays(240) to false
    }

    private fun build(d: PlannerData, i: PlannerInputs): Schedule {
        val p = prepare(i.content, i.jobId, d.config.wpm)
        val (exam, userSet) = examOf(d.config, i.today)
        val safeExam = if (exam.isAfter(i.today)) exam else i.today.plusDays(1)
        return PlanEngine.generate(
            EngineInput(d, p.units, p.subjects, i.planDone, i.planRev, i.today, safeExam, userSet, i.jobId),
        )
    }

    /** Saves today's planned minutes (frozen once the day is over) and feeds the Home card. */
    private fun onGenerated(s: Schedule, d: PlannerData) {
        val today = s.days.firstOrNull() ?: return
        PlannerCache.update(today.date, today.blocks.map { b ->
            Block(
                b.start, b.end, b.title, b.detail,
                when (b.kind) {
                    PlanKindGroups.test -> BlockKind.TEST
                    else -> if (b.kind in PlanKindGroups.reviewKinds) BlockKind.REVIEW else if (b.kind in PlanKindGroups.testKinds) BlockKind.TEST else BlockKind.STUDY
                },
            )
        })
        val snap = PlanEngine.snapOf(today)
        if (d.history[today.date.toString()] != snap) {
            // keep ~120 days of history
            val cut = today.date - 120
            mutate(save = true, regen = false) { it.copy(history = (it.history.filterKeys { k -> (k.toLongOrNull() ?: 0) >= cut } + (today.date.toString() to snap))) }
        }
    }

    // ------------------------------------------------------------ persistence

    private var saveJob: Job? = null

    /**
     * Applies [f] to the data. [regen] = false only for bookkeeping that must not trigger a new plan
     * (the history snapshot), so generation never loops.
     */
    private fun mutate(save: Boolean = true, regen: Boolean = true, f: (PlannerData) -> PlannerData) {
        val cur = _data.value ?: return
        val next = f(cur)
        if (next == cur) return
        if (regen) _data.value = next else silentSet(next)
        if (save) scheduleSave()
    }

    private fun silentSet(next: PlannerData) {
        // history-only change: the generated plan does not depend on today's own snapshot, so the regeneration it
        // triggers produces the same schedule and the same snapshot, which ends the cycle.
        _data.value = next
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(250)
            val snapshot = _data.value ?: return@launch
            withContext(Dispatchers.IO) {
                ioLock.withLock {
                    runCatching {
                        val tmp = File(app.filesDir, "planner.json.tmp")
                        tmp.writeText(json.encodeToString(PlannerData.serializer(), snapshot))
                        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
                    }
                }
            }
        }
    }

    override fun onCleared() {
        // flush a pending save synchronously-ish: the scope is cancelled, so use a plain thread
        val snapshot = _data.value
        if (saveJob?.isActive == true && snapshot != null) {
            Thread { runCatching { file.writeText(json.encodeToString(PlannerData.serializer(), snapshot)) } }.start()
        }
        super.onCleared()
    }

    // ------------------------------------------------------------ actions

    fun updateConfig(f: (PlannerConfig) -> PlannerConfig) = mutate { it.copy(config = f(it.config)) }

    fun finishSetup(cfg: PlannerConfig) = mutate {
        val today = LocalDate.now().toEpochDay()
        it.copy(config = cfg.copy(setupDone = true, createdDay = if (cfg.createdDay > 0) cfg.createdDay else today))
    }

    fun setFlag(day: Long, flag: DayFlag?) = mutate {
        it.copy(flags = if (flag == null) it.flags - day.toString() else it.flags + (day.toString() to flag))
    }

    /** Marks a block done/undone. Returns the lesson id whose every part is now done (or no longer done). */
    fun setDone(b: PBlock, done: Boolean): Pair<String, Boolean>? {
        val today = LocalDate.now().toEpochDay()
        var result: Pair<String, Boolean>? = null
        mutate { d ->
            val log = if (done) d.log + (b.key to LogEntry(b.key, today, b.minutes, b.minutes, LogStatus.DONE, b.subjectId, b.track.name, b.kind.name, b.start)) else d.log - b.key
            if (b.kind == PKind.STUDY && b.lessonId.isNotEmpty()) {
                val n = b.key.substringAfterLast("of").toIntOrNull() ?: 1
                val all = (1..n).all { k -> log["les:${b.lessonId}:${k}of$n"]?.status == LogStatus.DONE }
                result = b.lessonId to all
            }
            d.copy(log = log)
        }
        return result
    }

    fun setPartial(b: PBlock, minutes: Int) = mutate { d ->
        val today = LocalDate.now().toEpochDay()
        val m = minutes.coerceIn(1, b.minutes)
        val st = if (m >= b.minutes) LogStatus.DONE else LogStatus.PARTIAL
        d.copy(log = d.log + (b.key to LogEntry(b.key, today, m, b.minutes, st, b.subjectId, b.track.name, b.kind.name, b.start)))
    }

    private fun ov(d: PlannerData, key: String) = d.overrides[key] ?: BlockOverride()
    private fun putOv(d: PlannerData, key: String, o: BlockOverride) =
        d.copy(overrides = if (o == BlockOverride()) d.overrides - key else d.overrides + (key to o))

    /** Skip / postpone: the block leaves this day; generic blocks move to the next day. */
    fun postpone(b: PBlock) = mutate { d ->
        val o = ov(d, b.key)
        if (b.generic) putOv(d, b.key, o.copy(date = b.date + 1, locked = false, start = null, notBefore = null))
        else putOv(d, b.key, o.copy(date = null, locked = false, start = null, notBefore = b.date + 1))
    }

    fun moveTo(b: PBlock, day: Long, start: Int?) = mutate { d ->
        val o = ov(d, b.key)
        val locked = o.locked && start != null
        var next = putOv(d, b.key, o.copy(date = day, start = if (locked) start else null, locked = locked, notBefore = null))
        if (start != null && !locked) {
            // place it by time inside the day's manual order
            val key = day.toString()
            val cur = next.dayOrder[key].orEmpty().filter { it != b.key }
            next = next.copy(dayOrder = next.dayOrder + (key to (listOf(b.key) + cur)))
        }
        next
    }

    fun setDuration(b: PBlock, minutes: Int) = mutate { d ->
        putOv(d, b.key, ov(d, b.key).copy(minutes = minutes.coerceIn(5, 300)))
    }

    fun toggleLock(b: PBlock) = mutate { d ->
        val o = ov(d, b.key)
        if (o.locked) putOv(d, b.key, o.copy(locked = false, start = null))
        else putOv(d, b.key, o.copy(locked = true, date = b.date, start = b.start, minutes = o.minutes ?: b.minutes, notBefore = null))
    }

    fun drop(b: PBlock) = mutate { d -> putOv(d, b.key, ov(d, b.key).copy(dropped = true)) }

    /** New manual order of one day's blocks (drag & drop / up-down). */
    fun reorder(day: Long, keys: List<String>) = mutate { d -> d.copy(dayOrder = d.dayOrder + (day.toString() to keys)) }

    /**
     * Recompute: forget manual moves, orders and postponements from today on (locked blocks, durations,
     * day flags and progress stay), then rebuild the plan.
     */
    fun recompute() {
        val today = LocalDate.now().toEpochDay()
        mutate { d ->
            val ovs = d.overrides.mapNotNull { (k, o) ->
                if (o.locked || o.dropped) k to o
                else { val n = o.copy(date = null, notBefore = null); if (n == BlockOverride()) null else k to n }
            }.toMap()
            d.copy(overrides = ovs, dayOrder = d.dayOrder.filterKeys { (it.toLongOrNull() ?: 0) < today })
        }
        _tick.value++
    }

    fun resetProgress() = mutate { it.copy(log = emptyMap(), overrides = emptyMap(), dayOrder = emptyMap(), flags = emptyMap(), history = emptyMap()) }

    fun reopenSetup() = mutate { it.copy(config = it.config.copy(setupDone = false)) }
}

/** Groups of block kinds used for the Home card and colours. */
object PlanKindGroups {
    val test = PKind.WEEKLY_TEST
    val testKinds = setOf(PKind.LESSON_TEST, PKind.SUBJECT_TEST, PKind.WEEKLY_TEST, PKind.MOCK, PKind.FH_TEST)
    val reviewKinds = setOf(PKind.REVIEW, PKind.QUICK, PKind.SUMMARY, PKind.FH_REVIEW, PKind.BUFFER)
}

package ir.moalem28.app.data

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate

internal val android.content.Context.dataStore by preferencesDataStore(name = "moalem28")

private val minutesJson = Json { ignoreUnknownKeys = true }
private val minutesSer = MapSerializer(String.serializer(), Int.serializer())

/**
 * Adds study minutes for today and for [subjectKey]. Top-level so the Pomodoro alarm receiver can record
 * a finished session while no screen (and no ViewModel) exists.
 */
suspend fun recordStudyMinutes(ctx: android.content.Context, subjectKey: String, minutes: Int) {
    if (minutes <= 0) return
    ctx.applicationContext.dataStore.edit {
        val today = LocalDate.now().toString()
        val d = it[stringPreferencesKey("dayMin")]?.let { s -> runCatching { minutesJson.decodeFromString(minutesSer, s) }.getOrNull() } ?: emptyMap()
        val s = it[stringPreferencesKey("subMin")]?.let { x -> runCatching { minutesJson.decodeFromString(minutesSer, x) }.getOrNull() } ?: emptyMap()
        it[stringPreferencesKey("dayMin")] = minutesJson.encodeToString(minutesSer, d + (today to (d[today] ?: 0) + minutes))
        it[stringPreferencesKey("subMin")] = minutesJson.encodeToString(minutesSer, s + (subjectKey to (s[subjectKey] ?: 0) + minutes))
    }
}

data class UserState(
    val name: String = "",
    val paletteId: String = "firooze",
    val customColor: Long = 0xFF00897BL,
    val darkMode: Int = 0, // 0 system, 1 light, 2 dark
    val font: String = "", // "" = Vazirmatn (built-in)
    val fontScale: Float = 1f,
    val boldText: Boolean = false,
    val digits: String = "fa",
    val align: String = "justify",
    val highlight: Boolean = true,
    val underline: Boolean = true,
    /** Highlight hue (degrees) for important spans and «نکته تستی» boxes. */
    val hlHue: Float = 52f,
    val schoolEnd: Int = 14,
    val thursdaySchool: Boolean = false,
    val target: String = "1406/05/02",
    val jobId: String = "primary",
    val jobChosen: Boolean = true,
    val done: Set<String> = emptySet(),
    val quiz: List<QuizResult> = emptyList(),
    val dayMinutes: Map<String, Int> = emptyMap(),
    val subjectMinutes: Map<String, Int> = emptyMap(),
    val bookUris: Map<String, String> = emptyMap(),
    val planDone: Map<String, Long> = emptyMap(),
    val planRev: Set<String> = emptySet(),
    val planTasks: Set<String> = emptySet(),
    val plan: PlanSettings = PlanSettings(),
    /** Ids of questions the user last answered wrongly (for «سؤال‌های غلط من»). */
    val wrongIds: Set<String> = emptySet(),
    /** «کاهش حرکت»: disables decorative motion and shortens transitions. */
    val reduceMotion: Boolean = false,
    /** «حالت صفحه کوچک»: 0 auto, 1 on, 2 off. */
    val smallMode: Int = 0,
    /** Text size used while small-screen mode is on (0.85..1.3). */
    val smallTextScale: Float = 1f,
    /** false only for the placeholder emitted before DataStore has been read. */
    val loaded: Boolean = false,
)

private object K {
    val name = stringPreferencesKey("name")
    val palette = stringPreferencesKey("palette")
    val customColor = longPreferencesKey("customColor")
    val dark = intPreferencesKey("dark")
    val font = stringPreferencesKey("font")
    val fontScale = floatPreferencesKey("fontScale")
    val bold = booleanPreferencesKey("bold")
    val digits = stringPreferencesKey("digits")
    val align = stringPreferencesKey("align")
    val highlight = booleanPreferencesKey("highlight")
    val underline = booleanPreferencesKey("underline")
    val hlHue = floatPreferencesKey("hlHue")
    val schoolEnd = intPreferencesKey("schoolEnd")
    val thursday = booleanPreferencesKey("thursday")
    val target = stringPreferencesKey("target")
    val job = stringPreferencesKey("job")
    val jobChosen = booleanPreferencesKey("jobChosen")
    val done = stringSetPreferencesKey("done")
    val planDone = stringPreferencesKey("planDone")
    val planRev = stringSetPreferencesKey("planRev")
    val planTasks = stringSetPreferencesKey("planTasks")
    val planCap = stringPreferencesKey("planCap")
    val planTest = booleanPreferencesKey("planTest")
    val planMock = booleanPreferencesKey("planMock")
    val planFinal = intPreferencesKey("planFinal")
    val planWpm = intPreferencesKey("planWpm")
    val quiz = stringPreferencesKey("quiz")
    val dayMin = stringPreferencesKey("dayMin")
    val subMin = stringPreferencesKey("subMin")
    val books = stringPreferencesKey("books")
    val wrong = stringSetPreferencesKey("wrongIds")
    val reduceMotion = booleanPreferencesKey("reduceMotion")
    val smallMode = intPreferencesKey("smallMode")
    val smallText = floatPreferencesKey("smallText")
}

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mapSer = MapSerializer(String.serializer(), Int.serializer())
    private val strMapSer = MapSerializer(String.serializer(), String.serializer())
    private val longMapSer = MapSerializer(String.serializer(), Long.serializer())
    private val intListSer = ListSerializer(Int.serializer())
    private val quizSer = ListSerializer(QuizResult.serializer())

    private val _content = MutableStateFlow<Content?>(null)
    val content: StateFlow<Content?> = _content.asStateFlow()

    private val _fonts = MutableStateFlow<List<String>>(emptyList())
    val fonts: StateFlow<List<String>> = _fonts.asStateFlow()

    /** Set when content.json could not be read/parsed: shown instead of an endless splash. */
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val fontDir: File get() = File(app.filesDir, "fonts").apply { mkdirs() }

    // A corrupt/unreadable preferences file must not crash the app: fall back to defaults.
    // The saved job is checked against the loaded content: a job removed from the content (e.g. a user upgrading
    // from a version that offered more jobs) is replaced by an existing one and the job picker is shown again,
    // instead of every screen working with a job that no longer exists.
    val state: StateFlow<UserState> = combine(app.dataStore.data.catch { emit(emptyPreferences()) }, _content) { p, c ->
        val s = p.toState()
        if (c == null || c.job(s.jobId) != null) s else s.copy(jobId = c.validJobId(s.jobId), jobChosen = false)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UserState())

    init {
        viewModelScope.launch {
            // Small-screen mode (Hanofer 5300-class phones): show the app from content.json first, then add the
            // 18 MB of lesson notes and past exams in the background. Normal mode loads everything at once, as before.
            val quick = runCatching {
                val mode = withContext(Dispatchers.IO) { app.dataStore.data.catch { emit(emptyPreferences()) }.first()[K.smallMode] ?: 0 }
                ir.moalem28.app.ui.components.Compact.resolve(mode, app)
            }.getOrDefault(false)
            val base = if (quick) runCatching { withContext(Dispatchers.IO) { ContentRepo.loadBase(app) } }.getOrNull() else null
            if (base != null) _content.value = base
            runCatching { withContext(Dispatchers.IO) { ContentRepo.load(app, base) } }
                .also { ContentRepo.fullLoaded.value = true }
                .onSuccess { c ->
                    _content.value = c
                    // Perf (v2.4): warm the de-duplicated past-question cache in the background, so the first open
                    // of the quiz tab / a subject never pays for it on the main thread.
                    launch(Dispatchers.Default) { runCatching { c.pastKeyed() } }
                    ContentRepo.warnings.takeIf { it.isNotEmpty() }?.let { _message.value = it.joinToString("؛ ") }
                    fixRemovedJob(c)
                }
                .onFailure { e -> _loadError.value = "محتوای برنامه بارگذاری نشد: ${e.message ?: e.javaClass.simpleName}" }
        }
        refreshFonts()
    }

    /** Persists the fallback for a saved job that is not in [c] any more, and tells the user why the picker is back. */
    private suspend fun fixRemovedJob(c: Content) {
        runCatching {
            val saved = app.dataStore.data.catch { emit(emptyPreferences()) }.first()[K.job] ?: return
            if (c.job(saved) != null) return
            app.dataStore.edit { it[K.job] = c.validJobId(saved); it[K.jobChosen] = false }
            _message.value = "رشته‌ای که قبلاً انتخاب کرده بودی در این نسخه نیست؛ لطفاً رشته‌ات را دوباره انتخاب کن."
        }
    }

    private fun Preferences.toState() = UserState(
        name = this[K.name] ?: "",
        paletteId = this[K.palette] ?: "firooze",
        customColor = this[K.customColor] ?: 0xFF00897BL,
        darkMode = this[K.dark] ?: 0,
        font = this[K.font] ?: "",
        fontScale = this[K.fontScale] ?: 1f,
        boldText = this[K.bold] ?: false,
        digits = this[K.digits] ?: "fa",
        align = this[K.align] ?: "justify",
        highlight = this[K.highlight] ?: true,
        underline = this[K.underline] ?: true,
        hlHue = this[K.hlHue] ?: 52f,
        schoolEnd = this[K.schoolEnd] ?: 14,
        thursdaySchool = this[K.thursday] ?: false,
        target = this[K.target] ?: "1406/05/02",
        jobId = this[K.job] ?: "primary",
        jobChosen = this[K.jobChosen] ?: false,
        done = this[K.done] ?: emptySet(),
        quiz = this[K.quiz]?.let { runCatching { json.decodeFromString(quizSer, it) }.getOrNull() } ?: emptyList(),
        dayMinutes = this[K.dayMin]?.let { runCatching { json.decodeFromString(mapSer, it) }.getOrNull() } ?: emptyMap(),
        subjectMinutes = this[K.subMin]?.let { runCatching { json.decodeFromString(mapSer, it) }.getOrNull() } ?: emptyMap(),
        bookUris = this[K.books]?.let { runCatching { json.decodeFromString(strMapSer, it) }.getOrNull() } ?: emptyMap(),
        planDone = this[K.planDone]?.let { x -> runCatching { json.decodeFromString(longMapSer, x) }.getOrNull() } ?: emptyMap(),
        planRev = this[K.planRev] ?: emptySet(),
        planTasks = this[K.planTasks] ?: emptySet(),
        wrongIds = this[K.wrong] ?: emptySet(),
        reduceMotion = this[K.reduceMotion] ?: false,
        smallMode = this[K.smallMode] ?: 0,
        smallTextScale = this[K.smallText] ?: 1f,
        loaded = true,
        plan = PlanSettings(
            capacity = this[K.planCap]?.let { x -> runCatching { json.decodeFromString(intListSer, x) }.getOrNull() }?.takeIf { it.size == 7 }
                ?: if (this[K.thursday] == true) listOf(150, 150, 150, 150, 150, 150, 180) else listOf(150, 150, 150, 150, 150, 240, 180),
            testAfterLesson = this[K.planTest] ?: true,
            weeklyMock = this[K.planMock] ?: true,
            finalWeeks = this[K.planFinal] ?: 4,
            wpm = this[K.planWpm] ?: 110,
        ),
    )

    private fun edit(block: (MutablePreferences) -> Unit) {
        viewModelScope.launch {
            runCatching { app.dataStore.edit { block(it) } }.onFailure { _message.value = "ذخیره تنظیمات ناموفق بود" }
        }
    }

    fun consumeMessage() { _message.value = null }

    // ---------- settings ----------
    fun setName(v: String) = edit { it[K.name] = v }
    fun setPalette(id: String) = edit { it[K.palette] = id }
    fun setCustomColor(argb: Long) = edit { it[K.customColor] = argb; it[K.palette] = "custom" }
    fun setDark(mode: Int) = edit { it[K.dark] = mode }
    fun setFont(name: String) = edit { it[K.font] = name }
    fun setFontScale(v: Float) = edit { it[K.fontScale] = v }
    fun setBold(v: Boolean) = edit { it[K.bold] = v }
    fun setDigits(v: String) = edit { it[K.digits] = v }
    fun setAlign(v: String) = edit { it[K.align] = v }
    fun setHighlight(v: Boolean) = edit { it[K.highlight] = v }
    fun setUnderline(v: Boolean) = edit { it[K.underline] = v }
    fun setHighlightHue(v: Float) = edit { it[K.hlHue] = ((v % 360f) + 360f) % 360f }
    fun setSchoolEnd(h: Int) = edit { it[K.schoolEnd] = h }
    fun setThursday(v: Boolean) = edit { it[K.thursday] = v }
    fun setTarget(v: String) = edit { it[K.target] = v.latinDigits() }
    fun setReduceMotion(v: Boolean) = edit { it[K.reduceMotion] = v }
    fun setSmallMode(v: Int) = edit { it[K.smallMode] = v }
    fun setSmallTextScale(v: Float) = edit { it[K.smallText] = v.coerceIn(0.85f, 1.3f) }
    fun setJob(id: String) = edit { it[K.job] = id; it[K.jobChosen] = true }

    // ---------- progress ----------
    fun toggleTopic(id: String) = edit {
        val cur = it[K.done] ?: emptySet()
        it[K.done] = if (id in cur) cur - id else cur + id
    }

    fun saveQuiz(r: QuizResult) = edit {
        val cur = it[K.quiz]?.let { s -> runCatching { json.decodeFromString(quizSer, s) }.getOrNull() } ?: emptyList()
        it[K.quiz] = json.encodeToString(quizSer, (listOf(r) + cur).take(200))
    }

    /** Records the outcome of one answered question: wrong → kept for review, right → removed. */
    fun recordAnswer(questionId: String, correct: Boolean) = edit {
        val cur = it[K.wrong] ?: emptySet()
        it[K.wrong] = if (correct) cur - questionId else cur + questionId
    }
    fun clearWrong() = edit { it.remove(K.wrong) }

    fun addMinutes(subjectKey: String, minutes: Int) {
        viewModelScope.launch { runCatching { recordStudyMinutes(app, subjectKey, minutes) }.onFailure { _message.value = "ذخیره تنظیمات ناموفق بود" } }
    }

    fun markLesson(lessonId: String, on: Boolean) = edit {
        val cur = it[K.planDone]?.let { x -> runCatching { json.decodeFromString(longMapSer, x) }.getOrNull() } ?: emptyMap()
        it[K.planDone] = json.encodeToString(longMapSer, if (on) cur + (lessonId to LocalDate.now().toEpochDay()) else cur - lessonId)
    }
    fun markReview(key: String, on: Boolean) = edit { val c = it[K.planRev] ?: emptySet(); it[K.planRev] = if (on) c + key else c - key }
    fun markTask(key: String, on: Boolean) = edit { val c = it[K.planTasks] ?: emptySet(); it[K.planTasks] = if (on) c + key else c - key }
    fun setPlanCap(day: Int, minutes: Int) = edit {
        if (day !in 0..6) return@edit
        // Read the stored value inside the transaction (not the possibly stale state.value).
        val stored = it[K.planCap]?.let { x -> runCatching { json.decodeFromString(intListSer, x) }.getOrNull() }?.takeIf { l -> l.size == 7 }
        val cur = (stored ?: state.value.plan.capacity).toMutableList(); cur[day] = minutes.coerceIn(0, 24 * 60)
        it[K.planCap] = json.encodeToString(intListSer, cur)
    }
    fun setPlanTest(v: Boolean) = edit { it[K.planTest] = v }
    fun setPlanMock(v: Boolean) = edit { it[K.planMock] = v }
    fun setPlanFinal(v: Int) = edit { it[K.planFinal] = v }
    fun setPlanWpm(v: Int) = edit { it[K.planWpm] = v }
    fun resetPlan() = edit { it.remove(K.planDone); it.remove(K.planRev); it.remove(K.planTasks) }

    fun resetProgress() = edit {
        it.remove(K.planDone); it.remove(K.planRev); it.remove(K.planTasks)
        it.remove(K.done); it.remove(K.quiz); it.remove(K.dayMin); it.remove(K.subMin); it.remove(K.wrong)
    }

    // ---------- books ----------
    fun attachBook(bookId: String, uri: Uri) {
        runCatching {
            app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        edit {
            val cur = it[K.books]?.let { s -> runCatching { json.decodeFromString(strMapSer, s) }.getOrNull() } ?: emptyMap()
            it[K.books] = json.encodeToString(strMapSer, cur + (bookId to uri.toString()))
        }
    }

    fun detachBook(bookId: String) = edit {
        val cur = it[K.books]?.let { s -> runCatching { json.decodeFromString(strMapSer, s) }.getOrNull() } ?: emptyMap()
        it[K.books] = json.encodeToString(strMapSer, cur - bookId)
    }

    // ---------- fonts ----------
    fun refreshFonts() {
        _fonts.value = fontDir.listFiles()?.filter { it.isFile }?.map { it.name }?.sorted() ?: emptyList()
    }

    fun importFont(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    var name = "font_${System.currentTimeMillis()}.ttf"
                    app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
                    }
                    val lower = name.lowercase()
                    require(lower.endsWith(".ttf") || lower.endsWith(".otf")) { "فقط فایل ‎.ttf یا ‎.otf" }
                    val safe = name.replace(Regex("[^A-Za-z0-9._\\-\\u0600-\\u06FF]"), "_")
                    val out = File(fontDir, safe)
                    val input = app.contentResolver.openInputStream(uri) ?: error("فایل باز نشد")
                    input.use { inp -> out.outputStream().use { inp.copyTo(it) } }
                    // validate (createFromFile throws on a broken file); never keep a broken file around
                    runCatching { android.graphics.Typeface.createFromFile(out) }.onFailure { out.delete(); throw it }
                    safe
                }
            }
            result.onSuccess { n ->
                refreshFonts(); setFont(n); _message.value = "فونت «$n» اضافه و فعال شد"
            }.onFailure { e -> _message.value = "فونت اضافه نشد: ${e.message ?: "فایل نامعتبر"}" }
        }
    }

    fun deleteFont(name: String) {
        File(fontDir, name).delete()
        refreshFonts()
        if (state.value.font == name) setFont("")
    }
}

package ir.moalem28.app.ui.screens

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import ir.moalem28.app.ui.components.Motion
import ir.moalem28.app.ui.components.StaggerIndex
import ir.moalem28.app.ui.components.animatedInt
import ir.moalem28.app.ui.components.staggerIn

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.Question
import ir.moalem28.app.data.QuizFilter
import ir.moalem28.app.data.QuizResult
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.AdaptiveGrid
import ir.moalem28.app.ui.components.adaptiveGridItems
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.AssetImage
import ir.moalem28.app.ui.components.Bullet
import ir.moalem28.app.ui.components.Collapsible
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ProgressRing
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.SmoothBar
import ir.moalem28.app.ui.components.TrophyArt
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.components.EmptyState
import ir.moalem28.app.ui.components.IconBadge
import ir.moalem28.app.ui.components.subjectIcon
import ir.moalem28.app.ui.theme.danger
import ir.moalem28.app.ui.theme.isDark
import ir.moalem28.app.ui.theme.subjectColor
import ir.moalem28.app.ui.theme.success
import java.time.Instant
import java.time.ZoneId

@Composable private fun green() = MaterialTheme.colorScheme.success

/** The subject a quiz route key belongs to (if any), to tint the quiz in that subject's colour. */
fun keySubject(c: Content, key: String): String? = when {
    key.startsWith("sub:") -> QuizFilter.decode(key).subjectId
    key.startsWith("pastsub:") -> key.removePrefix("pastsub:")
    key.startsWith("wrong:") -> key.removePrefix("wrong:").takeIf { it != "all" }
    key.startsWith("pastsec:") -> key.removePrefix("pastsec:").split("|").getOrNull(1)
    key.startsWith("lesson:") -> key.removePrefix("lesson:").let { lid -> c.notes.firstOrNull { sn -> sn.lessons.any { it.id == lid } }?.subjectId }
    key == "all" || key.startsWith("all:") || key.startsWith("pastall") || key.startsWith("past:") -> null
    else -> key.takeIf { c.subject(it) != null }
}
@Composable private fun red() = MaterialTheme.colorScheme.danger

/** Number of quiz questions per subject: authored (incl. lesson-tagged) + keyed past questions. */
fun poolSizes(c: Content): Map<String, Int> {
    val past = c.pastKeyed().groupingBy { it.subjectId }.eachCount()
    val authored = c.questions.groupingBy { it.subjectId }.eachCount()
    return c.allSubjects.associate { it.id to (past[it.id] ?: 0) + (authored[it.id] ?: 0) }
}

@Composable
fun QuizHomeScreen(c: Content, st: UserState, nav: NavHostController) {
    var count by rememberSaveable { mutableIntStateOf(10) }
    // Perf (v2.4): de-duplicating every past question (regex per question) ran on the main thread on first open.
    val sizes = androidx.compose.runtime.produceState(emptyMap<String, Int>(), c) { value = withContext(Dispatchers.Default) { poolSizes(c) } }.value
    val withQ = c.domainsFor(st.jobId).flatMap { it.subjects }.filter { (sizes[it.id] ?: 0) > 0 }
    // Wrong answers that still resolve to a question: ids of questions removed from the content (e.g. of a job
    // that was dropped) used to inflate the count while the review quiz showed fewer or none.
    val wrongCount = androidx.compose.runtime.produceState(0, c, st.wrongIds) { value = withContext(Dispatchers.Default) { c.questionsByIds(st.wrongIds).size } }.value
    ScreenList(
        title = "آزمون",
        subtitle = "تست تألیفی + اصل سؤالات ادوار • نمره با یک‌سوم منفی",
        header = {
            Spacer(Modifier.height(10.dp))
            WrapRow {
                listOf(5, 10, 20, 40).forEach { n ->
                    AppChip(selected = count == n, onClick = { count = n }, label = { Text("${n.fa()} سؤال") })
                }
            }
            Spacer(Modifier.height(8.dp))
            WrapRow {
                // Limited to the subjects of the user's job (the old "all" key mixed in every job's questions).
                Button(onClick = { nav.go(quizRoute("all:${st.jobId}", count)) }) {
                    Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("آزمون جامع از همه دروس رشته")
                }
                if (wrongCount > 0) OutlinedButton(onClick = { nav.go(quizRoute("wrong:all", 0)) }) {
                    Icon(Icons.Rounded.Replay, null, tint = red()); Spacer(Modifier.width(6.dp)); Text("سؤال‌های غلط من (${wrongCount.fa()})")
                }
            }
        },
    ) {
        if (c.past.isNotEmpty()) item {
            FancyCard(onClick = { nav.go("past") }, accent = MaterialTheme.colorScheme.tertiary) {
                Text("اصل سؤالات ادوار (دفترچه کامل)", fontWeight = FontWeight.Bold)
                Text("${c.past.count { c.pastFits(st.jobId, it) }.fa()} دفترچه مخصوص رشته تو", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { SectionTitle("تست هر درس (تألیفی + ادوار)") }
        // Lazy rows (v2.4.2): same look as the old AdaptiveGrid, but rows off screen are not composed.
        adaptiveGridItems(withQ.size, minCell = 250.dp, keyPrefix = "qg", hPad = if (ir.moalem28.app.ui.components.Compact.on) 6.dp else 16.dp, vPad = if (ir.moalem28.app.ui.components.Compact.on) 2.dp else 4.dp, spacing = if (ir.moalem28.app.ui.components.Compact.on) 4.dp else 10.dp, maxColumns = 3) { i ->
            val s = withQ[i]
            val last = st.quiz.firstOrNull { it.subjectId == s.id || it.subjectId.startsWith("sub:${s.id}|") }
            SubjectTile(
                title = s.title, color = subjectColor(s.id), icon = subjectIcon(s.id),
                line = "${(sizes[s.id] ?: 0).fa()} سؤال" + (last?.let { " • آخرین: ${it.percent.toInt().fa()}٪" } ?: ""),
                progress = last?.let { (it.percent / 100f).coerceIn(0f, 1f) },
                share = ir.moalem28.app.data.Sharing.of(c, s.id),
            ) { nav.go("quizset/${s.id}") }
        }
        if (st.quiz.isNotEmpty()) {
            item { SectionTitle("سابقه آزمون‌ها") }
            items(st.quiz.take(15)) { r ->
                val title = c.poolTitle(r.subjectId)
                val d = Instant.ofEpochMilli(r.time).atZone(ZoneId.systemDefault()).toLocalDate()
                val col = if (r.percent >= 50) green() else red()
                FancyCard(accent = col) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(title.fa(), fontWeight = FontWeight.Bold)
                            Text("${Jalali.format(d).fa()} • درست ${r.correct.fa()}، غلط ${r.wrong.fa()}، از ${r.total.fa()}", style = MaterialTheme.typography.labelMedium)
                        }
                        Text("${r.percent.toInt().fa()}٪", fontWeight = FontWeight.Black, color = col, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

/** Subject quiz builder: source, year range, order, count, wrong-answer review, per-lesson tests. */
@Composable
fun QuizSetupScreen(c: Content, st: UserState, vm: AppViewModel, sid: String, nav: NavHostController) {
    val s = c.subject(sid) ?: run { NotFoundScreen(nav, "این درس پیدا نشد"); return }
    val col = subjectColor(sid)
    val years = remember(sid) { c.pastYears(sid) }
    var src by rememberSaveable { mutableStateOf("all") }
    var y1 by rememberSaveable { mutableIntStateOf(0) }
    var y2 by rememberSaveable { mutableIntStateOf((years.size - 1).coerceAtLeast(0)) }
    var random by rememberSaveable { mutableStateOf(true) }
    var count by rememberSaveable { mutableIntStateOf(20) }
    val yFrom = years.getOrNull(y1) ?: 0
    val yTo = years.getOrNull(y2) ?: 9999
    // Perf (v2.4): pool counts are computed off the main thread (they scan every past question; the per-lesson
    // counts used to scan them once per lesson while the screen was opening).
    val nAuthored = remember(sid) { c.questions.count { it.subjectId == sid } }
    val nPast = androidx.compose.runtime.produceState(0, sid) { value = withContext(Dispatchers.Default) { c.subjectPool(sid, "past").size } }.value
    val pool = androidx.compose.runtime.produceState(0, sid, src, yFrom, yTo) { value = withContext(Dispatchers.Default) { c.subjectPool(sid, src, yFrom, yTo).size } }.value
    val wrongHere = androidx.compose.runtime.produceState(0, sid, st.wrongIds) { value = withContext(Dispatchers.Default) { c.questionsByIds(st.wrongIds).count { it.subjectId == sid } } }.value
    val lessons = androidx.compose.runtime.produceState(emptyList<Pair<IndexedValue<ir.moalem28.app.data.Lesson>, Int>>(), sid) {
        value = withContext(Dispatchers.Default) {
            val ls = c.notesFor(sid)?.lessons.orEmpty()
            val ids = ls.mapTo(HashSet()) { it.id }
            val counts = HashMap<String, Int>()
            c.questions.forEach { q -> if (q.lessonId in ids) counts[q.lessonId] = (counts[q.lessonId] ?: 0) + 1 }
            c.past.forEach { e -> e.questions.forEach { q -> if (q.answer >= 0 && q.lessonId in ids) counts[q.lessonId] = (counts[q.lessonId] ?: 0) + 1 } }
            ls.withIndex().map { it to (counts[it.value.id] ?: 0) }.filter { it.second > 0 }
        }
    }.value

    ScreenList(
        title = "تست ${s.title}", subtitle = "${(nAuthored + nPast).fa()} سؤال: ${nPast.fa()} از ادوار • ${nAuthored.fa()} تألیفی",
        onBack = { nav.popBackStack() }, tint = col, trailing = { IconBadge(subjectIcon(sid), col, 40.dp) },
    ) {
        if (nAuthored + nPast == 0) item { EmptyState(Icons.Rounded.Quiz, "هنوز سؤالی برای این درس نیست", "به‌زودی تست‌های تألیفی و ادوار اضافه می‌شود.", col) }
        item {
            FancyCard(accent = col) {
                Text("منبع سؤال‌ها", fontWeight = FontWeight.Bold)
                WrapRow(Modifier.padding(vertical = 6.dp)) {
                    listOf("all" to "همه (${(nAuthored + nPast).fa()})", "past" to "فقط ادوار (${nPast.fa()})", "authored" to "فقط تألیفی (${nAuthored.fa()})").forEach { (k, l) ->
                        AppChip(selected = src == k, onClick = { src = k }, color = col, label = { Text(l) })
                    }
                }
                if (years.size >= 2 && src != "authored") {
                    Spacer(Modifier.height(6.dp))
                    Text("سال‌های ادوار: از ${yFrom.fa()} تا ${yTo.fa()}", fontWeight = FontWeight.Bold)
                    RangeSlider(
                        value = y1.toFloat()..y2.toFloat(),
                        onValueChange = { r -> y1 = r.start.toInt().coerceIn(0, years.size - 1); y2 = r.endInclusive.toInt().coerceIn(y1, years.size - 1) },
                        valueRange = 0f..(years.size - 1).toFloat(),
                        steps = (years.size - 2).coerceAtLeast(0),
                    )
                    Text("سال‌های موجود: ${years.joinToString("، ").fa()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                Text("ترتیب", fontWeight = FontWeight.Bold)
                WrapRow(Modifier.padding(vertical = 6.dp)) {
                    AppChip(selected = random, onClick = { random = true }, color = col, label = { Text("تصادفی") })
                    AppChip(selected = !random, onClick = { random = false }, color = col, label = { Text("به ترتیب سال (جدید به قدیم)") })
                }
                Text("تعداد", fontWeight = FontWeight.Bold)
                WrapRow(Modifier.padding(vertical = 6.dp)) {
                    listOf(10, 20, 50, 0).forEach { n ->
                        AppChip(selected = count == n, onClick = { count = n }, color = col, label = { Text(if (n == 0) "همه (${pool.fa()})" else n.fa()) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                val take = if (count == 0) pool else minOf(count, pool)
                Button(
                    onClick = { nav.go(quizRoute(QuizFilter(sid, src, if (src == "authored") 0 else yFrom, if (src == "authored") 9999 else yTo, random).encode(), count)) },
                    enabled = pool > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = col, contentColor = ir.moalem28.app.ui.theme.readableOn(col)),
                    modifier = Modifier.fillMaxWidth(),
                ) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("شروع آزمون ${take.fa()} سؤالی") }
                if (pool == 0) Text("با این فیلترها سؤالی پیدا نشد.", color = red(), style = MaterialTheme.typography.labelMedium)
            }
        }
        item {
            FancyCard(accent = red(), onClick = if (wrongHere > 0) ({ nav.go(quizRoute("wrong:$sid", 0)) }) else null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = red())
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("سؤال‌های غلط من", fontWeight = FontWeight.Bold)
                        Text(if (wrongHere > 0) "${wrongHere.fa()} سؤال که آخرین بار غلط زدی؛ هر کدام را درست بزنی از این فهرست خارج می‌شود." else "فعلاً سؤال غلطی در این درس نداری.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (wrongHere > 0) Pill(wrongHere.fa(), red())
                }
            }
        }
        if (lessons.isNotEmpty()) {
            item { SectionTitle("تست هر فصل", color = col) }
            item {
                WrapRow(Modifier.padding(horizontal = 16.dp)) {
                    lessons.forEach { (il, n) ->
                        AppChip(selected = false, onClick = { nav.go(quizRoute("lesson:${il.value.id}", 0)) }, color = col, label = { Text("${(il.index + 1).fa()}. ${il.value.title.fa()} (${n.fa()})") })
                    }
                }
            }
        }
        item {
            Text(
                "سؤال‌های ادوار فقط آن‌هایی است که کلید دارند؛ کلیدها غیررسمی و احتمالی‌اند. سؤال‌های تکراری دفترچه‌ها یک بار آمده‌اند.",
                Modifier.padding(horizontal = 20.dp, vertical = 10.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun QuizRunScreen(c: Content, st: UserState, vm: AppViewModel, sid: String, n: Int, nav: NavHostController) {
    // The drawn (shuffled) question ids are saved, so rotation / process death keeps the same questions
    // in the same order; previously the pool was re-shuffled (and «غلط‌های من» shrank) while the saved
    // index stayed — wrong questions shown, answers lost, or IndexOutOfBounds.
    val ids: ArrayList<String> = rememberSaveable(sid, n) {
        val drawn = if (sid.startsWith("wrong:")) {
            val k = sid.removePrefix("wrong:")
            c.questionsByIds(st.wrongIds).filter { k == "all" || it.subjectId == k }.shuffled().let { if (n > 0) it.take(n) else it }
        } else c.pool(sid, n)
        ArrayList(drawn.map { it.id })
    }
    val pool: List<Question> = remember(ids) { c.questionsInOrder(ids) }
    val keyed = remember(pool) { pool.indices.filter { pool[it].answer >= 0 } }
    val denom = keyed.size.coerceAtLeast(1)
    var index by rememberSaveable(sid, n) { mutableIntStateOf(0) }
    val answers = rememberSaveable(sid, n, saver = AnswersSaver) { mutableStateMapOf<Int, Int>() } // index -> chosen (-1 = skipped)
    var finished by rememberSaveable(sid, n) { mutableStateOf(false) }
    val title = c.poolTitle(sid)
    val g = green(); val r = red()
    val tint = keySubject(c, sid)?.let { subjectColor(it) } ?: MaterialTheme.colorScheme.primary

    if (pool.isEmpty()) {
        ScreenList(title = title, subtitle = "", onBack = { nav.popBackStack() }, tint = tint) {
            item {
                if (sid.startsWith("wrong:")) EmptyState(Icons.Rounded.CheckCircle, "سؤال غلطی برای مرور نمانده. آفرین!", "هر سؤالی را که درست بزنی از این فهرست خارج می‌شود.", g)
                else EmptyState(Icons.Rounded.Quiz, "سؤالی برای این بخش نیست", "فیلترها را عوض کن یا درس دیگری را امتحان کن.", tint)
            }
        }
        return
    }

    if (finished) {
        val correct = keyed.count { answers[it] == pool[it].answer }
        val wrong = keyed.count { answers[it] != null && answers[it] != -1 && answers[it] != pool[it].answer }
        val percent = ((3f * correct - wrong) / (3f * denom) * 100f)
        val ringCol = when { percent >= 70 -> g; percent >= 40 -> MaterialTheme.colorScheme.primary; else -> r }
        ScreenList(
            title = "نتیجه $title", subtitle = "درصد با احتساب یک‌سوم نمره منفی", onBack = { nav.popBackStack() }, tint = tint,
            header = {
                Spacer(Modifier.height(12.dp))
                WrapRow(spacing = 16.dp) {
                    ProgressRing(percent.coerceAtLeast(0f) / 100f, color = ringCol) {
                        Text("${animatedInt(percent.toInt(), 1300).fa()}٪", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge, color = ringCol)
                    }
                    TrophyArt(84.dp)
                    Column {
                        Text("درست: ${correct.fa()}", color = g, fontWeight = FontWeight.Bold)
                        Text("غلط: ${wrong.fa()}", color = r, fontWeight = FontWeight.Bold)
                        Text("نزده: ${(keyed.size - correct - wrong).fa()}")
                        if (keyed.size < pool.size) Text("بدون کلید: ${(pool.size - keyed.size).fa()}")
                    }
                }
            },
        ) {
            item {
                WrapRow(Modifier.padding(16.dp), spacing = 10.dp) {
                    Button(onClick = { nav.popBackStack() }) { Text("بازگشت") }
                    if (wrong > 0) OutlinedButton(onClick = { nav.popBackStack(); nav.go(quizRoute("wrong:" + (pool.first().subjectId.takeIf { s -> pool.all { it.subjectId == s } } ?: "all"), 0)) }) {
                        Icon(Icons.Rounded.Replay, null); Spacer(Modifier.width(6.dp)); Text("مرور غلط‌ها")
                    }
                }
            }
            item { SectionTitle("مرور پاسخ‌ها") }
            items(pool.indices.toList()) { i ->
                val q = pool[i]
                val a = answers[i]
                FancyCard(accent = if (q.answer < 0 || a == null || a == -1) Color.Gray else if (a == q.answer) g else r) {
                    Text("${(i + 1).fa()}. ${q.q.fa()}", fontWeight = FontWeight.Bold)
                    if (q.img.isNotBlank()) { Spacer(Modifier.height(6.dp)); AssetImage(q.img, contentDescription = q.q) }
                    Spacer(Modifier.height(4.dp))
                    if (q.answer in q.options.indices) Text("پاسخ درست: ${q.options[q.answer].fa()}", color = g, fontWeight = FontWeight.Bold)
                    if (a != null && a != -1 && a != q.answer && a in q.options.indices) Text("پاسخ تو: ${q.options[a].fa()}", color = r)
                    if (q.explain.isNotBlank()) Bullet(q.explain.fa())
                }
            }
        }
        return
    }

    if (index !in pool.indices) index = index.coerceIn(0, pool.size - 1)
    val q = pool[index]
    val chosen = answers[index]
    val finish = finish@{
        if (finished) return@finish // a double tap on «پایان» saved the result twice
        val correct = keyed.count { answers[it] == pool[it].answer }
        val wrong = keyed.count { answers[it] != null && answers[it] != -1 && answers[it] != pool[it].answer }
        val percent = (3f * correct - wrong) / (3f * denom) * 100f
        vm.saveQuiz(QuizResult(sid, pool.size, correct, wrong, percent, System.currentTimeMillis()))
        finished = true
    }
    ScreenList(
        title = title,
        subtitle = "سؤال ${(index + 1).fa()} از ${pool.size.fa()}" + (if (q.isPast && q.year > 0) " • ادوار ${q.year.fa()}" else if (!q.isPast) " • تألیفی" else ""),
        onBack = { nav.popBackStack() },
        tint = tint,
        header = {
            Spacer(Modifier.height(10.dp))
            SmoothBar((index + 1f) / pool.size, color = tint)
        },
    ) {
        item {
            var drag by remember { mutableStateOf(0f) }
            AnimatedContent(
                targetState = index, label = "q",
                transitionSpec = {
                    if (Motion.reduce) fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                    else (slideInHorizontally(tween(340)) { w -> if (targetState > initialState) -w / 3 else w / 3 } + fadeIn(tween(260)) + scaleIn(tween(340), initialScale = 0.96f)) togetherWith
                        (slideOutHorizontally(tween(300)) { w -> if (targetState > initialState) w / 3 else -w / 3 } + fadeOut(tween(200)))
                },
                modifier = Modifier.pointerInput(pool.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = {
                            // RTL: drag right = next question, drag left = previous
                            if (drag > 120f && index < pool.size - 1) { if (answers[index] == null) answers[index] = -1; index++ }
                            else if (drag < -120f && index > 0) index--
                            drag = 0f
                        },
                    ) { _, dx -> drag += dx }
                },
            ) { i ->
                val qq = pool.getOrNull(i) ?: return@AnimatedContent
                Column {
                    if (qq.pimg.isNotBlank()) Collapsible("متن یا راهنمای این سؤال", initiallyOpen = true) { AssetImage(qq.pimg, contentDescription = "متن یا راهنمای سؤال") { Text("تصویر متن این سؤال در دسترس نیست.", style = MaterialTheme.typography.bodySmall) } }
                    if (qq.img.isNotBlank()) FancyCard {
                        // If the picture is missing from the APK, fall back to the question text instead of a blank card.
                        AssetImage(qq.img, contentDescription = qq.q) {
                            Text(qq.q.fa(), style = MaterialTheme.typography.titleMedium)
                            Text("(تصویر این سؤال در دسترس نیست)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else FancyCard(accent = tint) { Text(qq.q.fa(), style = MaterialTheme.typography.titleMedium, lineHeight = MaterialTheme.typography.titleMedium.lineHeight * 1.2f) }
                    qq.options.forEachIndexed { oi, opt ->
                        StaggerIndex(oi + 1) { Box(Modifier.staggerIn()) { OptionRow(oi, opt, answers[i], qq.answer, g, r, tint) {
                            answers[i] = oi
                            if (qq.answer >= 0) vm.recordAnswer(qq.id, oi == qq.answer)
                        } } }
                    }
                }
            }
        }
        item {
            AnimatedVisibility(
                chosen != null && chosen != -1,
                enter = if (Motion.reduce) fadeIn(tween(100)) else scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = fadeOut(tween(Motion.ms(150))),
            ) {
                val ok = chosen == q.answer
                val col = if (q.answer < 0) Color.Gray else if (ok) g else r
                // Correct: the check pops in with a bounce and a half-turn. Wrong: the cross wobbles.
                val pop = remember(index) { Animatable(if (Motion.reduce) 1f else 0f) }
                val wob = remember(index) { Animatable(0f) }
                LaunchedEffect(index, chosen) {
                    if (Motion.reduce) return@LaunchedEffect
                    if (ok) pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 400f))
                    else { pop.snapTo(1f); for (x in listOf(-18f, 15f, -10f, 6f, 0f)) wob.animateTo(x, tween(60)) }
                }
                FancyCard(accent = col) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (q.answer < 0) Icons.Rounded.History else if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = col,
                            modifier = Modifier.size(28.dp).graphicsLayer {
                                val p = pop.value
                                scaleX = p; scaleY = p
                                rotationZ = if (ok) (1f - p) * -180f else wob.value
                            },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (q.answer < 0) "برای این سؤال کلید در دسترس نیست." else if (ok) "آفرین! درست بود." else "نادرست — پاسخ درست سبز شده.", fontWeight = FontWeight.Black, color = col)
                    }
                    if (q.explain.isNotBlank()) Bullet(q.explain.fa(), col)
                }
            }
        }
        item {
            WrapRow(Modifier.padding(16.dp), spacing = 10.dp) {
                if (index > 0) OutlinedButton(onClick = { index-- }) { Text("قبلی") }
                if (chosen == null) OutlinedButton(onClick = { answers[index] = -1; if (index < pool.size - 1) index++ else finish() }) { Text("رد کردن (بدون نمره منفی)") }
                Button(onClick = { if (index < pool.size - 1) index++ else finish() }, enabled = chosen != null) {
                    Text(if (index < pool.size - 1) "سؤال بعد" else "پایان و نمره")
                }
                if (index < pool.size - 1 && answers.isNotEmpty()) TextButton(onClick = finish) { Text("پایان زودتر") }
            }
        }
    }
}

/** An answer option with animated colour feedback: correct pops, wrong shakes. */
/** Saves the answer map (question index → chosen option) as a flat int list. */
private val AnswersSaver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateMap<Int, Int>, Int>(
    save = { m -> m.entries.flatMap { listOf(it.key, it.value) } },
    restore = { l -> mutableStateMapOf<Int, Int>().apply { l.chunked(2).forEach { if (it.size == 2) put(it[0], it[1]) } } },
)

@Composable
private fun OptionRow(oi: Int, text: String, sel: Int?, answer: Int, g: Color, r: Color, tint: Color, onPick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val revealed = sel != null && sel != -1
    val isRight = revealed && oi == answer
    val isWrong = revealed && oi == sel && oi != answer
    val bg by animateColorAsState(
        when { isRight -> g.copy(alpha = if (cs.isDark) 0.28f else 0.18f); isWrong -> r.copy(alpha = if (cs.isDark) 0.28f else 0.16f); else -> cs.surfaceContainerLow },
        tween(300), label = "obg",
    )
    val bd by animateColorAsState(when { isRight -> g; isWrong -> r; else -> cs.outline.copy(alpha = 0.45f) }, tween(300), label = "obd")
    val scale = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(isRight, isWrong) {
        if (isRight && !Motion.reduce) { scale.animateTo(1.04f, tween(120)); scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
        if (isWrong && !Motion.reduce) { for (x in listOf(14f, -12f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(45)) }
    }
    val badge = when { isRight -> g; isWrong -> r; else -> tint }
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 5.dp).fillMaxWidth()
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value; translationX = shake.value * density }
            .clip(RoundedCornerShape(14.dp))
            .background(bg).border(if (revealed && (isRight || isWrong)) 2.dp else 1.dp, bd, RoundedCornerShape(14.dp))
            .clickable(enabled = !revealed, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onPick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(badge.copy(alpha = if (revealed && (isRight || isWrong)) 1f else 0.14f)), contentAlignment = Alignment.Center) {
            when {
                isRight -> Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(20.dp))
                isWrong -> Icon(Icons.Rounded.Cancel, null, tint = Color.White, modifier = Modifier.size(20.dp))
                else -> Text((oi + 1).fa(), fontWeight = FontWeight.Bold, color = badge)
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(text.fa(), Modifier.weight(1f))
    }
}

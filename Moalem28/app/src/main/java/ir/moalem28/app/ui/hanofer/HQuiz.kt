package ir.moalem28.app.ui.hanofer

import ir.moalem28.app.ui.components.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.Question
import ir.moalem28.app.data.QuizResult
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.AssetImage
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.stripInline
import ir.moalem28.app.ui.components.subjectIcon
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.screens.keySubject
import ir.moalem28.app.ui.screens.poolSizes
import ir.moalem28.app.ui.screens.quizRoute
import java.time.Instant
import java.time.ZoneId

// ---------------------------------------------------------------- quiz home

@Composable
fun HQuizHome(c: Content, st: UserState, nav: NavHostController) {
    val h = H.c
    var count by rememberSaveable { mutableIntStateOf(10) }
    val sizes = produceState(emptyMap<String, Int>(), c) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { poolSizes(c) } }.value
    val withQ = c.domainsFor(st.jobId).flatMap { it.subjects }.filter { (sizes[it.id] ?: 0) > 0 }
    val wrongCount = produceState(0, c, st.wrongIds) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.questionsByIds(st.wrongIds).size } }.value
    HScreen(title = "آزمون", subtitle = "نمره با یک‌سوم منفی", header = {
        Text("تعداد سؤال", style = H.t.label, color = h.ink)
        Spacer(Modifier.height(3.dp))
        HSegments(listOf(5, 10, 20, 40).map { "${it.fa()}" }, listOf(5, 10, 20, 40).indexOf(count), h.accent) { count = listOf(5, 10, 20, 40)[it] }
        Spacer(Modifier.height(5.dp))
        HButton("آزمون جامع (${count.fa()} سؤال)", h.accent, icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth()) { nav.go(quizRoute("all:${st.jobId}", count)) }
        if (wrongCount > 0) {
            Spacer(Modifier.height(4.dp))
            HButton("سؤال‌های غلط من (${wrongCount.fa()})", h.bad, filled = false, icon = Icons.Rounded.Replay, modifier = Modifier.fillMaxWidth()) { nav.go(quizRoute("wrong:all", 0)) }
        }
    }) {
        if (c.past.isNotEmpty()) item(key = "past") {
            HRow("اصل سؤالات ادوار", h.band(5), onClick = { nav.go("past") }, icon = AppIcons.Past, sub = "${c.past.count { c.pastFits(st.jobId, it) }.fa()} دفترچه مخصوص رشته تو")
        }
        item(key = "sec") { HSection("تست هر درس", h.ink) }
        items(withQ, key = { "q_${it.id}" }) { s ->
            val last = st.quiz.firstOrNull { it.subjectId == s.id || it.subjectId.startsWith("sub:${s.id}|") }
            HRow(
                s.title, subjectBand(s.id), onClick = { nav.go("quizset/${s.id}") }, icon = subjectIcon(s.id),
                sub = "${(sizes[s.id] ?: 0).fa()} سؤال" + (last?.let { " • آخرین: ${it.percent.toInt().fa()}٪" } ?: ""),
                progress = last?.let { (it.percent / 100f).coerceIn(0f, 1f) },
            )
        }
        if (st.quiz.isNotEmpty()) {
            item(key = "hist") { HSection("سابقه آزمون‌ها", h.ink) }
            items(st.quiz.take(15).withIndex().toList(), key = { "r_${it.index}" }) { (_, r) ->
                val d = Instant.ofEpochMilli(r.time).atZone(ZoneId.systemDefault()).toLocalDate()
                HRow(c.poolTitle(r.subjectId), if (r.percent >= 50) h.ok else h.bad, onClick = null,
                    sub = "${Jalali.format(d)} • درست ${r.correct.fa()}، غلط ${r.wrong.fa()}، از ${r.total.fa()}", trailing = "${r.percent.toInt().fa()}٪")
            }
        }
    }
}

// ---------------------------------------------------------------- quiz run

private val HAnswersSaver = androidx.compose.runtime.saveable.listSaver<androidx.compose.runtime.snapshots.SnapshotStateMap<Int, Int>, Int>(
    save = { m -> m.entries.flatMap { listOf(it.key, it.value) } },
    restore = { l -> mutableStateMapOf<Int, Int>().apply { l.chunked(2).forEach { if (it.size == 2) put(it[0], it[1]) } } },
)

/**
 * A quiz in the layer: question card, numbered options (keys ۱–۴ answer), a solid green / red verdict band,
 * then «سؤال بعد». Same scoring and saved state as the regular quiz.
 */
@Composable
fun HQuizRun(c: Content, st: UserState, vm: AppViewModel, sid: String, n: Int, nav: NavHostController) {
    val h = H.c; val t = H.t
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
    val answers = rememberSaveable(sid, n, saver = HAnswersSaver) { mutableStateMapOf<Int, Int>() }
    var finished by rememberSaveable(sid, n) { mutableStateOf(false) }
    val title = c.poolTitle(sid)
    val band = keySubject(c, sid)?.let { subjectBand(it) } ?: h.accent

    if (pool.isEmpty()) {
        HScreen(title = title, band = band, onBack = { nav.popBackStack() }) {
            item { HNote(if (sid.startsWith("wrong:")) "سؤال غلطی برای مرور نمانده. آفرین!" else "سؤالی برای این بخش نیست؛ درس دیگری را امتحان کن.") }
        }
        return
    }
    val score = {
        val correct = keyed.count { answers[it] == pool[it].answer }
        val wrong = keyed.count { answers[it] != null && answers[it] != -1 && answers[it] != pool[it].answer }
        Triple(correct, wrong, (3f * correct - wrong) / (3f * denom) * 100f)
    }
    if (finished) {
        val (correct, wrong, percent) = score()
        val col = if (percent >= 50) h.ok else h.bad
        HScreen(title = "نتیجه $title", subtitle = "با احتساب یک‌سوم نمره منفی", band = band, onBack = { nav.popBackStack() }, header = {
            Column(Modifier.fillMaxWidth().clip(HShape).background(col).padding(8.dp)) {
                Text("${percent.toInt().fa()}٪", style = t.big, color = h.onOkBad)
                Text("درست ${correct.fa()} • غلط ${wrong.fa()} • نزده ${(keyed.size - correct - wrong).fa()}", style = t.bodyBold, color = h.onOkBad)
                if (keyed.size < pool.size) Text("بدون کلید: ${(pool.size - keyed.size).fa()}", style = t.small, color = h.onOkBad)
            }
            Spacer(Modifier.height(5.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HButton("بازگشت", band, modifier = Modifier.weight(1f)) { nav.popBackStack() }
                if (wrong > 0) HButton("مرور غلط‌ها", h.bad, filled = false, modifier = Modifier.weight(1f)) {
                    nav.popBackStack(); nav.go(quizRoute("wrong:" + (pool.first().subjectId.takeIf { s -> pool.all { it.subjectId == s } } ?: "all"), 0))
                }
            }
        }) {
            item(key = "rv") { HSection("مرور پاسخ‌ها", h.ink) }
            items(pool.indices.toList(), key = { "rv$it" }) { i ->
                val q = pool[i]; val a = answers[i]
                val frame = if (q.answer < 0 || a == null || a == -1) h.line else if (a == q.answer) h.ok else h.bad
                HFrame(Modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), onClick = null, frame = frame, frameWidth = 2.dp) { f ->
                    val ink = if (f) h.onMark else h.ink
                    Text("${(i + 1).fa()}. ${q.q.fa()}", style = t.bodyBold, color = ink)
                    if (q.img.isNotBlank()) AssetImage(q.img, contentDescription = q.q)
                    if (q.answer in q.options.indices) Text("پاسخ درست: ${q.options[q.answer].fa()}", style = t.small, color = if (f) h.onMark else h.textFor(h.ok).let { if (h.dark) Color(0xFF7DD87F) else it })
                    if (a != null && a != -1 && a != q.answer && a in q.options.indices) Text("پاسخ تو: ${q.options[a].fa()}", style = t.small, color = if (f) h.onMark else if (h.dark) Color(0xFFFF8A80) else h.bad)
                    if (q.explain.isNotBlank()) Text(stripInline(q.explain).fa(), style = t.small, color = if (f) h.onMark else h.ink2)
                }
            }
        }
        return
    }
    if (index !in pool.indices) index = index.coerceIn(0, pool.size - 1)
    val q = pool[index]
    val chosen = answers[index]
    val finish = finish@{
        if (finished) return@finish
        val (correct, wrong, percent) = score()
        vm.saveQuiz(QuizResult(sid, pool.size, correct, wrong, percent, System.currentTimeMillis()))
        finished = true
    }
    val pick: (Int) -> Unit = { oi ->
        if (answers[index] == null || answers[index] == -1) {
            answers[index] = oi
            if (q.answer >= 0) vm.recordAnswer(q.id, oi == q.answer)
        }
    }
    // Keypad: keys ۱–۴ answer the current question.
    val pickNow = rememberUpdatedState(pick)
    val optCount = rememberUpdatedState(q.options.size)
    DisposableEffect(Unit) {
        val d: (Int) -> Boolean = { i -> if (i < optCount.value) { pickNow.value(i); true } else false }
        HKeys.digit = d
        onDispose { if (HKeys.digit === d) HKeys.digit = null }
    }
    HScreen(
        title = title,
        subtitle = "سؤال ${(index + 1).fa()} از ${pool.size.fa()}" + (if (q.isPast && q.year > 0) " • ادوار ${q.year.fa()}" else if (!q.isPast) " • تألیفی" else ""),
        band = band, onBack = { nav.popBackStack() },
    ) {
        item(key = "prog") { HProgress((index + 1f) / pool.size, band, Modifier.padding(horizontal = HPadH, vertical = 2.dp)) }
        item(key = "q$index") {
            Column(Modifier.padding(horizontal = HPadH, vertical = 4.dp).fillMaxWidth().clip(HShape).border(2.dp, band, HShape).padding(horizontal = 8.dp, vertical = 6.dp)) {
                if (q.pimg.isNotBlank()) AssetImage(q.pimg, contentDescription = "متن یا راهنمای سؤال")
                if (q.img.isNotBlank()) AssetImage(q.img, contentDescription = q.q) { Text(q.q.fa(), style = t.bodyBold, color = h.ink) }
                else Text(q.q.fa(), style = t.bodyBold, color = h.ink)
            }
        }
        items(q.options.size, key = { "o${index}_$it" }) { oi -> HOption(oi, q.options[oi], chosen, q.answer, band) { pick(oi) } }
        if (chosen != null && chosen != -1) item(key = "v$index") {
            val ok = chosen == q.answer
            val col = if (q.answer < 0) h.line else if (ok) h.ok else h.bad
            Column(Modifier.padding(horizontal = HPadH, vertical = 4.dp).fillMaxWidth().clip(HShape).border(2.dp, col, HShape)) {
                Row(Modifier.fillMaxWidth().background(col).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (q.answer < 0) Icons.Rounded.History else if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel, null, tint = h.onOkBad, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (q.answer < 0) "کلید این سؤال در دسترس نیست" else if (ok) "آفرین! درست بود" else "نادرست؛ پاسخ درست سبز شد", style = t.bodyBold, color = h.onOkBad)
                }
                if (q.explain.isNotBlank()) Text(stripInline(q.explain).fa(), Modifier.padding(horizontal = 8.dp, vertical = 5.dp), style = t.small, color = h.ink)
            }
        }
        item(key = "btn") {
            Column(Modifier.padding(horizontal = HPadH, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (index > 0) HButton("قبلی", band, filled = false, modifier = Modifier.weight(1f)) { index-- }
                    if (chosen == null) HButton("رد کردن", band, filled = false, modifier = Modifier.weight(1f)) { answers[index] = -1; if (index < pool.size - 1) index++ else finish() }
                    HButton(if (index < pool.size - 1) "سؤال بعد" else "پایان و نمره", band, modifier = Modifier.weight(1f), enabled = chosen != null) { if (index < pool.size - 1) index++ else finish() }
                }
                if (index < pool.size - 1 && answers.isNotEmpty()) HButton("پایان زودتر و نمره", band, filled = false, modifier = Modifier.fillMaxWidth()) { finish() }
                Text("کلیدهای ۱ تا ۴ گزینه را انتخاب می‌کنند.", style = H.t.small, color = h.ink2)
            }
        }
    }
}

/** One option: number square + text. After answering, the right one turns solid green, a wrong pick solid red. */
@Composable
private fun HOption(oi: Int, text: String, sel: Int?, answer: Int, band: Color, onPick: () -> Unit) {
    val h = H.c; val t = H.t
    val revealed = sel != null && sel != -1
    val right = revealed && oi == answer
    val wrong = revealed && oi == sel && oi != answer
    val fill = when { right -> h.ok; wrong -> h.bad; else -> h.card }
    HFrame(
        Modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), onClick = if (revealed) null else onPick,
        frame = when { right -> h.ok; wrong -> h.bad; else -> band }, bg = fill, frameWidth = 2.dp, role = Role.RadioButton,
    ) { f ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            when {
                right -> Icon(Icons.Rounded.CheckCircle, "درست", tint = h.onOkBad, modifier = Modifier.size(24.dp))
                wrong -> Icon(Icons.Rounded.Cancel, "نادرست", tint = h.onOkBad, modifier = Modifier.size(24.dp))
                else -> HSquare(band, text = (oi + 1).toString(), size = 26.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(text.fa(), Modifier.weight(1f), style = t.body, color = if (f) h.onMark else if (right || wrong) h.onOkBad else h.ink)
        }
    }
}

// ---------------------------------------------------------------- flashcards

/** Flashcards: solid subject-colour front, framed back; OK / «برگردان» flips. */
@Composable
fun HFlash(c: Content, id: String, nav: NavHostController) {
    val h = H.c; val t = H.t
    val s = c.subject(id)
    if (s == null) { HScreen(title = "فلش‌کارت", onBack = { nav.popBackStack() }) { item { HNote("این درس پیدا نشد") } }; return }
    val seed = rememberSaveable(id) { kotlin.random.Random.nextLong() }
    val cards = remember(id, seed) { s.topics.flatMap { tp -> tp.points.map { tp.title to it } }.shuffled(kotlin.random.Random(seed)) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var flipped by rememberSaveable(index) { mutableStateOf(false) }
    val band = subjectBand(id)
    HScreen(title = "فلش‌کارت", subtitle = s.title, band = band, onBack = { nav.popBackStack() }) {
        if (cards.isEmpty()) { item { HNote("برای این درس کارتی نیست.") }; return@HScreen }
        item(key = "card") {
            val (front, back) = cards[index % cards.size]
            HFrame(
                Modifier.padding(horizontal = HPadH, vertical = 4.dp).fillMaxWidth().heightIn(min = 150.dp), onClick = { flipped = !flipped },
                frame = band, bg = if (flipped) h.card else band, frameWidth = 2.dp, padding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                label = if (flipped) "پشت کارت" else "روی کارت",
            ) { f ->
                Text(if (flipped) "پاسخ" else "سؤال", style = t.label, color = if (f) h.onMark else if (flipped) h.textFor(band) else h.onBand)
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().heightIn(max = 170.dp).verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                    Text(
                        (if (flipped) stripInline(back) else stripInline(front)).fa(), Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                        style = if (flipped) t.body else t.title.copy(fontSize = t.title.fontSize * 1.15f, lineHeight = t.title.lineHeight * 1.15f),
                        color = if (f) h.onMark else if (flipped) h.ink else h.onBand,
                    )
                }
            }
        }
        item(key = "ctl") {
            Column(Modifier.padding(horizontal = HPadH, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("کارت ${(index % cards.size + 1).fa()} از ${cards.size.fa()}", Modifier.fillMaxWidth(), style = t.bodyBold, color = h.ink, textAlign = TextAlign.Center)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HButton("قبلی", band, filled = false, modifier = Modifier.weight(1f)) { index = (index - 1 + cards.size) % cards.size }
                    HButton("برگردان", band, filled = false, modifier = Modifier.weight(1f)) { flipped = !flipped }
                    HButton("بعدی", band, modifier = Modifier.weight(1f)) { index = (index + 1) % cards.size }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- past exams

@Composable
fun HPastHome(c: Content, st: UserState, nav: NavHostController) {
    val h = H.c
    val mine = c.past.filter { c.pastFits(st.jobId, it) }
    val groups = mine.map { it.group.ifBlank { it.exam } }.distinct()
    var selSaved by rememberSaveable { mutableStateOf("") }
    val sel = selSaved.takeIf { it in groups } ?: ""
    val keyed = mine.sumOf { e -> e.questions.count { it.answer >= 0 } }
    HScreen(title = "اصل سؤالات ادوار", subtitle = "${mine.size.fa()} دفترچه • ${mine.sumOf { it.questions.size }.fa()} سؤال", band = h.band(5), onBack = { nav.popBackStack() }, header = {
        if (keyed > 0) HButton("آزمون ترکیبی ۳۰ سؤالی", h.band(5), icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth()) { nav.go(quizRoute("pastall:${st.jobId}", 30)) }
        if (groups.size > 1) {
            Spacer(Modifier.height(4.dp))
            ir.moalem28.app.ui.components.WrapRow(Modifier.fillMaxWidth(), spacing = 4.dp) {
                HChip("همه", sel == "", h.band(5)) { selSaved = "" }
                groups.forEach { g -> HChip(g, sel == g, h.band(5)) { selSaved = g } }
            }
        }
        Text("کلیدها غیررسمی و احتمالی‌اند.", style = H.t.small, color = h.ink2)
    }) {
        if (mine.isEmpty()) item { HNote("برای رشته تو هنوز دفترچه‌ای نیست.") }
        val list = mine.filter { sel == "" || it.group.ifBlank { it.exam } == sel }
        items(list, key = { it.id }) { e ->
            val k = e.questions.count { it.answer >= 0 }
            HRow("${e.exam} — ${e.year}", h.band(list.indexOf(e)), onClick = { nav.go("past/${e.id}") }, icon = AppIcons.Past,
                sub = "${e.questions.size.fa()} سؤال • ${k.fa()} با کلید" + if (e.organizer.isNotBlank()) " • ${e.organizer}" else "")
        }
    }
}

@Composable
fun HPastExam(c: Content, id: String, nav: NavHostController) {
    val h = H.c
    val e = c.pastExam(id)
    if (e == null) { HScreen(title = "ادوار", onBack = { nav.popBackStack() }) { item { HNote("این دفترچه پیدا نشد") } }; return }
    val bySub = remember(e) { e.questions.groupBy { it.subjectId }.entries.toList() }
    HScreen(title = "${e.exam} ${e.year}", subtitle = "${e.questions.size.fa()} سؤال" + if (e.organizer.isNotBlank()) " • ${e.organizer}" else "", band = h.band(5), onBack = { nav.popBackStack() }, header = {
        HButton("شبیه‌ساز کل دفترچه", h.band(5), icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth()) { nav.go(quizRoute("past:${e.id}", e.questions.size)) }
    }) {
        item(key = "sec") { HSection("تمرین درس‌به‌درس", h.ink) }
        items(bySub, key = { it.key.ifBlank { "_" } }) { (sid, qs) ->
            val known = c.subject(sid) != null
            HRow(
                (c.subject(sid)?.title ?: qs.first().section.ifBlank { "سایر" }), if (known) subjectBand(sid) else h.accent,
                onClick = { nav.go(quizRoute("pastsec:${e.id}|$sid", qs.size)) }, icon = subjectIcon(sid),
                sub = "${qs.size.fa()} سؤال" + (c.domainOf(sid)?.title?.let { " • $it" } ?: ""),
            )
        }
    }
}

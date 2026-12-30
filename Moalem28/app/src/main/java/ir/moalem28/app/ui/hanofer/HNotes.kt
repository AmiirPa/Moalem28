package ir.moalem28.app.ui.hanofer

import ir.moalem28.app.ui.components.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import kotlinx.coroutines.ensureActive
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.ContentRepo
import ir.moalem28.app.data.Lesson
import ir.moalem28.app.data.MindNode
import ir.moalem28.app.data.Mnemonic
import ir.moalem28.app.data.UserState
import ir.moalem28.app.data.normFa
import ir.moalem28.app.ui.components.InlineMarks
import ir.moalem28.app.ui.components.MindMapView
import ir.moalem28.app.ui.components.RegisterKeyScroll
import ir.moalem28.app.ui.components.dpadBlock
import ir.moalem28.app.ui.components.dpadExitField
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.stripInline
import ir.moalem28.app.ui.components.styledInline
import ir.moalem28.app.ui.components.subjectIcon
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.screens.LessonBlocks
import ir.moalem28.app.ui.screens.MdBlock
import ir.moalem28.app.ui.screens.parseCode
import ir.moalem28.app.ui.screens.CodeGroup
import ir.moalem28.app.ui.screens.groupCodes
import ir.moalem28.app.ui.components.mindNumber
import ir.moalem28.app.ui.screens.quizRoute
import ir.moalem28.app.ui.theme.LocalReadPrefs

// ---------------------------------------------------------------- inline marks

/**
 * Lesson inline markup in the layer: **x** bold in the subject's text colour (no tinted background), ==x== solid
 * yellow with ink text (when «هایلایت» is on), __x__ underlined.
 */
@Composable
fun hMarks(textColor: Color): InlineMarks {
    val h = H.c
    val pr = LocalReadPrefs.current
    return remember(textColor, h, pr.highlight, pr.underline) {
        val bold = SpanStyle(fontWeight = FontWeight.Bold, color = textColor)
        InlineMarks(
            bold = bold,
            highlight = if (pr.highlight) SpanStyle(fontWeight = FontWeight.Bold, background = h.mark, color = h.onMark) else bold,
            underline = SpanStyle(fontWeight = FontWeight.Bold, textDecoration = if (pr.underline) TextDecoration.Underline else null),
        )
    }
}

fun hInline(text: String, marks: InlineMarks): AnnotatedString =
    styledInline(text.replace("<br>", "\n").replace("<br/>", "\n").fa(), marks)

private fun plainCell(s: String) = stripInline(s).replace("<br>", " ").replace("<br/>", " ").fa()

// ---------------------------------------------------------------- notes home

private data class HHit(val subjectId: String, val subject: String, val index: Int, val title: String, val snippet: String, val inTitle: Boolean)

private suspend fun hSearch(c: Content, q: String): List<HHit> {
    val out = ArrayList<HHit>()
    for (n in c.notes) {
        val subj = c.subject(n.subjectId)?.title ?: n.title
        n.lessons.forEachIndexed { i, l ->
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            val inTitle = normFa(l.title).lowercase().contains(q)
            val body = l.searchText // normFa(body).lowercase(), cached per lesson
            val at = body.indexOf(q)
            if (inTitle || at >= 0) {
                val snippet = if (at < 0) "" else {
                    val a = (at - 40).coerceAtLeast(0); val b = (at + q.length + 60).coerceAtMost(body.length)
                    (if (a > 0) "…" else "") + body.substring(a, b).replace("==", " ").replace(Regex("[#*_>|`]+"), " ").replace(Regex("\\s+"), " ").trim() + (if (b < body.length) "…" else "")
                }
                out += HHit(n.subjectId, subj, i, l.title, snippet, inTitle)
            }
        }
    }
    return out.sortedByDescending { it.inTitle }.take(40)
}


/** All subjects with notes: search, then one column of subject rows per domain. */
@Composable
fun HNotesHome(c: Content, st: UserState, nav: NavHostController) {
    val h = H.c; val t = H.t
    var query by rememberSaveable { mutableStateOf("") }
    val q = normFa(query).lowercase()
    val hits by produceState<List<HHit>?>(null, q, c) {
        if (q.length < 2) { value = null; return@produceState }
        kotlinx.coroutines.delay(300)
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { hSearch(c, q) }
    }
    // Perf (v2.5.2): each row's counts are worked out once per content / job / reading progress, not per row
    // composition while the list scrolls (the read count scanned every lesson of the subject).
    val rows = remember(c, st.jobId, st.planDone) {
        c.domainsFor(st.jobId).map { d ->
            d to d.subjects.mapNotNull { s ->
                val n = c.notesFor(s.id) ?: return@mapNotNull null
                val read = n.lessons.count { it.id in st.planDone }
                val codes = n.lessons.sumOf { it.codes.size }
                Triple(
                    s,
                    "${n.lessons.size.fa()} فصل" + (if (codes > 0) " • ${codes.fa()} کدینگ" else "") + if (read > 0) " • ${read.fa()} خوانده" else "",
                    if (n.lessons.isEmpty()) 0f else read.toFloat() / n.lessons.size,
                )
            }
        }
    }
    HScreen(
        title = "درسنامه‌ها", subtitle = "${c.notes.size.fa()} درس • ${c.notes.sumOf { it.lessons.size }.fa()} فصل",
        header = {
            if (c.notes.isNotEmpty()) HSearchField(query, { query = it }, "جست‌وجو در درسنامه‌ها")
        },
    ) {
        if (q.length >= 2) {
            val hs = hits
            when {
                hs == null -> item(key = "s_wait") { HNote("در حال جست‌وجو…") }
                hs.isEmpty() -> item(key = "s_none") { HNote("چیزی پیدا نشد؛ کلمه دیگری را امتحان کن.") }
                else -> {
                    item(key = "s_head") { HSection("${hs.size.fa()} نتیجه") }
                    items(hs, key = { "s_${it.subjectId}_${it.index}" }) { hit ->
                        HRow(hit.title, subjectBand(hit.subjectId), onClick = { nav.go("lesson/${hit.subjectId}/${hit.index}") }, sub = hit.subject + if (hit.snippet.isNotBlank()) " — " + hit.snippet else "")
                    }
                }
            }
            return@HScreen
        }
        if (c.notes.isEmpty()) {
            item { HNote(if (!ContentRepo.fullLoaded.value) "در حال بارگذاری درسنامه‌ها…" else "درسنامه‌ای بارگذاری نشده است.") }
            return@HScreen
        }
        rows.forEach { (d, subs) ->
            if (subs.isEmpty()) return@forEach
            val head = when (d.id) { "general" -> "عمومی (همه رشته‌ها)"; "shared" -> "تخصصی مشترک"; else -> "تخصصی ${c.job(st.jobId)?.title ?: ""}" }
            item(key = "h_${d.id}") { HSection(head, h.ink) }
            items(subs, key = { "s_${d.id}_${it.first.id}" }, contentType = { "hsubject" }) { (s, sub, progress) ->
                HRow(
                    s.title, subjectBand(s.id), onClick = remember(s.id) { { nav.go("notes/${s.id}") } }, icon = subjectIcon(s.id),
                    sub = sub, progress = progress,
                )
            }
        }
    }
}


/** Lessons of one subject: two action buttons, then one row per lesson. */
@Composable
fun HNotesSubject(c: Content, st: UserState, id: String, nav: NavHostController) {
    val h = H.c
    val n = c.notesFor(id)
    val title = c.subject(id)?.title ?: n?.title ?: ""
    val band = subjectBand(id)
    val pool = produceState(0, id) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.subjectPoolSize(id) } }.value
    val codes = remember(n) { n?.lessons?.sumOf { it.codes.size } ?: 0 }
    HScreen(title = "درسنامه $title", subtitle = n?.let { "${it.lessons.size.fa()} فصل" } ?: "", band = band, onBack = { nav.popBackStack() },
        header = {
            Column(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (pool > 0) HButton("تست این درس (${pool.fa()} سؤال)", band, icon = AppIcons.Test, modifier = Modifier.fillMaxWidth()) { nav.go("quizset/$id") }
                if (codes > 0) HButton("همه کدینگ‌ها (${codes.fa()})", band, filled = false, icon = AppIcons.TabCodes, modifier = Modifier.fillMaxWidth()) { nav.go("codes/$id") }
            }
        }) {
        if (n == null) { item { HNote(if (!ContentRepo.fullLoaded.value) "در حال بارگذاری درسنامه‌ها…" else "برای این درس هنوز درسنامه نیست.") }; return@HScreen }
        items(n.lessons.size, key = { "${it}:${n.lessons[it].id}" }) { i ->
            val l = n.lessons[i]
            val done = l.id in st.planDone
            val tags = listOfNotNull(if (l.codes.isNotEmpty()) "${l.codes.size.fa()} کدینگ" else null, if (l.hasMindmap) "نقشه ذهنی" else null, if (done) "خوانده شد ✓" else null)
            HRow(l.title, if (done) h.ok else band, onClick = { nav.go("lesson/$id/$i") }, number = if (done) null else (i + 1).toString(), icon = if (done) Icons.Rounded.CheckCircle else null, sub = tags.joinToString(" • "))
        }
    }
}

// ---------------------------------------------------------------- lesson reader

private val ModeLabels = listOf("درسنامه", "کدینگ", "نقشه ذهنی")

/**
 * Lesson reader: solid subject-coloured bar (title on two lines), درسنامه / کدینگ / نقشه ذهنی, and the chosen view.
 * No pager (a keypad cannot swipe and the pager composed three pages at once); «فصل قبل / بعد» buttons instead.
 */
@Composable
fun HLesson(c: Content, st: UserState, vm: AppViewModel, id: String, idx: Int, initialMode: Int, nav: NavHostController) {
    val h = H.c
    val n = c.notesFor(id)
    if (n == null || n.lessons.isEmpty()) {
        HScreen(title = c.subject(id)?.title ?: "درسنامه", onBack = { nav.popBackStack() }) {
            item { HNote(if (!ContentRepo.fullLoaded.value) "در حال بارگذاری درسنامه‌ها…" else "این درسنامه پیدا نشد") }
        }
        return
    }
    var page by rememberSaveable(id, idx) { mutableIntStateOf(idx.coerceIn(0, n.lessons.size - 1)) }
    var mode by rememberSaveable(id, idx, initialMode) { mutableIntStateOf(initialMode.coerceIn(0, 5)) }
    val l = n.lessons[page]
    // Perf (v2.5.2): read + parse the previous / next lesson in the background once this one is on screen, so
    // «فصل بعد / قبل» opens at once.
    androidx.compose.runtime.LaunchedEffect(n, page) {
        kotlinx.coroutines.delay(400)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            for (p in listOf(page + 1, page - 1)) n.lessons.getOrNull(p)?.let { x -> x.warm(); LessonBlocks.get(x.body) }
        }
    }
    val modes = buildList { add(0); if (l.codes.isNotEmpty()) add(1); if (l.hasMindmap) add(2) }
    // v2.6 study sections (3 = نکات تستی, 4 = جای خالی, 5 = پرتکرار), on a second segment row.
    val study = buildList { if (l.keyPoints.isNotEmpty()) add(3); if (l.cloze.isNotEmpty()) add(4); if (l.frequent.isNotEmpty()) add(5) }
    val m = if (mode in modes || mode in study) mode else 0
    val band = subjectBand(id)
    Column(Modifier.fillMaxSize().background(h.bg)) {
        HTopBar(l.title, "${c.subject(id)?.title ?: n.title} • فصل ${(page + 1).fa()} از ${n.lessons.size.fa()}", band, onBack = { nav.popBackStack() })
        if (modes.size > 1 || study.isNotEmpty()) HSegments(modes.map { ModeLabels[it] }, modes.indexOf(m), band, Modifier.padding(horizontal = HPadH, vertical = 4.dp)) { mode = modes[it] }
        if (study.isNotEmpty()) HSegments(study.map { HStudyLabels[it - 3] }, study.indexOf(m), band, Modifier.padding(start = HPadH, end = HPadH, bottom = 4.dp)) { mode = study[it] }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            key(page, m) {
                when (m) {
                    1 -> HCodesList(l, page, id)
                    2 -> HMindPane(l.mindmap!!, id)
                    3, 4, 5 -> HStudy(l, id, m - 3)
                    else -> HLessonText(c, st, vm, id, page, l, n.lessons.size, nav) { page = it }
                }
            }
        }
    }
}

@Composable
private fun HLessonText(c: Content, st: UserState, vm: AppViewModel, id: String, page: Int, l: Lesson, count: Int, nav: NavHostController, goTo: (Int) -> Unit) {
    val h = H.c; val t = H.t
    val blocks = produceState(LessonBlocks.cached(l.body), l.body) {
        if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { LessonBlocks.get(l.body) }
    }.value
    val lid = l.id.ifBlank { "${id}_$page" }
    val lessonQs = produceState(-1, lid) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.lessonPool(lid).size } }.value
    if (blocks == null) { HNote("در حال بارگذاری متن…"); return }
    val slot = hueSlot(id)
    val band = h.band(slot); val txt = h.text(slot)
    val marks = hMarks(txt)
    val state = rememberLazyListState()
    val vp = remember { arrayOf<Rect?>(null) }
    RegisterKeyScroll(state)
    LazyColumn(Modifier.fillMaxSize().onGloballyPositioned { vp[0] = it.boundsInWindow() }, state = state, contentPadding = PaddingValues(top = 2.dp, bottom = 10.dp)) {
        items(blocks.size, contentType = { blocks[it].type }) { i ->
            Box(Modifier.dpadBlock(state) { vp[0] }) { HBlock(blocks[i], band, txt, marks) }
        }
        item(key = "done") {
            val done = lid in st.planDone
            HFrame(Modifier.padding(horizontal = HPadH, vertical = 6.dp).fillMaxWidth(), onClick = { vm.markLesson(lid, !done) }, frame = if (done) h.ok else band, frameWidth = 2.dp, role = androidx.compose.ui.semantics.Role.Checkbox) { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, null, tint = if (f) h.onMark else if (done) h.textFor(h.ok) else h.ink, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (done) "این فصل را خواندم ✓" else "این فصل را خواندم", style = t.bodyBold, color = if (f) h.onMark else h.ink)
                }
            }
        }
        item(key = "nav") {
            Column(Modifier.padding(horizontal = HPadH), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (lessonQs > 0) HButton("تست این فصل (${lessonQs.fa()})", band, icon = AppIcons.Test, modifier = Modifier.fillMaxWidth()) { nav.go(quizRoute("lesson:$lid", 0)) }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (page > 0) HButton("فصل قبل", band, filled = false, modifier = Modifier.weight(1f)) { goTo(page - 1) }
                    if (page < count - 1) HButton("فصل بعد", band, filled = false, modifier = Modifier.weight(1f)) { goTo(page + 1) }
                }
            }
        }
    }
}

/** One parsed lesson block, drawn in the layer's solid style. */
@Composable
fun HBlock(b: MdBlock, band: Color, txt: Color, marks: InlineMarks) {
    val h = H.c; val t = H.t
    when (b) {
        is MdBlock.H -> Text(
            hInline(stripInline(b.text), marks), // heading text on the band: plain white, markers removed
            Modifier.padding(start = HPadH, end = HPadH, top = 12.dp, bottom = 4.dp).fillMaxWidth().clip(HShape).background(band).padding(horizontal = 8.dp, vertical = 5.dp),
            style = t.title, color = h.onBand,
        )
        is MdBlock.P -> Text(remember(b.text, marks) { hInline(b.text, marks) }, Modifier.padding(horizontal = HPadH + 2.dp, vertical = 4.dp).fillMaxWidth(), style = t.body, color = h.ink)
        is MdBlock.Li -> Row(Modifier.padding(start = HPadH + 2.dp, end = HPadH + 2.dp, top = 2.dp, bottom = 2.dp)) {
            Box(Modifier.padding(top = 10.dp).size(7.dp).background(txt))
            Spacer(Modifier.width(7.dp))
            Text(remember(b.text, marks) { hInline(b.text, marks) }, Modifier.weight(1f), style = t.body, color = h.ink)
        }
        is MdBlock.Quote -> Column(
            Modifier.padding(horizontal = HPadH, vertical = 5.dp).fillMaxWidth().clip(HShape).background(h.card).border(2.dp, h.tip, HShape).padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.TabTips, null, tint = h.tip, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(4.dp))
                Text("نکته تستی", style = t.label.copy(fontSize = t.small.fontSize), color = h.tip)
            }
            b.text.split("\n").forEach { line ->
                Row(Modifier.padding(top = 3.dp)) {
                    Box(Modifier.padding(top = 9.dp).size(6.dp).background(h.tip))
                    Spacer(Modifier.width(6.dp))
                    Text(remember(line, marks) { hInline(line, marks) }, Modifier.weight(1f), style = t.body, color = h.ink)
                }
            }
        }
        is MdBlock.Table -> Column(Modifier.padding(vertical = 4.dp)) {
            val head = b.rows.firstOrNull().orEmpty()
            HTableHead(head, band)
            b.rows.drop(1).forEachIndexed { i, r -> HTableRow(r, head, band, txt, marks, last = i == b.rows.size - 2) }
        }
        is MdBlock.TRow -> if (b.r == 0) Box(Modifier.padding(top = 6.dp)) { HTableHead(b.cells, band) } else Box(Modifier.padding(bottom = if (b.last) 6.dp else 0.dp)) { HTableRow(b.cells, b.head, band, txt, marks, b.last) }
    }
}

/** Table header: a solid band with the column names (white, bold). */
@Composable
private fun HTableHead(head: List<String>, band: Color) {
    val names = head.map { plainCell(it) }.filter { it.isNotBlank() }
    Text(
        names.joinToString("  |  "),
        Modifier.padding(horizontal = HPadH).fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(band).padding(horizontal = 8.dp, vertical = 4.dp),
        style = H.t.label.copy(fontSize = H.t.small.fontSize), color = H.c.onBand,
    )
}

/**
 * A table row reflowed for a 240-px screen: the first cell as a bold line, the other cells below it (with their
 * column name when the table has more than two columns). Framed on both sides in the subject colour; rows are
 * split by a solid rule; the last row closes the frame.
 */
@Composable
private fun HTableRow(cells: List<String>, head: List<String>, band: Color, txt: Color, marks: InlineMarks, last: Boolean) {
    val h = H.c; val t = H.t
    val heads = remember(head) { head.map { plainCell(it) } }
    val line = h.line
    Column(
        Modifier.padding(horizontal = HPadH).fillMaxWidth()
            .drawBehind {
                val w = 2.dp.toPx()
                drawRect(band, Offset(0f, 0f), androidx.compose.ui.geometry.Size(w, size.height))
                drawRect(band, Offset(size.width - w, 0f), androidx.compose.ui.geometry.Size(w, size.height))
                if (last) drawRect(band, Offset(0f, size.height - w), androidx.compose.ui.geometry.Size(size.width, w))
                else drawRect(line, Offset(0f, size.height - 1.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
            }
            .padding(start = 9.dp, end = 9.dp, top = 4.dp, bottom = 5.dp),
    ) {
        val many = heads.count { it.isNotBlank() } > 2
        cells.forEachIndexed { ci, cell ->
            if (cell.isBlank()) return@forEachIndexed
            if (ci == 0) Text(remember(cell, marks) { hInline(cell, marks) }, style = t.bodyBold, color = h.ink)
            else {
                val label = heads.getOrElse(ci) { "" }
                val text = remember(cell, label, many, marks) {
                    buildAnnotatedString {
                        if (many && label.isNotBlank()) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = txt)) { append(label); append(": ") }
                        append(hInline(cell, marks))
                    }
                }
                Text(text, style = t.body, color = h.ink)
            }
        }
    }
}

// ---------------------------------------------------------------- codes

/** Codes of one lesson, all shown (with an optional self-test that hides each code until OK is pressed). */
@Composable
private fun HCodesList(l: Lesson, page: Int, id: String) {
    var test by rememberSaveable { mutableStateOf(false) }
    val state = rememberLazyListState()
    RegisterKeyScroll(state)
    val slot = hueSlot(id)
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = 10.dp)) {
        item(key = "test") {
            Row(Modifier.padding(horizontal = HPadH, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                HChip(if (test) "خودآزمایی: روشن" else "خودآزمایی: خاموش", test, H.c.band(slot)) { test = !test }
                Spacer(Modifier.width(6.dp))
                Text("${l.codes.size.fa()} کد", style = H.t.small, color = H.c.ink2)
            }
        }
        groupCodes(l.codes).forEach { g ->
            if (g.title.isNotEmpty()) item(key = "g_${page}_${g.num}") { HCodeGroupHead(g, slot) }
            items(g.codes, key = { "c_${page}_${it.index}" }) { cd -> HCodeCard(cd.numbered(), slot + 1 + cd.index, hidden = test) }
        }
    }
}

/** Numbered section header over a group of codes: «۱. عنوان بخش» (not focusable: the D-pad walks the cards). */
@Composable
private fun HCodeGroupHead(g: CodeGroup, slot: Int) {
    val h = H.c; val t = H.t
    Row(Modifier.padding(start = HPadH, end = HPadH, top = 6.dp, bottom = 1.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(g.num, Modifier.background(h.band(slot)).padding(horizontal = 5.dp), style = t.bodyBold, color = h.onBand)
        Spacer(Modifier.width(5.dp))
        Text(g.title.fa(), Modifier.weight(1f), style = t.bodyBold, color = h.textFor(h.band(slot)), maxLines = 2)
    }
}

/** Every code of a subject, grouped by lesson. */
@Composable
fun HSubjectCodes(c: Content, id: String, nav: NavHostController) {
    val n = c.notesFor(id)
    val slot = hueSlot(id)
    val withCodes = n?.lessons?.withIndex()?.filter { it.value.codes.isNotEmpty() }.orEmpty()
    var test by rememberSaveable { mutableStateOf(false) }
    HScreen(title = "کدینگ‌های ${c.subject(id)?.title ?: n?.title ?: ""}", subtitle = "${withCodes.sumOf { it.value.codes.size }.fa()} کد", band = H.c.band(slot), onBack = { nav.popBackStack() },
        header = { HChip(if (test) "خودآزمایی: روشن" else "خودآزمایی: خاموش", test, H.c.band(slot)) { test = !test } }) {
        if (withCodes.isEmpty()) { item { HNote(if (!ContentRepo.fullLoaded.value) "در حال بارگذاری درسنامه‌ها…" else "برای این درس هنوز کدینگی ثبت نشده است.") }; return@HScreen }
        withCodes.forEach { (i, l) ->
            item(key = "t_$i") {
                HRow("فصل ${(i + 1).fa()}: ${l.title}", H.c.band(slot), onClick = { nav.go("lessonm/$id/$i/1") }, number = (i + 1).toString(), titleLines = 2)
            }
            groupCodes(l.codes).forEach { g ->
                if (g.title.isNotEmpty()) item(key = "g_${i}_${g.num}") { HCodeGroupHead(g, slot) }
                items(g.codes, key = { "c_${i}_${it.index}" }) { cd -> HCodeCard(cd.numbered(), slot + 1 + i + cd.index, hidden = test) }
            }
        }
    }
}

/**
 * A mnemonic: solid header band (emoji, title, kind), the code with each cue on a solid colour, the cue → term key,
 * story and explanation. [hidden]: self-test, the body shows after OK.
 */
@Composable
fun HCodeCard(m: Mnemonic, hue: Int, hidden: Boolean) {
    val h = H.c; val t = H.t
    val band = h.band(hue)
    val p = remember(m) { parseCode(m) }
    var open by remember(hidden) { mutableStateOf(!hidden) }
    Column(Modifier.padding(horizontal = HPadH, vertical = 4.dp).fillMaxWidth().clip(HShape).background(h.card).border(2.dp, band, HShape)) {
        Row(Modifier.fillMaxWidth().background(band).padding(horizontal = 7.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (m.emoji.isNotBlank()) { Text(m.emoji.trim(), style = t.title); Spacer(Modifier.width(5.dp)) }
            Text(m.title.fa(), Modifier.weight(1f), style = t.title, color = h.onBand)
            val kind = m.kind.trim().ifEmpty { if (p.acronym) "سرواژه" else "" }
            if (kind.isNotEmpty()) Text(kind.fa(), style = t.bar, color = h.onBand)
        }
        if (!open) {
            Box(Modifier.padding(6.dp)) { HButton("یادت هست؟ نمایش رمز", band, filled = false, modifier = Modifier.fillMaxWidth()) { open = true } }
            return@Column
        }
        Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
            if (m.code.isNotBlank()) {
                val code = remember(m.code, p, h) { codeText(m.code, p.cues, h) }
                Text(code, style = t.bodyBold.copy(fontSize = t.bodyBold.fontSize * 1.06f, lineHeight = t.bodyBold.lineHeight * 1.12f), color = h.ink)
            }
            p.keys.forEachIndexed { i, k ->
                Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (k.cue.isNotBlank()) {
                        Text(k.cue.fa(), Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).background(h.band(hue + 1 + i)).padding(horizontal = 6.dp, vertical = 1.dp), style = t.label.copy(fontSize = t.small.fontSize), color = h.onBand)
                        Text("  ←  ", style = t.small, color = h.ink2)
                    }
                    Text(k.term.fa(), Modifier.weight(1f), style = t.small, color = h.ink)
                }
            }
            if (m.story.isNotBlank()) Text(m.story.fa(), Modifier.padding(top = 4.dp), style = t.small, color = h.ink2)
            if (m.explain.isNotBlank()) {
                val mk = hMarks(h.textFor(band))
                Text(remember(m.explain, mk) { hInline(m.explain, mk) }, Modifier.padding(top = 4.dp), style = t.small, color = h.ink)
            }
        }
    }
}

/** The code with its first occurrence of each cue on a solid hue (white text). */
private fun codeText(code: String, cues: List<String>, h: HColors): AnnotatedString {
    val text = code.fa()
    if (cues.isEmpty()) return AnnotatedString(text)
    val marks = ArrayList<Triple<Int, Int, Int>>()
    cues.forEachIndexed { ci, c0 ->
        val cue = c0.fa(); if (cue.isBlank()) return@forEachIndexed
        var i = text.indexOf(cue)
        while (i >= 0) {
            if (marks.none { (s, e, _) -> i < e && i + cue.length > s }) { marks.add(Triple(i, i + cue.length, ci)); break }
            i = text.indexOf(cue, i + 1)
        }
    }
    marks.sortBy { it.first }
    return buildAnnotatedString {
        var pos = 0
        marks.forEach { (s, e, ci) ->
            append(text.substring(pos, s))
            withStyle(SpanStyle(background = h.band(ci * 3 + 1), color = h.onBand, fontWeight = FontWeight.Black)) { append(text.substring(s, e)) }
            pos = e
        }
        append(text.substring(pos))
    }
}

// ---------------------------------------------------------------- mind map

/** Mind map in the layer: the readable list first (0.6× graphic labels are unreadable at 240 px); graphic one key away. */
@Composable
private fun HMindPane(root: MindNode, id: String) {
    var view by rememberSaveable { mutableIntStateOf(0) }
    val slot = hueSlot(id)
    Column(Modifier.fillMaxSize()) {
        HSegments(listOf("فهرست", "نقشه درختی", "شعاعی"), view, H.c.band(slot), Modifier.padding(horizontal = HPadH, vertical = 2.dp)) { view = it }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (view == 0) HMindList(root, slot)
            else MindMapView(root, H.c.text(slot), Modifier.fillMaxSize(), icon = subjectIcon(id), initialView = if (view == 1) 0 else 1, showChips = false)
        }
    }
}

private data class HMindRow(val path: String, val text: String, val depth: Int, val branch: Int, val hasKids: Boolean, val emoji: String)

@Composable
private fun HMindList(root: MindNode, slot: Int) {
    val h = H.c; val t = H.t
    var closed by remember(root) { mutableStateOf(emptySet<String>()) }
    val rows = remember(root, closed) {
        val out = ArrayList<HMindRow>()
        fun walk(nd: MindNode, path: String, depth: Int, branch: Int) {
            out.add(HMindRow(path, nd.t, depth, branch, nd.c.isNotEmpty(), (nd.e.ifBlank { nd.emoji }).trim()))
            if (path !in closed) nd.c.forEachIndexed { i, k -> walk(k, "$path/$i", depth + 1, if (depth == 0) i else branch) }
        }
        walk(root, "r", 0, 0)
        out
    }
    val state = rememberLazyListState()
    RegisterKeyScroll(state)
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(bottom = 10.dp)) {
        items(rows, key = { it.path }) { r ->
            val col = if (r.depth == 0) h.band(slot) else h.band(slot + 1 + r.branch)
            val toggle: (() -> Unit)? = if (r.hasKids) ({ closed = if (r.path in closed) closed - r.path else closed + r.path }) else null
            // Hierarchical number (۱، ۱-۱، ۱-۱-۱) in front: the outline keeps the lesson's order readable at 240 px.
            val num = mindNumber(r.path.removePrefix("r/"))
            val label = ir.moalem28.app.ui.components.numPrefix(num) + (if (r.emoji.isNotEmpty()) r.emoji + " " else "") + r.text.fa()
            when (r.depth) {
                0 -> HFrame(Modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), onClick = toggle, frame = col, bg = col, frameWidth = 2.dp) { f ->
                    Text(label, style = t.title, color = if (f) h.onMark else h.onBand)
                }
                1 -> HFrame(Modifier.padding(start = HPadH, end = HPadH, top = 5.dp, bottom = 2.dp).fillMaxWidth(), onClick = toggle, frame = col, frameWidth = 2.dp, padding = PaddingValues(0.dp)) { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(8.dp).height(34.dp).background(col))
                        Text(label, Modifier.weight(1f).padding(horizontal = 7.dp, vertical = 5.dp), style = t.bodyBold, color = if (f) h.onMark else h.textFor(col))
                        if (r.hasKids) Icon(if (r.path in closed) Icons.Rounded.ChevronLeft else Icons.Rounded.ExpandMore, if (r.path in closed) "باز کردن" else "بستن", tint = if (f) h.onMark else h.textFor(col), modifier = Modifier.padding(end = 4.dp).size(22.dp))
                    }
                }
                else -> HFrame(
                    Modifier.padding(start = HPadH + (10 * (r.depth - 1)).dp, end = HPadH, top = 1.dp, bottom = 1.dp).fillMaxWidth()
                        .drawBehind {
                            val w = 3.dp.toPx()
                            val x = if (layoutDirection == LayoutDirection.Rtl) size.width - w else 0f
                            drawRect(col, Offset(x, 0f), androidx.compose.ui.geometry.Size(w, size.height))
                        },
                    onClick = toggle, frame = h.bg, frameWidth = 0.dp, padding = PaddingValues(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                ) { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(label, Modifier.weight(1f), style = if (r.hasKids) t.bodyBold else t.body, color = if (f) h.onMark else h.ink)
                        if (r.hasKids) Icon(if (r.path in closed) Icons.Rounded.ChevronLeft else Icons.Rounded.ExpandMore, null, tint = if (f) h.onMark else h.ink, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

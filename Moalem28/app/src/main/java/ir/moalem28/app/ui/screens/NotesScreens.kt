package ir.moalem28.app.ui.screens

import ir.moalem28.app.ui.components.AppIcons
import ir.moalem28.app.ui.components.dpadExitField
import ir.moalem28.app.data.Sharing
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Close
import ir.moalem28.app.ui.components.Motion
import ir.moalem28.app.ui.components.ShareBadge
import ir.moalem28.app.ui.components.SlidingTabs
import ir.moalem28.app.ui.components.smoothSize
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Lesson
import ir.moalem28.app.data.Mnemonic
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.AdaptiveGrid
import ir.moalem28.app.ui.components.adaptiveGridItems
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.AssetImage
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.HeroHeader
import ir.moalem28.app.ui.components.dpadBlock
import ir.moalem28.app.ui.components.focusRing
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import ir.moalem28.app.ui.components.IconBadge
import ir.moalem28.app.ui.components.MindMapView
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.SmoothBar
import ir.moalem28.app.ui.components.Vivid
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.centered
import ir.moalem28.app.ui.components.entryAnim
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.lerpColor
import ir.moalem28.app.ui.components.pressable
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.components.EmptyState
import ir.moalem28.app.ui.components.subjectIcon
import ir.moalem28.app.ui.components.CalloutBody
import ir.moalem28.app.ui.components.CalloutHeader
import ir.moalem28.app.ui.components.CalloutPos
import ir.moalem28.app.ui.components.bandBackground
import ir.moalem28.app.ui.components.calloutPlan
import androidx.compose.material3.ButtonDefaults
import ir.moalem28.app.ui.theme.LocalReadPrefs
import ir.moalem28.app.ui.theme.currentHighlight
import ir.moalem28.app.ui.theme.isDark
import ir.moalem28.app.ui.theme.readableOn
import ir.moalem28.app.ui.theme.subjectColor
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.math.max

fun quizRoute(key: String, n: Int) = "quizrun/${Uri.encode(key)}/$n"

/** All subjects that have notes, grouped by domain, as an adaptive grid of colourful tiles. */
@Composable
fun NotesHomeScreen(c: Content, st: UserState, nav: NavHostController) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = ir.moalem28.app.data.normFa(query).lowercase()
    // Full-text search over every lesson (titles first), run off the main thread: the notes are several MB.
    val hits by androidx.compose.runtime.produceState<List<NoteHit>?>(null, q, c) {
        if (q.length < 2) { value = null; return@produceState }
        kotlinx.coroutines.delay(250) // debounce typing
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { searchNotes(c, q) }
    }
    // Perf (v2.5.2): everything a tile shows is worked out once per content / job / reading progress, not again in
    // every tile each time its row scrolls into view (the read count was a scan of every lesson per tile).
    val tiles = remember(c, st.jobId, st.planDone) {
        c.domainsFor(st.jobId).map { d ->
            d to d.subjects.mapNotNull { s ->
                val n = c.notesFor(s.id) ?: return@mapNotNull null
                val read = n.lessons.count { it.id in st.planDone }
                val codes = n.lessons.sumOf { it.codes.size }
                NoteTileInfo(
                    s.id, s.title,
                    line = "${n.lessons.size.fa()} فصل" + (if (codes > 0) " • ${codes.fa()} کدینگ" else ""),
                    progress = if (n.lessons.isEmpty()) 0f else read.toFloat() / n.lessons.size,
                    share = Sharing.of(c, s.id),
                )
            }
        }
    }
    ScreenList(
        title = "درسنامه‌ها",
        subtitle = "${c.notes.size.fa()} درس • ${c.notes.sumOf { it.lessons.size }.fa()} فصل",
        header = {
            if (c.notes.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = { if (query.isNotEmpty()) androidx.compose.material3.IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "پاک کردن جست‌وجو") } },
                    placeholder = { Text("جست‌وجو در درسنامه‌ها", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    modifier = Modifier.fillMaxWidth().dpadExitField(),
                    shape = RoundedCornerShape(18.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                        focusedBorderColor = MaterialTheme.colorScheme.onBackground, unfocusedBorderColor = MaterialTheme.colorScheme.outline, cursorColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            }
        },
    ) {
        val h = hits
        if (q.length >= 2) {
            if (h == null) item(key = "s_wait") { Text("در حال جست‌وجو…", Modifier.padding(20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else if (h.isEmpty()) item(key = "s_none") { EmptyState(Icons.Rounded.Search, "چیزی پیدا نشد", "کلمه دیگری را امتحان کن.") }
            else {
                item(key = "s_head") { SectionTitle("${h.size.fa()} نتیجه" + if (h.size >= SEARCH_LIMIT) " (اولین‌ها)" else "") }
                h.forEach { hit ->
                    item(key = "s_${hit.subjectId}_${hit.index}") {
                        val col = subjectColor(hit.subjectId)
                        FancyCard(onClick = { nav.go("lesson/${hit.subjectId}/${hit.index}") }, accent = col) {
                            Text(hit.title.fa(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(hit.subject.fa(), style = MaterialTheme.typography.labelMedium, color = col)
                            if (hit.snippet.isNotBlank()) Text(hit.snippet.fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                    }
                }
            }
            return@ScreenList
        }
        tiles.forEach { (d, subs) ->
            if (subs.isNotEmpty()) {
                val head = when (d.id) { "general" -> "عمومی (همه رشته‌ها)"; "shared" -> "تخصصی مشترک"; else -> "تخصصی ${c.job(st.jobId)?.title ?: ""}" }
                item(key = "h_${d.id}") { SectionTitle(head) }
                // Lazy rows (v2.4.2): same look as the old AdaptiveGrid, but rows off screen are not composed.
                adaptiveGridItems(subs.size, minCell = 250.dp, keyPrefix = "g_${d.id}", hPad = if (ir.moalem28.app.ui.components.Compact.on) 6.dp else 16.dp, vPad = if (ir.moalem28.app.ui.components.Compact.on) 2.dp else 4.dp, spacing = if (ir.moalem28.app.ui.components.Compact.on) 4.dp else 10.dp, maxColumns = 3) { i ->
                    val t = subs[i]
                    SubjectTile(
                        title = t.title, color = subjectColor(t.id), icon = subjectIcon(t.id), subjectId = t.id,
                        line = t.line, progress = t.progress, share = t.share,
                        onClick = remember(t.id) { { nav.go("notes/${t.id}") } },
                    )
                }
            }
        }
        if (c.notes.isEmpty() && !ir.moalem28.app.data.ContentRepo.fullLoaded.value) item { Text("در حال بارگذاری درسنامه‌ها…", Modifier.padding(12.dp)) }
        else if (c.notes.isEmpty()) item { EmptyState(AppIcons.NavLessons, "درسنامه‌ای بارگذاری نشده است", "با به‌روزرسانی برنامه، درسنامه‌ها اضافه می‌شوند.") }
    }
}

private const val SEARCH_LIMIT = 60

/** What one subject tile on the notes home shows (precomputed, see NotesHomeScreen). */
@androidx.compose.runtime.Immutable
private class NoteTileInfo(val id: String, val title: String, val line: String, val progress: Float, val share: ir.moalem28.app.data.SubjectShare)

private data class NoteHit(val subjectId: String, val subject: String, val index: Int, val title: String, val snippet: String, val inTitle: Boolean)

/**
 * Lessons whose title or text contains [q] (already normalised + lowercased); title matches first.
 * Checks for cancellation per lesson: a search made stale by the next keystroke stops instead of
 * finishing a full pass over several MB of notes (searches used to pile up on the CPU while typing).
 */
private suspend fun searchNotes(c: Content, q: String): List<NoteHit> {
    val out = ArrayList<NoteHit>()
    for (n in c.notes) {
        val subj = c.subject(n.subjectId)?.title ?: n.title
        n.lessons.forEachIndexed { i, l ->
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            val inTitle = ir.moalem28.app.data.normFa(l.title).lowercase().contains(q)
            val body = l.searchText // normFa(body).lowercase(), cached per lesson: same string for match and snippet
            val at = body.indexOf(q)
            if (inTitle || at >= 0) {
                val snippet = if (at < 0) "" else {
                    val a = (at - 60).coerceAtLeast(0); val b = (at + q.length + 90).coerceAtMost(body.length)
                    (if (a > 0) "…" else "") + body.substring(a, b).replace("==", " ").replace(Regex("[#*_>|`]+"), " ").replace(Regex("\\s+"), " ").trim() + (if (b < body.length) "…" else "")
                }
                out += NoteHit(n.subjectId, subj, i, l.title, snippet, inTitle)
            }
        }
    }
    return out.sortedByDescending { it.inTitle }.take(SEARCH_LIMIT)
}

private val TileShape = RoundedCornerShape(20.dp)
private val TileShapeSmall = RoundedCornerShape(10.dp)

/**
 * Subject tile used in grids (v2.5): a gradient band in the subject's colours with its icon, title and percentage
 * in white, then a line of info, the share badge and a progress bar. Small screens: solid band, tight padding.
 */
@Composable
fun SubjectTile(title: String, color: Color, line: String, progress: Float?, icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.MenuBook, share: ir.moalem28.app.data.SubjectShare? = null, subjectId: String? = null, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val small = ir.moalem28.app.ui.components.Compact.on
    val tn = if (subjectId != null) ir.moalem28.app.ui.theme.subjectTones(subjectId) else ir.moalem28.app.ui.theme.tonesOf(color)
    val shape = if (small) TileShapeSmall else TileShape
    Column(
        Modifier.fillMaxSize().entryAnim().pressable(onClick).clip(shape)
            .background(cs.surfaceContainerLow)
            .border(1.dp, tn.text.copy(alpha = if (small) 0.8f else 0.35f), shape),
    ) {
        Row(
            Modifier.fillMaxWidth().bandBackground(tn).padding(horizontal = if (small) 7.dp else 12.dp, vertical = if (small) 5.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(if (small) 28.dp else 40.dp).clip(CircleShape).background(Color.White.copy(alpha = if (small) 0f else 0.20f))
                    .border(if (small) 0.dp else 1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = tn.onBand, modifier = Modifier.size(if (small) 22.dp else 24.dp)) }
            Spacer(Modifier.width(if (small) 6.dp else 10.dp))
            Text(title.fa(), Modifier.weight(1f), fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, color = tn.onBand, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            if (progress != null) {
                Spacer(Modifier.width(6.dp))
                Text("${(progress * 100).toInt().fa()}٪", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = tn.onBand)
            }
        }
        Column(Modifier.padding(horizontal = if (small) 8.dp else 14.dp, vertical = if (small) 5.dp else 10.dp).weight(1f, fill = false)) {
            Text(line.fa(), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            if (share != null && share.label.isNotBlank()) ShareBadge(share, Modifier.padding(top = 4.dp))
            if (progress != null) {
                Spacer(Modifier.height(if (small) 5.dp else 8.dp))
                SmoothBar(progress, color = tn.text, height = if (small) 5.dp else 7.dp)
            }
        }
    }
}

@Composable
fun NotesSubjectScreen(c: Content, st: UserState, id: String, nav: NavHostController) {
    val n = c.notesFor(id)
    val title = c.subject(id)?.title ?: n?.title ?: ""
    val col = subjectColor(id)
    // Perf (v2.4): the question pool (de-duplicated past questions) is counted off the main thread.
    val poolSize = androidx.compose.runtime.produceState(0, id) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.subjectPoolSize(id) }
    }.value
    val codes = remember(n) { n?.lessons?.sumOf { it.codes.size } ?: 0 }
    val subtitle = remember(n?.summary) { n?.summary?.let { ir.moalem28.app.ui.components.summaryLine(it) }?.let { if (it.length > 110) it.take(110).substringBeforeLast(' ') + "…" else it } ?: "" }
    val tones = ir.moalem28.app.ui.theme.subjectTones(id)
    val readShare = remember(n, st.planDone) { subjectProgress(c, st, id) }
    ScreenList(title = "درسنامه $title", subtitle = subtitle.fa(), onBack = { nav.popBackStack() }, tint = col,
        icon = subjectIcon(id), tint2 = tones.band2,
        trailing = { ir.moalem28.app.ui.components.SubjectEmblem(id, 52.dp, progress = readShare) }, header = {
        Spacer(Modifier.height(10.dp))
        WrapRow {
            if (poolSize > 0) Button(onClick = { nav.go("quizset/$id") }, colors = ButtonDefaults.buttonColors(containerColor = col, contentColor = readableOn(col))) { Icon(Icons.Rounded.Quiz, null); Spacer(Modifier.width(6.dp)); Text("تست درس (${poolSize.fa()})") }
            if (codes > 0) OutlinedButton(onClick = { nav.go("codes/$id") }) { Icon(AppIcons.TabCodes, null, tint = col); Spacer(Modifier.width(6.dp)); Text("همه کدینگ‌ها (${codes.fa()})") }
        }
    }) {
        if (n == null && !ir.moalem28.app.data.ContentRepo.fullLoaded.value) { item { Text("در حال بارگذاری درسنامه‌ها…", Modifier.padding(12.dp)) }; return@ScreenList }
        if (n == null || n.lessons.isEmpty()) { item { EmptyState(AppIcons.NavLessons, "برای این درس هنوز درسنامه نیست", "", col) }; return@ScreenList }
        // A long or structured summary also gets its own tidy card (the subtitle only shows its start).
        if (n.summary.length > 140 || n.summary.contains('\n')) item(key = "summary") {
            FancyCard(accent = col) { ir.moalem28.app.ui.components.FactSheet(n.summary, col, style = MaterialTheme.typography.bodySmall) }
        }
        items(n.lessons.withIndex().toList(), key = { "${it.index}:${it.value.id}" }) { (i, l) ->
            val done = l.id in st.planDone
            FancyCard(onClick = { nav.go("lesson/$id/$i") }, accent = col) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // v2.5: chapter number on a disc in the subject's gradient; a read chapter shows a check instead.
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).then(if (done) Modifier.bandBackground(tones, decor = false) else Modifier.background(col.copy(alpha = 0.15f)).border(1.5.dp, col.copy(alpha = 0.55f), CircleShape)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (done) Icon(Icons.Rounded.CheckCircle, null, tint = tones.onBand, modifier = Modifier.size(20.dp))
                        else Text((i + 1).fa(), color = col, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(l.title.fa(), fontWeight = FontWeight.Bold)
                        val tags = listOfNotNull(
                            if (l.codes.isNotEmpty()) "${l.codes.size.fa()} کدینگ" else null,
                            if (l.hasMindmap) "مایند مپ" else null,
                        )
                        if (tags.isNotEmpty()) Text(tags.joinToString(" • "), style = MaterialTheme.typography.labelSmall, color = col)
                    }
                }
            }
        }
    }
}

/** Every mnemonic of a subject, grouped by lesson: illustrated flip cards as a list or a swipeable deck. */
@Composable
fun SubjectCodesScreen(c: Content, id: String, nav: NavHostController) {
    val n = c.notesFor(id)
    val title = c.subject(id)?.title ?: n?.title ?: ""
    val col = subjectColor(id)
    val withCodes = n?.lessons?.withIndex()?.filter { it.value.codes.isNotEmpty() }.orEmpty()
    var pager by rememberSaveable { mutableStateOf(false) }
    var reveal by rememberSaveable { mutableStateOf(true) }
    ScreenList(title = "همه کدینگ‌ها", subtitle = "$title • ${withCodes.sumOf { it.value.codes.size }.fa()} کد", onBack = { nav.popBackStack() }, tint = col) {
        if (withCodes.isEmpty()) { item { EmptyState(AppIcons.TabCodes, "برای این درس هنوز کدینگی ثبت نشده است", "کدهای حفظی هر فصل به‌مرور اضافه می‌شوند.", col) }; return@ScreenList }
        item(key = "modebar") { CodesModeBar(pager, { pager = it }, reveal, { reveal = it }, col) }
        if (pager) {
            item(key = "deck") {
                val all = remember(id) { withCodes.flatMap { (i, l) -> groupCodes(l.codes).flatMap { g -> g.codes.map { cd -> ("فصل ${(i + 1)}: ${l.title}" + (if (g.title.isNotEmpty()) " • ${g.num}. ${g.title}" else "")) to cd.numbered() } } } }
                CodesPager(all, col, "s_$id")
            }
            return@ScreenList
        }
        withCodes.forEach { (i, l) ->
            val groups = groupCodes(l.codes)
            item(key = "t_${l.id}_$i") {
                Row(
                    Modifier.fillMaxWidth().clickable { nav.go("lessonm/$id/$i/1") }.padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionTitle("فصل ${(i + 1).fa()}: ${l.title}", Modifier.weight(1f), color = col)
                    Text("باز کردن فصل", style = MaterialTheme.typography.labelMedium, color = col, modifier = Modifier.padding(top = 12.dp))
                }
            }
            groups.forEach { g ->
                if (g.title.isNotEmpty()) item(key = "g_${l.id}_${i}_${g.num}") { CodeGroupHeader(g, col) }
                items(g.codes, key = { "c_${l.id}_$i" + "_" + it.index }) { cd ->
                    RichCodeCard(cd.numbered(), lerpColor(col, Vivid[(i + cd.index) % Vivid.size], 0.22f), stateKey = "c_${l.id}_${i}_${cd.index}", startRevealed = reveal)
                }
            }
        }
    }
}

/** A code of a lesson with its place: [index] in the lesson's list (stable state keys), [num] «۱-۲» or «۳». */
data class NumberedCode(val index: Int, val num: String, val m: Mnemonic) {
    /** The code with its number in front of the title (the cards show the title in their header). */
    fun numbered(): Mnemonic = m.copy(title = if (m.title.isBlank()) num else ir.moalem28.app.ui.components.numPrefix(num) + m.title)
}

/** The codes of one body section (sec, in lesson order): [num] is the group's number, [title] empty = no grouping. */
data class CodeGroup(val num: String, val title: String, val codes: List<NumberedCode>)

/**
 * Groups a lesson's codes by the «##» section they belong to (Mnemonic.sec), in the lesson's order, numbered
 * «۱. عنوان بخش» with codes «۱-۱», «۱-۲» … Codes without a section go last («سایر کدها»). When no code has a
 * section, one flat list numbered «۱»، «۲» … is returned (title empty: no header).
 */
fun groupCodes(codes: List<Mnemonic>): List<CodeGroup> {
    if (codes.none { it.sec > 0 }) return listOf(CodeGroup("", "", codes.mapIndexed { i, m -> NumberedCode(i, (i + 1).fa(), m) }))
    val bySec = codes.withIndex().groupBy { if (it.value.sec > 0) it.value.sec else Int.MAX_VALUE }
    return bySec.keys.sorted().mapIndexed { gi, k ->
        val list = bySec.getValue(k)
        val g = (gi + 1).fa()
        val title = if (k == Int.MAX_VALUE) "سایر کدها" else list.firstNotNullOfOrNull { it.value.secT.trim().ifBlank { null } } ?: "بخش ${k.fa()}"
        CodeGroup(g, ir.moalem28.app.ui.components.stripInline(title).trim(), list.mapIndexed { j, iv -> NumberedCode(iv.index, "$g-${(j + 1).fa()}", iv.value) })
    }
}

/** Numbered header of a group of codes: «۱. عنوان بخش». */
@Composable
private fun CodeGroupHeader(g: CodeGroup, color: Color) {
    val small = ir.moalem28.app.ui.components.Compact.on
    Row(
        Modifier.fillMaxWidth().padding(start = if (small) 6.dp else 16.dp, end = if (small) 6.dp else 16.dp, top = if (small) 6.dp else 12.dp, bottom = if (small) 1.dp else 3.dp)
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(g.num, Modifier.clip(RoundedCornerShape(if (small) 6.dp else 8.dp)).background(color).padding(horizontal = if (small) 6.dp else 9.dp, vertical = 1.dp),
            color = readableOn(color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
        Spacer(Modifier.width(if (small) 5.dp else 8.dp))
        Text(g.title.fa(), Modifier.weight(1f), style = if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
    }
}

private enum class LessonMode(val label: String) {
    NOTES("درسنامه"), CODES("کدینگ"), MAP("مایند مپ"),
    // Study sections (codes/extras): shown as a chips row under the tabs, not as tabs (route mode 3..5).
    KEYS("نکات مهم و تستی"), CLOZE("جای خالی"), FREQ("سؤالات پرتکرار");
    val study: Int get() = ordinal - 3
}

private fun Lesson.modes(): List<LessonMode> = buildList {
    add(LessonMode.NOTES)
    if (codes.isNotEmpty()) add(LessonMode.CODES)
    if (hasMindmap) add(LessonMode.MAP)
    if (keyPoints.isNotEmpty()) add(LessonMode.KEYS)
    if (cloze.isNotEmpty()) add(LessonMode.CLOZE)
    if (frequent.isNotEmpty()) add(LessonMode.FREQ)
}

private val LessonMode.isTab: Boolean get() = ordinal < 3

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LessonScreen(c: Content, st: UserState, vm: AppViewModel, id: String, idx: Int, nav: NavHostController, initialMode: Int = 0) {
    val n = c.notesFor(id)
    if (n == null || n.lessons.isEmpty()) { NotFoundScreen(nav, "این درسنامه پیدا نشد"); return }
    val pager = rememberPagerState(initialPage = idx.coerceIn(0, n.lessons.size - 1)) { n.lessons.size }
    val scope = rememberCoroutineScope()
    val cur = n.lessons[pager.currentPage]
    val col = subjectColor(id)
    var modeIdx by rememberSaveable { mutableIntStateOf(initialMode.coerceIn(0, LessonMode.entries.size - 1)) }
    val wanted = LessonMode.entries[modeIdx]
    val curModes = cur.modes()
    val mode = if (wanted in curModes) wanted else LessonMode.NOTES
    var codesPager by rememberSaveable { mutableStateOf(false) }
    var codesReveal by rememberSaveable { mutableStateOf(true) }
    // Pre-parse the current lesson and its neighbours in the background, so a swipe shows text at once.
    androidx.compose.runtime.LaunchedEffect(n, pager.currentPage) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            for (p in listOf(pager.currentPage, pager.currentPage + 1, pager.currentPage - 1)) n.lessons.getOrNull(p)?.let { it.warm(); LessonBlocks.get(it.body) }
        }
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
        HeroHeader(
            title = cur.title.fa(),
            subtitle = "${c.subject(id)?.title ?: n.title} • فصل ${(pager.currentPage + 1).fa()} از ${n.lessons.size.fa()}",
            onBack = { nav.popBackStack() },
            tint = col,
            trailing = { IconButton(onClick = { nav.go("settings") }) { Icon(Icons.Rounded.TextFields, "تنظیم متن", tint = col) } },
            compactTitleLines = 1,
            icon = subjectIcon(id), tint2 = ir.moalem28.app.ui.theme.subjectTones(id).band2,
        ) {
            val compact = ir.moalem28.app.ui.components.Compact.on
            // Small screens: the subtitle already says «فصل x از n»; the progress row is dropped to save height.
            if (!compact) {
                // v2.5: the subject emblem in a ring of the subject's read share, the position bar and the counts.
                val readCount = remember(n, st.planDone) { n.lessons.withIndex().count { (i, l) -> l.id.ifBlank { "${id}_$i" } in st.planDone } }
                val curRead = cur.id.ifBlank { "${id}_${pager.currentPage}" } in st.planDone
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ir.moalem28.app.ui.components.SubjectEmblem(id, 46.dp, progress = readCount.toFloat() / n.lessons.size)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        SmoothBar((pager.currentPage + 1f) / n.lessons.size, color = col)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "خوانده‌شده: ${readCount.fa()} از ${n.lessons.size.fa()} فصل" + if (curRead) " • این فصل ✓" else "",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        )
                    }
                }
            }
            val tabModes = curModes.filter { it.isTab }
            if (tabModes.size > 1 || cur.hasExtras) {
                Spacer(Modifier.height(if (compact) 3.dp else 10.dp))
                // Segmented tabs with a sliding indicator (درسنامه / کدینگ / مایند مپ).
                SlidingTabs(
                    labels = tabModes.map { it.label },
                    icons = tabModes.map { m -> when (m) { LessonMode.CODES -> AppIcons.TabCodes; LessonMode.MAP -> AppIcons.TabMap; else -> AppIcons.TabText } },
                    // While a study section is open, the درسنامه tab stays marked (the section belongs to it).
                    selected = tabModes.indexOf(if (mode.isTab) mode else LessonMode.NOTES).coerceAtLeast(0), color = col,
                ) { i -> modeIdx = tabModes[i].ordinal }
            }
            // v2.6: «نکات مهم و تستی / جای خالی / سؤالات پرتکرار» of this lesson (only when it has them).
            if (cur.hasExtras) {
                Spacer(Modifier.height(if (compact) 3.dp else 8.dp))
                StudyChips(cur, id, if (mode.isTab) -1 else mode.study) { s -> modeIdx = if (s < 0) LessonMode.NOTES.ordinal else LessonMode.entries[s + 3].ordinal }
            }
        }
        HorizontalPager(
            state = pager, modifier = Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            // Index in the key: a duplicated lesson id in notes.json must not crash the pager ("key already used").
            beyondViewportPageCount = 0, key = { "$it:" + n.lessons[it].id },
            userScrollEnabled = mode != LessonMode.MAP && !(mode == LessonMode.CODES && codesPager),
        ) { page ->
            val l = n.lessons[page]
            val pm = if (wanted in l.modes()) wanted else LessonMode.NOTES
            AnimatedContent(
                pm, label = "mode",
                transitionSpec = {
                    if (Motion.reduce) fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                    else {
                        // RTL: a tab further along (to the left) slides in from the left.
                        val fwd = targetState.ordinal > initialState.ordinal
                        (slideInHorizontally(tween(320)) { w -> if (fwd) -w / 5 else w / 5 } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(260)) { w -> if (fwd) w / 5 else -w / 5 } + fadeOut(tween(180)))
                    }
                },
            ) { m ->
                when (m) {
                    LessonMode.MAP -> MindMapView(l.mindmap!!, col, Modifier.fillMaxSize(), icon = subjectIcon(id))
                    LessonMode.CODES -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)) {
                        centered {
                            item { Text("کدهای حفظی این فصل؛ اول از خودت بپرس «یادت هست؟»، بعد کارت را برگردان.", Modifier.padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            item { CodesModeBar(codesPager, { codesPager = it }, codesReveal, { codesReveal = it }, col) }
                            val groups = groupCodes(l.codes)
                            if (codesPager) item { CodesPager(groups.flatMap { g -> g.codes.map { cd -> (if (g.title.isNotEmpty()) "${g.num}. ${g.title}" else "") to cd.numbered() } }, col, "l_${l.id}_$page") }
                            else groups.forEach { g ->
                                if (g.title.isNotEmpty()) item(key = "g_${g.num}") { CodeGroupHeader(g, col) }
                                items(g.codes, key = { "k_${it.index}" }) { cd -> RichCodeCard(cd.numbered(), lerpColor(col, Vivid[cd.index % Vivid.size], 0.22f), stateKey = "l_${l.id}_${page}_${cd.index}", startRevealed = codesReveal) }
                            }
                        }
                    }
                    LessonMode.KEYS, LessonMode.CLOZE, LessonMode.FREQ -> StudySection(l, id, m.study)
                    LessonMode.NOTES -> LessonNotes(c, st, vm, id, page, l, n.lessons.size, col, nav) { target -> scope.launch { pager.animateScrollToPage(target) } }
                }
            }
        }
    }
}

@Composable
private fun LessonNotes(
    c: Content, st: UserState, vm: AppViewModel, id: String, page: Int, l: Lesson, count: Int, col: Color,
    nav: NavHostController, goTo: (Int) -> Unit,
) {
    // Perf (v2.4): the lesson text (tens of KB of markdown) is parsed on a background thread and cached, so
    // opening or swiping to a lesson never parses on the main thread; neighbours are pre-parsed by LessonScreen.
    val blocks = androidx.compose.runtime.produceState(LessonBlocks.cached(l.body), l.body) {
        if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { LessonBlocks.get(l.body) }
    }.value
    val lid = l.id.ifBlank { "${id}_$page" }
    val lessonQs = androidx.compose.runtime.produceState(-1, lid) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.lessonPool(lid).size }
    }.value
    if (blocks == null) {
        Box(Modifier.fillMaxSize().padding(24.dp)) { ir.moalem28.app.ui.components.ShimmerBlock(height = 18.dp) }
        return
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val compact = ir.moalem28.app.ui.components.Compact.on
    val plan = remember(blocks) { calloutPlan(blocks) { (it as? MdBlock.H)?.text } }
    // Keypad phones: each text block takes D-pad focus (ring); a block taller than the screen is scrolled through
    // first, and «down» past the last block scrolls the list (MainActivity → KeyScroll).
    val vp = remember { arrayOf<androidx.compose.ui.geometry.Rect?>(null) }
    if (compact) ir.moalem28.app.ui.components.RegisterKeyScroll(listState)
    LazyColumn(
        Modifier.fillMaxSize().then(if (compact) Modifier.onGloballyPositioned { vp[0] = it.boundsInWindow() } else Modifier),
        state = listState,
        contentPadding = PaddingValues(top = if (compact) 2.dp else 6.dp, bottom = if (compact) 8.dp else 28.dp),
    ) {
        centered {
            items(blocks.size, contentType = { blocks[it].type }) { i ->
                androidx.compose.runtime.CompositionLocalProvider(LocalLessonAccent provides col) {
                    // v2.5: «از صفر», «اگر فقط ۱۰ دقیقه», «دام‌های رایج», «جمع‌بندی» are boxed callouts (icon + tint).
                    val cp = plan[i]
                    val block: @Composable () -> Unit = {
                        val b = blocks[i]
                        if (cp == null) RenderBlock(b)
                        else if (b is MdBlock.H) CalloutHeader(inline(b.text, markStyle()), cp.first, cp.second == CalloutPos.SOLO, LocalReadPrefs.current.textAlign)
                        // Inside a callout, bold text, bullets and table headers take the callout's colour.
                        else CalloutBody(cp.first, cp.second) {
                            androidx.compose.runtime.CompositionLocalProvider(LocalLessonAccent provides ir.moalem28.app.ui.components.calloutTones(cp.first).text) { RenderBlock(b) }
                        }
                    }
                    if (compact) Box(Modifier.dpadBlock(listState) { vp[0] }) { block() } else block()
                }
            }
            item {
                val isDone = lid in st.planDone
                Row(
                    Modifier.padding(horizontal = if (compact) 6.dp else 16.dp, vertical = if (compact) 4.dp else 8.dp).fillMaxWidth().focusRing(RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                        .background(if (isDone) col.copy(alpha = 0.20f) else col.copy(alpha = 0.09f))
                        .border(1.dp, col.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .clickable { vm.markLesson(lid, !isDone) }.padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Checkbox(checked = isDone, onCheckedChange = { vm.markLesson(lid, it) })
                    Text(if (isDone) "این فصل را خواندم ✓ (مرورهایش در پلنر آمده)" else "این فصل را خواندم", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
            }
            item {
                WrapRow(Modifier.padding(if (compact) 6.dp else 16.dp), spacing = if (compact) 6.dp else 10.dp) {
                    if (lessonQs > 0) Button(onClick = { nav.go(quizRoute("lesson:$lid", 0)) }, colors = ButtonDefaults.buttonColors(containerColor = col, contentColor = readableOn(col))) {
                        Icon(Icons.Rounded.Quiz, null); Spacer(Modifier.width(6.dp)); Text("تست این فصل (${lessonQs.fa()})")
                    }
                    if (page > 0) OutlinedButton(onClick = { goTo(page - 1) }) { Text("فصل قبل") }
                    if (page < count - 1) OutlinedButton(onClick = { goTo(page + 1) }) { Text("فصل بعد") }
                }
            }
            if (!compact) item { Text("برای رفتن به فصل بعد یا قبل، صفحه را به چپ و راست بکش.", Modifier.padding(horizontal = 22.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/** A colourful mnemonic card: what is memorised, the code (big, highlighted), and how it maps. */
@Composable
fun CodeCard(m: Mnemonic, color: Color) {
    val cs = MaterialTheme.colorScheme
    val c = if (cs.isDark) lerpColor(color, Color.White, 0.15f) else color
    val mk = markStyle()
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).entryAnim().fillMaxWidth().clip(shape)
            .background(cs.surfaceContainerLow)
            .background(ir.moalem28.app.ui.components.compactBrush(Brush.linearGradient(listOf(c.copy(alpha = 0.16f), Color.Transparent)), c.copy(alpha = 0.16f)))
            .border(1.5.dp, c.copy(alpha = 0.5f), shape).padding(14.dp),
    ) {
        if (m.title.isNotBlank()) Text(inline(m.title, mk), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = cs.onSurface)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(ir.moalem28.app.ui.components.compactBrush(Brush.linearGradient(listOf(c, lerpColor(c, if (cs.isDark) Color.Black else Color.White, 0.25f))), c))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(m.code.fa(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = readableOn(c), textAlign = TextAlign.Center)
        }
        if (m.explain.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(inline(m.explain, mk), style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
        }
    }
}

/** Parsed lesson bodies (block lists), cached by body text; parsing runs off the main thread. */
object LessonBlocks {
    private val cache = android.util.LruCache<String, List<MdBlock>>(48)
    fun cached(body: String): List<MdBlock>? = cache.get(body)
    fun get(body: String): List<MdBlock> = cache.get(body) ?: splitTables(parseBlocks(body)).also { cache.put(body, it) }
}

// ---------- tiny markdown subset renderer ----------
sealed class MdBlock {
    /** Lazy-list content type (lets rows of the same kind reuse each other's compositions). */
    val type: Int get() = when (this) { is H -> 0; is P -> 1; is Li -> 2; is Quote -> 3; is Table -> 4; is TRow -> 5 }

    data class H(val text: String) : MdBlock()
    data class P(val text: String) : MdBlock()
    data class Li(val text: String) : MdBlock()
    data class Quote(val text: String) : MdBlock()
    data class Table(val rows: List<List<String>>) : MdBlock()
    /** One row of a big table, rendered as its own lazy item (weights shared by the whole table). */
    class TRow(val cells: List<String>, val r: Int, val last: Boolean, val weights: FloatArray, val head: List<String> = emptyList()) : MdBlock()
}

/**
 * Perf (v2.4): big tables (the «نکات تستی کامل» table can have 100+ rows) used to be one lazy item
 * laid out with text intrinsics for every cell at once, which froze the UI when a lesson opened.
 * Tables with up to 4 columns are now split into one lazy item per row; column widths come from a
 * cheap text-length estimate, so nothing is measured ahead of time and only visible rows compose.
 */
fun splitTables(blocks: List<MdBlock>): List<MdBlock> {
    val out = ArrayList<MdBlock>(blocks.size + 64)
    for (b in blocks) {
        if (b !is MdBlock.Table || b.rows.size < 2) { out.add(b); continue }
        val ncol = b.rows.maxOf { it.size }.coerceAtLeast(1)
        if (ncol > 4) { out.add(b); continue }
        val w = FloatArray(ncol) { c ->
            val lens = b.rows.map { r -> ir.moalem28.app.ui.components.stripInline(r.getOrElse(c) { "" }).length }
            val longestWord = b.rows.maxOf { r -> r.getOrElse(c) { "" }.split(' ').maxOfOrNull { it.length } ?: 0 }
            val avg = lens.average().toFloat()
            maxOf(avg, longestWord * 1.2f, 4f).coerceAtMost(60f)
        }
        val sum = w.sum(); for (c in w.indices) w[c] = w[c] / sum
        val head = List(ncol) { b.rows[0].getOrElse(it) { "" } }
        b.rows.forEachIndexed { r, row -> out.add(MdBlock.TRow(List(ncol) { row.getOrElse(it) { "" } }, r, r == b.rows.size - 1, w, head)) }
    }
    return out
}

@Composable
private fun MdTableRow(b: MdBlock.TRow, mk: ir.moalem28.app.ui.components.InlineMarks) {
    val cs = MaterialTheme.colorScheme
    val pr = LocalReadPrefs.current
    val cellAlign = when (pr.align) { "center" -> TextAlign.Center; "left" -> TextAlign.Left; "right" -> TextAlign.Right; else -> TextAlign.Start }
    val rad = 14.dp
    val shape = RoundedCornerShape(
        topStart = if (b.r == 0) rad else 0.dp, topEnd = if (b.r == 0) rad else 0.dp,
        bottomStart = if (b.last) rad else 0.dp, bottomEnd = if (b.last) rad else 0.dp,
    )
    // v2.5: header tinted with the subject colour, zebra rows with a faint wash of it.
    val tt = tableTones(LocalLessonAccent.current ?: cs.primary)
    val bg = if (b.r == 0) tt.head else if (b.r % 2 == 0) tt.zebra else cs.surfaceContainer
    val line = cs.outlineVariant
    val texts = remember(b, mk) { b.cells.map { if (b.r == 0) AnnotatedString(ir.moalem28.app.ui.components.stripInline(it).replace("<br>", "\n").fa()) else inline(it, mk) } }
    val style = MaterialTheme.typography.bodyMedium.copy(textAlign = if (b.r == 0) TextAlign.Center else cellAlign)
    // Perf (v2.4): no IntrinsicSize.Min. Equal-height cells used to need an intrinsic pre-measure of every cell
    // (each Text laid out twice per row, on every row that scrolled in). The row now measures each cell once;
    // the row background and the cell dividers are drawn by the row itself, so the grid looks the same.
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = if (b.r == 0) 8.dp else 0.dp, bottom = if (b.last) 8.dp else 0.dp)
            .fillMaxWidth().clip(shape).background(bg)
            .drawWithCache {
                val stroke = 0.5.dp.toPx()
                val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                val xs = FloatArray((b.weights.size - 1).coerceAtLeast(0))
                var acc = 0f
                for (i in xs.indices) { acc += b.weights[i]; xs[i] = if (rtl) size.width * (1f - acc) else size.width * acc }
                onDrawBehind {
                    for (x in xs) drawLine(line, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x, size.height), stroke)
                    if (!b.last) drawLine(line, androidx.compose.ui.geometry.Offset(0f, size.height - stroke / 2), androidx.compose.ui.geometry.Offset(size.width, size.height - stroke / 2), stroke)
                }
            }
            .border(0.5.dp, line, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        texts.forEachIndexed { c, t ->
            Text(
                t, color = if (b.r == 0) tt.headFg else cs.onSurface,
                fontWeight = if (b.r == 0) FontWeight.Black else if (c == 0) FontWeight.Bold else null,
                style = style,
                modifier = Modifier.weight(b.weights[c]).padding(horizontal = 8.dp, vertical = 7.dp),
            )
        }
    }
}

private val sepCell = Regex("^:?-{2,}:?$")

/** Splits a `| a | b |` row into cells (tolerates missing outer pipes). */
private fun tableCells(line: String): List<String> {
    var t = line.trim()
    if (t.startsWith("|")) t = t.substring(1)
    if (t.endsWith("|")) t = t.dropLast(1)
    return t.split("|").map { it.trim() }
}

fun parseBlocks(body: String): List<MdBlock> {
    val out = mutableListOf<MdBlock>()
    val lines = body.lines()
    var i = 0
    while (i < lines.size) {
        val t = lines[i].trim()
        when {
            t.isEmpty() -> i++
            t.startsWith("|") -> {
                val rows = mutableListOf<List<String>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    val cells = tableCells(lines[i])
                    // skip any |---|:--:| separator row, wherever it appears
                    if (!cells.filter { it.isNotEmpty() }.let { it.isNotEmpty() && it.all { c -> c.replace(" ", "").matches(sepCell) } }) rows.add(cells)
                    i++
                }
                if (rows.isNotEmpty()) out.add(MdBlock.Table(rows))
            }
            t.startsWith("#") -> { out.add(MdBlock.H(t.trimStart('#').trim())); i++ }
            t.startsWith("- ") || t.startsWith("* ") || t.startsWith("• ") -> { out.add(MdBlock.Li(t.substring(2).trim())); i++ }
            t.matches(Regex("^[0-9۰-۹]+[.)]\\s.*")) -> { out.add(MdBlock.Li(t)); i++ }
            t.startsWith(">") -> {
                val q = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) { val x = lines[i].trim().trimStart('>').trim().removePrefix("نکته تستی:").trim(); if (x.isNotEmpty()) q.add(x); i++ }
                out.add(MdBlock.Quote(q.joinToString("\n")))
            }
            else -> { out.add(MdBlock.P(t)); i++ }
        }
    }
    return out
}

/** Lesson inline markup: **bold**, ==highlight==, __underline__ (see [ir.moalem28.app.ui.components.styledInline]). */
fun inline(text: String, mark: ir.moalem28.app.ui.components.InlineMarks = ir.moalem28.app.ui.components.PlainMarks): AnnotatedString =
    ir.moalem28.app.ui.components.styledInline(text.replace("<br>", "\n").replace("<br/>", "\n").fa(), mark)

/**
 * Marker styles for lesson text: **x** bold in the subject accent (with a soft tint of the reader's highlight
 * colour when «هایلایت نکات مهم» is on), ==x== full highlight, __x__ accent underline (when «زیرخط» is on).
 */
@Composable
fun markStyle(): ir.moalem28.app.ui.components.InlineMarks =
    ir.moalem28.app.ui.components.inlineMarks(LocalLessonAccent.current ?: MaterialTheme.colorScheme.primary, tintBold = true)

/** Table colours from the lesson accent: header band + its text (≥4.5:1) and the zebra wash. */
data class TableTones(val head: Color, val headFg: Color, val zebra: Color)

@Composable
fun tableTones(accent: Color): TableTones {
    val cs = MaterialTheme.colorScheme
    return remember(accent, cs.surfaceContainer, cs.onSurface) {
        val dark = cs.isDark
        val head = lerpColor(cs.surfaceContainer, accent, if (dark) 0.34f else 0.20f)
        val fg = ir.moalem28.app.ui.theme.fixContrast(if (dark) lerpColor(accent, Color.White, 0.65f) else lerpColor(accent, Color.Black, 0.45f), head, 4.5f)
        TableTones(head, fg, lerpColor(cs.surfaceContainer, accent, if (dark) 0.09f else 0.05f))
    }
}

/** Accent of the subject being read (lesson headings, bullets, table header). */
val LocalLessonAccent = androidx.compose.runtime.compositionLocalOf<Color?> { null }

@Composable
fun RenderBlock(b: MdBlock) {
    val accent = LocalLessonAccent.current ?: MaterialTheme.colorScheme.primary
    val cs = MaterialTheme.colorScheme
    val pr = LocalReadPrefs.current
    val mk = markStyle()
    val memo = remember(b, mk) { HashMap<String, AnnotatedString>() }
    fun inline(t: String) = memo.getOrPut(t) { inline(t, mk) }
    val pad = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
    val compact = ir.moalem28.app.ui.components.Compact.on
    val hp = if (compact) 8.dp else 18.dp
    when (b) {
        is MdBlock.H -> {
            // Section header in the subject colour (contrast-fixed), with a coloured bar and a faint tinted band.
            val hcol = remember(accent, cs.background) { ir.moalem28.app.ui.theme.fixContrast(accent, cs.background, 4.5f) }
            Row(
                Modifier.padding(start = if (compact) 6.dp else 14.dp, end = if (compact) 6.dp else 14.dp, top = if (compact) 10.dp else 22.dp, bottom = if (compact) 2.dp else 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (cs.isDark) 0.12f else 0.07f)).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(width = 5.dp, height = 22.dp).clip(CircleShape).background(ir.moalem28.app.ui.components.compactBrush(Brush.verticalGradient(listOf(accent, lerpColor(accent, cs.secondary, 0.5f))), accent)))
                Spacer(Modifier.width(8.dp))
                Text(inline(b.text), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = hcol, textAlign = pr.textAlign)
            }
        }
        is MdBlock.P -> Text(inline(b.text), Modifier.padding(horizontal = hp, vertical = if (compact) 4.dp else 8.dp).fillMaxWidth(), style = MaterialTheme.typography.bodyLarge, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * if (compact) 1.08f else 1.25f)
        is MdBlock.Li -> Row(Modifier.padding(horizontal = hp, vertical = if (compact) 3.dp else 5.dp)) {
            Text(if (compact) "• " else "•  ", color = accent, fontWeight = FontWeight.Black)
            Text(inline(b.text), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * if (compact) 1.0f else 1.12f)
        }
        is MdBlock.Quote -> {
            val hl = currentHighlight()
            val boxBg = if (pr.highlight) hl.soft else cs.primary.copy(alpha = 0.07f)
            val stroke = if (pr.highlight) hl.stroke else cs.primary.copy(alpha = 0.5f)
            val titleCol = if (!pr.highlight) cs.primary else if (cs.isDark) hl.stroke else lerpColor(hl.stroke, Color.Black, 0.35f)
            Column(
                Modifier.padding(horizontal = if (compact) 6.dp else 16.dp, vertical = if (compact) 4.dp else 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(boxBg).border(if (compact) 2.dp else 1.5.dp, stroke, RoundedCornerShape(14.dp)).padding(if (compact) 7.dp else 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = titleCol, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("نکته تستی", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = titleCol)
                }
                b.text.split("\n").forEach { line ->
                    Row(Modifier.padding(top = 6.dp)) {
                        Text("•  ", color = titleCol)
                        Text(
                            inline(line), Modifier.weight(1f), color = cs.onSurface,
                            style = MaterialTheme.typography.bodyMedium.copy(textDecoration = if (pr.underline) TextDecoration.Underline else null, fontWeight = FontWeight.Medium),
                        )
                    }
                }
            }
        }
        is MdBlock.Table -> if (compact) StackedTable(b.rows.firstOrNull().orEmpty(), b.rows.drop(1), mk) else MdTableView(b.rows, mk)
        is MdBlock.TRow -> if (compact) { if (b.r > 0) StackedTable(b.head, listOf(b.cells), mk) } else MdTableRow(b, mk)
    }
}

/**
 * Small-screen tables: every row becomes a card of «header: value» lines (the first column as the card's title),
 * so nothing scrolls sideways on a 240px-wide screen.
 */
@Composable
fun StackedTable(head: List<String>, rows: List<List<String>>, mk: ir.moalem28.app.ui.components.InlineMarks) {
    val cs = MaterialTheme.colorScheme
    val heads = remember(head) { head.map { ir.moalem28.app.ui.components.stripInline(it).replace("<br>", " ").fa() } }
    Column(Modifier.padding(horizontal = 6.dp, vertical = 3.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEach { row ->
            val shape = RoundedCornerShape(8.dp)
            Column(Modifier.fillMaxWidth().clip(shape).background(cs.surfaceContainer).border(1.dp, cs.outline.copy(alpha = 0.7f), shape).padding(horizontal = 8.dp, vertical = 5.dp)) {
                row.forEachIndexed { c, cell ->
                    if (cell.isBlank()) return@forEachIndexed
                    val h = heads.getOrElse(c) { "" }
                    val text = remember(cell, h, c, mk) {
                        androidx.compose.ui.text.buildAnnotatedString {
                            if (h.isNotBlank() && !(c == 0 && heads.size > 1)) {
                                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Black, color = cs.primary)); append(h); append(": "); pop()
                            }
                            append(inline(cell, mk))
                        }
                    }
                    Text(
                        text, Modifier.fillMaxWidth().padding(vertical = 1.dp),
                        style = if (c == 0 && heads.size > 1) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                        color = cs.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * Real grid table: bordered cells, styled header row, wrapping text, columns sized by content
 * (with a minimum), equal heights per row, horizontal scroll when wider than the screen (RTL order kept).
 */
@Composable
fun MdTableView(rows: List<List<String>>, mk: ir.moalem28.app.ui.components.InlineMarks) {
    if (rows.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val pr = LocalReadPrefs.current
    val ncol = rows.maxOf { it.size }.coerceAtLeast(1)
    val norm = remember(rows) { rows.map { r -> List(ncol) { r.getOrElse(it) { "" } } } }
    // Same table look everywhere (v2.5): subject-tinted header, faintly tinted zebra rows, outlineVariant grid.
    val tt = tableTones(LocalLessonAccent.current ?: cs.primary)
    val head = tt.head
    val headFg = tt.headFg
    val line = cs.outlineVariant
    val zebra = tt.zebra
    val cellAlign = when (pr.align) { "center" -> TextAlign.Center; "left" -> TextAlign.Left; "right" -> TextAlign.Right; else -> TextAlign.Start }
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val viewport = constraints.maxWidth
            val scroll = rememberScrollState()
            Column {
                Box(Modifier.clip(shape).background(cs.surfaceContainer).border(1.dp, cs.outline.copy(alpha = 0.55f), shape).horizontalScroll(scroll)) {
                    TableGrid(norm.size, ncol, viewport) {
                        norm.forEachIndexed { r, row ->
                            row.forEach { cell ->
                                Box(
                                    Modifier
                                        .background(if (r == 0) head else if (r % 2 == 0) zebra else Color.Transparent)
                                        .border(0.5.dp, line)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(
                                        if (r == 0) AnnotatedString(ir.moalem28.app.ui.components.stripInline(cell).replace("<br>", "\n").fa()) else inline(cell, mk),
                                        color = if (r == 0) headFg else cs.onSurface,
                                        fontWeight = if (r == 0) FontWeight.Black else null,
                                        style = MaterialTheme.typography.bodyMedium.copy(textAlign = if (r == 0) TextAlign.Center else cellAlign),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
                if (scroll.maxValue > 0) Text(
                    "جدول پهن است؛ برای دیدن ستون‌های دیگر آن را به چپ و راست بکش.",
                    Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Lays out rows×cols cells. Column width = content width clamped to [min, cap]; if the
 * preferred widths fit the viewport they are stretched to fill it, else shrunk towards the
 * minimum (wrapping text), else kept at the minimum and the table scrolls. Each row takes the
 * height of its tallest cell, and every cell in that row is given that height.
 */
@Composable
private fun TableGrid(rows: Int, cols: Int, viewport: Int, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val minCol = with(d) { 64.dp.roundToPx() }
    val cap = max(with(d) { 260.dp.roundToPx() }, (viewport * 0.75f).toInt())
    Layout(content) { ms, _ ->
        val pref = IntArray(cols); val mn = IntArray(cols)
        for (r in 0 until rows) for (c in 0 until cols) {
            val m = ms[r * cols + c]
            pref[c] = max(pref[c], m.maxIntrinsicWidth(Constraints.Infinity))
            mn[c] = max(mn[c], m.minIntrinsicWidth(Constraints.Infinity))
        }
        for (c in 0 until cols) { mn[c] = mn[c].coerceIn(minCol, cap); pref[c] = pref[c].coerceIn(mn[c], cap) }
        val sumPref = pref.sum(); val sumMin = mn.sum()
        val w = IntArray(cols)
        when {
            viewport <= 0 || viewport == Constraints.Infinity -> pref.copyInto(w)
            sumPref <= viewport -> { val extra = viewport - sumPref; for (c in 0 until cols) w[c] = pref[c] + (extra.toLong() * pref[c] / sumPref).toInt() }
            sumMin <= viewport -> {
                val room = viewport - sumMin; val flex = (sumPref - sumMin).coerceAtLeast(1)
                for (c in 0 until cols) w[c] = mn[c] + (room.toLong() * (pref[c] - mn[c]) / flex).toInt()
            }
            else -> mn.copyInto(w)
        }
        // give rounding leftovers to the last column so the grid fills the viewport exactly
        if (viewport in 1 until Constraints.Infinity && w.sum() < viewport && sumMin <= viewport) w[cols - 1] += viewport - w.sum()
        val rowH = IntArray(rows) { r -> (0 until cols).maxOf { c -> ms[r * cols + c].maxIntrinsicHeight(w[c]) } }
        val ps = ms.mapIndexed { i, m -> m.measure(Constraints.fixed(w[i % cols], rowH[i / cols])) }
        val totalW = w.sum(); val totalH = rowH.sum()
        layout(totalW, totalH) {
            var y = 0
            for (r in 0 until rows) {
                var x = 0
                for (c in 0 until cols) { ps[r * cols + c].placeRelative(x, y); x += w[c] }
                y += rowH[r]
            }
        }
    }
}

// ---------- past exams ----------
@Composable
fun PastHomeScreen(c: Content, st: UserState, nav: NavHostController) {
    val mine = c.past.filter { c.pastFits(st.jobId, it) }
    val groups = mine.map { it.group.ifBlank { it.exam } }.distinct()
    var selSaved by rememberSaveable { mutableStateOf("") }
    // A saved group that no longer exists (content / job changed) falls back to «همه» instead of an empty list.
    val sel = selSaved.takeIf { it in groups } ?: ""
    val keyed = mine.sumOf { e -> e.questions.count { it.answer >= 0 } }
    ScreenList(
        title = "اصل سؤالات ادوار",
        subtitle = "${c.job(st.jobId)?.title ?: ""} • ${mine.size.fa()} دفترچه • ${mine.sumOf { it.questions.size }.fa()} سؤال",
        onBack = { nav.popBackStack() },
        header = {
            Spacer(Modifier.height(10.dp))
            WrapRow {
                AppChip(selected = sel == "", onClick = { selSaved = "" }, label = { Text("همه") })
                groups.forEach { g -> AppChip(selected = sel == g, onClick = { selSaved = g }, label = { Text(g.fa()) }) }
            }
            Spacer(Modifier.height(8.dp))
            if (keyed > 0) Button(onClick = { nav.go(quizRoute("pastall:${st.jobId}", 30)) }) { Icon(Icons.Rounded.PlayArrow, null); Text(" آزمون ترکیبی ۳۰ سؤالی از ادوار") }
        },
    ) {
        if (mine.isEmpty()) item { EmptyState(AppIcons.Past, "برای رشته تو هنوز دفترچه‌ای نیست", "دفترچه‌های ادوار به‌مرور اضافه می‌شوند.") }
        item { Text("کلیدها غیررسمی و احتمالی‌اند.", Modifier.padding(horizontal = 22.dp, vertical = 2.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        val list = mine.filter { sel == "" || it.group.ifBlank { it.exam } == sel }
        items(list, key = { it.id }) { e ->
            val k = e.questions.count { it.answer >= 0 }
            FancyCard(onClick = { nav.go("past/${e.id}") }, accent = ir.moalem28.app.ui.components.vividFor(e.group.ifBlank { e.exam })) {
                Text("${e.exam} — ${e.year.fa()}", fontWeight = FontWeight.Black)
                Text("${e.questions.size.fa()} سؤال • ${k.fa()} با کلید" + if (e.organizer.isNotBlank()) " • ${e.organizer}" else "", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun PastExamScreen(c: Content, id: String, nav: NavHostController) {
    val e = c.pastExam(id) ?: run { NotFoundScreen(nav, "این دفترچه پیدا نشد"); return }
    val bySub = e.questions.groupBy { it.subjectId }
    ScreenList(title = "${e.exam} ${e.year.fa()}", subtitle = "${e.questions.size.fa()} سؤال" + if (e.organizer.isNotBlank()) " • ${e.organizer}" else "", onBack = { nav.popBackStack() }, header = {
        Spacer(Modifier.height(10.dp))
        Button(onClick = { nav.go(quizRoute("past:${e.id}", e.questions.size)) }) { Icon(Icons.Rounded.PlayArrow, null); Text(" شبیه‌ساز کل دفترچه") }
    }) {
        item { SectionTitle("تمرین درس‌به‌درس") }
        items(bySub.entries.toList(), key = { it.key.ifBlank { "_" } }) { (sid, qs) ->
            val title = c.subject(sid)?.title ?: qs.first().section.ifBlank { "سایر" }
            val shared = c.domainOf(sid)?.title ?: ""
            val sc = if (c.subject(sid) != null) subjectColor(sid) else MaterialTheme.colorScheme.primary
            FancyCard(onClick = { nav.go(quizRoute("pastsec:${e.id}|$sid", qs.size)) }, accent = sc) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(subjectIcon(sid), sc, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title.fa(), fontWeight = FontWeight.Bold)
                        if (shared.isNotBlank()) Text(shared.fa(), style = MaterialTheme.typography.labelSmall)
                    }
                    Pill("${qs.size.fa()} سؤال", sc)
                }
            }
        }
    }
}

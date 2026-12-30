package ir.moalem28.app.ui.screens

import androidx.compose.runtime.collectAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Style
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.Bullet
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.IconBadge
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.SmoothBar
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.iconFor
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.EmptyState
import ir.moalem28.app.ui.components.subjectIcon
import ir.moalem28.app.ui.components.lerpColor
import ir.moalem28.app.ui.theme.subjectColor
import ir.moalem28.app.ui.components.cheapContentSize
import ir.moalem28.app.ui.theme.readableOn
import ir.moalem28.app.ui.theme.isDark
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import ir.moalem28.app.data.Sharing
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.Motion
import ir.moalem28.app.ui.components.ShareBadge
import ir.moalem28.app.ui.components.StaggerIndex
import ir.moalem28.app.ui.components.pressable
import ir.moalem28.app.ui.components.staggerIn
import ir.moalem28.app.ui.components.FactSheet
import ir.moalem28.app.ui.components.cardGrid
import ir.moalem28.app.ui.components.gridColumns

@Composable
fun DomainsScreen(c: Content, st: UserState, nav: NavHostController) {
    val cols = gridColumns()
    val job = c.job(st.jobId)
    val specialIds = c.jobs.map { it.domainId }.toSet()
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 all, 1 common to all jobs, 2 shared by several
    val commonAll = remember(c) { Sharing.commonToAll(c) }
    val several = remember(c) { c.allSubjects.filter { Sharing.of(c, it.id).isSeveral } }
    ScreenList(
        title = "حیطه‌ها و دروس", subtitle = "همه حیطه‌ها، دروس و سرفصل‌ها — شغل هدف: ${job?.title ?: "—"}",
        header = {
            Spacer(Modifier.height(10.dp))
            WrapRow {
                AppChip(selected = filter == 0, onClick = { filter = 0 }, label = { Text("همه حیطه‌ها") })
                if (commonAll.isNotEmpty()) AppChip(selected = filter == 1, onClick = { filter = 1 }, color = MaterialTheme.colorScheme.primary, label = { Text("دروس مشترک همه رشته‌ها (${commonAll.size.fa()})") })
                if (several.isNotEmpty()) AppChip(selected = filter == 2, onClick = { filter = 2 }, color = MaterialTheme.colorScheme.secondary, label = { Text("مشترک چند رشته (${several.size.fa()})") })
            }
        },
    ) {
        if (filter != 0) {
            val list = if (filter == 1) commonAll else several
            item(key = "f_note_$filter") {
                Text(
                    if (filter == 1) "این دروس در آزمون همه رشته‌ها (${c.jobs.joinToString("، ") { it.title }}) می‌آیند."
                    else "این دروس بین چند رشته مشترک‌اند؛ روی نشان هر درس بزن تا رشته‌ها را ببینی.",
                    Modifier.padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(list, key = { "f_${filter}_${it.id}" }) { s ->
                FancyCard(accent = subjectColor(s.id)) { SubjectRow(c, st, s, nav, showDomain = true) }
            }
            return@ScreenList
        }
        // Orphan domains (their job no longer in the content) are left out; see Content.visibleDomains.
        val ordered = c.visibleDomains.sortedBy { d ->
            when {
                d.id !in specialIds -> 0
                d.id == job?.domainId -> 1
                else -> 2
            }
        }
        cardGrid(ordered, if (cols >= 3) 2 else 1, key = { it.id }) { d ->
            val total = d.subjects.sumOf { it.topics.size }
            val done = d.subjects.sumOf { s -> s.topics.count { it.id in st.done } }
            val mine = d.id !in specialIds || d.id == job?.domainId
            val dcol = if (mine) d.subjects.firstOrNull()?.let { subjectColor(it.id) } ?: MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            FancyCard(accent = dcol) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(iconFor(d.icon), dcol)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.title.fa(), fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                        Text(d.share.fa(), style = MaterialTheme.typography.labelMedium, color = dcol)
                    }
                    if (!mine) Pill("شغل دیگر", MaterialTheme.colorScheme.outline)
                }
                // The «مشترک …» badge is shown once on the domain header when every subject shares it;
                // the subject rows below then don't repeat it (it was a noisy orange pill on every row).
                val domainShare = d.subjects.firstOrNull()?.let { f -> Sharing.of(c, f.id).takeIf { sh -> sh.label.isNotBlank() && d.subjects.all { Sharing.of(c, it.id).count == sh.count } } }
                    ?: if (d.id in Content.COMMON_DOMAINS) d.subjects.firstOrNull()?.let { Sharing.of(c, it.id) }?.takeIf { it.label.isNotBlank() } else null
                domainShare?.let { sh -> Spacer(Modifier.height(6.dp)); ShareBadge(sh, big = sh.isAll) }
                if (d.description.isNotBlank()) {
                    // Collapsed: one clean summary line (no raw markup); tap to open the full colour-coded sheet.
                    var open by rememberSaveable("desc_${d.id}") { mutableStateOf(false) }
                    val line = remember(d.description) { ir.moalem28.app.ui.components.summaryLine(d.description) }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { open = !open }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            line.fa(), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (open) "بستن" else "جزئیات", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = dcol)
                    }
                    AnimatedVisibility(open) {
                        Box(Modifier.padding(top = 6.dp)) { FactSheet(d.description, dcol, style = MaterialTheme.typography.bodySmall) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SmoothBar(if (total == 0) 0f else done.toFloat() / total, color = dcol)
                Text("${done.fa()} از ${total.fa()} سرفصل", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(6.dp))
                d.subjects.forEachIndexed { i, s ->
                    StaggerIndex(i + 1) { Box(Modifier.staggerIn(80)) { SubjectRow(c, st, s, nav, showShare = domainShare == null) } }
                }
            }
        }
    }
}

/** One subject line: icon, title, share badge (tap → job names), progress, question count. */
@Composable
fun SubjectRow(c: Content, st: UserState, s: ir.moalem28.app.data.Subject, nav: NavHostController, showDomain: Boolean = false, showShare: Boolean = true) {
    val sd = s.topics.count { it.id in st.done }
    val sc = subjectColor(s.id)
    val full = sd == s.topics.size && sd > 0
    val share = Sharing.of(c, s.id)
    var showJobs by rememberSaveable(s.id) { mutableStateOf(false) }
    Column(
        Modifier.padding(vertical = 3.dp).fillMaxWidth().cheapContentSize().clip(RoundedCornerShape(14.dp))
            .background(sc.copy(alpha = if (MaterialTheme.colorScheme.isDark) 0.14f else 0.07f))
            .pressable(onClick = { nav.go("subject/${s.id}") })
            .padding(vertical = 8.dp, horizontal = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // v2.5: the subject emblem (own hue + icon) inside a ring of its progress.
            ir.moalem28.app.ui.components.SubjectEmblem(s.id, if (ir.moalem28.app.ui.components.Compact.on) 32.dp else 40.dp, progress = if (s.topics.isEmpty()) null else sd.toFloat() / s.topics.size)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title.fa(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (showDomain) c.domainOf(s.id)?.let { Text(it.title.fa(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (showShare && share.label.isNotBlank()) ShareBadge(share, Modifier.padding(top = 3.dp)) { showJobs = !showJobs }
                if (s.topics.isNotEmpty()) SmoothBar(sd.toFloat() / s.topics.size, color = sc, height = 4.dp, modifier = Modifier.padding(top = 4.dp))
            }
            Spacer(Modifier.width(6.dp))
            if (full) Icon(Icons.Rounded.CheckCircle, "کامل", tint = sc)
            else if (s.questions > 0) Pill("${s.questions.fa()} سؤال", sc)
        }
        AnimatedVisibility(showJobs) {
            Text("رشته‌ها: ${share.names}".fa(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 44.dp, top = 4.dp))
        }
    }
}

@Composable
fun SubjectScreen(c: Content, st: UserState, vm: AppViewModel, id: String, nav: NavHostController) {
    val s = c.subject(id) ?: run { NotFoundScreen(nav, "این درس پیدا نشد"); return }
    val d = c.domainOf(id)
    val done = s.topics.count { it.id in st.done }
    val col = subjectColor(id)
    // Perf (v2.4): counted off the main thread (de-duplicating past questions is costly on first use).
    val poolSize = androidx.compose.runtime.produceState(0, id) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { c.subjectPoolSize(id) }
    }.value
    val codes = remember(id) { c.notesFor(id)?.lessons?.sumOf { it.codes.size } ?: 0 }
    // Was c.pastFor(id) (a pass over every past question) on each recomposition of the header.
    val hasPast = remember(id) { c.past.any { e -> e.questions.any { it.subjectId == id } } }
    ScreenList(
        title = s.title,
        subtitle = d?.title ?: "",
        onBack = { nav.popBackStack() },
        tint = col,
        icon = subjectIcon(id), tint2 = ir.moalem28.app.ui.theme.subjectTones(id).band2,
        trailing = { ir.moalem28.app.ui.components.SubjectEmblem(id, 52.dp, progress = remember(st.planDone, st.done) { subjectProgress(c, st, id) }) },
        header = {
            val share = Sharing.of(c, id)
            if (share.label.isNotBlank()) {
                var showJobs by rememberSaveable { mutableStateOf(share.isSeveral) }
                Spacer(Modifier.height(8.dp))
                ShareBadge(share, big = true) { showJobs = !showJobs }
                AnimatedVisibility(showJobs) {
                    Text(
                        (if (share.isAll) "در آزمون همه رشته‌ها: " else "مشترک بین: ") + share.names,
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SmoothBar(if (s.topics.isEmpty()) 0f else done.toFloat() / s.topics.size, color = col)
            Spacer(Modifier.height(6.dp))
            Text(
                "${done.fa()} از ${s.topics.size.fa()} سرفصل خوانده شد" + if (s.questions > 0) " • ${s.questions.fa()} سؤال در ۱۴۰۴" else "",
                 style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(10.dp))
            val filled = ButtonDefaults.buttonColors(containerColor = col, contentColor = readableOn(col))
            WrapRow(spacing = 8.dp) {
                if (c.notesFor(id) != null) Button(onClick = { nav.go("notes/$id") }, colors = filled) {
                    Icon(Icons.Rounded.MenuBook, null); Spacer(Modifier.width(6.dp)); Text("درسنامه")
                }
                if (poolSize > 0) Button(onClick = { nav.go("quizset/$id") }, colors = filled) {
                    Icon(Icons.Rounded.Quiz, null); Spacer(Modifier.width(6.dp)); Text("تست درس (${poolSize.fa()})")
                }
                if (codes > 0) OutlinedButton(onClick = { nav.go("codes/$id") }) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = col); Spacer(Modifier.width(6.dp)); Text("همه کدینگ‌ها (${codes.fa()})")
                }
                if (hasPast) OutlinedButton(onClick = { nav.go(quizRoute("pastsub:$id", 20)) }) {
                    Icon(Icons.Rounded.History, null, tint = col); Spacer(Modifier.width(6.dp)); Text("ادوار")
                }
                OutlinedButton(onClick = { nav.go("flash/$id") }) {
                    Icon(Icons.Rounded.Style, null, tint = col); Spacer(Modifier.width(6.dp)); Text("فلش‌کارت")
                }
            }
        },
    ) {
        if (s.note.isNotBlank()) item(key = "note") {
            FancyCard(accent = col) { FactSheet(s.note, col) }
        }
        if (s.bookIds.isNotEmpty()) {
            item { SectionTitle("منابع این درس", color = col) }
            items(s.bookIds) { bid ->
                val b = c.book(bid) ?: return@items
                FancyCard(onClick = { nav.go("books/$bid") }, accent = col) {
                    Text(b.title.fa(), fontWeight = FontWeight.Bold)
                    Text("نویسنده/مؤلف: ${b.author.fa()}", style = MaterialTheme.typography.bodySmall)
                    Text("ناشر: ${b.publisher.fa()}", style = MaterialTheme.typography.bodySmall)
                    if (b.scope.isNotBlank()) BookScope(b.scope, col)
                    if (!b.verified) Pill("قبل از خرید با دفترچه چک شود", MaterialTheme.colorScheme.tertiary, Modifier.padding(top = 6.dp))
                }
            }
        }
        item { SectionTitle("سرفصل‌ها و نکات کلیدی", color = col) }
        if (s.topics.isEmpty()) item { EmptyState(Icons.Rounded.MenuBook, "برای این درس سرفصلی ثبت نشده", "از دکمه‌های بالا درسنامه و تست را ببین.", col) }
        items(s.topics, key = { it.id }) { t ->
            var open by rememberSaveable(t.id) { mutableStateOf(false) }
            val checked = t.id in st.done
            FancyCard(accent = col) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.toggleTopic(t.id) }) {
                        Icon(
                            if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = "خوانده شد", tint = col,
                        )
                    }
                    Text(t.title.fa(), Modifier.weight(1f).clickable { open = !open }, fontWeight = FontWeight.Bold)
                    val chev by animateFloatAsState(if (open) 180f else 0f, Motion.tw(260), label = "chev")
                    IconButton(onClick = { open = !open }) { Icon(Icons.Rounded.ExpandMore, null, Modifier.graphicsLayer { rotationZ = chev }) }
                }
                AnimatedVisibility(open, enter = if (Motion.reduce) fadeIn(tween(0)) else expandVertically() + fadeIn(), exit = if (Motion.reduce) fadeOut(tween(0)) else shrinkVertically() + fadeOut()) {
                    Column(Modifier.padding(top = 4.dp)) { t.points.forEach { Bullet(it.fa(), col) } }
                }
            }
        }
    }
}

/** Shown instead of a blank page when a route points at content that no longer exists. */
@Composable
fun NotFoundScreen(nav: NavHostController, what: String) {
    // Small-screen mode adds notes / past exams after the first screen: until then, «loading», not «not found».
    val full by ir.moalem28.app.data.ContentRepo.fullLoaded.collectAsState()
    if (!full) { LoadingNotes(nav); return }
    ScreenList(title = what, subtitle = "", onBack = { nav.popBackStack() }) {
        item { EmptyState(Icons.Rounded.MenuBook, what, "شاید محتوای برنامه به‌روز شده باشد؛ برگرد و دوباره انتخاب کن.") }
    }
}

@Composable
fun FlashScreen(c: Content, id: String, nav: NavHostController) {
    val s = c.subject(id) ?: run { NotFoundScreen(nav, "این درس پیدا نشد"); return }
    // The shuffle seed is saved with the index: after rotation / process death the deck keeps its order,
    // so the saved index still points at the same card (it used to be re-shuffled).
    val seed = rememberSaveable(id) { kotlin.random.Random.nextLong() }
    val cards = remember(id, seed) { s.topics.flatMap { t -> t.points.map { t.title to it } }.shuffled(kotlin.random.Random(seed)) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }
    val cs = MaterialTheme.colorScheme
    val col = subjectColor(id)
    ScreenList(title = "فلش‌کارت", subtitle = s.title, onBack = { nav.popBackStack() }, tint = col) {
        if (cards.isEmpty()) {
            item { EmptyState(Icons.Rounded.Style, "برای این درس کارتی نیست", "کارت‌ها از نکات سرفصل‌ها ساخته می‌شوند.", col) }
            return@ScreenList
        }
        item {
            // Next/previous card slides in (RTL: forward comes from the left); each card flips in 3D on tap.
            AnimatedContent(
                targetState = index, label = "card",
                transitionSpec = {
                    if (Motion.reduce) fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                    else (slideInHorizontally(tween(320)) { w -> if (forward) -w else w } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(320)) { w -> if (forward) w / 2 else -w / 2 } + fadeOut(tween(200)))
                },
            ) { i ->
                val (front, back) = cards[i % cards.size]
                var flipped by rememberSaveable(i) { mutableStateOf(false) }
                val rot by animateFloatAsState(
                    if (flipped) 180f else 0f,
                    if (Motion.reduce) tween(0) else spring(dampingRatio = 0.72f, stiffness = 180f), label = "flip",
                )
                // Fixed 320dp card; long text (or a large font scale) scrolls inside instead of being clipped.
                val frontBg = Brush.linearGradient(listOf(col, lerpColor(col, Color.Black, 0.25f)))
                val backBg = Brush.linearGradient(listOf(lerpColor(cs.surface, col, if (cs.isDark) 0.30f else 0.14f), cs.surfaceContainerLow))
                val showBack = rot > 90f
                Box(
                    Modifier.padding(20.dp).fillMaxWidth().widthIn(max = 520.dp)
                        // ~half the screen height (landscape phones are only ~360dp tall); long text scrolls inside
                        .height((androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.5f).dp.coerceIn(200.dp, 380.dp))
                        .graphicsLayer {
                            rotationY = rot; cameraDistance = 14f * density
                            // a little lift at mid-flip
                            val lift = 1f + 0.04f * kotlin.math.sin(Math.toRadians(rot.toDouble())).toFloat()
                            scaleX = lift; scaleY = lift
                        }
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (!showBack) frontBg else backBg)
                        .border(2.dp, col.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
                        .clickable { flipped = !flipped },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (!showBack) front.fa() else back.fa(),
                            modifier = Modifier.fillMaxWidth().graphicsLayer { rotationY = if (showBack) 180f else 0f },
                            color = if (!showBack) readableOn(col) else cs.onSurface, textAlign = TextAlign.Center,
                            style = if (!showBack) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        item {
            Text("${(index % cards.size + 1).fa()} از ${cards.size.fa()} — برای دیدن پاسخ روی کارت بزن", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { forward = false; index = (index - 1 + cards.size) % cards.size }, modifier = Modifier.weight(1f)) { Text("قبلی", maxLines = 1) }
                Button(onClick = { forward = true; index = (index + 1) % cards.size }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = col, contentColor = readableOn(col))) { Text("بعدی", maxLines = 1) }
            }
        }
    }
}


/** Placeholder while notes.json / past.json are still loading in the background (small-screen mode). */
@Composable
fun LoadingNotes(nav: NavHostController?) {
    ScreenList(title = "در حال بارگذاری…", subtitle = "درسنامه‌ها و سؤالات ادوار", onBack = nav?.let { n -> { n.popBackStack(); Unit } }) {
        item { Text("در حال بارگذاری درسنامه‌ها… چند لحظه صبر کن.", Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
    }
}

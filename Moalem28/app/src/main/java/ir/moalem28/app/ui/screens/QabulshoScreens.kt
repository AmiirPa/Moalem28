package ir.moalem28.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.QDoc
import ir.moalem28.app.data.QIndex
import ir.moalem28.app.data.QLesson
import ir.moalem28.app.data.QSubject
import ir.moalem28.app.data.Qabulsho
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.Collapsible
import ir.moalem28.app.ui.components.FactSheet
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.IconBadge
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.theme.harmony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * «اپ‌های قبول شو»: three separate apps inside معلم ۲۸, each under its exact Bazaar name.
 * Routes: qhub → qapp/{app} → qsub/{app}/{sid} → qles/{app}/{sid}/{ci}/{li} → qquiz/{app}/{sid}/{ci}/{li}
 *         qdocs/{app}/{kind}  (kind = res: exam resources, iv: interview)
 */

private val AppIcons = listOf(Icons.Rounded.School, Icons.Rounded.Work, Icons.Rounded.AutoStories)

@Composable
private fun qIndex(appId: String): QIndex? {
    val ctx = LocalContext.current
    val v by produceState<QIndex?>(null, appId) { value = withContext(Dispatchers.IO) { Qabulsho.index(ctx, appId) } }
    return v
}

@Composable
private fun qSubject(appId: String, sid: String): Pair<Boolean, QSubject?> {
    val ctx = LocalContext.current
    val v by produceState<Pair<Boolean, QSubject?>>(false to null, appId, sid) { value = true to withContext(Dispatchers.IO) { Qabulsho.subject(ctx, appId, sid) } }
    return v
}

@Composable
private fun Loading() {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text("در حال بارگذاری…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun appColorIndex(appId: String) = Qabulsho.apps.indexOfFirst { it.id == appId }.coerceAtLeast(0)

/** The section: three cards, one per app, each opening that app on its own. */
@Composable
fun QHubScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    val indexes by produceState<List<QIndex?>>(emptyList()) {
        value = withContext(Dispatchers.IO) { Qabulsho.apps.map { Qabulsho.index(ctx, it.id) } }
    }
    ScreenList(title = "اپ‌های قبول شو", subtitle = "سه اپلیکیشن کامل، هر کدام جدا", onBack = { nav.popBackStack() }) {
        Qabulsho.apps.forEachIndexed { i, app ->
            item(key = "app_${app.id}") {
                val col = harmony(i * 2)
                val idx = indexes.getOrNull(i)
                FancyCard(onClick = { nav.go("qapp/${app.id}") }, accent = col) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(AppIcons[i], col)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (idx != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${idx.subjectCount.fa()} درس • ${idx.n.fa()} تست" + (if (idx.interview != null) " • مصاحبه" else ""),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "note") {
            Text(
                "محتوای کامل هر سه اپ، بدون قفل. فقط برای استفاده شخصی.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

/** App «logo»: a big rounded tile, like an app icon on the home screen. */
@Composable
private fun AppLogo(icon: ImageVector, col: Color) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.size(58.dp).clip(shape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(col, col.copy(alpha = 0.6f)))).border(1.dp, col.copy(alpha = 0.4f), shape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
}

/** One app's home: its own name, its sections (دروس عمومی / اختصاصی / سال‌های قبل) and extras. */
@Composable
fun QAppScreen(appId: String, nav: NavHostController) {
    val idx = qIndex(appId)
    val app = Qabulsho.apps.firstOrNull { it.id == appId }
    val base = appColorIndex(appId) * 2
    ScreenList(
        title = idx?.name ?: app?.name ?: "قبول شو",
        subtitle = idx?.let { "${it.subjectCount.fa()} درس • ${it.n.fa()} تست" } ?: "",
        onBack = { nav.popBackStack() }, tint = harmony(base),
    ) {
        if (idx == null) { item(key = "ld") { Loading() }; return@ScreenList }
        idx.groups.forEachIndexed { gi, g ->
            item(key = "g$gi") { SectionTitle(g.t, color = harmony(base + gi)) }
            g.s.forEach { s ->
                item(key = "s_${s.id}") {
                    val col = harmony(base + gi)
                    val icon = when { s.x == "past" -> Icons.Rounded.History; s.id.startsWith("zaban") || s.id.startsWith("english") -> Icons.Rounded.Translate; else -> Icons.Rounded.MenuBook }
                    FancyCard(onClick = { nav.go("qsub/$appId/${s.id}") }, accent = col) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon, col, 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.t, fontWeight = FontWeight.Bold)
                                Text("${s.nc.fa()} فصل • ${s.n.fa()} تست", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        if (idx.resources != null || idx.interview != null) {
            item(key = "more_t") { SectionTitle("بیشتر", color = harmony(base + 3)) }
            idx.resources?.let { r ->
                item(key = "res") {
                    FancyCard(onClick = { nav.go("qdocs/$appId/res") }, accent = harmony(base + 3)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.MenuBook, harmony(base + 3), 38.dp); Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { Text(r.t.ifBlank { "منابع آزمون" }, fontWeight = FontWeight.Bold); Text("${r.i.size.fa()} درس • منابع و امتیاز هر درس", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
            idx.interview?.let { iv ->
                item(key = "iv") {
                    FancyCard(onClick = { nav.go("qdocs/$appId/iv") }, accent = harmony(base + 4)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.RecordVoiceOver, harmony(base + 4), 38.dp); Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { Text("مصاحبه", fontWeight = FontWeight.Bold); Text(iv.t, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
        }
    }
}

/** A subject: its chapters, each with its lessons. */
@Composable
fun QSubjectScreen(appId: String, sid: String, nav: NavHostController) {
    val idx = qIndex(appId)
    val (done, sub) = qSubject(appId, sid)
    val ref = idx?.subjectRef(sid)
    val base = appColorIndex(appId) * 2
    val pal = (0 until 8).map { harmony(base + it) }
    ScreenList(
        title = sub?.t ?: ref?.t ?: "درس", subtitle = idx?.name ?: "",
        onBack = { nav.popBackStack() }, tint = harmony(base),
    ) {
        if (sub == null) { item(key = "ld") { if (done) Text("این درس پیدا نشد.", Modifier.padding(20.dp)) else Loading() }; return@ScreenList }
        sub.c.forEachIndexed { ci, ch ->
            val col = pal[ci % pal.size]
            if (ch.l.size == 1) {
                item(key = "c$ci") { LessonCard(ci, ch.t, ch.l[0], col) { nav.go("qles/$appId/$sid/$ci/0") } }
            } else {
                item(key = "ct$ci") { SectionTitle("${(ci + 1).fa()}. ${ch.t}", color = col) }
                ch.l.forEachIndexed { li, l ->
                    item(key = "c${ci}_$li") { LessonCard(null, l.t, l, col) { nav.go("qles/$appId/$sid/$ci/$li") } }
                }
            }
        }
    }
}

@Composable
private fun LessonCard(num: Int?, title: String, l: QLesson, col: Color, onClick: () -> Unit) {
    FancyCard(onClick = onClick, accent = col) {
        Text((if (num != null) "${(num + 1).fa()}. " else "") + title.trim(), fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        WrapRow(spacing = 6.dp) {
            if (l.s.isNotEmpty()) Pill("درسنامه", col)
            if (l.k.isNotEmpty()) Pill("${l.k.size} نکته", col)
            if (l.r.isNotEmpty()) Pill("مرور سریع", col)
            if (l.q.isNotEmpty()) Pill("${l.q.size} تست", col)
        }
    }
}

/** A lesson: tabs درسنامه / نکات تستی / مرور سریع / تست. */
@Composable
fun QLessonScreen(appId: String, sid: String, ci: Int, li: Int, nav: NavHostController) {
    val (done, sub) = qSubject(appId, sid)
    val ch = sub?.c?.getOrNull(ci)
    val l = ch?.l?.getOrNull(li)
    val base = appColorIndex(appId) * 2
    val pal = (0 until 4).map { harmony(base + it) }
    val tabs = l?.let { buildList { if (it.s.isNotEmpty()) add("s"); if (it.k.isNotEmpty()) add("k"); if (it.r.isNotEmpty()) add("r"); if (it.q.isNotEmpty()) add("q") } } ?: emptyList()
    var tab by rememberSaveable(appId, sid, ci, li) { mutableStateOf("") }
    val cur = tab.takeIf { it in tabs } ?: tabs.firstOrNull() ?: ""
    ScreenList(
        title = l?.t?.trim() ?: "درس", subtitle = sub?.t ?: "",
        onBack = { nav.popBackStack() }, tint = harmony(base),
        header = {
            if (tabs.size > 1) {
                Spacer(Modifier.height(10.dp))
                WrapRow(spacing = 6.dp) {
                    tabs.forEach { t ->
                        val label = when (t) { "s" -> "درسنامه"; "k" -> "نکات تستی (${l!!.k.size.fa()})"; "r" -> "مرور سریع"; else -> "تست (${l!!.q.size.fa()})" }
                        AppChip(selected = cur == t, onClick = { tab = t }, label = { Text(label) })
                    }
                }
            }
        },
    ) {
        if (l == null) { item(key = "ld") { if (done) Text("این بخش پیدا نشد.", Modifier.padding(20.dp)) else Loading() }; return@ScreenList }
        when (cur) {
            "s" -> docs(l.s, pal[0], "s")
            "k" -> docs(l.k, pal[1], "k", numbered = true)
            "r" -> docs(l.r, pal[2], "r")
            "q" -> {
                item(key = "qstart") {
                    FancyCard(accent = harmony(base + 3)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.Quiz, harmony(base + 3), 38.dp); Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${l.q.size.fa()} تست این بخش", fontWeight = FontWeight.Bold)
                                Text("یکی‌یکی جواب بده؛ پاسخ و توضیح بلافاصله نمایش داده می‌شود.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { nav.go("qquiz/$appId/$sid/$ci/$li") }, modifier = Modifier.fillMaxWidth()) { Text("شروع تست") }
                    }
                }
                l.q.take(40).forEachIndexed { i, q ->
                    item(key = "qp$i") {
                        Collapsible("${(i + 1).fa()}. ${q.q.take(90)}${if (q.q.length > 90) "…" else ""}") { QuestionBody(q, revealed = true, picked = -1, onPick = null) }
                    }
                }
                if (l.q.size > 40) item(key = "qmore") {
                    Text("${(l.q.size - 40).fa()} تست دیگر در «شروع تست»", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.docs(list: List<QDoc>, col: Color, k: String, numbered: Boolean = false) {
    list.forEachIndexed { i, d ->
        item(key = "$k$i") {
            FancyCard(accent = col) {
                if (d.t.isNotBlank()) {
                    Text((if (numbered) "${(i + 1).fa()}. " else "") + d.t, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = col)
                    Spacer(Modifier.height(8.dp))
                }
                FactSheet(d.b, accent = col)
            }
        }
    }
}

@Composable
private fun QuestionBody(q: ir.moalem28.app.data.QQ, revealed: Boolean, picked: Int, onPick: ((Int) -> Unit)?) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        q.p?.let { FactSheet(it, accent = cs.tertiary) }
        Text(q.q.fa(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        q.o.forEachIndexed { i, o ->
            val right = revealed && i == q.a
            val wrong = revealed && i == picked && i != q.a
            val bg = when { right -> Color(0xFF2E7D32).copy(alpha = 0.16f); wrong -> cs.error.copy(alpha = 0.14f); i == picked -> cs.primary.copy(alpha = 0.12f); else -> cs.surfaceContainer }
            val br = when { right -> Color(0xFF2E7D32); wrong -> cs.error; else -> cs.outline.copy(alpha = 0.5f) }
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(bg).border(1.dp, br, shape)
                    .then(if (onPick != null && !revealed) Modifier.clickable { onPick(i) } else Modifier)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${(i + 1).fa()})", fontWeight = FontWeight.Bold, color = cs.primary)
                Spacer(Modifier.width(8.dp))
                Text(o.fa(), modifier = Modifier.weight(1f))
                if (right) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF2E7D32))
                if (wrong) Icon(Icons.Rounded.Cancel, null, tint = cs.error)
            }
        }
        if (revealed) {
            if (q.o.isEmpty() || q.a < 0) Text("پاسخ تشریحی", style = MaterialTheme.typography.labelLarge, color = cs.primary, fontWeight = FontWeight.Bold)
            q.e?.takeIf { it.isNotBlank() }?.let {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.primary.copy(alpha = 0.07f)).padding(12.dp)) {
                    Column { Text("توضیح", style = MaterialTheme.typography.labelLarge, color = cs.primary, fontWeight = FontWeight.Bold); Spacer(Modifier.height(4.dp)); FactSheet(it) }
                }
            }
            q.t?.takeIf { it.isNotBlank() }?.let {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.tertiary.copy(alpha = 0.08f)).padding(12.dp)) {
                    Column { Text("نکته تستی", style = MaterialTheme.typography.labelLarge, color = cs.tertiary, fontWeight = FontWeight.Bold); Spacer(Modifier.height(4.dp)); Text(it.fa(), style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

/** Quiz: one question at a time; tap an option → right/wrong + explanation; score at the end. */
@Composable
fun QQuizScreen(appId: String, sid: String, ci: Int, li: Int, nav: NavHostController) {
    val (done, sub) = qSubject(appId, sid)
    val l = sub?.c?.getOrNull(ci)?.l?.getOrNull(li)
    val base = appColorIndex(appId) * 2
    var pos by rememberSaveable(appId, sid, ci, li) { mutableStateOf(0) }
    var picks by rememberSaveable(appId, sid, ci, li) { mutableStateOf(listOf<Int>()) }
    var shown by rememberSaveable(appId, sid, ci, li) { mutableStateOf(false) }
    val qs = l?.q.orEmpty()
    val finished = qs.isNotEmpty() && pos >= qs.size
    ScreenList(
        title = l?.t?.trim() ?: "تست", subtitle = if (qs.isEmpty()) "" else if (finished) "نتیجه" else "سؤال ${(pos + 1).fa()} از ${qs.size.fa()}",
        onBack = { nav.popBackStack() }, tint = harmony(base + 3),
        header = {
            if (qs.isNotEmpty() && !finished) {
                Spacer(Modifier.height(10.dp))
                ir.moalem28.app.ui.components.SmoothBar((pos + 1f) / qs.size, color = harmony(base + 3))
            }
        },
    ) {
        if (l == null) { item(key = "ld") { if (done) Text("تستی پیدا نشد.", Modifier.padding(20.dp)) else Loading() }; return@ScreenList }
        if (finished) {
            val gradable = qs.indices.filter { qs[it].a >= 0 }
            val right = gradable.count { picks.getOrNull(it) == qs[it].a }
            val wrong = gradable.count { (picks.getOrNull(it) ?: -1) >= 0 && picks[it] != qs[it].a }
            val pct = if (gradable.isEmpty()) 0 else (right * 3 - wrong) * 100 / (gradable.size * 3)
            item(key = "res") {
                FancyCard(accent = harmony(base + 3)) {
                    Text("درست: ${right.fa()} • غلط: ${wrong.fa()} • نزده: ${(gradable.size - right - wrong).fa()}", fontWeight = FontWeight.Bold)
                    Text("درصد (با نمره منفی): ${pct.fa()}٪", style = MaterialTheme.typography.titleMedium, color = harmony(base + 3), fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { pos = 0; picks = emptyList(); shown = false }) { Text("دوباره") }
                        OutlinedButton(onClick = { nav.popBackStack() }) { Text("بازگشت") }
                    }
                }
            }
            return@ScreenList
        }
        val q = qs[pos]
        val picked = picks.getOrNull(pos) ?: -1
        val revealed = shown || picked >= 0
        item(key = "q$pos") {
            FancyCard(accent = harmony(base + 3)) {
                q.y?.let { Pill(it, harmony(base + 2)); Spacer(Modifier.height(6.dp)) }
                QuestionBody(q, revealed, picked) { i ->
                    picks = List(maxOf(picks.size, pos + 1)) { k -> if (k == pos) i else picks.getOrNull(k) ?: -1 }
                }
            }
        }
        item(key = "nav$pos") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!revealed) OutlinedButton(onClick = { shown = true }, modifier = Modifier.weight(1f)) { Text("نمایش پاسخ") }
                if (pos > 0) OutlinedButton(onClick = { pos--; shown = false }, modifier = Modifier.weight(1f)) { Text("قبلی") }
                Button(onClick = { pos++; shown = false }, modifier = Modifier.weight(1f)) { Text(if (pos == qs.size - 1) "پایان" else "بعدی") }
            }
        }
    }
}

/** Exam resources or interview guide of one app. */
@Composable
fun QDocsScreen(appId: String, kind: String, nav: NavHostController) {
    val idx = qIndex(appId)
    val d = if (kind == "iv") idx?.interview else idx?.resources
    val base = appColorIndex(appId) * 2
    ScreenList(
        title = if (kind == "iv") "مصاحبه" else (d?.t?.ifBlank { null } ?: "منابع آزمون"),
        subtitle = if (kind == "iv") d?.t ?: "" else idx?.name ?: "",
        onBack = { nav.popBackStack() }, tint = harmony(base + 4),
    ) {
        if (d == null) { item(key = "ld") { Loading() }; return@ScreenList }
        var lastGroup: String? = null
        d.i.forEachIndexed { i, doc ->
            val g = doc.g
            if (g != null && g != lastGroup) item(key = "g$i") { SectionTitle(g, color = harmony(base + 4)) }
            lastGroup = g
            val title = if (g != null) doc.t.removePrefix(g).removePrefix(" — ").ifBlank { doc.t } else doc.t
            item(key = "d$i") {
                if (kind == "res") {
                    FancyCard(accent = harmony(base + i)) {
                        Text(doc.t, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = harmony(base + i))
                        Spacer(Modifier.height(6.dp)); FactSheet(doc.b, accent = harmony(base + i))
                    }
                } else {
                    Collapsible(title, initiallyOpen = i == 0) { FactSheet(doc.b, accent = harmony(base + 4)) }
                }
            }
        }
    }
}

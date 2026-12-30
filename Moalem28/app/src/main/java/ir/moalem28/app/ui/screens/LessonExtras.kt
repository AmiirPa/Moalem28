package ir.moalem28.app.ui.screens

import ir.moalem28.app.ui.components.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ir.moalem28.app.data.Cloze
import ir.moalem28.app.data.FrequentQ
import ir.moalem28.app.data.KeyPoint
import ir.moalem28.app.data.Lesson
import ir.moalem28.app.ui.components.AssetImage
import ir.moalem28.app.ui.components.Compact
import ir.moalem28.app.ui.components.LessonCallout
import ir.moalem28.app.ui.components.RegisterKeyScroll
import ir.moalem28.app.ui.components.calloutTones
import ir.moalem28.app.ui.components.centered
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.focusRing
import ir.moalem28.app.ui.theme.fixContrast
import ir.moalem28.app.ui.theme.isDark
import ir.moalem28.app.ui.theme.subjectTones
import ir.moalem28.app.ui.theme.tonesOf

/*
 * Per-lesson study sections (codes/extras → notes.json): «نکات مهم و تستی», «جای خالی», «سؤالات پرتکرار».
 * Shown as extra lesson modes under the درسنامه / کدینگ / مایند مپ tabs. All colours come from the subject's
 * identity (subjectTones) and the callout tones, so every subject keeps its own hue.
 */

/** Full names of the three study sections (section headings). */
val StudyLabels = listOf("نکات مهم و تستی", "جای خالی", "سؤالات پرتکرار")
/** Short names for the chips row (three equal chips must fit a 360dp phone). */
val StudyShort = listOf("نکات تستی", "جای خالی", "پرتکرار")
private val StudyIcons: List<androidx.compose.ui.graphics.vector.ImageVector> get() = listOf(AppIcons.TabTips, AppIcons.TabCloze, AppIcons.TabFreq)

/** How many items each study section has (0 = section not shown). */
fun Lesson.studyCounts(): List<Int> = listOf(keyPoints.size, cloze.size, frequent.size)

/** «نکته‌ها / جای خالی / پرتکرار» chips row under the lesson tabs. [selected] = 0..2, or -1 when none is open. */
@Composable
fun StudyChips(l: Lesson, subjectId: String, selected: Int, onPick: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val tones = subjectTones(subjectId)
    val counts = l.studyCounts()
    val compact = Compact.on
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
        counts.forEachIndexed { i, n ->
            if (n == 0) return@forEachIndexed
            val sel = i == selected
            val shape = RoundedCornerShape(50)
            val fg = if (sel) tones.onBand else tones.text
            Row(
                Modifier.weight(1f).heightIn(min = if (compact) 30.dp else 36.dp).focusRing(shape).clip(shape)
                    .background(if (sel) tones.band else tones.text.copy(alpha = if (cs.isDark) 0.14f else 0.08f))
                    .border(1.dp, tones.text.copy(alpha = if (sel) 0f else 0.45f), shape)
                    .clickable { onPick(if (sel) -1 else i) }
                    .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                if (!compact) { Icon(StudyIcons[i], null, Modifier.size(16.dp), tint = fg); Spacer(Modifier.width(3.dp)) }
                Text(StudyShort[i], color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = if (sel) FontWeight.Black else FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier.clip(CircleShape).background(if (sel) tones.onBand.copy(alpha = 0.22f) else tones.text.copy(alpha = 0.16f)).padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(n.fa(), color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
        }
    }
}

/** One study section of [l]: 0 = نکات, 1 = جای خالی, 2 = پرتکرار. */
@Composable
fun StudySection(l: Lesson, subjectId: String, which: Int) {
    val state = rememberLazyListState()
    if (Compact.on) RegisterKeyScroll(state)
    val compact = Compact.on
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(top = if (compact) 4.dp else 8.dp, bottom = if (compact) 10.dp else 28.dp)) {
        centered {
            when (which) {
                0 -> keyPointItems(l, subjectId)
                1 -> item(key = "cloze_${l.id}") { ClozePane(l, subjectId) }
                else -> frequentItems(l, subjectId)
            }
        }
    }
}

private val padH get() = if (Compact.on) 6.dp else 16.dp

@Composable
private fun Intro(icon: ImageVector, text: String, color: Color, title: String = "") {
    if (title.isNotBlank()) Text(
        title, Modifier.padding(start = padH + 4.dp, end = padH + 4.dp, top = 4.dp),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = color,
    )
    Row(Modifier.padding(horizontal = padH + 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = color)
        Spacer(Modifier.width(6.dp))
        Text(text.fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ------------------------------------------------------------------ key points

private fun androidx.compose.foundation.lazy.LazyListScope.keyPointItems(l: Lesson, subjectId: String) {
    val traps = l.keyPoints.count { it.isTrap }
    item(key = "kp_intro") {
        val tones = subjectTones(subjectId)
        Intro(AppIcons.TabTips, title = StudyLabels[0], color = tones.text, text = "${l.keyPoints.size} نکته به ترتیب بخش‌های درس" + if (traps > 0) "؛ ${traps} مورد دام تستی است." else ".")
    }
    l.keyPoints.forEachIndexed { i, kp ->
        item(key = "kp_$i") { KeyPointCard(i + 1, kp, subjectId, secTitle(l, kp.sec)) }
    }
}

/** Heading of section [sec] when a code of this lesson names it (codes carry sec / sec_t), else "". */
private fun secTitle(l: Lesson, sec: Int): String = if (sec <= 0) "" else l.codes.firstOrNull { it.sec == sec && it.secT.isNotBlank() }?.secT.orEmpty()

@Composable
private fun KeyPointCard(num: Int, kp: KeyPoint, subjectId: String, sec: String) {
    val cs = MaterialTheme.colorScheme
    val tones = if (kp.isTrap) calloutTones(LessonCallout.TRAPS) else subjectTones(subjectId)
    val compact = Compact.on
    val shape = RoundedCornerShape(if (compact) 10.dp else 16.dp)
    val bg = if (kp.isTrap) androidx.compose.ui.graphics.lerp(cs.surfaceContainerLow, tones.text, if (cs.isDark) 0.16f else 0.08f) else cs.surfaceContainerLow
    Row(
        Modifier.padding(horizontal = padH, vertical = if (compact) 3.dp else 5.dp).fillMaxWidth().focusRing(shape).clip(shape).background(bg)
            .border(if (kp.isTrap) 1.5.dp else 1.dp, tones.text.copy(alpha = if (kp.isTrap) 0.7f else 0.3f), shape)
            .then(if (compact) Modifier.clickable { } else Modifier)
            .padding(if (compact) 7.dp else 12.dp),
    ) {
        Box(Modifier.size(if (compact) 24.dp else 30.dp).clip(CircleShape).background(tones.band), contentAlignment = Alignment.Center) {
            Text(num.fa(), color = tones.onBand, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, maxLines = 1)
        }
        Spacer(Modifier.width(if (compact) 7.dp else 10.dp))
        Column(Modifier.weight(1f)) {
            if (kp.isTrap) Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ReportProblem, null, Modifier.size(16.dp), tint = tones.text)
                Spacer(Modifier.width(4.dp))
                Text("دام تستی", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = tones.text)
            }
            Text(kp.title.fa(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (kp.isTrap) tones.text else cs.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(kp.text.fa(), style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
            if (sec.isNotBlank() && !compact) {
                Spacer(Modifier.height(4.dp))
                Text("بخش: ${sec.fa()}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

// ------------------------------------------------------------------ cloze

@Composable
private fun ClozePane(l: Lesson, subjectId: String) {
    val cs = MaterialTheme.colorScheme
    val tones = subjectTones(subjectId)
    val ok = fixContrast(tonesOf(Color(0xFF2E7D32)).text, cs.surfaceContainerLow)
    val bad = calloutTones(LessonCallout.TRAPS).text
    var order by remember(l.id) { mutableStateOf(l.cloze.indices.toList()) }
    val shown = remember(l.id) { mutableStateMapOf<Int, Boolean>() }
    val marks = remember(l.id) { mutableStateMapOf<Int, Boolean>() }
    val compact = Compact.on
    Column {
        Intro(AppIcons.TabCloze, "اول جای خالی را در ذهنت پر کن، بعد روی کارت بزن تا پاسخ دیده شود.", tones.text, StudyLabels[1])
        // Score + tools
        ir.moalem28.app.ui.components.WrapRow(Modifier.padding(horizontal = padH, vertical = 4.dp), spacing = 6.dp) {
            val right = marks.values.count { it }
            val total = marks.size
            ToolPill("درست: ${right.fa()} از ${total.fa()}", Icons.Rounded.CheckCircle, tones.text, filled = false) {}
            ToolPill("بُر زدن", Icons.Rounded.Shuffle, tones.text) { order = l.cloze.indices.shuffled() }
            val all = shown.size == l.cloze.size && shown.values.all { it }
            ToolPill(if (all) "پنهان کردن همه" else "نمایش همه", if (all) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, tones.text) {
                if (all) shown.clear() else l.cloze.indices.forEach { shown[it] = true }
            }
            if (total > 0 || shown.isNotEmpty()) ToolPill("از نو", Icons.Rounded.Close, tones.text) { shown.clear(); marks.clear(); order = l.cloze.indices.toList() }
        }
        order.forEachIndexed { pos, i ->
            val z = l.cloze[i]
            val open = shown[i] == true
            val shape = RoundedCornerShape(if (compact) 10.dp else 16.dp)
            val mark = marks[i]
            val frame = when (mark) { true -> ok; false -> bad; null -> tones.text.copy(alpha = if (open) 0.7f else 0.3f) }
            Column(
                Modifier.padding(horizontal = padH, vertical = if (compact) 3.dp else 5.dp).fillMaxWidth().focusRing(shape).clip(shape)
                    .background(cs.surfaceContainerLow).border(if (open) 1.5.dp else 1.dp, frame, shape)
                    .clickable { shown[i] = !open }.padding(if (compact) 7.dp else 12.dp),
            ) {
                val (a, b) = z.parts
                val blankBg = if (open) tones.text.copy(alpha = if (cs.isDark) 0.22f else 0.13f) else cs.onSurface.copy(alpha = 0.08f)
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = tones.text, fontWeight = FontWeight.Black)) { append("${(pos + 1).fa()}. ") }
                        append(a.fa())
                        withStyle(SpanStyle(background = blankBg, color = if (open) tones.text else cs.onSurfaceVariant, fontWeight = FontWeight.Black)) {
                            append(if (open) " ${z.answer.fa()} " else " «____» ")
                        }
                        append(b.fa())
                    },
                    style = MaterialTheme.typography.bodyLarge, color = cs.onSurface,
                )
                Row(Modifier.padding(top = 4.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (z.hint.isNotBlank()) "راهنما: ${z.hint}" else "") .fa(),
                        Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1,
                    )
                    if (open) {
                        SelfMark("بلد بودم", Icons.Rounded.CheckCircle, ok, mark == true) { marks[i] = true }
                        Spacer(Modifier.width(6.dp))
                        SelfMark("بلد نبودم", Icons.Rounded.Close, bad, mark == false) { marks[i] = false }
                    } else Text("بزن تا پاسخ را ببینی", style = MaterialTheme.typography.labelSmall, color = tones.text, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ToolPill(text: String, icon: ImageVector?, color: Color, filled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.heightIn(min = 34.dp).then(if (filled) Modifier.focusRing(shape) else Modifier).clip(shape)
            .background(color.copy(alpha = if (cs.isDark) 0.16f else 0.09f)).border(1.dp, color.copy(alpha = 0.4f), shape)
            .then(if (filled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = color); Spacer(Modifier.width(4.dp)) }
        Text(text.fa(), color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun SelfMark(text: String, icon: ImageVector, color: Color, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val fg = if (on) ir.moalem28.app.ui.theme.readableOn(color) else color
    Row(
        Modifier.heightIn(min = 30.dp).focusRing(shape).clip(shape).background(if (on) color else Color.Transparent).border(1.dp, color, shape)
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(14.dp), tint = fg)
        Spacer(Modifier.width(3.dp))
        Text(text, color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ------------------------------------------------------------------ frequent past questions

private fun androidx.compose.foundation.lazy.LazyListScope.frequentItems(l: Lesson, subjectId: String) {
    item(key = "fq_intro") {
        Intro(
            AppIcons.TabFreq,
            "${l.frequent.size} سؤال از آزمون‌های گذشته" + (if (l.frequentTotal > l.frequent.size) " (از ${l.frequentTotal} سؤال مرتبط)" else "") + "؛ پرتکرارها اول آمده‌اند.",
            subjectTones(subjectId).text, StudyLabels[2],
        )
    }
    l.frequent.forEachIndexed { i, q -> item(key = "fq_$i") { FrequentCard(i + 1, q, subjectId) } }
}

/** «۲ بار آمده» / «۱ بار آمده». */
fun timesLabel(t: Int): String = "${t.coerceAtLeast(1)} بار آمده".fa()

private val OptNums = listOf("۱", "۲", "۳", "۴", "۵", "۶")

@Composable
private fun FrequentCard(num: Int, q: FrequentQ, subjectId: String) {
    val cs = MaterialTheme.colorScheme
    val tones = subjectTones(subjectId)
    val ok = fixContrast(tonesOf(Color(0xFF2E7D32)).text, cs.surfaceContainerLow)
    var open by remember(q.examId, q.n) { mutableStateOf(false) }
    val compact = Compact.on
    val shape = RoundedCornerShape(if (compact) 10.dp else 16.dp)
    Column(
        Modifier.padding(horizontal = padH, vertical = if (compact) 3.dp else 6.dp).fillMaxWidth().clip(shape)
            .background(cs.surfaceContainerLow).border(1.dp, tones.text.copy(alpha = 0.3f), shape).padding(if (compact) 7.dp else 12.dp),
    ) {
        // Badges: times (filled when it came more than once) + exam / year / question number.
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val many = q.times >= 2
            Text(
                timesLabel(q.times),
                Modifier.clip(RoundedCornerShape(50)).background(if (many) tones.band else Color.Transparent)
                    .border(1.dp, tones.text, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 2.dp),
                color = if (many) tones.onBand else tones.text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, maxLines = 1,
            )
            Text("${q.exam} ${q.year} • سؤال ${q.n}".trim().fa(), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, maxLines = 1)
        }
        Spacer(Modifier.height(6.dp))
        Text("${num.fa()}. ${q.q.fa()}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = cs.onSurface)
        if (q.img.isNotBlank()) { Spacer(Modifier.height(6.dp)); AssetImage(q.img, contentDescription = q.q) }
        Spacer(Modifier.height(4.dp))
        q.options.forEachIndexed { i, o ->
            val right = open && i == q.answer
            val oshape = RoundedCornerShape(10.dp)
            Row(
                Modifier.padding(vertical = 2.dp).fillMaxWidth().clip(oshape)
                    .background(if (right) ok.copy(alpha = if (cs.isDark) 0.22f else 0.12f) else Color.Transparent)
                    .border(if (right) 1.5.dp else 0.dp, if (right) ok else Color.Transparent, oshape)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text("${OptNums.getOrElse(i) { (i + 1).fa() }})", color = if (right) ok else tones.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Black)
                Spacer(Modifier.width(6.dp))
                Text(o.fa(), Modifier.weight(1f), color = cs.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = if (right) FontWeight.Bold else FontWeight.Normal)
                if (right) Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp), tint = ok)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolPill(if (open) "پنهان کردن پاسخ" else "نمایش پاسخ", if (open) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, tones.text) { open = !open }
            if (open) {
                Spacer(Modifier.width(8.dp))
                val official = q.keyType == "official" && q.hasKey
                Text(
                    q.keyLabel,
                    Modifier.clip(RoundedCornerShape(50)).background(if (official) ok else Color.Transparent).border(1.dp, if (q.hasKey) ok else cs.outline, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 2.dp),
                    color = if (official) ir.moalem28.app.ui.theme.readableOn(ok) else if (q.hasKey) ok else cs.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
        }
        if (open && q.explain.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(q.explain.fa(), style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
        }
        if (q.seen.size > 1) {
            Spacer(Modifier.height(4.dp))
            Text(
                ("آمده در: " + q.seen.joinToString("، ") { "${it.year} (سؤال ${it.n})" }).fa(),
                style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
            )
        }
    }
}

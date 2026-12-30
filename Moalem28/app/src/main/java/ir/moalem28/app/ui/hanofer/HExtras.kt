package ir.moalem28.app.ui.hanofer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ir.moalem28.app.data.Lesson
import ir.moalem28.app.ui.components.RegisterKeyScroll
import ir.moalem28.app.ui.components.fa

/*
 * Hanofer (240×320, keypad) version of the lesson study sections: «نکات مهم و تستی», «جای خالی», «سؤالات پرتکرار».
 * Solid colours, no gradients or animation; every card is a D-pad stop (HFrame), OK reveals / toggles.
 */

/** Short labels for the second segment row (the bar is 320dp wide at ldpi). */
val HStudyLabels = listOf("نکات تستی", "جای خالی", "پرتکرار")

private val HColors.okText: Color get() = if (dark) Color(0xFF7DD87F) else ok
private val HColors.badText: Color get() = if (dark) Color(0xFFFF8A80) else bad

/** One study section: 0 = نکات, 1 = جای خالی, 2 = پرتکرار. */
@Composable
fun HStudy(l: Lesson, id: String, which: Int) {
    val state = rememberLazyListState()
    RegisterKeyScroll(state)
    val slot = hueSlot(id)
    LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = PaddingValues(top = 2.dp, bottom = 10.dp)) {
        when (which) {
            0 -> {
                val traps = l.keyPoints.count { it.isTrap }
                item(key = "kpi") { HNote("${l.keyPoints.size} نکته به ترتیب درس" + if (traps > 0) "؛ ⚠ = دام تستی" else "") }
                l.keyPoints.forEachIndexed { i, kp -> item(key = "kp$i") { HKeyPoint(i + 1, kp, slot) } }
            }
            1 -> item(key = "cz") { HCloze(l, slot) }
            else -> {
                item(key = "fqi") {
                    HNote("${l.frequent.size} سؤال گذشته" + (if (l.frequentTotal > l.frequent.size) " (از ${l.frequentTotal} مرتبط)" else "") + "؛ برای پاسخ، کارت را باز کن.")
                }
                l.frequent.forEachIndexed { i, q -> item(key = "fq$i") { HFrequent(i + 1, q, slot) } }
            }
        }
    }
}

@Composable
private fun HKeyPoint(num: Int, kp: ir.moalem28.app.data.KeyPoint, slot: Int) {
    val h = H.c; val t = H.t
    val frame = if (kp.isTrap) h.bad else h.band(slot)
    HFrame(Modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), onClick = null, frame = frame, frameWidth = if (kp.isTrap) 2.dp else 1.5.dp, role = null) { f ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(22.dp).background(frame), contentAlignment = Alignment.Center) {
                Text(num.fa(), style = t.bar, color = h.onBand, maxLines = 1)
            }
            Spacer(Modifier.width(5.dp))
            if (kp.isTrap) {
                Icon(Icons.Rounded.ReportProblem, null, tint = if (f) h.onMark else h.badText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(3.dp))
            }
            Text(
                ((if (kp.isTrap) "دام: " else "") + kp.title).fa(), Modifier.weight(1f), style = t.bodyBold,
                color = if (f) h.onMark else if (kp.isTrap) h.badText else h.text(slot),
            )
        }
        Text(kp.text.fa(), style = t.body, color = if (f) h.onMark else h.ink)
    }
}

@Composable
private fun HCloze(l: Lesson, slot: Int) {
    val h = H.c; val t = H.t
    val band = h.band(slot)
    var order by remember(l.id) { mutableStateOf(l.cloze.indices.toList()) }
    val shown = remember(l.id) { mutableStateMapOf<Int, Boolean>() }
    val marks = remember(l.id) { mutableStateMapOf<Int, Boolean>() }
    Column {
        // One compact row (the screen is 320 px tall): score, shuffle, restart.
        Row(Modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("درست: ${marks.values.count { it }} از ${marks.size}".fa(), Modifier.weight(1.2f), style = t.label, color = h.ink, maxLines = 1)
            HChip("بُر زدن", false, band, Modifier.weight(1f), tight = true) { order = l.cloze.indices.shuffled() }
            HChip("از نو", false, band, Modifier.weight(0.8f), tight = true) { shown.clear(); marks.clear(); order = l.cloze.indices.toList() }
        }
        order.forEachIndexed { pos, i ->
            val z = l.cloze[i]
            val open = shown[i] == true
            val mark = marks[i]
            val frame = when (mark) { true -> h.ok; false -> h.bad; null -> band }
            HFrame(Modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), onClick = { shown[i] = !open }, frame = frame, frameWidth = if (open) 2.dp else 1.5.dp) { f ->
                val (a, b) = z.parts
                val ink = if (f) h.onMark else h.ink
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (f) h.onMark else h.text(slot))) { append("${(pos + 1).fa()}. ") }
                        append(a.fa())
                        if (open) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (f) h.onMark else h.text(slot))) { append("[${z.answer.fa()}]") }
                        else withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(" «____» ") }
                        append(b.fa())
                    },
                    style = t.body, color = ink,
                )
                if (z.hint.isNotBlank() && !open) Text("راهنما: ${z.hint}".fa(), style = t.small, color = if (f) h.onMark else h.ink2)
            }
            if (open) Row(Modifier.padding(horizontal = HPadH, vertical = 2.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                HChip("بلد بودم ✓", mark == true, h.ok, Modifier.weight(1f), tight = true) { marks[i] = true }
                HChip("بلد نبودم ✗", mark == false, h.bad, Modifier.weight(1f), tight = true) { marks[i] = false }
            }
        }
    }
}

@Composable
private fun HFrequent(num: Int, q: ir.moalem28.app.data.FrequentQ, slot: Int) {
    val h = H.c; val t = H.t
    var open by remember(q.examId, q.n) { mutableStateOf(false) }
    val band = h.band(slot)
    HFrame(Modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), onClick = { open = !open }, frame = band, frameWidth = 1.5.dp) { f ->
        val ink = if (f) h.onMark else h.ink
        Row(verticalAlignment = Alignment.CenterVertically) {
            val many = q.times >= 2
            Text(
                "${q.times.coerceAtLeast(1)} بار آمده".fa(),
                Modifier.background(if (many) band else h.bg).border(1.dp, band).padding(horizontal = 4.dp),
                style = t.bar, color = if (many) h.onBand else h.text(slot), maxLines = 1,
            )
            Spacer(Modifier.width(4.dp))
            Text("${q.year} • س ${q.n}".fa(), style = t.bar, color = if (f) h.onMark else h.ink2, maxLines = 1)
        }
        if (q.exam.isNotBlank()) Text(q.exam.fa(), style = t.bar, color = if (f) h.onMark else h.ink2, maxLines = 1)
        Text("${num.fa()}. ${q.q.fa()}", style = t.bodyBold, color = ink)
        if (q.img.isNotBlank()) Text("(این سؤال تصویر دارد)", style = t.small, color = if (f) h.onMark else h.ink2)
        q.options.forEachIndexed { i, o ->
            val right = open && i == q.answer
            Row(
                Modifier.padding(top = 2.dp).fillMaxWidth().then(if (right) Modifier.border(2.dp, h.ok) else Modifier).padding(horizontal = 3.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text("${(i + 1).fa()})", style = t.bodyBold, color = if (f) h.onMark else if (right) h.okText else h.text(slot))
                Spacer(Modifier.width(4.dp))
                Text(o.fa(), Modifier.weight(1f), style = if (right) t.bodyBold else t.body, color = if (right && !f) h.okText else ink)
                if (right) Icon(Icons.Rounded.CheckCircle, null, tint = if (f) h.onMark else h.okText, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        if (open) {
            val official = q.keyType == "official" && q.hasKey
            Text(
                q.keyLabel, Modifier.clip(HShape).background(if (official) h.ok else h.bg).border(1.dp, if (q.hasKey) h.ok else h.line, HShape).padding(horizontal = 5.dp),
                style = t.bar, color = if (official) h.onOkBad else if (f) h.onMark else if (q.hasKey) h.okText else h.ink2, maxLines = 1,
            )
            if (q.explain.isNotBlank()) Text(q.explain.fa(), style = t.small, color = ink)
        } else Text("نمایش پاسخ", style = t.bar, color = if (f) h.onMark else h.text(slot))
    }
}

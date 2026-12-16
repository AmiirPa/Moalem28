package ir.moalem28.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import ir.moalem28.app.data.Mnemonic
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.LocalStagger
import ir.moalem28.app.ui.components.Motion
import ir.moalem28.app.ui.components.StaggerIndex
import ir.moalem28.app.ui.components.StaggerInfo
import ir.moalem28.app.ui.components.Vivid
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.lerpColor
import ir.moalem28.app.ui.components.smoothSize
import ir.moalem28.app.ui.components.staggerIn
import ir.moalem28.app.ui.theme.isDark
import ir.moalem28.app.ui.theme.readableOn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlin.math.absoluteValue

data class CodeKey(val cue: String, val term: String)

/** A mnemonic broken into parts for display. [acronym] = the code is a row of cue syllables. */
data class ParsedCode(val cues: List<String>, val keys: List<CodeKey>, val acronym: Boolean)

private fun JsonElement?.str(): String = (this as? JsonPrimitive)?.content?.trim().orEmpty()

/** Lenient reader for the optional `keys` field: [[cue, term]…], [{cue, term}…] or {cue: term…}. */
fun parseKeys(el: JsonElement?): List<CodeKey> = runCatching {
    when (el) {
        is JsonArray -> el.mapNotNull { e ->
            when (e) {
                is JsonArray -> if (e.size >= 2) CodeKey(e[0].str(), e[1].str()) else null
                is JsonObject -> {
                    val cue = listOf("cue", "c", "k", "key").firstNotNullOfOrNull { e[it]?.str()?.takeIf { s -> s.isNotEmpty() } } ?: ""
                    val term = listOf("term", "t", "v", "value", "meaning").firstNotNullOfOrNull { e[it]?.str()?.takeIf { s -> s.isNotEmpty() } } ?: ""
                    CodeKey(cue, term)
                }
                is JsonPrimitive -> e.content.split("=", "←", ":").let { p -> if (p.size >= 2) CodeKey(p[0].trim(), p[1].trim()) else null }
                else -> null
            }
        }
        is JsonObject -> el.entries.map { (k, v) -> CodeKey(k.trim(), v.str()) }
        else -> emptyList()
    }.filter { it.cue.isNotEmpty() || it.term.isNotEmpty() }
}.getOrDefault(emptyList())

/** Optional `color`: "#RRGGBB", "#AARRGGBB" or a number. */
fun parseColor(el: JsonElement?): Color? = runCatching {
    val p = el as? JsonPrimitive ?: return null
    val s = p.content.trim().removePrefix("#").removePrefix("0x")
    if (s.isEmpty()) return null
    val v = s.toLong(16)
    Color(if (s.length <= 6) (0xFF000000L or v).toInt() else v.toInt())
}.getOrNull()

private val quoteChars = charArrayOf('«', '»', '"', '“', '”', ' ', '\u200f', '\u200e')

/**
 * Explicit keys win. Otherwise «تَ‌آ‌زا» = تقوا، آگاهی، زاینده is split into cue syllables and terms,
 * and paired when the counts match.
 */
fun parseCode(m: Mnemonic): ParsedCode {
    val explicit = parseKeys(m.keys)
    if (explicit.isNotEmpty()) return ParsedCode(explicit.map { it.cue }.filter { it.isNotEmpty() }, explicit, acronym = false)
    val eq = m.code.indexOf('=')
    if (eq <= 0) return ParsedCode(emptyList(), emptyList(), false)
    val left = m.code.substring(0, eq).trim(*quoteChars)
    val right = m.code.substring(eq + 1).trim(*quoteChars)
    val cues = (if (left.contains('\u200c') || left.contains('-') || left.contains('–')) left.split('\u200c', '-', '–') else left.split(' ', '،', ','))
        .map { it.trim(*quoteChars) }.filter { it.isNotEmpty() }
    val terms = right.split('،', ',', '؛').map { it.trim(*quoteChars) }.filter { it.isNotEmpty() }
    val ok = cues.size in 2..16 && cues.size == terms.size && cues.all { it.length <= 7 }
    return if (ok) ParsedCode(cues, cues.zip(terms) { a, b -> CodeKey(a, b) }, acronym = true) else ParsedCode(emptyList(), emptyList(), false)
}

private fun kindOf(m: Mnemonic, p: ParsedCode): String = m.kind.trim().ifEmpty { if (p.acronym) "سرواژه" else "" }

private fun emojiOf(m: Mnemonic, kind: String): String = m.emoji.trim().ifEmpty {
    when {
        kind.contains("داستان") -> "📖"
        kind.contains("قافیه") || kind.contains("شعر") || kind.contains("آهنگ") -> "🎵"
        kind.contains("جمله") -> "💬"
        kind.contains("سرواژه") || kind.contains("حروف") -> "🔤"
        kind.contains("تصویر") -> "🖼️"
        kind.contains("عدد") || kind.contains("تاریخ") -> "🔢"
        m.code.count { it.isDigit() } >= 3 -> "🔢"
        else -> "🧠"
    }
}

private val cueColors: List<Color> get() = Vivid

/** Cue chip with its first letter emphasised. */
@Composable
private fun CueChip(cue: String, color: Color, big: Boolean = false) {
    val fg = readableOn(color)
    // Small-screen mode (v2.4.2): the «big» chips of the code box use the regular chip size.
    val small = ir.moalem28.app.ui.components.Compact.on
    val large = big && !small
    val txt = buildAnnotatedString {
        val c = cue.fa()
        if (c.isNotEmpty()) {
            withStyle(SpanStyle(fontWeight = FontWeight.Black, fontSize = if (large) 26.sp else if (small) 15.sp else 18.sp)) { append(c.substring(0, 1)) }
            append(c.substring(1))
        }
    }
    Box(
        Modifier.clip(RoundedCornerShape(if (small) 8.dp else 12.dp)).background(ir.moalem28.app.ui.components.compactBrush(Brush.verticalGradient(listOf(lerpColor(color, Color.White, 0.15f), color)), lerpColor(color, Color.White, 0.15f)))
            .padding(horizontal = if (large) 12.dp else if (small) 5.dp else 8.dp, vertical = if (large) 6.dp else if (small) 1.dp else 3.dp),
    ) { Text(txt, color = fg, style = if (large) MaterialTheme.typography.titleLarge else if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
}

/** The code sentence with every cue occurrence painted in its colour. */
private fun highlighted(code: String, cues: List<String>, dark: Boolean): AnnotatedString {
    val text = code.fa()
    if (cues.isEmpty()) return AnnotatedString(text)
    val marks = ArrayList<Triple<Int, Int, Int>>()
    cues.forEachIndexed { ci, cue0 ->
        val cue = cue0.fa()
        if (cue.isBlank()) return@forEachIndexed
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
            val c = cueColors[ci % cueColors.size]
            withStyle(SpanStyle(background = c.copy(alpha = if (dark) 0.45f else 0.25f), color = if (dark) lerpColor(c, Color.White, 0.6f) else lerpColor(c, Color.Black, 0.35f), fontWeight = FontWeight.Black)) { append(text.substring(s, e)) }
            pos = e
        }
        append(text.substring(pos))
    }
}

/**
 * Rich illustrated mnemonic card: gradient header (emoji badge, title, kind chip) and a flipping body.
 * Front asks «یادت هست؟»; back shows the code (cue chips / highlighted sentence), the keys legend,
 * the story and the explanation. Tap the body to flip.
 */
@Composable
fun RichCodeCard(m: Mnemonic, color: Color, stateKey: String, startRevealed: Boolean, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val base = parseColor(m.color) ?: color
    val c = if (cs.isDark) lerpColor(base, Color.White, 0.12f) else base
    val parsed = remember(m) { parseCode(m) }
    val kind = kindOf(m, parsed)
    val emoji = emojiOf(m, kind)
    val mk = markStyle()
    var flipped by rememberSaveable(stateKey, startRevealed) { mutableStateOf(startRevealed) }
    val rot by animateFloatAsState(if (flipped) 180f else 0f, if (Motion.reduce) tween(0) else spring(dampingRatio = 0.75f, stiffness = 220f), label = "codeflip")
    val back = rot > 90f
    // Small-screen mode (v2.4.2): compact card — tighter margins and paddings, smaller badge, type and front.
    val small = ir.moalem28.app.ui.components.Compact.on
    val shape = RoundedCornerShape(if (small) 12.dp else 22.dp)
    Column(
        modifier.padding(horizontal = if (small) 6.dp else 16.dp, vertical = if (small) 3.dp else 7.dp).staggerIn().fillMaxWidth().clip(shape)
            .background(cs.surfaceContainerLow)
            .border(1.5.dp, c.copy(alpha = 0.45f), shape),
    ) {
        // header
        Row(
            Modifier.fillMaxWidth().background(ir.moalem28.app.ui.components.compactBrush(Brush.linearGradient(listOf(c, lerpColor(c, if (cs.isDark) Color.Black else Color.White, 0.30f))), c))
                .padding(horizontal = if (small) 8.dp else 14.dp, vertical = if (small) 5.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(if (small) 28.dp else 50.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.28f)).border(if (small) 1.dp else 2.dp, Color.White.copy(alpha = 0.55f), CircleShape), contentAlignment = Alignment.Center) {
                Text(emoji, fontSize = if (small) 15.sp else 26.sp)
            }
            Spacer(Modifier.width(if (small) 6.dp else 12.dp))
            Column(Modifier.weight(1f)) {
                if (m.title.isNotBlank()) Text(inline(ir.moalem28.app.ui.components.stripInline(m.title)), color = readableOn(c), style = if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                if (kind.isNotBlank()) {
                    Spacer(Modifier.height(if (small) 2.dp else 4.dp))
                    Text(kind.fa(), color = readableOn(c), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(CircleShape).background(readableOn(c).copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Icon(Icons.Rounded.Flip, if (flipped) "نمایش سؤال" else "نمایش کد", tint = readableOn(c).copy(alpha = 0.85f),
                modifier = Modifier.clip(CircleShape).clickable { flipped = !flipped }.padding(if (small) 3.dp else 6.dp))
        }
        // flipping body
        Box(
            Modifier.fillMaxWidth().smoothSize()
                .graphicsLayer { rotationY = rot; cameraDistance = 16f * density }
                .clickable { flipped = !flipped },
        ) {
            Column(Modifier.fillMaxWidth().graphicsLayer { rotationY = if (back) 180f else 0f }.padding(if (small) 7.dp else 14.dp)) {
                if (!back) {
                    Column(Modifier.fillMaxWidth().heightIn(min = if (small) 48.dp else 120.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text("یادت هست؟", style = if (small) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = c)
                        Spacer(Modifier.height(if (small) 2.dp else 6.dp))
                        Text(
                            (if (parsed.keys.isNotEmpty()) "${parsed.keys.size.fa()} کلید دارد. " else "") + "اول در ذهنت بگو، بعد روی کارت بزن تا کد را ببینی.",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    // A fresh stagger clock each time the back is revealed, so its parts cascade in.
                    val opened = remember { System.currentTimeMillis() }
                    CompositionLocalProvider(LocalStagger provides StaggerInfo(0, opened)) {
                        CodeBack(m, parsed, c, mk)
                    }
                }
            }
        }
    }
}

@Composable
private fun CodeBack(m: Mnemonic, p: ParsedCode, c: Color, mk: ir.moalem28.app.ui.components.InlineMarks) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.isDark
    val small = ir.moalem28.app.ui.components.Compact.on // small-screen mode (v2.4.2): compact boxes and type
    val box = RoundedCornerShape(if (small) 10.dp else 16.dp)
    val bodyStyle = if (small) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    val gap = if (small) 5.dp else 10.dp
    // 1) the code itself: big, centred, every cue painted in its own colour
    if (m.code.isNotBlank() || p.acronym) {
        Column(
            Modifier.fillMaxWidth().staggerIn().clip(box)
                .background(ir.moalem28.app.ui.components.compactBrush(Brush.linearGradient(listOf(c.copy(alpha = if (dark) 0.30f else 0.16f), c.copy(alpha = if (dark) 0.12f else 0.05f))), c.copy(alpha = if (dark) 0.30f else 0.16f)))
                .border(1.5.dp, c.copy(alpha = 0.55f), box)
                .padding(horizontal = if (small) 8.dp else 14.dp, vertical = if (small) 6.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (p.acronym) {
                WrapRow(spacing = if (small) 4.dp else 6.dp) { p.cues.forEachIndexed { i, cue -> CueChip(cue, cueColors[i % cueColors.size], big = true) } }
            } else {
                Text(
                    highlighted(m.code, p.cues, dark), style = if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black, color = cs.onSurface, textAlign = TextAlign.Center,
                )
            }
        }
    }
    // 2) cue → term as a two-column table
    if (p.keys.isNotEmpty()) {
        Spacer(Modifier.height(if (small) 6.dp else 12.dp))
        val tShape = RoundedCornerShape(if (small) 8.dp else 14.dp)
        val line = c.copy(alpha = if (dark) 0.45f else 0.28f)
        Column(Modifier.fillMaxWidth().staggerIn(60).clip(tShape).border(1.dp, line, tShape)) {
            val cellPad = if (small) 5.dp else 10.dp
            val headStyle = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge
            Row(Modifier.fillMaxWidth().background(c.copy(alpha = if (dark) 0.30f else 0.15f)).padding(vertical = if (small) 2.dp else 6.dp)) {
                Text("نشانه", Modifier.weight(0.38f).padding(horizontal = cellPad), style = headStyle, fontWeight = FontWeight.Black, color = cs.onSurface)
                Text("یعنی", Modifier.weight(0.62f).padding(horizontal = cellPad), style = headStyle, fontWeight = FontWeight.Black, color = cs.onSurface)
            }
            p.keys.forEachIndexed { i, k ->
                Box(Modifier.fillMaxWidth().height(1.dp).background(line.copy(alpha = 0.6f)))
                StaggerIndex(i + 1) {
                    Row(
                        Modifier.fillMaxWidth().staggerIn().background(if (i % 2 == 1) c.copy(alpha = if (dark) 0.08f else 0.04f) else Color.Transparent).padding(vertical = if (small) 2.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(0.38f).padding(horizontal = if (small) 4.dp else 8.dp)) {
                            if (k.cue.isNotEmpty()) CueChip(k.cue, cueColors[i % cueColors.size]) else Text("—", color = cs.onSurfaceVariant)
                        }
                        Text(inline(k.term, mk), Modifier.weight(0.62f).padding(horizontal = cellPad), style = bodyStyle, fontWeight = FontWeight.Medium, color = cs.onSurface)
                    }
                }
            }
        }
    }
    // 3) story and explanation in softer boxes
    if (m.story.isNotBlank()) {
        Spacer(Modifier.height(gap))
        Column(
            Modifier.fillMaxWidth().staggerIn(120).clip(RoundedCornerShape(14.dp))
                .background(ir.moalem28.app.ui.theme.containerOf(cs.tertiary))
                .border(1.dp, cs.tertiary.copy(alpha = 0.40f), RoundedCornerShape(14.dp)).padding(if (small) 7.dp else 12.dp),
        ) {
            Text("📖  داستان", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = ir.moalem28.app.ui.theme.onContainerOf(cs.tertiary))
            Spacer(Modifier.height(if (small) 2.dp else 4.dp))
            Text(inline(m.story, mk), style = bodyStyle, color = cs.onSurface)
        }
    }
    if (m.explain.isNotBlank()) {
        Spacer(Modifier.height(gap))
        Column(
            Modifier.fillMaxWidth().staggerIn(160).clip(RoundedCornerShape(14.dp))
                .background(cs.surfaceVariant.copy(alpha = 0.7f))
                .border(1.dp, cs.outlineVariant, RoundedCornerShape(14.dp)).padding(if (small) 7.dp else 12.dp),
        ) {
            Text("💡  توضیح", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = c)
            Spacer(Modifier.height(if (small) 2.dp else 4.dp))
            Text(inline(m.explain, mk), style = bodyStyle, color = cs.onSurface)
        }
    }
}

/** Mode bar for code lists: list / pager, and «همه را نشان بده» (reveal all) in list mode. */
@Composable
fun CodesModeBar(pager: Boolean, onPager: (Boolean) -> Unit, reveal: Boolean, onReveal: (Boolean) -> Unit, color: Color) {
    val small = ir.moalem28.app.ui.components.Compact.on
    WrapRow(Modifier.fillMaxWidth().padding(horizontal = if (small) 6.dp else 16.dp, vertical = if (small) 2.dp else 4.dp), spacing = if (small) 4.dp else 8.dp) {
        AppChip(selected = !pager, onClick = { onPager(false) }, color = color,
            label = { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.AutoMirrored.Rounded.ViewList, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("فهرست") } })
        AppChip(selected = pager, onClick = { onPager(true) }, color = color,
            label = { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Style, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("کارت‌به‌کارت") } })
        if (!pager) AppChip(selected = !reveal, onClick = { onReveal(!reveal) }, color = color,
            label = { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (reveal) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("خودآزمایی") } })
    }
}

/** Swipeable deck of code cards: neighbours peek at the sides, shrink and fade as they leave. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CodesPager(codes: List<Pair<String, Mnemonic>>, color: Color, keyPrefix: String) {
    if (codes.isEmpty()) return
    val state = rememberPagerState { codes.size }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        HorizontalPager(
            state = state, contentPadding = PaddingValues(horizontal = 24.dp), pageSpacing = 4.dp,
            modifier = Modifier.fillMaxWidth(), key = { "$keyPrefix-$it" },
        ) { page ->
            val (label, m) = codes[page]
            Column(
                Modifier.fillMaxWidth().graphicsLayer {
                    val off = ((state.currentPage - page) + state.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    if (!Motion.reduce) {
                        val s = lerp(1f, 0.88f, off); scaleX = s; scaleY = s
                        alpha = lerp(1f, 0.55f, off)
                    }
                },
            ) {
                if (label.isNotBlank()) Text(label.fa(), Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold, maxLines = 1)
                RichCodeCard(m, color, stateKey = "$keyPrefix-p-$page", startRevealed = false, modifier = Modifier.widthIn(max = 640.dp))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { scope.launch { if (Motion.reduce) state.scrollToPage((state.currentPage - 1).coerceAtLeast(0)) else state.animateScrollToPage((state.currentPage - 1).coerceAtLeast(0)) } }, enabled = state.currentPage > 0) { Text("قبلی") }
            Text("${(state.currentPage + 1).fa()} از ${codes.size.fa()}", Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = { scope.launch { if (Motion.reduce) state.scrollToPage((state.currentPage + 1).coerceAtMost(codes.size - 1)) else state.animateScrollToPage((state.currentPage + 1).coerceAtMost(codes.size - 1)) } }, enabled = state.currentPage < codes.size - 1) { Text("بعدی") }
        }
        // progress dots (compressed when there are many cards)
        val n = codes.size.coerceAtMost(24)
        if (codes.size > 1) Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.Center) {
            val cur = if (codes.size <= 24) state.currentPage else (state.currentPage * (n - 1)) / (codes.size - 1)
            repeat(n) { i ->
                val w by animateFloatAsState(if (i == cur) 18f else 6f, if (Motion.reduce) tween(0) else spring(dampingRatio = 0.7f), label = "dot")
                Box(Modifier.padding(horizontal = 2.dp).height(6.dp).width(w.dp).clip(CircleShape).background(if (i == cur) color else color.copy(alpha = 0.25f)))
            }
        }
    }
}

package ir.moalem28.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalem28.app.ui.theme.isDark

/*
 * FactSheet: a tiny line-based markup for long info strings in content.json.
 *
 *   ## title            coloured section header
 *   | a | b | c |       table (first row = header; |---| rows ignored)
 *   key: value          fact row (first ':' / '：' within the first 40 chars); consecutive rows share one card
 *   - item / • item     bullet
 *   > text              info / warning callout (amber)
 *   ! text              important callout (red)
 *   anything else       paragraph
 * Inline, inside any text: **bold** (accent colour), ==highlight== (soft highlight background),
 * __underline__ (accent-coloured underline). Runs of 3+ marker characters (e.g. «____» blanks) stay literal.
 * Blank lines are ignored.
 */

sealed interface FsBlock {
    data class Header(val text: String) : FsBlock
    data class Table(val rows: List<List<String>>) : FsBlock
    data class Facts(val rows: List<Pair<String, String>>) : FsBlock
    data class Bullets(val items: List<String>) : FsBlock
    data class Callout(val text: String, val important: Boolean) : FsBlock
    data class Para(val text: String) : FsBlock
}

private val tableSep = Regex("^[\\s|:\\-–—=+]+$")

/** Index of the key/value separator of a fact line, or -1. */
private fun factSplit(line: String): Int {
    val i = line.indexOfFirst { it == ':' || it == '：' }
    if (i < 1 || i > 40 || i >= line.length - 1) return -1
    val key = line.substring(0, i)
    // a sentence that merely contains a colon is not a fact row
    if (key.any { it == '.' || it == '؛' || it == '!' || it == '؟' || it == '?' }) return -1
    if (key.contains("http") || key.endsWith("//")) return -1
    if (line.substring(i + 1).isBlank()) return -1
    // a time like 8:30 is not a fact row
    if (key.last().isDigit() && line.getOrNull(i + 1)?.isDigit() == true) return -1
    return i
}

private fun bulletText(line: String): String? = when {
    line.startsWith("- ") -> line.substring(2)
    line.startsWith("• ") || line.startsWith("* ") -> line.substring(2)
    line.startsWith("•") -> line.substring(1)
    line == "-" -> ""
    else -> null
}

fun parseFactSheet(text: String): List<FsBlock> {
    val out = ArrayList<FsBlock>()
    val lines = text.replace("\r", "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    var i = 0
    while (i < lines.size) {
        val l = lines[i]
        when {
            l.startsWith("|") -> {
                val rows = ArrayList<List<String>>()
                while (i < lines.size && lines[i].startsWith("|")) {
                    val r = lines[i]
                    if (!tableSep.matches(r)) {
                        val cells = r.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }
                        rows.add(cells)
                    }
                    i++
                }
                if (rows.isNotEmpty()) {
                    val n = rows.maxOf { it.size }
                    out.add(FsBlock.Table(rows.map { r -> r + List(n - r.size) { "" } }))
                }
                continue
            }
            l.startsWith("#") -> out.add(FsBlock.Header(l.trimStart('#').trim()))
            l.startsWith(">") -> out.add(FsBlock.Callout(l.removePrefix(">").trim(), important = false))
            l.startsWith("!") -> out.add(FsBlock.Callout(l.trimStart('!').trim(), important = true))
            bulletText(l) != null -> {
                val items = ArrayList<String>()
                while (i < lines.size && bulletText(lines[i]) != null) { items.add(bulletText(lines[i])!!.trim()); i++ }
                out.add(FsBlock.Bullets(items))
                continue
            }
            factSplit(l) >= 0 -> {
                val rows = ArrayList<Pair<String, String>>()
                while (i < lines.size) {
                    val x = lines[i]
                    if (x.startsWith("|") || x.startsWith("#") || x.startsWith(">") || x.startsWith("!") || bulletText(x) != null) break
                    val k = factSplit(x)
                    if (k < 0) break
                    rows.add(x.substring(0, k).trim() to x.substring(k + 1).trim())
                    i++
                }
                out.add(FsBlock.Facts(rows))
                continue
            }
            else -> out.add(FsBlock.Para(l))
        }
        i++
    }
    return out
}

/** Removes the inline markers (**, ==, __) but keeps literal runs such as «____». */
fun stripInline(s: String): String {
    if (!s.contains("**") && !s.contains("==") && !s.contains("__")) return s
    val sb = StringBuilder(s.length)
    var i = 0
    while (i < s.length) {
        val ch = s[i]
        if (ch == '*' || ch == '=' || ch == '_') {
            var j = i
            while (j < s.length && s[j] == ch) j++
            if (j - i != 2) sb.append(s, i, j)
            i = j
        } else { sb.append(ch); i++ }
    }
    return sb.toString()
}

/** One clean line for collapsed previews: the first fact / paragraph / bullet / callout, without markup. */
fun summaryLine(text: String): String {
    val b = parseFactSheet(text).firstOrNull { it !is FsBlock.Header && it !is FsBlock.Table } ?: return stripInline(plainOf(text))
    val t = when (b) {
        is FsBlock.Facts -> b.rows.first().let { "${it.first}: ${it.second}" }
        is FsBlock.Bullets -> b.items.firstOrNull().orEmpty()
        is FsBlock.Callout -> b.text
        is FsBlock.Para -> b.text
        else -> ""
    }
    return stripInline(t)
}

/** The text with all markup removed, on one line (for subtitles, semantics and parsing). */
fun plainOf(text: String): String = parseFactSheet(text).joinToString(" • ") { b ->
    when (b) {
        is FsBlock.Header -> b.text
        is FsBlock.Table -> b.rows.joinToString("؛ ") { it.filter(String::isNotBlank).joinToString(" ") }
        is FsBlock.Facts -> b.rows.joinToString("؛ ") { "${it.first}: ${it.second}" }
        is FsBlock.Bullets -> b.items.joinToString("؛ ")
        is FsBlock.Callout -> b.text
        is FsBlock.Para -> b.text
    }
}.let(::stripInline)

/** True when [text] uses any FactSheet markup (otherwise it is plain old content). */
fun hasMarkup(text: String): Boolean = parseFactSheet(text).any { it !is FsBlock.Para } || text.contains('\n')

/** Span styles for the three inline markers. */
data class InlineMarks(val bold: SpanStyle, val highlight: SpanStyle, val underline: SpanStyle)

/**
 * Inline marker styles for [accent]: **x** bold in the accent colour, ==x== on a soft highlight background
 * (the reader's highlight hue; text colour picked for contrast in light and dark), __x__ underlined in the accent.
 * [tintBold] also lays the soft highlight tint under **x** (lesson text, when the reader's highlight is on).
 */
@Composable
fun inlineMarks(accent: Color?, tintBold: Boolean = false): InlineMarks {
    val cs = MaterialTheme.colorScheme
    val pr = ir.moalem28.app.ui.theme.LocalReadPrefs.current
    val hl = ir.moalem28.app.ui.theme.currentHighlight()
    return remember(accent, tintBold, pr.highlight, pr.underline, hl, cs.background) {
        val tint = tintBold && pr.highlight
        // dark theme: a lighter wash of the soft tint so accent text on it does not look muddy
        val boldBg = if (tint) (if (cs.isDark) hl.soft.copy(alpha = 0.55f) else hl.soft) else Color.Unspecified
        val boldCol = accent?.let { ir.moalem28.app.ui.theme.fixContrast(it, if (tint) hl.soft else cs.background, 4.5f) } ?: Color.Unspecified
        val ulCol = accent?.let { ir.moalem28.app.ui.theme.fixContrast(it, cs.background, 4.5f) } ?: Color.Unspecified
        InlineMarks(
            bold = SpanStyle(fontWeight = FontWeight.Bold, color = boldCol, background = boldBg),
            highlight = if (pr.highlight) SpanStyle(fontWeight = FontWeight.Bold, background = hl.bg, color = hl.fg)
            else SpanStyle(fontWeight = FontWeight.Bold, color = boldCol),
            underline = SpanStyle(
                color = ulCol, fontWeight = FontWeight.Medium,
                textDecoration = if (pr.underline || !tintBold) TextDecoration.Underline else null,
            ),
        )
    }
}

/** Default marks without theme access (plain bold / underline / amber), used by non-composable callers. */
val PlainMarks = InlineMarks(
    SpanStyle(fontWeight = FontWeight.Bold),
    SpanStyle(fontWeight = FontWeight.Bold, background = Color(0xFFFFE9A8), color = Color(0xFF2A2000)),
    SpanStyle(textDecoration = TextDecoration.Underline),
)

/**
 * Builds the styled text for **bold**, ==highlight== and __underline__ (they may nest or overlap).
 * A marker is a run of exactly two characters; an unpaired last marker of a kind stays literal.
 * Does not touch digits (callers apply [fa] first when they want Persian digits).
 */
fun styledInline(t: String, marks: InlineMarks): AnnotatedString {
    if (!t.contains("**") && !t.contains("==") && !t.contains("__")) return AnnotatedString(t)
    // positions of exact two-char markers, per kind
    val pos = ArrayList<Int>(); val kind = ArrayList<Int>()
    var i = 0
    while (i < t.length) {
        val ch = t[i]
        val k = when (ch) { '*' -> 0; '=' -> 1; '_' -> 2; else -> -1 }
        if (k < 0) { i++; continue }
        var j = i
        while (j < t.length && t[j] == ch) j++
        if (j - i == 2) { pos.add(i); kind.add(k) }
        i = j
    }
    // drop the last unpaired marker of each kind (it is literal text)
    val keep = BooleanArray(pos.size) { true }
    for (k in 0..2) {
        val idx = kind.indices.filter { kind[it] == k }
        if (idx.size % 2 == 1) keep[idx.last()] = false
    }
    if (keep.none { it }) return AnnotatedString(t)
    return buildAnnotatedString {
        val on = BooleanArray(3)
        var last = 0
        fun flush(end: Int) {
            if (end <= last) return
            val seg = t.substring(last, end)
            var st: SpanStyle? = null
            if (on[0]) st = marks.bold
            if (on[1]) st = st?.merge(marks.highlight) ?: marks.highlight
            if (on[2]) st = st?.merge(marks.underline) ?: marks.underline
            if (st == null) append(seg) else withStyle(st) { append(seg) }
        }
        for (n in pos.indices) {
            if (!keep[n]) continue
            flush(pos[n])
            on[kind[n]] = !on[kind[n]]
            last = pos[n] + 2
        }
        flush(t.length)
    }
}

/** FactSheet inline text: markers → spans; digits follow the app's digit setting. */
fun richInline(s: String, marks: InlineMarks): AnnotatedString = styledInline(s.fa(), marks)

/** [richInline] with the theme's marker styles for [accent] (null = no accent colour). */
@Composable
private fun rich(s: String, accent: Color?): AnnotatedString {
    val m = inlineMarks(accent)
    return remember(s, m) { richInline(s, m) }
}

/** Roomier leading for Persian running text inside a sheet (≈1.85× the font size). */
private fun TextStyle.roomy(): TextStyle =
    if (fontSize.isSp) copy(lineHeight = (fontSize.value * 1.85f).sp) else this

/** Rotating palette from one family: [accent] first, then near hues of it (each ≥4.5:1 on the background). */
@Composable
private fun palette(accent: Color): List<Color> {
    val cs = MaterialTheme.colorScheme
    val bg = cs.surfaceContainer
    return List(5) { i -> ir.moalem28.app.ui.theme.harmonyOf(accent, listOf(0, 5, 1, 6, 2)[i], cs.isDark, bg) }
}

/**
 * Renders [text] (FactSheet markup or plain text) as headers, tables, fact cards, bullets and callouts.
 * Each section / box gets the next colour of a small palette so neighbouring boxes look different.
 */
@Composable
fun FactSheet(
    text: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    if (text.isBlank()) return
    val blocks = remember(text) { parseFactSheet(text) }
    val pal = palette(accent)
    val body = style.roomy()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        var idx = 0
        var boxUsed = false
        blocks.forEachIndexed { bi, b ->
            when (b) {
                is FsBlock.Header -> {
                    if (bi > 0) idx++
                    boxUsed = false
                    FsHeader(b.text, pal[idx % pal.size])
                }
                is FsBlock.Table, is FsBlock.Facts -> {
                    if (boxUsed) idx++
                    boxUsed = true
                    val col = pal[idx % pal.size]
                    if (b is FsBlock.Table) FsTable(b.rows, col, style) else FsFacts((b as FsBlock.Facts).rows, col, body)
                }
                is FsBlock.Bullets -> FsBullets(b.items, pal[idx % pal.size], body)
                is FsBlock.Callout -> FsCallout(b.text, b.important, body)
                is FsBlock.Para -> Text(rich(b.text, pal[idx % pal.size]), style = body, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun FsHeader(text: String, col: Color) {
    val bg = ir.moalem28.app.ui.theme.containerOf(col)
    val fg = ir.moalem28.app.ui.theme.onContainerOf(col)
    Row(
        Modifier.padding(top = 6.dp).clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 5.dp, height = 18.dp).clip(CircleShape).background(col))
        Spacer(Modifier.width(8.dp))
        Text(rich(text, null), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = fg)
    }
}

@Composable
private fun FsTable(rows: List<List<String>>, col: Color, style: TextStyle) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val cols = rows.firstOrNull()?.size ?: 0
    if (cols == 0) return
    if (Compact.on && rows.size > 1 && cols > 1) {
        // Small screens: one card per row, «header: value» lines (the first cell is the card's title).
        val heads = rows[0]
        Column(Modifier.fillMaxWidth(), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
            rows.drop(1).forEach { r ->
                val sh = RoundedCornerShape(8.dp)
                Column(Modifier.fillMaxWidth().clip(sh).border(1.dp, cs.outline.copy(alpha = 0.7f), sh).background(cs.surfaceContainer).padding(horizontal = 8.dp, vertical = 5.dp)) {
                    r.forEachIndexed { ci, cell ->
                        if (cell.isBlank()) return@forEachIndexed
                        if (ci == 0) Text(rich(cell, null), style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                        else Text(
                            androidx.compose.ui.text.buildAnnotatedString {
                                pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Black, color = cs.primary)); append(stripInline(heads.getOrElse(ci) { "" }).fa()); append(": "); pop()
                                append(rich(cell, col))
                            },
                            style = style, color = cs.onSurface,
                        )
                    }
                }
            }
        }
        return
    }
    // Narrow screens / big fonts: more than 3 columns scroll sideways inside the box instead of crushing.
    val screen = LocalConfiguration.current.screenWidthDp.dp
    val fs = LocalDensity.current.fontScale
    val minCell: Dp = 96.dp * fs.coerceIn(1f, 1.6f)
    val avail = (minOf(screen, MaxContentWidth) - 72.dp)
    val scroll = cols > 3 && avail / cols < minCell
    // Neutral body on surfaceContainer, primary-container header, outlineVariant borders.
    val border = cs.outlineVariant
    Column(
        Modifier.fillMaxWidth().clip(shape).border(1.dp, cs.outline.copy(alpha = 0.55f), shape)
            .background(cs.surfaceContainer)
            .then(if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
    ) {
        // v2.5: header band tinted with the box colour, zebra rows with a faint wash of it.
        val headBg = ir.moalem28.app.ui.components.lerpColor(cs.surfaceContainer, col, if (cs.isDark) 0.34f else 0.20f)
        val headFg = ir.moalem28.app.ui.theme.fixContrast(if (cs.isDark) lerpColor(col, Color.White, 0.65f) else lerpColor(col, Color.Black, 0.45f), headBg, 4.5f)
        val zebra = lerpColor(cs.surfaceContainer, col, if (cs.isDark) 0.09f else 0.05f)
        rows.forEachIndexed { ri, r ->
            val head = ri == 0 && rows.size > 1
            val bg = when {
                head -> headBg
                ri % 2 == 0 -> zebra
                else -> Color.Transparent
            }
            Row(
                Modifier.then(if (scroll) Modifier else Modifier.fillMaxWidth()).height(IntrinsicSize.Min).background(bg),
            ) {
                r.forEachIndexed { ci, cell ->
                    val cellMod = if (scroll) Modifier.width(minCell) else Modifier.weight(1f)
                    Box(cellMod.fillMaxHeight().padding(horizontal = 8.dp, vertical = 7.dp), contentAlignment = Alignment.CenterStart) {
                        Text(
                            rich(cell, if (head) null else col),
                            style = if (head) MaterialTheme.typography.labelLarge else style,
                            fontWeight = if (head) FontWeight.Black else if (ci == 0) FontWeight.Bold else null,
                            color = if (head) headFg else cs.onSurface,
                        )
                    }
                    if (ci < r.size - 1) Box(Modifier.width(1.dp).fillMaxHeight().background(border))
                }
            }
            if (ri < rows.size - 1) Box(Modifier.then(if (scroll) Modifier.width(minCell * cols + (cols - 1).dp) else Modifier.fillMaxWidth()).height(1.dp).background(if (head) cs.outline.copy(alpha = 0.55f) else border))
        }
    }
}

@Composable
private fun FsFacts(rows: List<Pair<String, String>>, col: Color, style: TextStyle) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val border = cs.outlineVariant
    val fs = LocalDensity.current.fontScale
    // very narrow / huge text: key above value instead of side by side
    val stacked = LocalConfiguration.current.screenWidthDp / fs < 300
    val keyBg = ir.moalem28.app.ui.theme.containerOf(col)
    val keyColor = ir.moalem28.app.ui.theme.onContainerOf(col)
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, cs.outline.copy(alpha = 0.55f), shape).background(cs.surfaceContainer)) {
        rows.forEachIndexed { i, (k, v) ->
            if (stacked) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(rich(k, null), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = keyColor,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(keyBg).padding(horizontal = 8.dp, vertical = 2.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(rich(v, col), style = style, color = cs.onSurface)
                }
            } else {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    Box(
                        Modifier.weight(0.36f).fillMaxHeight().background(keyBg).padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) { Text(rich(k, null), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = keyColor) }
                    Box(Modifier.weight(0.64f).fillMaxHeight().padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                        Text(rich(v, col), style = style, color = cs.onSurface)
                    }
                }
            }
            if (i < rows.size - 1) Box(Modifier.fillMaxWidth().height(1.dp).background(border))
        }
    }
}

@Composable
private fun FsBullets(items: List<String>, col: Color, style: TextStyle) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items.forEach { t ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val lh = with(LocalDensity.current) { style.lineHeight.takeIf { it.isSp }?.toDp() ?: 20.dp }
                Box(Modifier.padding(top = (lh - 7.dp) / 2).size(7.dp).clip(CircleShape).background(col))
                // «key: value» inside a bullet: the key is bold
                val k = factSplit(t)
                val txt = if (k > 0 && !t.contains("**") && !t.contains("==")) rich("**" + t.substring(0, k + 1) + "**" + t.substring(k + 1), col) else rich(t, col)
                Text(txt, style = style, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FsCallout(text: String, important: Boolean, style: TextStyle) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.isDark
    // Info callouts use the theme accent; only «important» uses the error colour.
    val col = if (important) cs.error else cs.primary
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(col.copy(alpha = if (dark) 0.14f else 0.09f)).border(1.dp, col.copy(alpha = 0.45f), shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Icon(if (important) Icons.Rounded.Warning else Icons.Rounded.Info, null, tint = col, modifier = Modifier.padding(top = 1.dp).size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(rich(text, col), style = style, color = cs.onSurface, modifier = Modifier.weight(1f))
    }
}

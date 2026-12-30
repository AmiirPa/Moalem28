package ir.moalem28.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.moalem28.app.ui.theme.SubjectTones
import ir.moalem28.app.ui.theme.isDark
import ir.moalem28.app.ui.theme.subjectTones
import ir.moalem28.app.ui.theme.tonesOf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Subject visuals (v2.5 «گرافیک»): emblems, gradient bands, progress rings, a weekly bar chart, a drawn empty-state
 * illustration and the lesson callouts. All drawing is cached per size (drawWithCache) and static; animations are
 * one-shot (progress fill, content size) and are skipped in small-screen mode and with «کاهش حرکت», so the
 * MT6737 keypad phone pays nothing for them. Small-screen mode draws solid colours only (no gradients).
 */

/** animateContentSize, except on small screens / reduced motion (where it would only cost frames). */
fun Modifier.cheapContentSize(): Modifier = composed { if (Compact.on || Motion.reduce) this else this.animateContentSize(tween(220, easing = FastOutSlowInEasing)) }

/**
 * Deep gradient band of a subject (band → band2, top-start to bottom-end) with two faint decorative circles.
 * Small screens: the solid band only. White text reads on it (≥4.5:1 at both ends).
 */
fun Modifier.bandBackground(t: SubjectTones, decor: Boolean = true): Modifier =
    if (Compact.on) this.background(t.band)
    else this.drawWithCache {
        val rtl = layoutDirection == LayoutDirection.Rtl
        val brush = Brush.linearGradient(
            listOf(t.band, t.band2),
            start = Offset(if (rtl) size.width else 0f, 0f), end = Offset(if (rtl) 0f else size.width, size.height),
        )
        val r1 = size.height * 0.9f
        val c1 = Offset(if (rtl) size.width * 0.06f else size.width * 0.94f, size.height * 0.05f)
        val c2 = Offset(if (rtl) size.width * 0.22f else size.width * 0.78f, size.height * 1.05f)
        val soft = Color.White.copy(alpha = 0.10f)
        val softer = Color.White.copy(alpha = 0.07f)
        onDrawBehind {
            drawRect(brush)
            if (decor) {
                drawCircle(soft, radius = r1, center = c1)
                drawCircle(softer, radius = r1 * 0.55f, center = c2)
            }
        }
    }

/**
 * A subject's emblem: a rounded tile in the subject's gradient with a white icon. With [progress], a ring around
 * the tile shows it (track + arc in the subject's text colour). Small screens: solid tile, solid ring, no animation.
 */
@Composable
fun SubjectEmblem(
    icon: ImageVector,
    tones: SubjectTones,
    size: Dp = 44.dp,
    progress: Float? = null,
    modifier: Modifier = Modifier,
) {
    val small = Compact.on
    val p = (progress ?: 0f).coerceIn(0f, 1f)
    val anim by animateFloatAsState(p, if (small || Motion.reduce) tween(0) else tween(900, easing = FastOutSlowInEasing), label = "emblem")
    val ring = progress != null
    val ringW = if (size >= 56.dp) 4.dp else 3.dp
    val gap = if (ring) ringW + 2.dp else 0.dp
    val track = tones.text.copy(alpha = if (MaterialTheme.colorScheme.isDark) 0.28f else 0.18f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        // Perf (v2.5.2): strokes and geometry cached per size; only the sweep (animated) is read at draw time.
        if (ring) Box(Modifier.matchParentSize().drawWithCache {
            val s = ringW.toPx()
            val tl = Offset(s / 2, s / 2)
            val sz = Size(this.size.width - s, this.size.height - s)
            val plain = Stroke(s)
            val round = Stroke(s, cap = StrokeCap.Round)
            onDrawBehind {
                drawArc(track, 0f, 360f, false, tl, sz, style = plain)
                if (anim > 0f) drawArc(tones.text, -90f, 360f * anim, false, tl, sz, style = round)
            }
        })
        val inner = size - gap * 2
        val shape = if (ring) CircleShape else RoundedCornerShape(inner * 0.30f)
        Box(
            Modifier.size(inner).clip(shape).then(
                if (small) Modifier.background(tones.band)
                else Modifier.drawWithCache {
                    val brush = Brush.linearGradient(listOf(tones.band2, tones.band), start = Offset(0f, 0f), end = Offset(this.size.width, this.size.height))
                    val shine = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), center = Offset(this.size.width * 0.3f, this.size.height * 0.2f), radius = this.size.width * 0.7f)
                    onDrawBehind { drawRect(brush); drawRect(shine) }
                },
            ),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = tones.onBand, modifier = Modifier.size(inner * 0.56f)) }
    }
}

/** [SubjectEmblem] of subject [id]. */
@Composable
fun SubjectEmblem(id: String, size: Dp = 44.dp, progress: Float? = null, modifier: Modifier = Modifier) =
    SubjectEmblem(subjectIcon(id), subjectTones(id), size, progress, modifier)

/** Emblem in a non-subject colour [base] (home tiles, stats). */
@Composable
fun ColorEmblem(icon: ImageVector, base: Color, size: Dp = 40.dp) = SubjectEmblem(icon, tonesOf(base), size)

/**
 * A big progress ring with the subject icon in its centre, the percentage and a 2-line title under it.
 * Used in the home «پیشرفت درس‌ها» strip.
 */
@Composable
fun SubjectRingCard(id: String, title: String, progress: Float, line: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val t = subjectTones(id)
    val small = Compact.on
    val shape = RoundedCornerShape(if (small) 10.dp else 18.dp)
    Column(
        modifier.width(if (small) 92.dp else 112.dp).pressable(onClick).clip(shape)
            .background(cs.surfaceContainerLow)
            .border(1.dp, t.text.copy(alpha = if (small) 0.8f else 0.30f), shape)
            .padding(bottom = if (small) 5.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(if (small) 5.dp else 8.dp).bandBackground(t, decor = false))
        Spacer(Modifier.height(if (small) 5.dp else 10.dp))
        SubjectEmblem(subjectIcon(id), t, if (small) 44.dp else 60.dp, progress)
        Spacer(Modifier.height(if (small) 3.dp else 6.dp))
        Text("${(progress * 100).toInt().fa()}٪", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = t.text)
        Text(
            title.fa(), Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (line.isNotBlank()) Text(line.fa(), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
    }
}

/**
 * Seven bars (Saturday … Friday) of study minutes; today's bar in the full gradient, other days softer, empty days
 * a small dot. Static drawing (bars grow once, nothing loops).
 */
@Composable
fun WeekBars(minutes: List<Int>, today: Int, tones: SubjectTones, modifier: Modifier = Modifier, height: Dp = 86.dp) {
    val cs = MaterialTheme.colorScheme
    val small = Compact.on
    val grow by animateFloatAsState(1f, if (small || Motion.reduce) tween(0) else tween(800, easing = FastOutSlowInEasing), label = "bars")
    val max = (minutes.maxOrNull() ?: 0).coerceAtLeast(30)
    val names = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
    val soft = tones.text.copy(alpha = if (cs.isDark) 0.45f else 0.35f)
    val dot = cs.outline
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            val rtl = layoutDirection == LayoutDirection.Rtl
            val n = 7
            val slot = size.width / n
            val bw = slot * 0.46f
            for (i in 0 until n) {
                val x0 = (if (rtl) size.width - slot * (i + 1) else slot * i) + (slot - bw) / 2
                val m = minutes.getOrElse(i) { 0 }
                if (m <= 0) {
                    drawCircle(dot, radius = 2.5.dp.toPx(), center = Offset(x0 + bw / 2, size.height - 3.dp.toPx()))
                    continue
                }
                val h = (size.height * m / max * grow).coerceAtLeast(6.dp.toPx())
                val top = size.height - h
                val brush = if (i == today && !small) Brush.verticalGradient(listOf(tones.band2, tones.band), startY = top, endY = size.height) else null
                if (brush != null) drawRoundRect(brush, Offset(x0, top), Size(bw, h), CornerRadius(bw / 3))
                else drawRoundRect(if (i == today) tones.band else soft, Offset(x0, top), Size(bw, h), CornerRadius(bw / 3))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 3.dp)) {
            names.forEachIndexed { i, s ->
                Text(
                    s, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (i == today) FontWeight.Black else null, color = if (i == today) tones.text else cs.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Illustrated empty state for «nothing studied yet»: a pot with a sprout, a sun and a few girih sparks, drawn
 * once per size (no loops). Skipped on small screens.
 */
@Composable
fun SeedlingArt(size: Dp = 84.dp, modifier: Modifier = Modifier) {
    if (Compact.on) return
    val cs = MaterialTheme.colorScheme
    val leaf = if (cs.isDark) Color(0xFF7DD87F) else Color(0xFF2E7D32)
    val leaf2 = if (cs.isDark) Color(0xFF4FD8C4) else Color(0xFF00695C)
    val pot = if (cs.isDark) Color(0xFFFFAB80) else Color(0xFFBF360C)
    val sun = Color(0xFFFFC233)
    androidx.compose.foundation.layout.Spacer(
        modifier.size(size).drawWithCache {
            val w = this.size.width; val h = this.size.height
            val glow = Brush.radialGradient(listOf(leaf.copy(alpha = 0.22f), Color.Transparent), center = Offset(w * 0.5f, h * 0.55f), radius = w * 0.5f)
            val potPath = Path().apply {
                moveTo(w * 0.30f, h * 0.66f); lineTo(w * 0.70f, h * 0.66f); lineTo(w * 0.64f, h * 0.94f); lineTo(w * 0.36f, h * 0.94f); close()
            }
            val stem = Path().apply { moveTo(w * 0.5f, h * 0.66f); cubicTo(w * 0.5f, h * 0.55f, w * 0.48f, h * 0.45f, w * 0.5f, h * 0.36f) }
            val leftLeaf = Path().apply {
                moveTo(w * 0.5f, h * 0.48f); cubicTo(w * 0.40f, h * 0.36f, w * 0.26f, h * 0.38f, w * 0.22f, h * 0.44f)
                cubicTo(w * 0.30f, h * 0.54f, w * 0.44f, h * 0.54f, w * 0.5f, h * 0.48f); close()
            }
            val rightLeaf = Path().apply {
                moveTo(w * 0.5f, h * 0.40f); cubicTo(w * 0.58f, h * 0.24f, w * 0.74f, h * 0.22f, w * 0.80f, h * 0.28f)
                cubicTo(w * 0.72f, h * 0.40f, w * 0.58f, h * 0.44f, w * 0.5f, h * 0.40f); close()
            }
            val sunC = Offset(w * 0.80f, h * 0.12f)
            val rays = (0 until 8).map { i ->
                val a = i * PI / 4
                Offset(sunC.x + cos(a).toFloat() * w * 0.09f, sunC.y + sin(a).toFloat() * w * 0.09f) to
                    Offset(sunC.x + cos(a).toFloat() * w * 0.13f, sunC.y + sin(a).toFloat() * w * 0.13f)
            }
            val st = 2.dp.toPx()
            onDrawBehind {
                drawCircle(glow, radius = w * 0.5f, center = Offset(w * 0.5f, h * 0.55f))
                drawCircle(sun, radius = w * 0.06f, center = sunC)
                rays.forEach { (a, b) -> drawLine(sun, a, b, st, StrokeCap.Round) }
                drawPath(stem, leaf, style = Stroke(st * 1.3f, cap = StrokeCap.Round))
                drawPath(leftLeaf, leaf2)
                drawPath(rightLeaf, leaf)
                drawPath(potPath, pot)
                drawRoundRect(pot, Offset(w * 0.26f, h * 0.62f), Size(w * 0.48f, h * 0.08f), CornerRadius(st * 2))
                drawCircle(leaf.copy(alpha = 0.6f), radius = st * 1.4f, center = Offset(w * 0.16f, h * 0.22f))
                drawCircle(pot.copy(alpha = 0.5f), radius = st, center = Offset(w * 0.90f, h * 0.52f))
            }
        },
    )
}

// ------------------------------------------------------------------ lesson callouts

/** The standard lesson sections that get their own tinted, iconed box. [wrap] = the whole section is boxed. */
enum class LessonCallout(val icon: ImageVector, val base: Color, val tag: String, val wrap: Boolean) {
    ZERO(Icons.Rounded.RocketLaunch, Color(0xFF1565C0), "شروع از پایه", true),
    QUICK(Icons.Rounded.Timer, Color(0xFFB45F00), "مرور سریع", true),
    TRAPS(Icons.Rounded.ReportProblem, Color(0xFFC62828), "مراقب باش", true),
    SUMMARY(Icons.Rounded.Summarize, Color(0xFF2E7D32), "یک نگاه", true),
    TESTS(Icons.Rounded.Quiz, Color(0xFF6A1B9A), "تستی", false),
}

/** Which callout a lesson heading opens (null = an ordinary heading). */
fun calloutOf(heading: String): LessonCallout? {
    val t = stripInline(heading).replace('\u200c', ' ').trim().trimStart('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹', '.', ')', ' ')
    return when {
        t.startsWith("از صفر") -> LessonCallout.ZERO
        t.startsWith("اگر فقط") && (t.contains("دقیقه")) -> LessonCallout.QUICK
        t.startsWith("دام") -> LessonCallout.TRAPS
        t.startsWith("جمع بندی در یک نگاه") || t.startsWith("جمع‌بندی در یک نگاه") -> LessonCallout.SUMMARY
        t.startsWith("نکات تستی کامل") -> LessonCallout.TESTS
        else -> null
    }
}

/** Where a block sits inside a boxed callout section. */
enum class CalloutPos { HEAD, MID, LAST, SOLO }

/** Colours of a callout in the current theme. */
@Composable
fun calloutTones(k: LessonCallout): SubjectTones = tonesOf(k.base)

/**
 * The heading of a callout section: a gradient (or solid) icon disc, the heading in the callout colour and a small
 * tag. Boxed sections round their top here; [solo] = header only (no body box follows).
 */
@Composable
fun CalloutHeader(text: AnnotatedString, k: LessonCallout, solo: Boolean, align: TextAlign) {
    val cs = MaterialTheme.colorScheme
    val t = calloutTones(k)
    val small = Compact.on
    val r = if (small) 8.dp else 18.dp
    val shape = if (solo || !k.wrap) RoundedCornerShape(r) else RoundedCornerShape(topStart = r, topEnd = r)
    val headBg = if (small) cs.background else lerpColor(cs.background, t.text, if (cs.isDark) 0.20f else 0.12f)
    val headFg = ir.moalem28.app.ui.theme.fixContrast(t.text, headBg, 4.5f)
    Row(
        Modifier.padding(start = if (small) 6.dp else 12.dp, end = if (small) 6.dp else 12.dp, top = if (small) 10.dp else 22.dp, bottom = if (k.wrap && !solo) 0.dp else 6.dp)
            .fillMaxWidth().clip(shape)
            .background(headBg)
            .then(if (small) Modifier.border(2.dp, t.text, shape) else Modifier)
            .padding(horizontal = if (small) 6.dp else 10.dp, vertical = if (small) 5.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (small) Icon(k.icon, null, tint = t.text, modifier = Modifier.size(20.dp))
        else SubjectEmblem(k.icon, t, 36.dp)
        Spacer(Modifier.width(if (small) 6.dp else 10.dp))
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = headFg, textAlign = align)
            if (!small) Text(k.tag, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
        }
    }
}

/**
 * Frames one body block of a boxed callout section: tinted background, a coloured stripe on the start side, rounded
 * bottom on the last block. Each block is its own lazy item, so the box is drawn in slices. Small screens: only the
 * stripe (no tint).
 */
@Composable
fun CalloutBody(k: LessonCallout, pos: CalloutPos, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val t = calloutTones(k)
    val small = Compact.on
    val r = if (small) 8.dp else 18.dp
    val last = pos == CalloutPos.LAST || pos == CalloutPos.SOLO
    val shape = if (last) RoundedCornerShape(bottomStart = r, bottomEnd = r) else RoundedCornerShape(0.dp)
    val tint = t.text.copy(alpha = if (cs.isDark) 0.10f else 0.06f)
    val stripe = t.text
    Box(
        Modifier.padding(start = if (small) 6.dp else 12.dp, end = if (small) 6.dp else 12.dp, bottom = if (last) 8.dp else 0.dp)
            .fillMaxWidth().clip(shape)
            .then(if (small) Modifier else Modifier.background(tint))
            .drawWithCache {
                val w = (if (small) 3.dp else 4.dp).toPx()
                val x = if (layoutDirection == LayoutDirection.Rtl) size.width - w else 0f
                onDrawBehind { drawRect(stripe, topLeft = Offset(x, 0f), size = Size(w, size.height)) }
            }
            .padding(start = if (small) 2.dp else 2.dp, bottom = if (last) 8.dp else 0.dp),
    ) { content() }
}

/**
 * For each block of a lesson: the callout it belongs to and its position, or null. A section runs from its heading
 * to the next heading. [isHeading] / [headingText] read the block list without depending on its type.
 */
fun <T> calloutPlan(blocks: List<T>, headingText: (T) -> String?): List<Pair<LessonCallout, CalloutPos>?> {
    val out = MutableList<Pair<LessonCallout, CalloutPos>?>(blocks.size) { null }
    var i = 0
    while (i < blocks.size) {
        val h = headingText(blocks[i])
        val k = h?.let { calloutOf(it) }
        if (k == null) { i++; continue }
        var j = i + 1
        while (j < blocks.size && headingText(blocks[j]) == null) j++
        // body = i+1 until j
        if (!k.wrap || j == i + 1) { out[i] = k to CalloutPos.SOLO; i = j; continue }
        out[i] = k to CalloutPos.HEAD
        for (b in i + 1 until j) out[b] = k to (if (b == j - 1) CalloutPos.LAST else CalloutPos.MID)
        i = j
    }
    return out
}

/** A row of small stat chips: icon disc, big number, label. */
@Composable
fun StatChip(icon: ImageVector, value: String, label: String, base: Color, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val t = tonesOf(base)
    val small = Compact.on
    val bg = if (small) cs.background else lerpColor(cs.surfaceContainerLow, t.text, if (cs.isDark) 0.16f else 0.08f)
    val fg = ir.moalem28.app.ui.theme.fixContrast(t.text, bg, 4.5f)
    Row(
        modifier.clip(RoundedCornerShape(if (small) 8.dp else 14.dp))
            .background(bg)
            .border(1.dp, t.text.copy(alpha = if (small) 0.9f else 0.3f), RoundedCornerShape(if (small) 8.dp else 14.dp))
            .padding(horizontal = if (small) 5.dp else 8.dp, vertical = if (small) 4.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (small) 4.dp else 7.dp),
    ) {
        if (small) Icon(icon, null, tint = t.text, modifier = Modifier.size(18.dp)) else SubjectEmblem(icon, t, 30.dp)
        Column {
            Text(value.fa(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, color = fg, maxLines = 1)
            Text(label.fa(), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
    }
}

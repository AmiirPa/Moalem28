package ir.moalem28.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.moalem28.app.ui.theme.isDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Decorative colours: the current theme's harmony (follows the chosen palette, light and dark). */
val Vivid: List<Color> get() = ir.moalem28.app.ui.theme.Harmony.colors
fun vividFor(key: Any): Color = Vivid[(key.hashCode() and 0x7fffffff) % Vivid.size]

private fun DrawScope.star8(c: Offset, r: Float, color: Color, filled: Boolean = false, stroke: Float = 2f) {
    val p = Path()
    for (i in 0 until 16) {
        val rr = if (i % 2 == 0) r else r * 0.62f
        val a = i * PI / 8 - PI / 2
        val x = c.x + rr * cos(a).toFloat(); val y = c.y + rr * sin(a).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    if (filled) drawPath(p, color) else drawPath(p, color, style = Stroke(stroke))
}

/**
 * Multi-coloured girih stars for headers. Perf (v2.4): static. It sits in the header of every screen (and stays
 * on screen while a lesson is read); its endless rotation redrew the header every frame. The star geometry is
 * built once per size/palette with drawWithCache, so a redraw allocates nothing.
 */
@Composable
fun AnimatedBackdrop(modifier: Modifier = Modifier, alpha: Float = 0.22f) {
    val colors = Vivid
    androidx.compose.foundation.layout.Spacer(
        modifier.drawWithCache {
            val st = 1.6.dp.toPx()
            val spots = listOf(
                Triple(0.08f, 0.35f, 30f), Triple(0.26f, 0.85f, 16f), Triple(0.42f, 0.18f, 11f),
                Triple(0.02f, 0.95f, 20f), Triple(0.62f, 0.92f, 9f), Triple(0.18f, 0.08f, 8f),
            )
            val stars = spots.mapIndexed { i, (fx, fy, r) ->
                val c = Offset(size.width * fx, size.height * fy)
                val rot = if (i % 2 == 0) 12f else -12f
                Triple(starPath(c, r.dp.toPx(), rot), colors[i % colors.size].copy(alpha = alpha), i % 3 == 2)
            }
            val stroke = Stroke(st)
            onDrawBehind { stars.forEach { (p, col, filled) -> if (filled) drawPath(p, col) else drawPath(p, col, style = stroke) } }
        },
    )
}

private fun starPath(c: Offset, r: Float, rotDeg: Float = 0f): Path {
    val p = Path()
    val rot = rotDeg * PI / 180
    for (i in 0 until 16) {
        val rr = if (i % 2 == 0) r else r * 0.62f
        val a = i * PI / 8 - PI / 2 + rot
        val x = c.x + rr * cos(a).toFloat(); val y = c.y + rr * sin(a).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

/** Open book with a turning page, sparkles and a pencil. */
@Composable
fun BookArt(size: Dp = 96.dp, modifier: Modifier = Modifier) {
    if (Compact.on) return // decorative art is skipped on small screens
    val flipA = loopFloat(0f, 1f, 2600, still = 0f)
    val twA = loopFloat(0.4f, 1f, 900, reverse = true, still = 0.8f)
    val primary = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(size)) {
        val flip = flipA.value; val tw = twA.value
        val w = this.size.width; val h = this.size.height
        // soft glow
        drawCircle(Brush.radialGradient(listOf(primary.copy(alpha = 0.25f), Color.Transparent)), radius = w * 0.5f)
        val cx = w / 2; val top = h * 0.30f; val bot = h * 0.78f
        // covers
        drawRoundRect(Vivid[3], Offset(w * 0.12f, top + 6f), Size(w * 0.76f, bot - top), CornerRadius(8f))
        // left page
        val left = Path().apply { moveTo(cx, top + 4f); quadraticTo(w * 0.32f, top - 8f, w * 0.16f, top + 2f); lineTo(w * 0.16f, bot - 6f); quadraticTo(w * 0.32f, bot - 16f, cx, bot - 2f); close() }
        drawPath(left, Color(0xFFFFFBF0))
        val right = Path().apply { moveTo(cx, top + 4f); quadraticTo(w * 0.68f, top - 8f, w * 0.84f, top + 2f); lineTo(w * 0.84f, bot - 6f); quadraticTo(w * 0.68f, bot - 16f, cx, bot - 2f); close() }
        drawPath(right, Color(0xFFFFF6DE))
        // lines of text
        for (i in 0 until 4) {
            val y = top + 14f + i * (bot - top - 26f) / 4
            drawLine(Vivid[1].copy(alpha = 0.55f), Offset(w * 0.22f, y), Offset(w * 0.44f, y + 2f), 3f)
            drawLine(Vivid[6].copy(alpha = 0.55f), Offset(w * 0.56f, y + 2f), Offset(w * 0.78f, y), 3f)
        }
        // turning page (scaleX from right to left around spine)
        val sx = cos(flip * PI).toFloat()
        withTransform({ scale(sx, 1f, pivot = Offset(cx, h / 2)) }) {
            drawPath(right, Color.White.copy(alpha = 0.95f))
            drawPath(right, Vivid[0].copy(alpha = 0.18f))
        }
        drawLine(Color(0x33000000), Offset(cx, top + 4f), Offset(cx, bot - 2f), 2f)
        // sparkles
        listOf(Offset(w * 0.18f, h * 0.16f) to Vivid[5], Offset(w * 0.82f, h * 0.12f) to Vivid[4], Offset(w * 0.9f, h * 0.42f) to Vivid[2]).forEachIndexed { i, (o, c) ->
            star8(o, (5 + i * 2).dp.toPx() * (if (i == 1) tw else 1.4f - tw), c, filled = true)
        }
        // pencil
        rotate(-35f, pivot = Offset(w * 0.78f, h * 0.84f)) {
            drawRoundRect(Vivid[5], Offset(w * 0.62f, h * 0.82f), Size(w * 0.3f, h * 0.07f), CornerRadius(4f))
            drawRect(Vivid[3], Offset(w * 0.9f, h * 0.82f), Size(w * 0.04f, h * 0.07f))
        }
    }
}

/** Trophy with bursting confetti, for results. */
@Composable
fun TrophyArt(size: Dp = 90.dp, modifier: Modifier = Modifier) {
    if (Compact.on) return // decorative art is skipped on small screens
    val pA = loopFloat(0f, 1f, 2200, linear = true, still = 0.5f)
    val bobA = loopFloat(-1f, 1f, 1400, reverse = true, still = 0f)
    Canvas(modifier.size(size)) {
        val p = pA.value; val bob = bobA.value
        val w = this.size.width; val h = this.size.height
        val c = Offset(w / 2, h * 0.45f + bob * 3f)
        for (i in 0 until 14) {
            val a = i * 2 * PI / 14
            val d = w * (0.15f + 0.35f * ((p + i * 0.07f) % 1f))
            val o = Offset(c.x + d * cos(a).toFloat(), c.y + d * sin(a).toFloat())
            drawCircle(Vivid[i % Vivid.size].copy(alpha = 1f - ((p + i * 0.07f) % 1f)), radius = 3.5f + (i % 3), center = o)
        }
        val gold = Brush.verticalGradient(listOf(Color(0xFFFFE082), Color(0xFFF2A900)))
        val cup = Path().apply { moveTo(c.x - w * 0.2f, c.y - h * 0.22f); lineTo(c.x + w * 0.2f, c.y - h * 0.22f); quadraticTo(c.x + w * 0.2f, c.y + h * 0.12f, c.x, c.y + h * 0.14f); quadraticTo(c.x - w * 0.2f, c.y + h * 0.12f, c.x - w * 0.2f, c.y - h * 0.22f); close() }
        drawPath(cup, gold)
        drawCircle(Color(0xFFF2A900), radius = w * 0.09f, center = Offset(c.x - w * 0.2f, c.y - h * 0.1f), style = Stroke(5f))
        drawCircle(Color(0xFFF2A900), radius = w * 0.09f, center = Offset(c.x + w * 0.2f, c.y - h * 0.1f), style = Stroke(5f))
        drawRect(Color(0xFFD48806), Offset(c.x - w * 0.04f, c.y + h * 0.13f), Size(w * 0.08f, h * 0.1f))
        drawRoundRect(Vivid[1], Offset(c.x - w * 0.16f, c.y + h * 0.22f), Size(w * 0.32f, h * 0.08f), CornerRadius(6f))
        star8(Offset(c.x, c.y - h * 0.06f), w * 0.07f, Color.White.copy(alpha = 0.9f), filled = true)
    }
}

/** Rainbow bar under headers. Perf (v2.4): static (it used to slide endlessly on every screen). */
@Composable
fun RainbowLine(modifier: Modifier = Modifier) {
    val colors = Vivid
    androidx.compose.foundation.layout.Spacer(
        modifier.drawWithCache {
            val w = size.width
            val brush = Brush.linearGradient(colors + colors.first(), start = Offset(-w * 0.5f, 0f), end = Offset(w * 0.5f, 0f), tileMode = androidx.compose.ui.graphics.TileMode.Repeated)
            onDrawBehind { drawRect(brush) }
        },
    )
}

/**
 * Illustrated empty state: a glowing blob with orbiting girih stars around an icon,
 * a title and a hint line. Used wherever a list has nothing to show yet.
 */
@Composable
fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    hint: String = "",
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    if (Compact.on) {
        // Small screens: icon + text only (no 112dp decorative canvas).
        androidx.compose.foundation.layout.Row(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            androidx.compose.material3.Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                androidx.compose.material3.Text(title.fa(), style = MaterialTheme.typography.titleSmall)
                if (hint.isNotBlank()) androidx.compose.material3.Text(hint.fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    val rotA = loopFloat(0f, 360f, 16000, linear = true, still = 20f)
    val bobA = loopFloat(-1f, 1f, 2200, reverse = true, still = 0f)
    // The looping values are read only in the draw / layer phase: reading them here recomposed the whole
    // empty state (texts included) on every animation frame.
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        androidx.compose.foundation.layout.Box(Modifier.size(112.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                val rot = rotA.value; val bob = bobA.value
                val w = size.width; val c = Offset(w / 2, w / 2 + bob * 3.dp.toPx())
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.06f), Color.Transparent), center = c, radius = w / 2), radius = w / 2, center = c)
                drawCircle(color.copy(alpha = 0.35f), radius = w * 0.30f, center = c, style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 8f))))
                for (i in 0 until 4) {
                    val a = (rot + i * 90f) * PI.toFloat() / 180f
                    val r = w * (0.40f + 0.04f * (i % 2))
                    val o = Offset(c.x + r * cos(a), c.y + r * sin(a))
                    star8(o, (5 + 2 * (i % 2)).dp.toPx(), Vivid[(i * 2 + 1) % Vivid.size], filled = i % 2 == 0, stroke = 1.5.dp.toPx())
                }
            }
            androidx.compose.foundation.layout.Box(
                Modifier.graphicsLayer { translationY = bobA.value * 3.dp.toPx() }.size(54.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
                    .background(ir.moalem28.app.ui.components.compactBrush(Brush.linearGradient(listOf(color, lerpColor(color, Color.White, 0.35f))), color)).shimmer(),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) { androidx.compose.material3.Icon(icon, null, tint = ir.moalem28.app.ui.theme.readableOn(color), modifier = Modifier.size(30.dp)) }
        }
        androidx.compose.material3.Text(title.fa(), style = MaterialTheme.typography.titleSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 6.dp, start = 12.dp, end = 12.dp))
        if (hint.isNotBlank()) androidx.compose.material3.Text(hint.fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp))
    }
}


/**
 * A decorative looping value. Perf (v2.4): loops are no longer endless. An endless loop keeps the screen
 * producing frames forever (main thread + GPU busy at 60/120 fps even while the user just reads), which made
 * every other interaction janky. The value now plays a few cycles (≈6 s at most), then settles on [still] and
 * stops requesting frames. Very slow loops (> 8 s per cycle) and «کاهش حرکت» are drawn still from the start.
 */
@Composable
fun loopFloat(from: Float, to: Float, ms: Int, reverse: Boolean = false, linear: Boolean = false, still: Float = from): androidx.compose.runtime.State<Float> {
    val a = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (Motion.reduce || ms > 8000) still else from) }
    androidx.compose.runtime.LaunchedEffect(Motion.reduce) {
        if (Motion.reduce || ms > 8000) { a.snapTo(still); return@LaunchedEffect }
        val easing = if (linear) LinearEasing else FastOutSlowInEasing
        val cycles = (6000 / ms).coerceIn(1, 4)
        repeat(cycles) {
            if (reverse) { a.animateTo(to, tween(ms, easing = easing)); a.animateTo(from, tween(ms, easing = easing)) }
            else { a.snapTo(from); a.animateTo(to, tween(ms, easing = easing)) }
        }
        a.animateTo(still, tween(400, easing = FastOutSlowInEasing))
    }
    return a.asState()
}

// ---------------------------------------------------------------- app mark

private object MarkPaths {
    // Same geometry as res/drawable/ic_launcher_foreground.xml (108×108 viewport), generated by icon/gen.py.
    val left = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M52.6,51.5 C47.4,47.4 41.2,45.9 35.4,46.7 Q33.2,47.1 33.2,49.3 L33.2,69.8 Q33.2,72 35.4,71.7 C41.2,71.1 47.4,72.3 52.6,76 Z").toPath()
    val right = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M55.4,51.5 C60.6,47.4 66.8,45.9 72.6,46.7 Q74.8,47.1 74.8,49.3 L74.8,69.8 Q74.8,72 72.6,71.7 C66.8,71.1 60.6,72.3 55.4,76 Z").toPath()
    val digits = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M47.4,30.2 Q48.3,33.4 50.3,32.8 Q51.7,32.3 52.2,30.0 M47.4,30.2 Q48.7,35.8 47.8,40.4 M55.8,40.4 Q57.5,33.9 58.8,30.0 Q60.1,33.9 61.8,40.4").toPath()
}

/** The app's mark (open book + «۲۸»), matching the launcher icon; colours follow the in-app theme. */
@androidx.compose.runtime.Composable
fun AppMark(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier.size(96.dp), tile: Boolean = true) {
    val dark = androidx.compose.material3.MaterialTheme.colorScheme.isDark
    val bg = if (dark) androidx.compose.ui.graphics.Color(0xFF0E1B1A) else androidx.compose.ui.graphics.Color(0xFFF6F2E9)
    val l = if (dark) androidx.compose.ui.graphics.Color(0xFF8FE3D6) else androidx.compose.ui.graphics.Color(0xFF0F5F58)
    val r = if (dark) androidx.compose.ui.graphics.Color(0xFF4FC2B3) else androidx.compose.ui.graphics.Color(0xFF1F8A7E)
    val g = if (dark) androidx.compose.ui.graphics.Color(0xFFF2C14E) else androidx.compose.ui.graphics.Color(0xFFD9951C)
    androidx.compose.foundation.Canvas(modifier) {
        val s = size.minDimension / 72f // crop the 108 viewport to its central 72 units (the mark + padding)
        if (tile) drawRoundRect(bg, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.28f))
        withTransform({ translate(size.width / 2f - 54f * s, size.height / 2f - 54f * s); scale(s, s, androidx.compose.ui.geometry.Offset.Zero) }) {
            drawPath(MarkPaths.left, l)
            drawPath(MarkPaths.right, r)
            drawPath(MarkPaths.digits, g, style = androidx.compose.ui.graphics.drawscope.Stroke(2.6f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

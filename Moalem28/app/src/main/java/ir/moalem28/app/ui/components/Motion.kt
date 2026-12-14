package ir.moalem28.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.moalem28.app.data.SubjectShare

/**
 * App-wide motion switch. [reduce] mirrors the «کاهش حرکت» setting: decorative loops stop,
 * transitions become short fades, and entrance/stagger effects are skipped.
 */
object Motion {
    var reduce: Boolean by mutableStateOf(false)

    /** Duration helper: [ms] normally, a short fade (or 0) when motion is reduced. */
    fun ms(ms: Int, reduced: Int = 0): Int = if (reduce) reduced else ms

    fun <T> tw(ms: Int, easing: androidx.compose.animation.core.Easing = FastOutSlowInEasing): AnimationSpec<T> =
        if (reduce) snap() else tween(ms, easing = easing)

    fun <T> bouncy(): AnimationSpec<T> =
        if (reduce) snap() else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
}

/** Ordinal of the current item inside a screen list/grid, and when the screen was first shown. */
data class StaggerInfo(val index: Int, val screenStart: Long)

val LocalStagger = compositionLocalOf { StaggerInfo(0, 0L) }

/** Provides a stagger index for children (grid cells, rows built in a loop). */
@Composable
fun StaggerIndex(index: Int, content: @Composable () -> Unit) {
    val cur = LocalStagger.current
    CompositionLocalProvider(LocalStagger provides cur.copy(index = cur.index + index)) { content() }
}

/**
 * Entrance: fade + rise + slight scale. During the first ~600 ms of a screen the delay grows with
 * the item's ordinal (staggered cascade); items that scroll in later appear quickly with no delay.
 */
fun Modifier.staggerIn(extraDelayMs: Int = 0): Modifier = composed {
    if (Motion.reduce) return@composed this
    val info = LocalStagger.current
    // Perf (v2.4): decided once per item. Items that scroll in later (the vast majority) get no Animatable,
    // no coroutine and no graphics layer at all; before, every item that scrolled in launched an effect.
    val fresh = remember { info.screenStart != 0L && System.currentTimeMillis() - info.screenStart < 600 }
    if (!fresh) return@composed this
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (a.value < 1f) {
            val delay = info.index.coerceAtMost(10) * 45 + extraDelayMs
            if (delay > 0) kotlinx.coroutines.delay(delay.toLong())
            a.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
    }
    graphicsLayer {
        val v = a.value
        alpha = v
        translationY = (1f - v) * 18.dp.toPx()
        val s = 0.96f + 0.04f * v
        scaleX = s; scaleY = s
    }
}

/** Counts up from 0 (first show) or from the previous value to [value]. */
@Composable
fun animatedInt(value: Int, durationMs: Int = 1100): Int {
    val anim = remember { Animatable(if (Motion.reduce) value.toFloat() else 0f) }
    LaunchedEffect(value) {
        if (Motion.reduce) anim.snapTo(value.toFloat())
        else anim.animateTo(value.toFloat(), tween(durationMs, easing = FastOutSlowInEasing))
    }
    return anim.value.toInt()
}

/** Soft pulse (scale): a few beats, then it rests (perf v2.4: no endless frame loop); static when motion is reduced. */
fun Modifier.pulse(enabled: Boolean = true, amount: Float = 0.05f, periodMs: Int = 1400): Modifier = composed {
    if (!enabled || Motion.reduce) return@composed this
    val s = loopFloat(1f, 1f + amount, periodMs, reverse = true, still = 1f)
    graphicsLayer { scaleX = s.value; scaleY = s.value }
}

/** Shimmer sweep for loading / placeholder surfaces (a few sweeps, then it rests: perf v2.4). */
fun Modifier.shimmer(color: Color = Color.White, enabled: Boolean = true): Modifier = composed {
    if (!enabled || Motion.reduce) return@composed this
    val xs = loopFloat(-1f, 2f, 1600, linear = true, still = -1f)
    drawWithContent {
        drawContent()
        val x = xs.value
        if (x <= -1f) return@drawWithContent
        val w = size.width
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, color.copy(alpha = 0.28f), Color.Transparent),
                start = Offset(w * x - w * 0.4f, 0f), end = Offset(w * x + w * 0.4f, size.height),
            ),
            blendMode = BlendMode.SrcAtop,
        )
    }
}

/** Grey shimmering placeholder block. */
@Composable
fun ShimmerBlock(modifier: Modifier = Modifier, height: Dp = 18.dp) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(8.dp)).background(cs.onSurface.copy(alpha = 0.08f)).shimmer())
}

/** Content size changes animate (expand / collapse), unless motion is reduced. */
fun Modifier.smoothSize(): Modifier = composed {
    if (Motion.reduce) this else animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
}

/**
 * Segmented tabs with a sliding, springy indicator (RTL-aware: Modifier.offset follows layout direction).
 */
@Composable
fun SlidingTabs(
    labels: List<String>,
    icons: List<ImageVector?>,
    selected: Int,
    color: Color,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    if (labels.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    if (Compact.on) {
        // Small screens: a flat 34dp segmented row, text only, focus ring for the D-pad.
        val sh = RoundedCornerShape(8.dp)
        Row(modifier.fillMaxWidth().height(34.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.5f)).border(1.dp, cs.outline, sh).padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            labels.forEachIndexed { i, l ->
                val sel = i == selected
                Box(
                    Modifier.weight(1f).fillMaxHeight().focusRing(sh).clip(sh).background(if (sel) color else Color.Transparent).clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { Text(l.fa(), color = if (sel) ir.moalem28.app.ui.theme.readableOn(color) else cs.onSurface, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
            }
        }
        return
    }
    BoxWithConstraints(
        modifier.fillMaxWidth().height(44.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.7f)).clip(shape).background(color.copy(alpha = 0.10f)).border(1.dp, color.copy(alpha = 0.25f), shape).padding(4.dp),
    ) {
        val w = maxWidth / labels.size
        val x by animateDpAsState(w * selected.coerceIn(0, labels.size - 1), if (Motion.reduce) snap() else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow), label = "tabx")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().clip(shape)
                .background(ir.moalem28.app.ui.components.compactBrush(Brush.horizontalGradient(listOf(color, lerpColor(color, Color.White, 0.22f))), color)),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            labels.forEachIndexed { i, l ->
                val sel = i == selected
                val fg = if (sel) ir.moalem28.app.ui.theme.readableOn(color) else cs.onSurface
                val sc by animateFloatAsState(if (sel) 1.06f else 1f, Motion.bouncy(), label = "tabs")
                Row(
                    Modifier.weight(1f).fillMaxHeight().clip(shape).clickable { onSelect(i) }.graphicsLayer { scaleX = sc; scaleY = sc },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    icons.getOrNull(i)?.let { Icon(it, null, Modifier.size(18.dp), tint = fg); Spacer(Modifier.width(4.dp)) }
                    Text(l.fa(), color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = if (sel) FontWeight.Black else FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Badge showing how widely a subject is shared («مشترک در همه آزمون‌ها» / «مشترک در N رشته»). */
@Composable
fun ShareBadge(share: SubjectShare, modifier: Modifier = Modifier, big: Boolean = false, onClick: (() -> Unit)? = null) {
    if (share.label.isBlank()) return
    val all = share.isAll
    // Same family as the theme: «همه» on the primary container, «N رشته» on the secondary container.
    val cs = MaterialTheme.colorScheme
    val bg = if (all) cs.primaryContainer else cs.secondaryContainer
    val fg = if (all) cs.onPrimaryContainer else cs.onSecondaryContainer
    val shape = CircleShape
    Row(
        modifier.clip(shape)
            .background(bg)
            .border(1.dp, (if (all) cs.primary else cs.secondary).copy(alpha = 0.35f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .then(if (all && big) Modifier.shimmer() else Modifier)
            .padding(horizontal = if (big) 12.dp else 8.dp, vertical = if (big) 5.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (all) Icons.Rounded.Public else Icons.Rounded.Groups, null, tint = fg, modifier = Modifier.size(if (big) 16.dp else 13.dp))
        Spacer(Modifier.width(4.dp))
        Text(share.label.fa(), color = fg, style = if (big) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, maxLines = 1)
    }
}

/**
 * Header gradient position. Perf (v2.4): fixed. The 9 s endless drift redrew the header of every screen on every
 * frame (the lesson reader keeps its header on screen the whole time).
 */
private val StillHeaderShift = androidx.compose.runtime.mutableFloatStateOf(0.5f)

@Composable
fun animatedHeaderShift(): androidx.compose.runtime.State<Float> = StillHeaderShift

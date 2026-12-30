package ir.moalem28.app.ui.components

import ir.moalem28.app.ui.theme.isDark
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.CastForEducation
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PsychologyAlt
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.EmojiFlags
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import ir.moalem28.app.ui.theme.readableOn

/** Persian digits */
/** App-wide digit style: "fa" Persian ۱۲۳, "ar" Arabic-Indic ١٢٣, "en" Latin 123. Set from settings. */
object NumStyle { var mode: String by androidx.compose.runtime.mutableStateOf("fa") }

fun digitFor(c: Char, mode: String = NumStyle.mode): Char {
    val v = when (c) { in '0'..'9' -> c - '0'; in '۰'..'۹' -> c - '۰'; in '٠'..'٩' -> c - '٠'; else -> return c }
    return when (mode) { "en" -> '0' + v; "ar" -> '٠' + v; else -> '۰' + v }
}

fun String.fa(): String = buildString { for (c in this@fa) append(digitFor(c)) }

/** Shows typed digits in the chosen style without changing what is stored. */
object DigitsTransformation : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: AnnotatedString) = androidx.compose.ui.text.input.TransformedText(
        AnnotatedString(text.text.fa()), androidx.compose.ui.text.input.OffsetMapping.Identity,
    )
}
fun Int.fa(): String = toString().fa()

fun iconFor(name: String): ImageVector = when (name) {
    "general" -> AppIcons.subject("g_info")
    "shared" -> AppIcons.Qabul
    "special" -> AppIcons.NavLessons
    "psych" -> AppIcons.subject("s_edpsy")
    "heart" -> AppIcons.subject("t_care")
    else -> AppIcons.Books
}


/** Content never grows wider than this on tablets / landscape; it is centred instead. */
val MaxContentWidth: Dp = 720.dp

/** Full width, but centred and capped at [MaxContentWidth]. */
fun Modifier.contentWidth(max: Dp = MaxContentWidth): Modifier =
    this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/** Wraps every item of a lazy list so it is centred and width-capped on wide screens. */
@OptIn(ExperimentalFoundationApi::class)
internal class CenteredListScope(private val inner: LazyListScope, private val start: Long = 0L, val availWidth: Dp = Dp.Unspecified) : LazyListScope {
    private var counter = 0
    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        val idx = counter++
        val t0 = start
        val max = if (contentType == WideRow) MaxGridWidth else MaxContentWidth
        inner.item(key, contentType) {
            androidx.compose.runtime.CompositionLocalProvider(LocalStagger provides StaggerInfo(idx, t0)) {
                Box(Modifier.contentWidth(max)) { Column { content() } }
            }
        }
    }
    override fun items(
        count: Int,
        key: ((index: Int) -> Any)?,
        contentType: (index: Int) -> Any?,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    ) {
        val base = counter; counter += count.coerceAtMost(12)
        val t0 = start
        inner.items(count, key, contentType) { i ->
            val max = if (contentType(i) == WideRow) MaxGridWidth else MaxContentWidth
            androidx.compose.runtime.CompositionLocalProvider(LocalStagger provides StaggerInfo(base + i, t0)) {
                Box(Modifier.contentWidth(max)) { Column { itemContent(i) } }
            }
        }
    }
    override fun stickyHeader(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        inner.stickyHeader(key, contentType) { Box(Modifier.contentWidth()) { Column { content() } } }
    }
}

/** Content type marking a lazy row of grid cards: it may grow to [MaxGridWidth] instead of [MaxContentWidth]. */
object WideRow

/** Card grids on tablets / landscape may be this wide (3 columns of ~360dp). */
val MaxGridWidth: Dp = 1200.dp

/** Columns for card grids: 1 on phones, 2 from 600dp, 3 from 900dp (and fewer when the font is very large). */
@Composable
fun gridColumns(): Int {
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val fs = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)
    val w = cfg.screenWidthDp / fs
    return when { w >= 900 -> 3; w >= 600 -> 2; else -> 1 }
}

/**
 * Lazy card grid: one card per row on phones, [columns] side by side on wide screens (rows are keyed by
 * their first card, so switching orientation keeps state sensible).
 */
fun <T> LazyListScope.cardGrid(list: List<T>, columns: Int, key: ((T) -> Any)? = null, cell: @Composable (T) -> Unit) {
    if (columns <= 1) {
        items(list.size, key = key?.let { k -> { i: Int -> k(list[i]) } }) { i -> cell(list[i]) }
        return
    }
    val rows = list.chunked(columns)
    items(rows.size, key = key?.let { k -> { i: Int -> "row$columns:" + k(rows[i][0]).toString() } }, contentType = { WideRow }) { i ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.Top) {
            rows[i].forEach { t -> Box(Modifier.weight(1f)) { Column { cell(t) } } }
            repeat(columns - rows[i].size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/**
 * Lazy version of [AdaptiveGrid] for long lists inside a [ScreenList] body: every row of cells is its own
 * lazy item (rows off screen are never composed), with exactly the same look as an [AdaptiveGrid] given
 * `Modifier.padding(horizontal = [hPad], vertical = [vPad])` — same column rule, spacing and equal-height rows.
 * The column count comes from the list width ScreenList measured (items are capped at [MaxContentWidth]).
 */
fun LazyListScope.adaptiveGridItems(
    count: Int,
    minCell: Dp,
    keyPrefix: String,
    hPad: Dp = 0.dp,
    vPad: Dp = 0.dp,
    spacing: Dp = 8.dp,
    maxColumns: Int = 8,
    cell: @Composable (index: Int) -> Unit,
) {
    if (count <= 0) return
    val listW = (this as? CenteredListScope)?.availWidth?.takeIf { it != Dp.Unspecified } ?: 360.dp
    val inner = minOf(listW, MaxContentWidth) - hPad * 2
    val cols = ((inner + spacing) / (minCell + spacing)).toInt().coerceIn(1, maxColumns.coerceAtLeast(1))
    val rows = (count + cols - 1) / cols
    // contentType: every grid row of this column count is laid out alike, so the lazy list can reuse a row that
    // scrolled off for the next one (also across domains) instead of building it from scratch.
    val rowType = GridRowType(cols)
    items(rows, key = { r -> "${keyPrefix}_${cols}_$r" }, contentType = { rowType }) { r ->
        val first = r * cols
        val last = minOf(first + cols, count)
        Row(
            Modifier.fillMaxWidth()
                .padding(start = hPad, end = hPad, top = if (r == 0) vPad else spacing, bottom = if (r == rows - 1) vPad else 0.dp)
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            for (i in first until last) Box(Modifier.weight(1f).fillMaxHeight()) { StaggerIndex(i - first) { cell(i) } }
            repeat(cols - (last - first)) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Lazy content type of an [adaptiveGridItems] row with [cols] cells. */
private data class GridRowType(val cols: Int)

/** Runs [block] with every item centred and capped at [MaxContentWidth]. */
fun LazyListScope.centered(block: LazyListScope.() -> Unit) = CenteredListScope(this).block()

@Composable
fun HeroHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null,
    /** Title lines in small-screen mode (a header with tabs below it keeps the title to one line). */
    compactTitleLines: Int = 2,
    /** Subject screens (v2.5): the subject's icon, drawn as a big faint watermark, and its gradient partner colour. */
    icon: ImageVector? = null,
    tint2: Color? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    if (Compact.on) { CompactHeader(title, subtitle, modifier, onBack, tint, trailing, content, compactTitleLines, icon); return }
    val dark = cs.background.luminance() < 0.5f
    val second = tint2 ?: cs.secondary
    // Perf (v2.5.2): colour stops and the rule brush are kept across recompositions (the lesson header recomposes on
    // every page turn), so the header's drawWithCache is not rebuilt each time.
    val withIcon = icon != null
    val grad = remember(withIcon, tint, second, dark, cs.secondary, cs.tertiary, cs.background) {
        if (withIcon) listOf(tint.copy(alpha = if (dark) 0.40f else 0.30f), second.copy(alpha = if (dark) 0.22f else 0.15f), cs.background)
        else listOf(tint.copy(alpha = if (dark) 0.34f else 0.26f), cs.secondary.copy(alpha = if (dark) 0.18f else 0.12f), cs.tertiary.copy(alpha = 0.06f), cs.background)
    }
    val bottomGrad = remember(withIcon, tint, second, cs.secondary, cs.tertiary) {
        if (withIcon) Brush.horizontalGradient(listOf(tint, second, tint)) else Brush.horizontalGradient(listOf(tint, cs.secondary, cs.tertiary))
    }
    Column(
        modifier.fillMaxWidth()
            .drawWithCache {
                // Diagonal gradient, built once per size/colours (perf v2.4: was an endless drift, redrawn every frame).
                val f = 0.5f
                val w = size.width; val h = size.height
                val brush = Brush.linearGradient(grad, start = Offset(w * (0.7f + 0.6f * f), -h * 0.2f), end = Offset(w * (0.1f - 0.3f * f), h * 1.4f))
                onDrawBehind { drawRect(brush) }
            },
    ) {
        Box {
            if (icon != null) SubjectWatermark(icon, tint, Modifier.matchParentSize()) else AnimatedBackdrop(Modifier.matchParentSize())
            Column(
                Modifier.contentWidth().statusBarsPadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت", tint = cs.onBackground) }
                        Spacer(Modifier.width(2.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = if (onBack == null) 6.dp else 0.dp)) {
                        Text(title.fa(), color = cs.onBackground, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (subtitle.isNotBlank()) Text(subtitle.fa(), color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    if (trailing != null) { Spacer(Modifier.width(10.dp)); trailing() }
                }
                content()
            }
        }
        Box(Modifier.fillMaxWidth().height(4.dp).background(bottomGrad))
        if (icon == null) RainbowLine(Modifier.fillMaxWidth().height(2.dp))
    }
}

/**
 * Header decoration of a subject screen: the subject icon, very large, rotated and faint, on the side away from the
 * title, inside two thin concentric rings. Static (drawn once per size).
 */
@Composable
private fun SubjectWatermark(icon: ImageVector, tint: Color, modifier: Modifier) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(modifier) {
        val ring = tint.copy(alpha = if (dark) 0.22f else 0.16f)
        Spacer(
            Modifier.matchParentSize().drawWithCache {
                val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                val c = Offset(if (rtl) size.width * 0.12f else size.width * 0.88f, size.height * 0.78f)
                val r = 70.dp.toPx()
                val st = 1.5.dp.toPx()
                onDrawBehind {
                    drawCircle(ring, radius = r, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(st))
                    drawCircle(ring, radius = r * 1.45f, center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(st))
                    drawCircle(ring.copy(alpha = ring.alpha * 0.6f), radius = 5.dp.toPx(), center = Offset(c.x + (if (rtl) 1 else -1) * r * 1.45f * 0.7f, c.y + r * 1.45f * 0.7f))
                }
            },
        )
        Icon(
            icon, null, tint = tint.copy(alpha = if (dark) 0.16f else 0.12f),
            modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-10).dp, y = 18.dp).size(112.dp).graphicsLayer { rotationZ = -14f },
        )
    }
}


/**
 * Small-screen header: one plain bar (no gradient, stars or rainbow), a small back button, a 1–2 line title,
 * a one-line subtitle and a thin accent rule. Saves ~60% of the hero's height on a 320px-tall screen.
 */
@Composable
private fun CompactHeader(
    title: String, subtitle: String, modifier: Modifier, onBack: (() -> Unit)?, tint: Color,
    trailing: (@Composable () -> Unit)?, content: @Composable ColumnScope.() -> Unit, titleLines: Int = 2,
    icon: ImageVector? = null,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().background(cs.surfaceContainer)) {
        Column(
            Modifier.fillMaxWidth().statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 6.dp, vertical = 3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    val src = remember { MutableInteractionSource() }
                    Box(
                        Modifier.size(36.dp).focusRing(src, CircleShape).clip(CircleShape)
                            .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت", tint = cs.onBackground, modifier = Modifier.size(22.dp)) }
                    Spacer(Modifier.width(2.dp))
                }
                // Subject screens: the subject icon in its colour (no gradient, no watermark on small screens).
                if (icon != null) { Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(4.dp)) }
                Column(Modifier.weight(1f).padding(start = if (onBack == null) 4.dp else 0.dp)) {
                    Text(title.fa(), color = cs.onBackground, style = MaterialTheme.typography.titleMedium, maxLines = titleLines, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (subtitle.isNotBlank()) Text(subtitle.fa(), color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                if (trailing != null) { Spacer(Modifier.width(6.dp)); trailing() }
            }
            content()
        }
        Box(Modifier.fillMaxWidth().height(if (icon != null) 3.dp else 2.dp).background(tint))
    }
}

fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)

/**
 * Standard scrolling screen: a hero header, then [body]. Items are centred and capped at
 * [MaxContentWidth]; horizontal safe-area, navigation-bar and keyboard insets are respected.
 */
@Composable
fun ScreenList(
    title: String,
    subtitle: String,
    onBack: (() -> Unit)? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null,
    /** Subject screens: the subject icon (header watermark) and the gradient partner of [tint]. */
    icon: ImageVector? = null,
    tint2: Color? = null,
    header: @Composable ColumnScope.() -> Unit = {},
    body: LazyListScope.() -> Unit,
) {
    val start = remember { System.currentTimeMillis() }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    if (Compact.on) RegisterKeyScroll(listState)
    // BoxWithConstraints (draws exactly like a Box): the list width lets adaptiveGridItems pick its columns.
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val listW = maxWidth
        LazyColumn(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            state = listState,
            contentPadding = PaddingValues(bottom = if (Compact.on) 8.dp else 28.dp),
        ) {
            item(key = "__hero") { HeroHeader(title, subtitle, onBack = onBack, tint = tint, trailing = trailing, icon = icon, tint2 = tint2, content = header) }
            val centred = CenteredListScope(this, start, listW)
            centred.item(key = "__gap") { Spacer(Modifier.height(if (Compact.on) 3.dp else 8.dp)) }
            centred.body()
            item(key = "__insets") {
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets.ime)))
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopCenter))
    }
}

/** Solid strip in the background colour behind the status bar, so scrolled content never sits under the clock. */
@Composable
fun StatusBarScrim(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(MaterialTheme.colorScheme.background),
    )
}

/** Scale-down-on-press feedback used by cards, tiles and chips. */
@Composable
fun Modifier.pressable(onClick: (() -> Unit)?, scaleTo: Float = 0.965f): Modifier {
    if (onClick == null) return this
    val src = remember { MutableInteractionSource() }
    if (Compact.on) {
        // Small screens: no scale animation (no graphics layer), and a clear D-pad focus ring.
        return this.focusRing(src).clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), onClick = onClick)
    }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && !Motion.reduce) scaleTo else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "press")
    return this.graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), onClick = onClick)
}

/** One-shot fade + rise when the element first appears (staggered by list position). */
@Composable
fun Modifier.entryAnim(delayMs: Int = 0): Modifier = this.staggerIn(delayMs)

@Composable
fun FancyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    if (Compact.on) {
        // Small screens: a plain bordered row-card, thin accent edge, tight padding, focus ring when selected by D-pad.
        val shape = RoundedCornerShape(10.dp)
        val src = remember { MutableInteractionSource() }
        Column(
            modifier
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.focusRing(src, shape) else Modifier)
                .clip(shape)
                .background(cs.surfaceContainerLow)
                .drawWithCache {
                    val w = 3.dp.toPx()
                    val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - w else 0f
                    onDrawBehind { drawRect(accent, topLeft = Offset(x, 0f), size = Size(w, size.height)) }
                }
                .border(1.dp, cs.outline.copy(alpha = 0.6f), shape)
                .then(if (onClick != null) Modifier.clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), onClick = onClick) else Modifier)
                .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            content = content,
        )
        return
    }
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .staggerIn()
            .fillMaxWidth()
            .pressable(onClick)
            // v2.6: a soft accent-tinted lift (light theme only; on dark surfaces a shadow reads as dirt).
            .then(if (cs.isDark) Modifier else Modifier.shadow(3.dp, shape, ambientColor = accent.copy(alpha = 0.30f), spotColor = accent.copy(alpha = 0.30f)))
            .clip(shape)
            .background(cs.surfaceContainerLow)
            // Perf (v2.4): wash + accent bar are built once per size/colour (drawWithCache) instead of allocating
            // two gradient brushes on every draw of every card.
            .drawWithCache {
                val wash = Brush.linearGradient(listOf(accent.copy(alpha = 0.13f), accent.copy(alpha = 0.03f), Color.Transparent), start = Offset(size.width, 0f), end = Offset(0f, size.height))
                val w = 5.dp.toPx()
                val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - w else 0f
                val bar = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.35f)))
                val barSize = Size(w, size.height)
                onDrawBehind {
                    drawRect(wash)
                    drawRect(bar, topLeft = Offset(x, 0f), size = barSize)
                }
            }
            .border(1.dp, accent.copy(alpha = 0.22f), shape)
            .padding(16.dp),
        content = content,
    )
}

@Composable
fun Pill(text: String, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    // Tinted container + readable on-container text (≥4.5:1) derived from [color].
    val bg = ir.moalem28.app.ui.theme.containerOf(color)
    val fg = ir.moalem28.app.ui.theme.onContainerOf(color)
    Box(
        modifier.clip(CircleShape).background(bg).border(1.dp, color.copy(alpha = 0.35f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
    ) { Text(text.fa(), color = fg, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
}

@Composable
fun IconBadge(icon: ImageVector, color: Color = MaterialTheme.colorScheme.primary, size: Dp = 40.dp) {
    val bg = ir.moalem28.app.ui.theme.containerOf(color)
    val fg = ir.moalem28.app.ui.theme.onContainerOf(color)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(bg).border(1.dp, color.copy(alpha = 0.28f), RoundedCornerShape(size * 0.32f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(size * 0.54f)) }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier.size(108.dp),
    stroke: Dp = 11.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = color.copy(alpha = 0.14f),
    durationMs: Int = 1300,
    linear: Boolean = false,
    center: @Composable () -> Unit = {},
) {
    val anim by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        if (Motion.reduce) tween(0) else tween(durationMs, easing = if (linear) LinearEasing else FastOutSlowInEasing), label = "ring",
    )
    val c2 = MaterialTheme.colorScheme.secondary
    Box(modifier, contentAlignment = Alignment.Center) {
        // Perf (v2.5.2): brush, stroke and geometry built once per size/colours; only the sweep angle is read per draw.
        Box(Modifier.fillMaxSize().drawWithCache {
            val s = stroke.toPx()
            val tl = Offset(s / 2, s / 2)
            val sz = Size(size.width - s, size.height - s)
            val st = Stroke(s, cap = StrokeCap.Round)
            val brush = compactBrush(Brush.sweepGradient(listOf(color, c2, color)), color)
            onDrawBehind {
                drawArc(track, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = tl, size = sz, style = st)
                rotate(-90f) {
                    drawArc(brush, startAngle = 0f, sweepAngle = 360f * anim, useCenter = false, topLeft = tl, size = sz, style = st)
                }
            }
        })
        center()
    }
}

/** Animated, gradient progress bar (fills from the reading start side). */
@Composable
fun SmoothBar(progress: Float, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier, height: Dp = 9.dp) {
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), if (Motion.reduce) tween(0) else tween(900, easing = FastOutSlowInEasing), label = "bar")
    // Perf (v2.5.2): track colour, gradient stops and corner radius are built once per size/colour (drawWithCache);
    // the fill brush depends on the animated width, so it is only rebuilt while the bar animates (the cache block
    // reads [anim], which invalidates the cache instead of the whole tile).
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).drawWithCache {
        val track = color.copy(alpha = 0.16f)
        val w = size.width * anim
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        val x = if (rtl) size.width - w else 0f
        val end = lerpColor(color, Color.White, 0.35f)
        val fill = if (w > 0f) compactBrush(Brush.horizontalGradient(if (rtl) listOf(end, color) else listOf(color, end), startX = x, endX = x + w), color) else null
        val corner = androidx.compose.ui.geometry.CornerRadius(size.height / 2, size.height / 2)
        val fillSize = Size(w, size.height)
        onDrawBehind {
            drawRect(track)
            if (fill != null) drawRoundRect(fill, topLeft = Offset(x, 0f), size = fillSize, cornerRadius = corner)
        }
    })
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    if (Compact.on) {
        Text(text.fa(), modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 2.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
        return
    }
    Row(modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 14.dp, height = 6.dp).clip(CircleShape).background(ir.moalem28.app.ui.components.compactBrush(Brush.horizontalGradient(listOf(color, MaterialTheme.colorScheme.secondary)), color)))
        Spacer(Modifier.width(8.dp))
        Text(text.fa(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Bullet(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.padding(top = 9.dp).size(7.dp).clip(CircleShape).background(color))
        Text(text.fa(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}

/**
 * A past-exam picture from assets/past_img. Decoded off the main thread (was decoded during
 * composition); when the file is missing or broken, [fallback] is shown instead of nothing.
 */
@Composable
fun AssetImage(
    path: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = "تصویر سؤال",
    fallback: (@Composable () -> Unit)? = null,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val maxW = androidx.compose.ui.platform.LocalConfiguration.current.let { cfg ->
        val d = ctx.resources.displayMetrics.density
        (minOf(cfg.screenWidthDp, 720) * d).toInt().coerceAtLeast(320)
    }
    // null = still loading, Result.failure = missing/broken. A decoded picture is served from memory at once.
    val state = androidx.compose.runtime.produceState<Result<androidx.compose.ui.graphics.ImageBitmap>?>(AssetImages.cached(path), path, maxW) {
        if (value?.isSuccess == true) return@produceState
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { AssetImages.load(ctx, path, maxW) } }
    }
    val img = state.value?.getOrNull()
    if (img != null) {
        androidx.compose.foundation.Image(
            bitmap = img, contentDescription = contentDescription,
            modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White),
            contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
        )
    } else if (state.value?.isFailure == true) {
        fallback?.invoke()
    } else {
        Box(modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(10.dp)).shimmer().background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)))
    }
}

/**
 * Decoded past-exam pictures. Perf (v2.4): decoded off the main thread, downsampled to the screen width
 * (inSampleSize: no oversized bitmap on small screens), and kept in a small
 * LRU cache so the answer-review list and back-and-forth paging never decode the same file twice.
 */
object AssetImages {
    private val cache = object : android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: androidx.compose.ui.graphics.ImageBitmap) = value.width * value.height * 4
    }

    fun cached(path: String): Result<androidx.compose.ui.graphics.ImageBitmap>? = cache.get(path)?.let { Result.success(it) }

    fun load(ctx: android.content.Context, path: String, maxW: Int): androidx.compose.ui.graphics.ImageBitmap {
        cache.get(path)?.let { return it }
        val am = ctx.assets
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        am.open("past_img/$path").use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxW) sample *= 2
        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = am.open("past_img/$path").use { android.graphics.BitmapFactory.decodeStream(it, null, opts) } ?: error("decode failed")
        bmp.prepareToDraw() // upload to the GPU now, on this background thread, instead of on the first frame
        val img = bmp.asImageBitmap()
        cache.put(path, img)
        return img
    }
}

@Composable
fun Collapsible(title: String, initiallyOpen: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    var open by androidx.compose.runtime.saveable.rememberSaveable(title) { androidx.compose.runtime.mutableStateOf(initiallyOpen) }
    FancyCard(onClick = { open = !open }) {
        val rot by animateFloatAsState(if (open) 180f else 0f, Motion.tw(260), label = "chev")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title.fa(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Text(if (open) "بستن" else "نمایش", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(androidx.compose.material.icons.Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.graphicsLayer { rotationZ = rot })
        }
        androidx.compose.animation.AnimatedVisibility(
            open,
            enter = if (Motion.reduce) androidx.compose.animation.fadeIn(tween(0)) else androidx.compose.animation.expandVertically(tween(280)) + androidx.compose.animation.fadeIn(tween(280)),
            exit = if (Motion.reduce) androidx.compose.animation.fadeOut(tween(0)) else androidx.compose.animation.shrinkVertically(tween(220)) + androidx.compose.animation.fadeOut(tween(160)),
        ) { Column { Spacer(Modifier.height(10.dp)); content() } }
    }
}

/** Colourful filter chip; the selected chip is filled with [color] and its text auto-contrasts. */
@Composable
fun AppChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val bg by animateColorAsState(if (selected) color else color.copy(alpha = 0.08f), tween(250), label = "chipbg")
    FilterChip(
        selected = selected, onClick = onClick, label = label,
        modifier = modifier.pressable(null),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = bg, selectedContainerColor = bg,
            labelColor = MaterialTheme.colorScheme.onSurface, selectedLabelColor = readableOn(color),
            selectedLeadingIconColor = readableOn(color),
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true, selected = selected,
            borderColor = color.copy(alpha = 0.35f), selectedBorderColor = color,
        ),
    )
}

/** Chips / buttons that wrap onto new lines instead of overflowing. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WrapRow(modifier: Modifier = Modifier, spacing: Dp = 8.dp, content: @Composable () -> Unit) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalArrangement = Arrangement.spacedBy(spacing / 2),
    ) { content() }
}

/**
 * Grid whose column count adapts to the available width (≥ [minCell] each), with
 * equal-height cells per row. Not lazy — use for small sets (tiles, palettes).
 */
@Composable
fun AdaptiveGrid(
    count: Int,
    minCell: Dp,
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    maxColumns: Int = 8,
    cell: @Composable (index: Int) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cols = ((maxWidth + spacing) / (minCell + spacing)).toInt().coerceIn(1, maxColumns.coerceAtLeast(1))
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            (0 until count).chunked(cols).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    row.forEach { i -> Box(Modifier.weight(1f).fillMaxHeight()) { StaggerIndex(i) { cell(i) } } }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** A distinctive icon for each subject (v2.6: the custom duotone set, one drawing per subject; prefix fallback). */
fun subjectIcon(id: String): ImageVector = AppIcons.subject(id)

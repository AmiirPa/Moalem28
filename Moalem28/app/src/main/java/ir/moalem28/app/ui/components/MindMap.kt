package ir.moalem28.app.ui.components

import android.content.ContentValues
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPainter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.layer.drawLayer
import ir.moalem28.app.ui.theme.Harmony
import ir.moalem28.app.data.MindNode
import ir.moalem28.app.ui.theme.isDark
import ir.moalem28.app.ui.theme.readableOn
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Branch colours for first-level nodes: the theme harmony (descendants use lighter shades of their branch). */
private val BranchColors: List<Color> get() = ir.moalem28.app.ui.theme.Harmony.colors

/** A laid-out node (coordinates relative to the root centre, in px). */
private class MapNode(
    val path: String,
    val parent: String?,
    val text: String,
    val depth: Int,
    val branch: Int,
    var side: Int, // tree: +1 extends right, -1 extends left (set after measuring, to balance the two sides)
    val layout: TextLayoutResult,
    val w: Float,
    val h: Float,
    val kids: List<MapNode>,
    val hiddenKids: Int,
) {
    var cx = 0f; var cy = 0f
    var angle = 0f // radial: direction from the centre
    var radius = 0f
    val rect: Rect get() = Rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
}

private class MapLayout(val root: MapNode, val bounds: Rect, val radial: Boolean, val iconPx: Float) {
    val nodes: List<MapNode> = ArrayList<MapNode>().also { out -> fun r(n: MapNode) { out.add(n); n.kids.forEach(::r) }; r(root) }
    val byPath: Map<String, MapNode> = nodes.associateBy { it.path }
}

/**
 * Hierarchical number of a node from its path ("0/1/2" → «۱-۲-۳»), in content order; the root ("r") has none.
 * Shared by the graphic map, the outline and the Hanofer list so a branch has the same number everywhere.
 */
fun mindNumber(path: String): String =
    if (path == "r" || path.isEmpty()) "" else path.split('/').joinToString("-") { ((it.toIntOrNull() ?: 0) + 1).fa() }

/**
 * «۱-۲. » as a prefix for an RTL label: the number is bidi-isolated (LRI…PDI) so the dot and the dashes never jump
 * to the wrong side of a Persian line. Empty for an empty number.
 */
fun numPrefix(num: String): String = if (num.isEmpty()) "" else "\u2066$num\u2069. "

/** Optional emoji for a node: given in the JSON (`e` / `emoji`), else guessed for first-level branches. */
private fun nodeEmoji(n: MindNode, depth: Int): String {
    val given = n.e.ifBlank { n.emoji }.trim()
    if (given.isNotEmpty()) return given
    if (depth != 1) return ""
    val t = n.t
    return EmojiHints.firstOrNull { (k, _) -> t.contains(k) }?.second ?: ""
}

private val EmojiHints = listOf(
    "تعریف" to "📖", "مفهوم" to "📖", "هدف" to "🎯", "اهداف" to "🎯", "اصول" to "📌", "اصل" to "📌",
    "روش" to "🛠️", "راهبرد" to "🧭", "مراحل" to "🪜", "مرحله" to "🪜", "انواع" to "🧩", "طبقه" to "🧩",
    "عوامل" to "⚙️", "ویژگی" to "✨", "نظریه" to "💡", "دیدگاه" to "💡", "قانون" to "⚖️", "ماده" to "⚖️",
    "تاریخ" to "📅", "سال" to "📅", "نکته" to "⭐", "مثال" to "🔎", "آزمون" to "📝", "ارزشیابی" to "📝",
    "سنجش" to "📏", "یادگیری" to "🧠", "حافظه" to "🧠", "رشد" to "🌱", "کودک" to "🧒", "معلم" to "🧑‍🏫",
    "مدرسه" to "🏫", "خانواده" to "👪", "قرآن" to "📗", "نماز" to "🕌", "مشاوره" to "💬", "اختلال" to "🩺",
    "فناوری" to "💻", "عدد" to "🔢", "ریاضی" to "🔢", "علوم" to "🔬", "فارسی" to "✍️", "شخصیت" to "👤",
)

// ---------------------------------------------------------------- view

/**
 * Mind map for a lesson: a graphical tree or radial map (pinch-zoom + pan, tap a bubble to fold it,
 * animated grow-in and re-layout) or an accessible outline. [accent] colours the root; first-level
 * branches each get their own vivid colour and their descendants lighter shades of it.
 */
@Composable
fun MindMapView(root: MindNode, accent: Color, modifier: Modifier = Modifier, icon: ImageVector? = null, initialView: Int = -1, showChips: Boolean = true) {
    // Small-screen mode opens the readable outline first; the graphic map is one tap away.
    // The Hanofer layer (v2.4.3) has its own list and view chips: it asks for one view and hides these chips.
    var view by rememberSaveable(initialView) { mutableIntStateOf(if (initialView >= 0) initialView else if (Compact.on) 2 else 0) } // 0 tree, 1 radial, 2 outline
    Column(modifier) {
        if (showChips) {
        val opts = if (Compact.on) listOf(Triple(2, "فهرست", null), Triple(0, "نقشه درختی", null), Triple(1, "شعاعی", null))
            else listOf(Triple(0, "درختی", Icons.Rounded.AccountTree), Triple(1, "شعاعی", Icons.Rounded.BubbleChart), Triple(2, "نمای فهرستی", Icons.Rounded.FormatListBulleted))
        WrapRow(Modifier.fillMaxWidth().padding(horizontal = if (Compact.on) 6.dp else 16.dp, vertical = if (Compact.on) 2.dp else 6.dp), spacing = if (Compact.on) 4.dp else 8.dp) {
            opts.forEach { (k, l, ic) ->
                AppChip(selected = view == k, onClick = { view = k }, color = accent,
                    label = { Row(verticalAlignment = Alignment.CenterVertically) { if (ic != null) { Icon(ic, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)) }; Text(l) } })
            }
        }
        }
        if (view == 2) MindOutline(root, accent, Modifier.weight(1f).fillMaxWidth())
        else MindCanvas(root, accent, radial = view == 1, icon = icon, modifier = Modifier.weight(1f).fillMaxWidth())
    }
}

/** Positions before/after a re-layout; drawing interpolates between them. */
private class MapMotion {
    var from: Map<String, Offset> = emptyMap()
    var to: Map<String, Offset> = emptyMap()
    var fresh: Set<String> = emptySet()
}

/** What the recorded map layer was drawn for (plain holder: reading it must not trigger recomposition). */
private class RecordKey { var key: Any? = null }

private class MapColors(val accent: Color, val surface: Color, val onSurface: Color, val dark: Boolean)

@Composable
private fun MindCanvas(root: MindNode, accent: Color, radial: Boolean, icon: ImageVector?, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.isDark
    val density = LocalDensity.current
    val ctx = LocalContext.current
    val measurer = rememberTextMeasurer()
    val typo = MaterialTheme.typography
    val painter = icon?.let { rememberVectorPainter(it) }
    var collapsed by remember(root) { mutableStateOf(setOf<String>()) }
    var zoom by remember(radial) { mutableFloatStateOf(1f) }
    var pan by remember(radial) { mutableStateOf(Offset.Zero) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var fitted by remember(root, radial) { mutableStateOf(false) }
    val colors = MapColors(accent, cs.surface, cs.onSurface, dark)
    val exportScope = androidx.compose.runtime.rememberCoroutineScope()
    val mapLayer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    val rec = remember { RecordKey() }
    var exporting by remember { mutableStateOf(false) }

    val layout = remember(root, collapsed, density, typo, radial) {
        with(density) {
            buildLayout(
                root, collapsed, radial,
                measure = { text, depth ->
                    val style = when (depth) {
                        0 -> typo.titleLarge.copy(fontWeight = FontWeight.Black)
                        1 -> typo.labelLarge.copy(fontWeight = FontWeight.Bold)
                        else -> typo.bodySmall
                    }.copy(textAlign = TextAlign.Center, textDirection = TextDirection.Rtl)
                    val maxW = when (depth) { 0 -> 190.dp; 1 -> 150.dp; else -> 140.dp }.roundToPx()
                    measurer.measure(AnnotatedString(text), style, constraints = Constraints(maxWidth = maxW), layoutDirection = LayoutDirection.Rtl, density = density)
                },
                padH = 14.dp.toPx(), padV = 9.dp.toPx(), hGap = 38.dp.toPx(), vGap = 10.dp.toPx(),
                iconPx = if (painter != null) 30.dp.toPx() else 0f,
            )
        }
    }

    // Animated re-layout: every node glides from where it was drawn; new nodes grow out of their parent
    // (on first show, the whole map grows out of the centre).
    val motion = remember(root, radial) { MapMotion() }
    val t = remember(root, radial) { Animatable(0f) }
    LaunchedEffect(layout) {
        val p = t.value
        val drawn = motion.to.mapValues { (k, v) -> lerpOffset(motion.from[k] ?: v, v, p) }
        val target = layout.nodes.associate { it.path to Offset(it.cx, it.cy) }
        motion.fresh = target.keys - drawn.keys
        motion.from = target.mapValues { (k, _) ->
            drawn[k] ?: run {
                var a = layout.byPath[k]?.parent
                while (a != null && drawn[a] == null) a = layout.byPath[a]?.parent
                a?.let { drawn[it] } ?: Offset.Zero
            }
        }
        motion.to = target
        if (Motion.reduce) t.snapTo(1f) else { t.snapTo(0f); t.animateTo(1f, tween(if (drawn.isEmpty()) 900 else 520, easing = FastOutSlowInEasing)) }
    }

    // Room taken by the hint (top): the fitted map is centred below it. ctrlW only marks that the control strip
    // under the map has been laid out (the canvas then has its final size).
    var ctrlW by remember { mutableIntStateOf(0) }
    var hintH by remember { mutableIntStateOf(0) }
    /** [readable]: never start below a zoom where leaf labels are legible; then centre on the root instead. */
    fun fit(readable: Boolean = false) {
        if (viewSize.width == 0 || viewSize.height == 0) return
        val b = layout.bounds
        val margin = with(density) { 16.dp.toPx() }
        val left = 0f
        val right = viewSize.width.toFloat()
        val top = hintH.toFloat()
        val availW = (right - left - margin).coerceAtLeast(1f)
        val availH = (viewSize.height - top - margin).coerceAtLeast(1f)
        val fitZ = min(availW / b.width, availH / b.height).coerceIn(0.2f, 1.2f)
        val minRead = if (Compact.on) 0.85f else 0.7f
        val cx = (left + right) / 2f; val cy = top + (viewSize.height - top) / 2f
        if (readable && Compact.on && fitZ < minRead) {
            // Small-screen mode (v2.4.2): start with the root and its first branches on screen. Width: the root plus
            // the first-level bubbles of the right-hand side (RTL reading starts there; radial: all of them), zoomed
            // to fit (never below a still-legible 0.6) and right-aligned. Height: that region centred when it fits;
            // else the root and the first branch in reading order (the top one) are kept on screen, as high as possible.
            val rootN = layout.root
            val firsts = rootN.kids
            val group = if (layout.radial) firsts else firsts.filter { it.side == 1 }.ifEmpty { firsts }
            fun union(a: Rect, b: Rect) = Rect(min(a.left, b.left), min(a.top, b.top), max(a.right, b.right), max(a.bottom, b.bottom))
            var reg = rootN.rect
            group.forEach { k -> reg = union(reg, k.rect) }
            val firstBranch = group.minByOrNull { it.rect.top }
            val head = firstBranch?.let { union(rootN.rect, it.rect) } ?: rootN.rect
            val z = min(availW / reg.width, availH / head.height).coerceIn(0.6f, minRead)
            zoom = z
            val px = right - margin / 2 - reg.right * z
            val bottom = viewSize.height - margin / 2
            val py = when {
                reg.height * z <= availH -> cy - reg.center.y * z
                head.height * z <= availH -> {
                    // top of the region at the top, unless that pushes the root below the bottom edge
                    val topAligned = top + margin / 2 - reg.top * z
                    val rootFits = bottom - head.bottom * z
                    min(topAligned, rootFits).coerceAtLeast(top + margin / 2 - head.top * z)
                }
                else -> cy - rootN.cy * z
            }
            pan = Offset(px, py)
        } else if (readable && fitZ < minRead) {
            val r = layout.nodes.firstOrNull { it.depth == 0 }
            val fx = r?.cx ?: b.center.x; val fy = r?.cy ?: b.center.y
            zoom = minRead
            // RTL: start from the right-hand side of the map (where reading starts) when the root still fits on
            // screen, else centre on the root. The rest is one pan / D-pad press away.
            val alignRight = right - margin / 2 - b.right * minRead
            val rootX = fx * minRead + alignRight
            val px = if (rootX > left + margin) alignRight else cx - fx * minRead
            pan = Offset(px, cy - fy * minRead)
        } else {
            zoom = fitZ
            pan = Offset(cx - b.center.x * fitZ, cy - b.center.y * fitZ)
        }
    }
    LaunchedEffect(viewSize, layout, ctrlW) { if (!fitted && viewSize.width > 0 && ctrlW > 0) { fit(readable = true); fitted = true } }

    // Zoom controls sit in their own strip under the map (they used to float over it and hide bubbles).
    Column(modifier) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
        Canvas(
            Modifier.fillMaxSize()
                .clipToBounds() // a zoomed / panned map must never draw over the header and the view chips
                .background(ir.moalem28.app.ui.components.compactBrush(Brush.radialGradient(listOf(accent.copy(alpha = if (dark) 0.14f else 0.08f), cs.background)), accent.copy(alpha = if (dark) 0.14f else 0.08f)))
                .onSizeChanged { viewSize = it }
                // Keypad phones: the map takes D-pad focus; arrows pan by a quarter screen.
                .onPreviewKeyEvent { e ->
                    if (e.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val sx = viewSize.width * 0.25f; val sy = viewSize.height * 0.25f
                    when (e.key) {
                        androidx.compose.ui.input.key.Key.DirectionLeft -> { pan += Offset(sx, 0f); true }
                        androidx.compose.ui.input.key.Key.DirectionRight -> { pan -= Offset(sx, 0f); true }
                        androidx.compose.ui.input.key.Key.DirectionUp -> { pan += Offset(0f, sy); true }
                        androidx.compose.ui.input.key.Key.DirectionDown -> { pan -= Offset(0f, sy); true }
                        else -> false
                    }
                }
                .focusRing(RoundedCornerShape(4.dp))
                .focusable()
                .semantics { contentDescription = "نقشه ذهنی: ${root.t}. برای فهرست قابل‌خواندن، «نمای فهرستی» را بزن." }
                .pointerInput(radial) {
                    detectTransformGestures { centroid, p, z, _ ->
                        val nz = (zoom * z).coerceIn(0.15f, 4f)
                        pan = centroid - (centroid - pan) * (nz / zoom) + p
                        zoom = nz
                    }
                }
                .pointerInput(layout) {
                    detectTapGestures(
                        onDoubleTap = { pt ->
                            val nz = if (zoom < 1.4f) (zoom * 1.8f).coerceAtMost(4f) else zoom / 1.8f
                            pan = pt - (pt - pan) * (nz / zoom); zoom = nz
                        },
                        onTap = { pt ->
                            val local = (pt - pan) / zoom
                            val hit = layout.nodes.lastOrNull { it.rect.contains(local) && it.depth > 0 }
                            if (hit != null && (hit.kids.isNotEmpty() || hit.hiddenKids > 0)) {
                                collapsed = if (hit.path in collapsed) collapsed - hit.path else collapsed + hit.path
                            }
                        },
                    )
                },
        ) {
            val p = t.value
            translate(pan.x, pan.y) {
                scale(zoom, zoom, pivot = Offset.Zero) {
                    if (p >= 1f) {
                        // Perf (v2.4): once the map has settled it is recorded into a display list once (per layout /
                        // colours) and pan / zoom / pinch frames only replay it: no paths, brushes or text layouts are
                        // built per frame any more (every frame used to rebuild ~15-point ribbons for every connector).
                        val b = layout.bounds
                        val key = listOf(layout, accent, cs.surface, cs.onSurface, dark, painter, Harmony.colors)
                        if (rec.key != key) {
                            mapLayer.record(density, LayoutDirection.Rtl, IntSize(b.width.toInt().coerceAtLeast(1), b.height.toInt().coerceAtLeast(1))) {
                                translate(-b.left, -b.top) { drawMap(layout, colors, painter, density) { n -> Offset(n.cx, n.cy) to 1f } }
                            }
                            rec.key = key
                        }
                        translate(b.left, b.top) { drawLayer(mapLayer) }
                    } else {
                        drawMap(layout, colors, painter, density) { n ->
                            val to = motion.to[n.path] ?: Offset(n.cx, n.cy)
                            val pos = lerpOffset(motion.from[n.path] ?: to, to, p)
                            val grow = if (n.path in motion.fresh) p else 1f
                            pos to grow
                        }
                    }
                }
            }
        }
        Text(
            if (Compact.on) "جهت‌ها: جابه‌جایی • + و −: بزرگ‌نمایی" else "دو انگشت: بزرگ‌نمایی و جابه‌جایی • روی شاخه بزن تا جمع/باز شود",
            Modifier.align(Alignment.TopCenter).onSizeChanged { hintH = it.height }.padding(if (Compact.on) 2.dp else 6.dp).clip(CircleShape).background(cs.surface.copy(alpha = 0.85f)).padding(horizontal = 10.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
        )
    }
        Row(
            Modifier.fillMaxWidth().onSizeChanged { ctrlW = it.height.coerceAtLeast(1) }
                .padding(horizontal = 8.dp, vertical = if (Compact.on) 2.dp else 6.dp),
            horizontalArrangement = Arrangement.spacedBy(if (Compact.on) 6.dp else 12.dp, Alignment.CenterHorizontally),
        ) {
            FilledTonalIconButton(modifier = if (Compact.on) Modifier.size(34.dp) else Modifier, onClick = { val c = Offset(viewSize.width / 2f, viewSize.height / 2f); val nz = (zoom * 1.25f).coerceAtMost(4f); pan = c - (c - pan) * (nz / zoom); zoom = nz }) { Icon(Icons.Rounded.Add, "بزرگ‌نمایی") }
            FilledTonalIconButton(modifier = if (Compact.on) Modifier.size(34.dp) else Modifier, onClick = { val c = Offset(viewSize.width / 2f, viewSize.height / 2f); val nz = (zoom / 1.25f).coerceAtLeast(0.15f); pan = c - (c - pan) * (nz / zoom); zoom = nz }) { Icon(Icons.Rounded.Remove, "کوچک‌نمایی") }
            FilledTonalIconButton(modifier = if (Compact.on) Modifier.size(34.dp) else Modifier, onClick = { fit() }) { Icon(Icons.Rounded.CenterFocusStrong, "نمای کامل") }
            FilledTonalIconButton(modifier = if (Compact.on) Modifier.size(34.dp) else Modifier, onClick = { if (!exporting) { exporting = true; exportScope.launch { try { exportMap(ctx, layout, colors, painter, density, root.t, cs.background) } finally { exporting = false } } } }) { Icon(Icons.Rounded.Share, "ذخیره و اشتراک تصویر نقشه") }
        }
    }
}

private fun lerpOffset(a: Offset, b: Offset, t: Float) = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun branchColor(n: MapNode) = BranchColors[n.branch % BranchColors.size]

/** Fill and text colour of a node: vivid branch colour at level 1, then lighter shades of it. */
private fun nodeColors(n: MapNode, c: MapColors): Triple<Color, Color, Color> {
    val col = branchColor(n)
    return when (n.depth) {
        0 -> Triple(c.accent, lerpColor(c.accent, Color.White, 0.28f), readableOn(c.accent))
        1 -> Triple(col, lerpColor(col, Color.White, 0.25f), readableOn(col))
        2 -> {
            val f = if (c.dark) lerpColor(c.surface, col, 0.42f) else lerpColor(Color.White, col, 0.30f)
            Triple(f, if (c.dark) lerpColor(c.surface, col, 0.30f) else lerpColor(Color.White, col, 0.16f), c.onSurface)
        }
        else -> {
            val f = if (c.dark) lerpColor(c.surface, col, 0.24f) else lerpColor(Color.White, col, 0.13f)
            Triple(f, f, c.onSurface)
        }
    }
}

/**
 * Draws the whole map. [place] gives each node's current centre and its grow factor (0..1).
 * Shared by the live canvas and the PNG export.
 */
private fun DrawScope.drawMap(layout: MapLayout, c: MapColors, painter: VectorPainter?, density: Density, place: (MapNode) -> Pair<Offset, Float>) {
    val dp = density.density
    val placed = HashMap<String, Pair<Offset, Float>>(layout.nodes.size * 2)
    layout.nodes.forEach { placed[it.path] = place(it) }
    // connectors first (tapered bezier ribbons, thick at the parent)
    layout.nodes.forEach { n ->
        val (pp, _) = placed[n.path]!!
        n.kids.forEach { k ->
            val (kp, kg) = placed[k.path]!!
            if (kg <= 0.01f) return@forEach
            val col = branchColor(k)
            val w0 = when (k.depth) { 1 -> 9f; 2 -> 5f; else -> 3.2f } * dp
            val w1 = when (k.depth) { 1 -> 3f; 2 -> 2f; else -> 1.4f } * dp
            val alpha = (if (c.dark) 0.85f else 0.72f) * kg
            val (c1, c2, start, end) = if (layout.radial) {
                val dist = hypot(kp.x - pp.x, kp.y - pp.y)
                val aK = atan2(kp.y, kp.x)
                val aP = if (n.depth == 0) aK else atan2(pp.y, pp.x)
                val k1 = dist * 0.45f
                Quad(
                    Offset(pp.x + cos(aP) * k1, pp.y + sin(aP) * k1),
                    Offset(kp.x - cos(aK) * k1, kp.y - sin(aK) * k1),
                    pp, kp,
                )
            } else {
                val side = if (n.depth == 0) k.side else n.side
                val sx = pp.x + side * n.w / 2 * (if (n.depth == 0) 0.6f else 1f)
                val ex = kp.x - k.side * k.w / 2
                val mx = (sx + ex) / 2
                Quad(Offset(mx, pp.y), Offset(mx, kp.y), Offset(sx, pp.y), Offset(ex, kp.y))
            }
            drawPath(taperedPath(start, c1, c2, end, w0, w1), col.copy(alpha = alpha))
        }
    }
    // nodes
    layout.nodes.forEach { n ->
        val (pos, g) = placed[n.path]!!
        if (g <= 0.01f) return@forEach
        val s = 0.35f + 0.65f * g
        val w = n.w * s; val h = n.h * s
        val tl = Offset(pos.x - w / 2, pos.y - h / 2)
        val size = Size(w, h)
        val corner = CornerRadius(min(h / 2, (if (n.depth == 0) 30f else 20f) * dp))
        val (fill, fill2, textCol) = nodeColors(n, c)
        val col = branchColor(n)
        // soft shadow
        drawRoundRect(Color.Black.copy(alpha = 0.06f * g), Offset(tl.x - 1 * dp, tl.y + 4 * dp), Size(w + 2 * dp, h + 2 * dp), corner)
        drawRoundRect(Color.Black.copy(alpha = 0.10f * g), Offset(tl.x, tl.y + 2 * dp), size, corner)
        drawRoundRect(Brush.verticalGradient(listOf(fill2, fill), tl.y, tl.y + h), tl, size, corner, alpha = g)
        if (n.depth <= 1) {
            // glossy sheen on the top half
            drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), tl.y, tl.y + h * 0.55f), tl, Size(w, h * 0.55f), corner, alpha = g)
        } else {
            drawRoundRect(col.copy(alpha = 0.85f * g), tl, size, corner, style = Stroke(1.5f * dp))
        }
        if (n.depth == 0) drawRoundRect(Color.White.copy(alpha = 0.55f * g), tl, size, corner, style = Stroke(2.5f * dp))
        // contents (scaled with the grow factor)
        scale(s, s, pivot = pos) {
            var textTop = pos.y - n.layout.size.height / 2f
            if (n.depth == 0 && painter != null && layout.iconPx > 0f) {
                val ip = layout.iconPx
                val iconTop = pos.y - n.h / 2 + 10 * dp
                translate(pos.x - ip / 2, iconTop) { with(painter) { draw(Size(ip, ip), alpha = g, colorFilter = ColorFilter.tint(textCol)) } }
                textTop = iconTop + ip + 4 * dp
            }
            drawText(n.layout, color = textCol.copy(alpha = g), topLeft = Offset(pos.x - n.layout.size.width / 2f, textTop))
        }
        if (n.hiddenKids > 0) {
            val bx = if (layout.radial) pos.x + cos(n.angle) * (w / 2) else pos.x + n.side * (w / 2)
            val by = if (layout.radial) pos.y + sin(n.angle) * (h / 2) else pos.y
            val r = 10 * dp
            drawCircle(col, r, Offset(bx, by), alpha = g)
            drawCircle(Color.White, r, Offset(bx, by), style = Stroke(1.5f * dp), alpha = g)
            drawLine(Color.White, Offset(bx - r * 0.5f, by), Offset(bx + r * 0.5f, by), 2f * dp, StrokeCap.Round, alpha = g)
            drawLine(Color.White, Offset(bx, by - r * 0.5f), Offset(bx, by + r * 0.5f), 2f * dp, StrokeCap.Round, alpha = g)
        }
    }
}

private data class Quad(val c1: Offset, val c2: Offset, val start: Offset, val end: Offset)

/** A filled cubic-bezier ribbon whose width narrows from [w0] at the start to [w1] at the end. */
private fun taperedPath(p0: Offset, c1: Offset, c2: Offset, p3: Offset, w0: Float, w1: Float): Path {
    val steps = 14
    val left = ArrayList<Offset>(steps + 1); val right = ArrayList<Offset>(steps + 1)
    for (i in 0..steps) {
        val t = i / steps.toFloat(); val u = 1 - t
        val x = u * u * u * p0.x + 3 * u * u * t * c1.x + 3 * u * t * t * c2.x + t * t * t * p3.x
        val y = u * u * u * p0.y + 3 * u * u * t * c1.y + 3 * u * t * t * c2.y + t * t * t * p3.y
        var dx = 3 * u * u * (c1.x - p0.x) + 6 * u * t * (c2.x - c1.x) + 3 * t * t * (p3.x - c2.x)
        var dy = 3 * u * u * (c1.y - p0.y) + 6 * u * t * (c2.y - c1.y) + 3 * t * t * (p3.y - c2.y)
        val len = sqrt(dx * dx + dy * dy).takeIf { it > 0.0001f } ?: 1f
        dx /= len; dy /= len
        val hw = (w0 + (w1 - w0) * t) / 2
        left.add(Offset(x - dy * hw, y + dx * hw)); right.add(Offset(x + dy * hw, y - dx * hw))
    }
    return Path().apply {
        moveTo(left[0].x, left[0].y)
        for (i in 1 until left.size) lineTo(left[i].x, left[i].y)
        for (i in right.indices.reversed()) lineTo(right[i].x, right[i].y)
        close()
    }
}

// ---------------------------------------------------------------- layout

private fun buildLayout(
    root: MindNode,
    collapsed: Set<String>,
    radial: Boolean,
    measure: (String, Int) -> TextLayoutResult,
    padH: Float, padV: Float, hGap: Float, vGap: Float, iconPx: Float,
): MapLayout {
    fun label(n: MindNode, depth: Int, path: String): String {
        val e = nodeEmoji(n, depth)
        val t = wrapWords(n.t.trim().ifBlank { "…" }.fa(), if (depth == 0) 16 else 18)
        // Hierarchical number first (۱، ۱-۱، ۱-۱-۱): the reading order stays clear however the map is laid out.
        val num = numPrefix(mindNumber(path))
        return num + (if (e.isNotEmpty()) "$e  $t" else t)
    }
    fun build(n: MindNode, path: String, parent: String, depth: Int, branch: Int, side: Int): MapNode {
        val tl = measure(label(n, depth, path), depth)
        val fold = path in collapsed
        val kids = if (fold || depth >= 6) emptyList() else n.c.mapIndexed { i, k -> build(k, "$path/$i", path, depth + 1, branch, side) }
        return MapNode(path, parent, n.t, depth, branch, side, tl, tl.size.width + 2 * padH, tl.size.height + 2 * padV, kids, if (fold) n.c.size else 0)
    }
    val firsts = root.c
    val rootLabel = root.t.trim().ifBlank { "نقشه ذهنی" }.let { t -> nodeEmoji(root, 0).let { e -> if (e.isNotEmpty()) "$e  ${wrapWords(t.fa(), 16)}" else wrapWords(t.fa(), 16) } }
    val rootTl = measure(rootLabel, 0)
    val built = firsts.mapIndexed { i, k -> build(k, "$i", "r", 1, i, -1) }
    // Balanced left/right tree: split the branches (in order) where the two sides' heights are closest.
    // In RTL reading the right side comes first (top → bottom), then the left side continues bottom → top
    // (clockwise), so neighbouring branches stay neighbours and connectors never cross.
    fun weight(n: MapNode): Float = if (n.kids.isEmpty()) n.h else max(n.h, n.kids.sumOf { weight(it).toDouble() }.toFloat())
    val kids: List<MapNode> = if (built.size >= 2) {
        val wts = built.map { weight(it) }
        val total = wts.sum()
        var best = 1; var bestDiff = Float.MAX_VALUE; var acc = 0f
        for (k in 1 until built.size) { acc += wts[k - 1]; val d = kotlin.math.abs(total - 2 * acc); if (d < bestDiff) { bestDiff = d; best = k } }
        fun setSide(n: MapNode, s: Int) { n.side = s; n.kids.forEach { setSide(it, s) } }
        built.forEachIndexed { i, n -> setSide(n, if (i < best) 1 else -1) }
        built.take(best) + built.drop(best).reversed()
    } else built
    val rootW = max(rootTl.size.width.toFloat(), iconPx) + 2 * padH * 1.6f
    val rootH = rootTl.size.height + 2 * padV * 1.5f + (if (iconPx > 0f) iconPx + 4f * (padV / 9f) * 1.5f else 0f)
    val rootNode = MapNode("r", null, root.t, 0, 0, 0, rootTl, rootW, rootH, kids, 0)
    // keep branch colours / paths in content order even though the left side is drawn reversed
    if (radial) placeRadial(rootNode, hGap, vGap) else placeTree(rootNode, kids, hGap, vGap)
    var l = Float.MAX_VALUE; var t = Float.MAX_VALUE; var r = -Float.MAX_VALUE; var b = -Float.MAX_VALUE
    fun bound(n: MapNode) { val rc = n.rect; l = min(l, rc.left); t = min(t, rc.top); r = max(r, rc.right); b = max(b, rc.bottom); n.kids.forEach(::bound) }
    bound(rootNode)
    val m = 12f
    return MapLayout(rootNode, Rect(l - m, t - m, r + m, b + m), radial, iconPx)
}

/** Bilateral tree: first-level branches split between the right side (first half) and the left. */
private fun placeTree(rootNode: MapNode, kids: List<MapNode>, hGap: Float, vGap: Float) {
    val colW = HashMap<Pair<Int, Int>, Float>()
    fun cols(n: MapNode) { if (n.depth > 0) colW[n.side to n.depth] = max(colW[n.side to n.depth] ?: 0f, n.w); n.kids.forEach(::cols) }
    cols(rootNode)
    fun innerX(side: Int, depth: Int): Float {
        var x = rootNode.w / 2 + hGap * 1.4f
        for (d in 1 until depth) x += (colW[side to d] ?: 0f) + hGap
        return x
    }
    val spans = HashMap<String, Float>()
    fun span(n: MapNode): Float = spans.getOrPut(n.path) {
        if (n.kids.isEmpty()) n.h else max(n.h, n.kids.sumOf { span(it).toDouble() }.toFloat() + vGap * (n.kids.size - 1))
    }
    fun place(n: MapNode, top: Float) {
        val s = span(n)
        n.cy = top + s / 2
        n.cx = n.side * (innerX(n.side, n.depth) + n.w / 2)
        if (n.kids.isNotEmpty()) {
            val sum = n.kids.sumOf { span(it).toDouble() }.toFloat() + vGap * (n.kids.size - 1)
            var y = top + (s - sum) / 2
            n.kids.forEach { k -> place(k, y); y += span(k) + vGap }
        }
    }
    for (side in listOf(1, -1)) {
        val group = kids.filter { it.side == side }
        if (group.isEmpty()) continue
        val gap = vGap * 1.6f
        val total = group.sumOf { span(it).toDouble() }.toFloat() + gap * (group.size - 1)
        var y = -total / 2
        group.forEach { k -> place(k, y); y += span(k) + gap }
    }
    rootNode.cx = 0f; rootNode.cy = 0f
}

/**
 * Radial (organic) layout: the centre node in the middle, each first-level branch gets an angular
 * sector proportional to its number of leaves, and every depth sits on a ring wide enough for it.
 */
private fun placeRadial(root: MapNode, hGap: Float, vGap: Float) {
    val leaves = HashMap<String, Int>()
    fun leafCount(n: MapNode): Int = leaves.getOrPut(n.path) { if (n.kids.isEmpty()) 1 else n.kids.sumOf { leafCount(it) } }
    leafCount(root)
    val byDepth = HashMap<Int, MutableList<MapNode>>()
    fun collect(n: MapNode) { byDepth.getOrPut(n.depth) { ArrayList() }.add(n); n.kids.forEach(::collect) }
    collect(root)
    val maxDepth = byDepth.keys.maxOrNull() ?: 0
    val radii = FloatArray(maxDepth + 1)
    fun halfExt(d: Int) = byDepth[d]?.maxOf { max(it.w, it.h) / 2f } ?: 0f
    for (d in 1..maxDepth) {
        val ring = radii[d - 1] + (if (d == 1) max(root.w, root.h) / 2f else halfExt(d - 1) * 0.75f) + halfExt(d) * 0.75f + hGap
        // the ring's circumference must fit its nodes side by side
        val need = (byDepth[d]?.sumOf { ((it.w + it.h) / 2f + vGap).toDouble() } ?: 0.0).toFloat() / (2f * PI.toFloat())
        radii[d] = max(ring, need)
    }
    fun place(n: MapNode, a0: Float, a1: Float) {
        val a = (a0 + a1) / 2
        n.angle = a
        n.radius = radii[n.depth]
        if (n.depth == 0) { n.cx = 0f; n.cy = 0f } else { n.cx = cos(a) * n.radius; n.cy = sin(a) * n.radius }
        val total = leafCount(n).toFloat()
        var cur = a0
        // radial maps go clockwise in content order (the tree view reorders the root's kids by side)
        (if (n.depth == 0) n.kids.sortedBy { it.branch } else n.kids).forEach { k ->
            val span = (a1 - a0) * leafCount(k) / total
            place(k, cur, cur + span); cur += span
        }
    }
    // start at the top and go clockwise; with RTL readers the first branch lands upper-right.
    val start = -PI.toFloat() / 2f
    val all = byDepth.values.flatten()
    val pad = vGap * 0.6f
    // Push rings outwards until no two bubbles overlap (angles stay, so connectors never cross).
    for (iter in 0 until 40) {
        place(root, start, start + 2f * PI.toFloat())
        var worst = -1
        loop@ for (i in all.indices) for (j in i + 1 until all.size) {
            val a = all[i]; val b = all[j]
            if (kotlin.math.abs(a.cx - b.cx) * 2 < a.w + b.w + pad * 2 && kotlin.math.abs(a.cy - b.cy) * 2 < a.h + b.h + pad * 2) {
                worst = max(1, max(a.depth, b.depth)); break@loop
            }
        }
        if (worst < 0) break
        val step = max(radii[worst] - radii[worst - 1], hGap) * 0.18f
        for (d in worst..maxDepth) radii[d] += step
    }
}

// ---------------------------------------------------------------- export

/** Renders the full map (not just the viewport) to a PNG, saves it to Pictures/Moalem28 and opens the share sheet. */
private suspend fun exportMap(ctx: android.content.Context, layout: MapLayout, c: MapColors, painter: VectorPainter?, density: Density, title: String, bg: Color) {
    var uri: android.net.Uri? = null
    var bitmap: android.graphics.Bitmap? = null
    runCatching {
        val b = layout.bounds
        // ≤ 2400 px on the long side (a 3200² ARGB bitmap is ~40 MB and could run low-end phones out of memory).
        val k = min(2f, 2400f / max(b.width, b.height)).coerceAtLeast(0.3f)
        val w = (b.width * k).toInt().coerceAtLeast(1); val h = (b.height * k).toInt().coerceAtLeast(1)
        val img = ImageBitmap(w, h)
        CanvasDrawScope().draw(density, LayoutDirection.Rtl, androidx.compose.ui.graphics.Canvas(img), Size(w.toFloat(), h.toFloat())) {
            drawRect(bg)
            scale(k, k, pivot = Offset.Zero) {
                translate(-b.left, -b.top) { drawMap(layout, c, painter, density) { n -> Offset(n.cx, n.cy) to 1f } }
            }
        }
        val name = "mindmap_" + title.take(30).replace(Regex("[^\\p{L}\\p{N}]+"), "_") + "_" + System.currentTimeMillis() + ".png"
        val bmp = img.asAndroidBitmap().also { bitmap = it }
        // PNG encoding of a large map takes seconds: it ran on the main thread (frozen UI, ANR risk).
        // Drawing stays on the main thread (it reads the vector painter); encoding + file I/O go to Dispatchers.IO.
        if (Build.VERSION.SDK_INT < 29) {
            // Android 8–9: no scoped MediaStore path without a storage permission. Write the PNG to the app cache
            // and hand it to the share sheet through FileProvider (the user can save it to Gallery/Files from there).
            val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val dir = java.io.File(ctx.cacheDir, "shared").apply { mkdirs() }
                dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 24 * 3600_000L }?.forEach { it.delete() }
                java.io.File(dir, name).also { f -> f.outputStream().use { check(bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) { "فشرده‌سازی تصویر ناموفق بود" } } }
            }
            val shareUri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            val share = Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, shareUri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            ctx.startActivity(Intent.createChooser(share, "ذخیره یا اشتراک نقشه ذهنی").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            bmp.recycle(); bitmap = null
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Moalem28")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val out = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val o = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("گالری در دسترس نیست")
            uri = o
            val stream = ctx.contentResolver.openOutputStream(o) ?: error("فایل تصویر باز نشد")
            stream.use { check(bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) { "فشرده‌سازی تصویر ناموفق بود" } }
            ctx.contentResolver.update(o, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            o
        }
        bmp.recycle(); bitmap = null
        Toast.makeText(ctx, "تصویر نقشه در گالری (Pictures/Moalem28) ذخیره شد", Toast.LENGTH_SHORT).show()
        val share = Intent(Intent.ACTION_SEND).apply { type = "image/png"; putExtra(Intent.EXTRA_STREAM, out); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        runCatching { ctx.startActivity(Intent.createChooser(share, "اشتراک نقشه ذهنی").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }.onFailure {
        // don't leave an empty / pending entry in the gallery
        uri?.let { u -> runCatching { ctx.contentResolver.delete(u, null, null) } }
        bitmap?.recycle()
        Toast.makeText(ctx, "ذخیره تصویر نشد: ${it.message ?: ""}", Toast.LENGTH_LONG).show()
    }
}

// ---------------------------------------------------------------- outline

/**
 * A row of the outline. [rails]: for each ancestor level 1..depth-1, whether a guide line continues past this row
 * (that ancestor has later siblings); [last]: this row is the last child of its parent (its elbow ends here).
 */
private data class OutlineRow(
    val path: String, val text: String, val depth: Int, val branch: Int, val hasKids: Boolean, val emoji: String,
    val rails: List<Boolean> = emptyList(), val last: Boolean = true,
)

/**
 * Accessible, collapsible indented outline of the mind map: hierarchical numbers (۱، ۱-۱، ۱-۱-۱), one colour per
 * first-level branch, tree guide lines by depth, fold per branch and «باز کردن همه / بستن همه».
 */
@Composable
private fun MindOutline(root: MindNode, accent: Color, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val small = Compact.on
    var open by remember(root) {
        mutableStateOf(buildSet { add("r"); root.c.indices.forEach { add("$it") } })
    }
    val allPaths = remember(root) {
        buildSet { add("r"); fun w(n: MindNode, p: String) { if (n.c.isNotEmpty()) add(p); n.c.forEachIndexed { i, k -> w(k, if (p == "r") "$i" else "$p/$i") } }; w(root, "r") }
    }
    val rows = remember(root, open) {
        val out = ArrayList<OutlineRow>()
        out.add(OutlineRow("r", root.t, 0, 0, root.c.isNotEmpty(), ""))
        fun walk(n: MindNode, path: String, depth: Int, branch: Int, rails: List<Boolean>, last: Boolean) {
            out.add(OutlineRow(path, n.t, depth, branch, n.c.isNotEmpty(), nodeEmoji(n, depth), rails, last))
            if (path in open) n.c.forEachIndexed { i, k -> walk(k, "$path/$i", depth + 1, branch, rails + !last, i == n.c.lastIndex) }
        }
        if ("r" in open) root.c.forEachIndexed { i, k -> walk(k, "$i", 1, i, emptyList(), i == root.c.lastIndex) }
        out
    }
    val base = if (small) 4 else 12
    val step = if (small) 12 else 20
    LazyColumn(modifier, contentPadding = PaddingValues(bottom = 24.dp)) {
        if (allPaths.size > 1) item(key = "_all") {
            WrapRow(Modifier.fillMaxWidth().padding(horizontal = if (small) 6.dp else 16.dp, vertical = if (small) 2.dp else 4.dp), spacing = if (small) 4.dp else 8.dp) {
                AppChip(selected = open.containsAll(allPaths), onClick = { open = allPaths }, color = accent, label = { Text("باز کردن همه") })
                AppChip(selected = open.size <= 1, onClick = { open = setOf("r") }, color = accent, label = { Text("بستن همه") })
            }
        }
        items(rows, key = { it.path }) { row ->
            val col = if (row.depth == 0) accent else BranchColors[row.branch % BranchColors.size]
            val isOpen = row.path in open
            val shade = when (row.depth) { 0, 1 -> col.copy(alpha = if (cs.isDark) 0.30f else 0.18f); 2 -> col.copy(alpha = 0.10f); else -> col.copy(alpha = 0.05f) }
            val anim = if (Motion.reduce) Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null) else Modifier.animateItem()
            val num = mindNumber(row.path)
            val vPad = if (small) 2 else 3
            Box(
                anim.contentWidth().drawBehind {
                    // Tree guide lines (start side): ancestors' rails that continue, then this row's elbow.
                    if (row.depth == 0) return@drawBehind
                    val rtl = layoutDirection == LayoutDirection.Rtl
                    val sw = (if (row.depth == 1) 2.5f else 2f) * density
                    fun x(level: Int): Float { val d = (base + step * (level - 1) + step / 2f) * density; return if (rtl) size.width - d else d }
                    val railCol = col.copy(alpha = if (cs.isDark) 0.65f else 0.55f)
                    row.rails.forEachIndexed { i, cont -> if (cont) drawLine(railCol, Offset(x(i + 1), 0f), Offset(x(i + 1), size.height), sw) }
                    val ex = x(row.depth); val my = size.height / 2f
                    drawLine(railCol, Offset(ex, 0f), Offset(ex, if (row.last) my else size.height), sw)
                    val rowStart = (base + step * row.depth) * density
                    drawLine(railCol, Offset(ex, my), Offset(if (rtl) size.width - rowStart else rowStart, my), sw, StrokeCap.Round)
                },
            ) {
            Row(
                Modifier.fillMaxWidth()
                    .padding(start = (base + step * row.depth).dp, end = if (small) 4.dp else 12.dp, top = vPad.dp, bottom = vPad.dp)
                    .focusRing(RoundedCornerShape(if (small) 8.dp else 14.dp))
                    .clip(RoundedCornerShape(if (small) 8.dp else 14.dp))
                    .background(shade)
                    .border(if (row.depth <= 1) 1.5.dp else 1.dp, col.copy(alpha = if (row.depth <= 1) 0.75f else 0.45f), RoundedCornerShape(if (small) 8.dp else 14.dp))
                    // Every row takes D-pad focus (so a keypad can walk the whole outline); rows with children fold.
                    .then(if (row.hasKids) Modifier.clickable { open = if (isOpen) open - row.path else open + row.path } else Modifier.focusable())
                    .semantics { contentDescription = (if (num.isNotEmpty()) "$num. " else "") + row.text + if (row.hasKids) (if (isOpen) "، باز" else "، بسته") else "" }
                    .padding(horizontal = if (small) 6.dp else 10.dp, vertical = if (small) 5.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (num.isEmpty()) Box(Modifier.size(10.dp).clip(CircleShape).background(col))
                else Text(
                    num, Modifier.clip(RoundedCornerShape(6.dp)).background(if (row.depth == 1) col else col.copy(alpha = if (cs.isDark) 0.45f else 0.22f)).padding(horizontal = if (small) 4.dp else 6.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black,
                    color = if (row.depth == 1) readableOn(col) else cs.onSurface, maxLines = 1,
                )
                Spacer(Modifier.width(if (small) 5.dp else 8.dp))
                Text(
                    (if (row.emoji.isNotEmpty()) row.emoji + "  " else "") + row.text.fa(), Modifier.weight(1f),
                    style = when (row.depth) { 0 -> MaterialTheme.typography.titleMedium; 1 -> MaterialTheme.typography.labelLarge; else -> MaterialTheme.typography.bodyMedium },
                    fontWeight = if (row.depth <= 1) FontWeight.Bold else FontWeight.Normal,
                )
                if (row.hasKids) Icon(if (isOpen) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronLeft, if (isOpen) "بستن" else "باز کردن", tint = col)
            }
            }
        }
    }
}


/** Greedy word wrap to at most [max] characters per line (a longer single word keeps its own line). */
private fun wrapWords(text: String, max: Int): String {
    if (text.length <= max) return text
    val out = StringBuilder(); var line = 0
    text.split(' ').filter { it.isNotEmpty() }.forEach { w ->
        if (line > 0 && line + 1 + w.length > max) { out.append('\n'); line = 0 } else if (line > 0) { out.append(' '); line++ }
        out.append(w); line += w.length
    }
    return out.toString()
}

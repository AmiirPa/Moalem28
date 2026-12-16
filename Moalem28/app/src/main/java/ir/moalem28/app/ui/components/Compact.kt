package ir.moalem28.app.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.scrollBy

/**
 * «حالت صفحه کوچک» (small keypad phone: 2.8", 240×320 px, keypad + D-pad, and other small / low-density phones).
 * [on] is set once per composition of the app root from the setting (auto / on / off) and the screen size.
 * Shared components read it: compact headers and cards, no decorative drawing, simple rows, visible focus rings.
 */
object Compact {
    var on: Boolean by mutableStateOf(false)

    /**
     * Auto rule — only very small, low-resolution screens (small keypad phone: 240×320 px = 320dp wide at ldpi;
     * 320×480 px phones): smallest width < 360dp AND a short side of at most 480 px. A regular phone
     * (e.g. Samsung A56, 1080 px wide) never qualifies, even with a large «display size» / screen zoom.
     */
    fun autoDetect(ctx: android.content.Context): Boolean {
        val cfg = ctx.resources.configuration
        val dm = ctx.resources.displayMetrics
        val shortPx = minOf(dm.widthPixels, dm.heightPixels)
        return cfg.smallestScreenWidthDp in 1 until 360 && shortPx in 1..480
    }

    /** setting: 0 = auto, 1 = on, 2 = off. */
    fun resolve(setting: Int, ctx: android.content.Context): Boolean = when (setting) {
        1 -> true
        2 -> false
        else -> autoDetect(ctx)
    }
}

/**
 * Keypad navigation: the list a D-pad «up/down» should scroll when focus cannot move any further
 * (long lesson text with nothing focusable below). Registered by the visible screen list; used by MainActivity.
 */
object KeyScroll {
    var target: ((Int) -> Boolean)? = null
}

/** Draws a thick ring in the accent colour while the element has keyboard / D-pad focus (compact mode). */
fun Modifier.focusRing(shape: Shape = RoundedCornerShape(12.dp)): Modifier = composed {
    if (!Compact.on) return@composed this
    var focused by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    this.onFocusChanged { focused = it.hasFocus }
        .then(if (focused) Modifier.border(3.dp, cs.primary, shape) else Modifier)
}

/** Same ring, driven by a clickable's interaction source. */
@Composable
fun Modifier.focusRing(src: MutableInteractionSource, shape: Shape = RoundedCornerShape(12.dp)): Modifier {
    if (!Compact.on) return this
    val f by src.collectIsFocusedAsState()
    return if (f) this.border(3.dp, MaterialTheme.colorScheme.primary, shape) else this
}

/**
 * A readable block of a long text list (lesson paragraphs) in compact mode: focusable with a ring, so the D-pad
 * walks through the text; when the block is taller than the screen, «down/up» first scroll through it.
 */
fun Modifier.dpadBlock(state: LazyListState, viewport: () -> Rect?): Modifier = composed {
    if (!Compact.on) return@composed this
    val holder = remember { arrayOf(Rect.Zero) }
    val scope = rememberCoroutineScope()
    this.onGloballyPositioned { holder[0] = it.boundsInWindow() }
        .onPreviewKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val v = viewport() ?: return@onPreviewKeyEvent false
            val r = holder[0]
            when (e.key) {
                Key.DirectionDown -> if (r.bottom > v.bottom + 4f) {
                    val d = minOf(r.bottom - v.bottom, v.height * 0.7f)
                    scope.launch { state.scrollBy(d) }; true
                } else false
                Key.DirectionUp -> if (r.top < v.top - 4f) {
                    val d = minOf(v.top - r.top, v.height * 0.7f)
                    scope.launch { state.scrollBy(-d) }; true
                } else false
                else -> false
            }
        }
        .focusRing(RoundedCornerShape(10.dp))
        .focusable()
}

/**
 * Keypad phones (small-screen mode, v2.4.2): D-pad up/down leave a single-line text field and move the focus to
 * the element above / below, instead of being swallowed by the field (the user was stuck in a search box).
 * Left/right still move the cursor. No effect outside small-screen mode.
 */
fun Modifier.dpadExitField(): Modifier = composed {
    if (!Compact.on) return@composed this
    val fm = LocalFocusManager.current
    this.onPreviewKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (e.key) {
            Key.DirectionDown -> fm.moveFocus(FocusDirection.Down)
            Key.DirectionUp -> fm.moveFocus(FocusDirection.Up)
            else -> false
        }
    }
}

/** Registers [state] as the D-pad fallback scroller while this list is on screen. */
@Composable
fun RegisterKeyScroll(state: LazyListState) {
    val scope = rememberCoroutineScope()
    androidx.compose.runtime.DisposableEffect(state) {
        val f: (Int) -> Boolean = { dir ->
            val h = state.layoutInfo.viewportSize.height
            val can = if (dir > 0) state.canScrollForward else state.canScrollBackward
            if (h > 0 && can) { scope.launch { state.scrollBy(dir * h * 0.6f) }; true } else false
        }
        KeyScroll.target = f
        onDispose { if (KeyScroll.target === f) KeyScroll.target = null }
    }
}

/** Dialogs in small-screen mode use (almost) the full screen width instead of the platform's narrow default. */
fun compactDialogProps(): androidx.compose.ui.window.DialogProperties =
    if (Compact.on) androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false) else androidx.compose.ui.window.DialogProperties()

fun Modifier.compactDialog(): Modifier = if (Compact.on) this.padding(horizontal = 6.dp).fillMaxWidth() else this

/** Gradients become one flat colour in small-screen mode (cheaper to draw, crisper on a 240×320 TFT). */
fun compactBrush(b: androidx.compose.ui.graphics.Brush, flat: androidx.compose.ui.graphics.Color): androidx.compose.ui.graphics.Brush =
    if (Compact.on) androidx.compose.ui.graphics.SolidColor(flat) else b

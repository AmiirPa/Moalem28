package ir.moalem28.app.ui.smallphone

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.moalem28.app.ui.components.RegisterKeyScroll
import ir.moalem28.app.ui.components.dpadExitField
import ir.moalem28.app.ui.components.fa

/** Corner radius of the layer: small and crisp (large radii look jagged at 1 px/dp). */
val HShape = RoundedCornerShape(6.dp)
val HPadH = 6.dp
/** Frame of the focused element (dark, also in the dark theme: it sits on the yellow focus fill). */
val FocusFrame = Color(0xFF111111)

/**
 * Focusable, clickable frame. Normal: [bg] filled, [frame] border. Keypad focus: solid yellow fill and a dark 2.5dp
 * frame (the classic feature-phone highlight, impossible to miss on a dim TN panel). [content] gets `focused` so
 * text can switch to the ink colour that reads on yellow.
 */
@Composable
fun HFrame(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
    frame: Color = H.c.line,
    bg: Color = H.c.card,
    frameWidth: Dp = 1.5.dp,
    shape: Shape = HShape,
    padding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    role: Role? = Role.Button,
    label: String? = null,
    content: @Composable ColumnScope.(focused: Boolean) -> Unit,
) {
    val h = H.c
    val src = remember { MutableInteractionSource() }
    val focused by src.collectIsFocusedAsState()
    val click = if (onClick != null) Modifier.clickable(interactionSource = src, indication = ripple(), role = role, onClick = onClick)
    else Modifier.focusable(interactionSource = src)
    Column(
        modifier.clip(shape)
            .background(if (focused) h.mark else bg)
            .border(if (focused) 2.5.dp else frameWidth, if (focused) FocusFrame else frame, shape)
            .then(click)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
            .padding(padding),
    ) { content(focused) }
}

/** Solid top bar in [band] with white text: back arrow, title (up to 2 lines), optional subtitle and trailing slot. */
@Composable
fun HTopBar(title: String, subtitle: String = "", band: Color = H.c.accent, onBack: (() -> Unit)? = null, trailing: (@Composable RowScope.() -> Unit)? = null) {
    val h = H.c; val t = H.t
    Row(
        Modifier.fillMaxWidth().background(band).heightIn(min = 40.dp).padding(start = if (onBack != null) 0.dp else 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            val src = remember { MutableInteractionSource() }
            val f by src.collectIsFocusedAsState()
            Box(
                Modifier.size(36.dp).clip(HShape).background(if (f) h.mark else band)
                    .clickable(interactionSource = src, indication = ripple(), role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "بازگشت" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.ArrowForward, null, tint = if (f) h.onMark else h.onBand, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(2.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title.fa(), style = t.title, color = h.onBand, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle.fa(), style = t.bar.copy(fontSize = t.label.fontSize), color = h.onBand, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke(this)
    }
}

/**
 * A screen: solid top bar, then one lazy column (header first, so it scrolls away on a 320-px screen).
 * The list is the D-pad fallback scroller while shown.
 */
@Composable
fun HScreen(
    title: String, subtitle: String = "", band: Color = H.c.accent, onBack: (() -> Unit)? = null,
    state: LazyListState = rememberLazyListState(),
    trailing: (@Composable RowScope.() -> Unit)? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(H.c.bg)) {
        HTopBar(title, subtitle, band, onBack, trailing)
        RegisterKeyScroll(state)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = state, contentPadding = PaddingValues(top = 4.dp, bottom = 10.dp)) {
            if (header != null) item(key = "_header", contentType = "header") { Column(Modifier.fillMaxWidth().padding(horizontal = HPadH, vertical = 2.dp)) { header() } }
            content()
        }
    }
}

/** Section title: bold text in [color] over a full-width 2dp rule of the same colour. */
@Composable
fun HSection(text: String, color: Color = H.c.textFor(H.c.accent), modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(start = HPadH, end = HPadH, top = 10.dp, bottom = 4.dp)) {
        Text(text.fa(), style = H.t.title, color = color)
        Box(Modifier.padding(top = 2.dp).fillMaxWidth().height(2.dp).background(color))
    }
}

/** Solid square in [band] with a white icon (≥20dp) or a short white text (number). */
@Composable
fun HSquare(band: Color, icon: ImageVector? = null, text: String? = null, size: Dp = 30.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(5.dp)).background(band), contentAlignment = Alignment.Center) {
        if (icon != null) Icon(icon, null, tint = H.c.onBand, modifier = Modifier.size(if (size >= 30.dp) 20.dp else 18.dp))
        else if (text != null) Text(text.fa(), style = H.t.label.copy(fontWeight = FontWeight.Black), color = H.c.onBand, maxLines = 1)
    }
}

/** Solid progress bar with a crisp frame (no translucent track). */
@Composable
fun HProgress(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val h = H.c
    Box(modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(2.dp)).background(h.bg).border(1.dp, h.line, RoundedCornerShape(2.dp))) {
        val p = progress.coerceIn(0f, 1f)
        if (p > 0f) Box(Modifier.fillMaxWidth(p).height(height).background(color))
    }
}

/**
 * The list row of the layer: framed card, solid hue square (icon or number), bold title, optional line and
 * progress. Full width, one column.
 */
@Composable
fun HRow(
    title: String, band: Color, onClick: (() -> Unit)?, sub: String = "", icon: ImageVector? = null, number: String? = null,
    progress: Float? = null, trailing: String? = null, modifier: Modifier = Modifier, titleLines: Int = 3,
) {
    val h = H.c; val t = H.t
    HFrame(modifier.padding(horizontal = HPadH, vertical = 3.dp).fillMaxWidth(), onClick = onClick, frame = band) { f ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null || number != null) { HSquare(band, icon, number); Spacer(Modifier.width(8.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title.fa(), style = t.bodyBold, color = if (f) h.onMark else h.ink, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
                if (sub.isNotBlank()) Text(sub.fa(), style = t.small, color = if (f) h.onMark else h.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (trailing != null) { Spacer(Modifier.width(6.dp)); Text(trailing.fa(), style = t.label, color = if (f) h.onMark else h.textFor(band)) }
        }
        if (progress != null) { Spacer(Modifier.height(5.dp)); HProgress(progress, band) }
    }
}

/** Button: solid [color] with white text (filled) or a 2dp [color] frame with coloured text. ≥38dp tall. */
@Composable
fun HButton(text: String, color: Color = H.c.accent, filled: Boolean = true, icon: ImageVector? = null, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val h = H.c
    val src = remember { MutableInteractionSource() }
    val f by src.collectIsFocusedAsState()
    val bg = when { f -> h.mark; !enabled -> h.bg; filled -> color; else -> h.bg }
    val fg = when { f -> h.onMark; !enabled -> h.line; filled -> h.onBand; else -> h.textFor(color) }
    Row(
        modifier.heightIn(min = 38.dp).clip(HShape).background(bg)
            .border(if (f) 2.5.dp else 2.dp, if (f) FocusFrame else if (enabled) color else h.line, HShape)
            .clickable(enabled = enabled, interactionSource = src, indication = ripple(), role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(5.dp)) }
        Text(text.fa(), style = H.t.label.copy(fontSize = H.t.small.fontSize), color = fg, textAlign = TextAlign.Center)
    }
}

/** Choice chip: selected = solid [color] + white text; otherwise framed in [color]. */
@Composable
fun HChip(text: String, selected: Boolean, color: Color = H.c.accent, modifier: Modifier = Modifier, tight: Boolean = false, onClick: () -> Unit) {
    val h = H.c
    val src = remember { MutableInteractionSource() }
    val f by src.collectIsFocusedAsState()
    Box(
        modifier.heightIn(min = 34.dp).clip(HShape)
            .background(if (f) h.mark else if (selected) color else h.bg)
            .border(if (f) 2.5.dp else 2.dp, if (f) FocusFrame else color, HShape)
            .clickable(interactionSource = src, indication = ripple(), role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = if (tight) 3.dp else 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text.fa(), style = if (tight) H.t.label else H.t.label.copy(fontSize = H.t.small.fontSize), color = if (f) h.onMark else if (selected) h.onBand else h.textFor(color), maxLines = 1, softWrap = false) }
}

/** Row of equal-width choices (segmented). */
@Composable
fun HSegments(labels: List<String>, selected: Int, color: Color, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { i, l -> HChip(l, i == selected, color, Modifier.weight(1f), tight = true) { onPick(i) } }
    }
}

/** Plain info line / empty state. */
@Composable
fun HNote(text: String, modifier: Modifier = Modifier, color: Color = H.c.ink2) {
    Text(text.fa(), modifier.fillMaxWidth().padding(horizontal = HPadH + 2.dp, vertical = 6.dp), style = H.t.small, color = color)
}

/** Framed text box (tips, empty states): solid frame in [color], title in [color]. */
@Composable
fun HBox(title: String, color: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val h = H.c
    Column(modifier.padding(horizontal = HPadH, vertical = 4.dp).fillMaxWidth().clip(HShape).background(h.card).border(2.dp, color, HShape).padding(horizontal = 8.dp, vertical = 6.dp)) {
        Text(title.fa(), style = H.t.label.copy(fontSize = H.t.small.fontSize), color = h.textFor(color))
        Spacer(Modifier.height(2.dp))
        content()
    }
}

/**
 * One-line search field, 40dp tall: framed in the neutral line colour, dark 2dp frame while typing / focused.
 * D-pad up/down leave the field (keypad users must not get stuck in it).
 */
@Composable
fun HSearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val h = H.c; val t = H.t
    val src = remember { MutableInteractionSource() }
    val f by src.collectIsFocusedAsState()
    androidx.compose.foundation.text.BasicTextField(
        value = value, onValueChange = onChange, singleLine = true, interactionSource = src,
        textStyle = t.body.copy(color = h.ink), cursorBrush = androidx.compose.ui.graphics.SolidColor(h.ink),
        modifier = modifier.fillMaxWidth().dpadExitField(),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).clip(HShape).background(h.bg).border(if (f) 2.dp else 1.5.dp, if (f) h.ink else h.line, HShape).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, tint = h.ink, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(hint.fa(), style = t.small, color = h.ink2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (value.isNotEmpty()) Icon(
                    Icons.Rounded.Close, "پاک کردن جست‌وجو", tint = h.ink,
                    modifier = Modifier.size(28.dp).clip(HShape).clickable { onChange("") }.padding(4.dp),
                )
            }
        },
    )
}


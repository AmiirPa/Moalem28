package ir.moalem28.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

/** WCAG contrast ratio between two colours. */
fun contrast(a: Color, b: Color): Float {
    val la = a.luminance(); val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

private val Ink = Color(0xFF141414)

/** Black-ish or white text, whichever reads better on [bg]. */
fun readableOn(bg: Color): Color = if (contrast(bg, Ink) >= contrast(bg, Color.White)) Ink else Color.White

/** Rotates the hue of [c] and keeps it vivid. */
fun hueShift(c: Color, deg: Float, dark: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    val h = ((hsv[0] + deg) % 360f + 360f) % 360f
    val s = hsv[1].coerceIn(0.45f, 0.85f)
    val v = if (dark) hsv[2].coerceIn(0.78f, 0.95f) else hsv[2].coerceIn(0.50f, 0.72f)
    return Color.hsv(h, s, v)
}

// ---------- highlight colour ----------
data class HighlightPreset(val id: String, val name: String, val hue: Float)

val HighlightPresets = listOf(
    HighlightPreset("yellow", "زرد", 52f),
    HighlightPreset("green", "سبز", 128f),
    HighlightPreset("pink", "صورتی", 330f),
    HighlightPreset("blue", "آبی", 205f),
    HighlightPreset("orange", "نارنجی", 28f),
    HighlightPreset("purple", "بنفش", 275f),
)

/** Background + text colour for a highlight of [hue]; text is picked for contrast. */
data class HighlightColors(val bg: Color, val fg: Color, val soft: Color, val stroke: Color)

fun highlightColors(hue: Float, dark: Boolean): HighlightColors {
    val h = ((hue % 360f) + 360f) % 360f
    // Yellows/greens look washed out at low value; keep them brighter in light mode.
    val bg = if (dark) Color.hsv(h, 0.62f, 0.48f) else Color.hsv(h, 0.42f, 1f)
    val fg = readableOn(bg)
    val soft = if (dark) Color.hsv(h, 0.55f, 0.30f) else Color.hsv(h, 0.16f, 1f)
    val stroke = if (dark) Color.hsv(h, 0.55f, 0.85f) else Color.hsv(h, 0.75f, 0.70f)
    return HighlightColors(bg, fg, soft, stroke)
}

@Composable
@ReadOnlyComposable
fun currentHighlight(): HighlightColors =
    highlightColors(LocalReadPrefs.current.hlHue, MaterialTheme.colorScheme.isDark)

// ---------- harmony: one family of colours derived from the theme accent ----------
/** Background the theme draws on, used when a caller has none at hand. */
fun defaultBackground(dark: Boolean): Color = if (dark) Color(0xFF121413) else Color(0xFFFAFAF8)

/**
 * Moves [c] toward black (light [bg]) or white (dark [bg]) until it reaches [min]:1 contrast against [bg].
 * Colours that already pass are returned unchanged.
 */
fun fixContrast(c: Color, bg: Color, min: Float = 4.5f): Color {
    // Perf (v2.5.2): memoised. Tiles call this (via subjectTones / tonesOf / StatChip) on every composition, and each
    // uncached call is up to ~34 luminance passes (sRGB pow) — paid again for every tile that scrolls into view.
    val k = FixKey(c.value, bg.value, min)
    FixCache[k]?.let { return Color(it) }
    return fixContrastRaw(c, bg, min).also { if (FixCache.size < 4096) FixCache[k] = it.value }
}

private data class FixKey(val c: ULong, val bg: ULong, val min: Float)
private val FixCache = java.util.concurrent.ConcurrentHashMap<FixKey, ULong>()

private fun fixContrastRaw(c: Color, bg: Color, min: Float): Color {
    if (contrast(c, bg) >= min) return c
    val target = if (bg.luminance() < 0.5f) Color.White else Color.Black
    var t = 0f
    var out = c
    while (contrast(out, bg) < min && t < 1f) {
        t = (t + 0.03f).coerceAtMost(1f)
        out = mixSrgb(c, target, t)
    }
    return out
}

/** Plain per-channel sRGB mix (predictable, so the contrast fixer can be verified off-device). */
fun mixSrgb(a: Color, b: Color, t: Float): Color =
    Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)

/** Same hue family: rotates [c] by [deg] and multiplies its saturation by [satMul]. */
fun shiftHueSat(c: Color, deg: Float, satMul: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    val h = ((hsv[0] + deg) % 360f + 360f) % 360f
    return Color.hsv(h, (hsv[1] * satMul).coerceIn(0f, 1f), hsv[2])
}

/** Hue offsets and saturation factors of the 8 harmony slots (two are desaturated). */
private val HarmonyHue = floatArrayOf(0f, 16f, -16f, 28f, -28f, 8f, -8f, 0f)
private val HarmonySat = floatArrayOf(1f, 0.92f, 0.92f, 0.85f, 0.85f, 0.50f, 1f, 0.32f)
const val HarmonySize = 8

/** Slot [i] of the harmony derived from [primary]: close hues only, readable (≥4.5:1) on [bg] (pass the card surface). */
fun harmonyOf(primary: Color, i: Int, dark: Boolean, bg: Color = defaultBackground(dark)): Color {
    val k = ((i % HarmonySize) + HarmonySize) % HarmonySize
    return fixContrast(shiftHueSat(primary, HarmonyHue[k], HarmonySat[k]), bg, 4.5f)
}

fun harmonyList(primary: Color, dark: Boolean, bg: Color = defaultBackground(dark)): List<Color> =
    List(HarmonySize) { harmonyOf(primary, it, dark, bg) }

/** Soft tinted surface for [c] on [bg]. */
fun containerOf(c: Color, dark: Boolean, bg: Color = defaultBackground(dark)): Color = lerp(bg, c, if (dark) 0.24f else 0.14f)

/** Text/icon colour for [containerOf] of [c], ≥4.5:1 on it. */
fun onContainerOf(c: Color, dark: Boolean, bg: Color = defaultBackground(dark)): Color {
    val container = containerOf(c, dark, bg)
    val start = if (dark) lerp(c, Color.White, 0.55f) else lerp(c, Color.Black, 0.50f)
    return fixContrast(start, container, 4.5f)
}

@Composable
@ReadOnlyComposable
fun containerOf(c: Color): Color = MaterialTheme.colorScheme.let { containerOf(c, it.isDark, it.background) }

@Composable
@ReadOnlyComposable
fun onContainerOf(c: Color): Color = MaterialTheme.colorScheme.let { onContainerOf(c, it.isDark, it.background) }

/** Harmony slot [i] of the current theme. */
@Composable
@ReadOnlyComposable
fun harmony(i: Int): Color = MaterialTheme.colorScheme.let { harmonyOf(it.primary, i, it.isDark, it.surfaceContainer) }

/** The current theme's harmony, published by the theme so non-composable drawing code can follow the palette. */
object Harmony {
    var colors: List<Color> by androidx.compose.runtime.mutableStateOf(harmonyList(Color(0xFF00796B), false))
}

object SubjectPalette {
    private var index: Map<String, Int> = emptyMap()
    fun register(ids: List<String>) { index = ids.distinct().withIndex().associate { it.value to it.index } }
    fun slot(id: String): Int = index[id] ?: (id.hashCode() and 0x7fffffff)
}

/**
 * A subject's colour (v2.5): its own identity hue ([SubjectIdentity]), readable (≥4.5:1) as text on cards in the
 * current theme. It used to be a slot of the theme harmony, so every subject looked the same teal.
 */
@Composable
@ReadOnlyComposable
fun subjectColor(id: String): Color = MaterialTheme.colorScheme.let { SubjectIdentity.text(id, it.isDark, it.surfaceContainer) }

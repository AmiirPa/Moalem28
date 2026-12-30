package ir.moalem28.app.ui.hanofer

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import ir.moalem28.app.ui.theme.Harmony
import ir.moalem28.app.ui.theme.LocalReadPrefs
import ir.moalem28.app.ui.theme.ReadPrefs
import ir.moalem28.app.ui.theme.SubjectPalette

/*
 * «هانوفر» UI layer (v2.4.3) — a dedicated interface for the Hanofer 5300 4G and similar keypad phones:
 * 2.8" 240×320 px TN panel (~143 dpi, reported as ldpi or mdpi), MT6737, Android 8.1, keypad + D-pad.
 *
 * Design rules (from the user's feedback on the device: text, colours and graphics looked «فاجعه», lifeless, broken):
 *  - One 240-px-wide canvas: the layer never draws below 1 px per dp (ldpi phones get mdpi-sized text instead of
 *    0.75×, which made 15sp text 11 px tall), so the same layout is used at 120 and 160 dpi.
 *  - Only solid colours: no gradients, no alpha blends, no pastel tints near white (they band / dither on a cheap
 *    16-bit TN panel), no shadows. White (light) or black (dark) page, cards told apart by crisp solid borders.
 *  - Lively, not grey: every subject has its own saturated colour (top bar, section bands, table headers, chips),
 *    picked from 10 clearly different hues; white text on them is ≥4.5:1, and their light twins are ≥4.5:1 on black.
 *  - Big, firm Persian text: body 16sp Medium with roomy leading, nothing under 13sp, never Light/Thin; right-aligned
 *    (justify opens wide gaps on a 220-px column).
 *  - Keypad first: every target is focusable and the focused one turns solid yellow with a dark frame.
 * Contrast pairs are verified by tools/contrast_check.py (section «Hanofer»).
 */

/** One subject colour: [band] carries white text (light and dark theme); [text] is the same hue for text on the page. */
@Immutable
data class HHue(val band: Color, val textOnLight: Color, val textOnDark: Color)

/** Ten saturated, clearly different hues (blue, green, red, purple, teal, orange, magenta, indigo, brown, cyan). */
val HHues = listOf(
    HHue(Color(0xFF1565C0), Color(0xFF1565C0), Color(0xFF7DBBFF)),
    HHue(Color(0xFF2E7D32), Color(0xFF2E7D32), Color(0xFF7DD87F)),
    HHue(Color(0xFFC62828), Color(0xFFC62828), Color(0xFFFF8A80)),
    HHue(Color(0xFF6A1B9A), Color(0xFF6A1B9A), Color(0xFFD59CFF)),
    HHue(Color(0xFF00695C), Color(0xFF00695C), Color(0xFF4FD8C4)),
    HHue(Color(0xFFBF360C), Color(0xFFBF360C), Color(0xFFFFAB80)),
    HHue(Color(0xFFAD1457), Color(0xFFAD1457), Color(0xFFFF80B8)),
    HHue(Color(0xFF283593), Color(0xFF283593), Color(0xFFA5AEFF)),
    HHue(Color(0xFF8B4513), Color(0xFF8B4513), Color(0xFFFFC266)),
    HHue(Color(0xFF00727F), Color(0xFF00727F), Color(0xFF5CE1EE)),
)

@Immutable
data class HColors(
    val dark: Boolean,
    /** Page background (pure white / pure black). */
    val bg: Color,
    /** Card surface: same as the page (no tint), cards are framed by [line] or a hue. */
    val card: Color,
    val ink: Color,
    /** Secondary text, still ≥7:1. */
    val ink2: Color,
    /** Neutral borders and dividers, ≥3:1 on the page. */
    val line: Color,
    /** App accent (home, bottom bar, neutral screens). */
    val accent: Color,
    val onBand: Color,
    val ok: Color,
    val bad: Color,
    /** Text colour on [ok] / [bad] bands. */
    val onOkBad: Color,
    /** ==highlight== and keypad focus fill: solid yellow, ink text. */
    val mark: Color,
    val onMark: Color,
    /** Frame of the focused element. */
    val focusLine: Color,
    /** Tip / «نکته تستی» frame colour. */
    val tip: Color,
) {
    fun hue(i: Int): HHue = HHues[((i % HHues.size) + HHues.size) % HHues.size]
    /** Band colour of hue slot [i] (white text on it). */
    fun band(i: Int): Color = hue(i).band
    /** Text colour of hue slot [i] on the page. */
    fun text(i: Int): Color = if (dark) hue(i).textOnDark else hue(i).textOnLight
    /** Text colour on the page for a band colour [c] from [HHues] (light twin in dark mode). */
    fun textFor(c: Color): Color = if (!dark) c else HHues.firstOrNull { it.band == c }?.textOnDark ?: c
}

val HLight = HColors(
    dark = false, bg = Color.White, card = Color.White, ink = Color(0xFF111111), ink2 = Color(0xFF3A3A3A),
    line = Color(0xFF6B6B6B), accent = Color(0xFF00695C), onBand = Color.White,
    ok = Color(0xFF1B7A2B), bad = Color(0xFFC62828), onOkBad = Color.White,
    mark = Color(0xFFFFE433), onMark = Color(0xFF111111), focusLine = Color(0xFF111111), tip = Color(0xFFB45F00),
)

val HDark = HColors(
    dark = true, bg = Color.Black, card = Color.Black, ink = Color.White, ink2 = Color(0xFFD6D6D6),
    line = Color(0xFF9A9A9A), accent = Color(0xFF00695C), onBand = Color.White,
    ok = Color(0xFF1B7A2B), bad = Color(0xFFC62828), onOkBad = Color.White,
    mark = Color(0xFFFFE433), onMark = Color(0xFF111111), focusLine = Color(0xFFFFE433), tip = Color(0xFFFFB74D),
)

/** The layer's own text styles (sp at ≥1 px/dp). */
@Immutable
data class HType(
    val title: TextStyle, val body: TextStyle, val bodyBold: TextStyle, val small: TextStyle, val label: TextStyle,
    val big: TextStyle, val bar: TextStyle,
)

fun hType(ff: FontFamily, bold: Boolean): HType {
    val w = if (bold) FontWeight.Bold else FontWeight.Medium
    fun s(size: Int, line: Int, weight: FontWeight) = TextStyle(fontFamily = ff, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, textAlign = TextAlign.Start)
    return HType(
        title = s(16, 24, FontWeight.Bold),
        body = s(16, 28, w),
        bodyBold = s(16, 27, FontWeight.Bold),
        small = s(14, 22, w),
        label = s(13, 19, FontWeight.Bold),
        big = s(24, 32, FontWeight.Black),
        bar = s(12, 16, FontWeight.Bold),
    )
}

val LocalH = staticCompositionLocalOf { HLight }
val LocalHType = staticCompositionLocalOf { hType(FontFamily.Default, false) }

object H {
    val c: HColors @Composable @ReadOnlyComposable get() = LocalH.current
    val t: HType @Composable @ReadOnlyComposable get() = LocalHType.current
}

/** A subject's hue slot: its identity band (same hue as in the regular UI, see SubjectIdentity). */
fun hueSlot(subjectId: String): Int = ir.moalem28.app.ui.theme.SubjectIdentity.slot(subjectId)

@Composable
@ReadOnlyComposable
fun subjectBand(id: String): Color = H.c.band(hueSlot(id))

@Composable
@ReadOnlyComposable
fun subjectText(id: String): Color = H.c.text(hueSlot(id))

/** Material scheme for the regular screens the layer reuses (planner, books, …): all solid, no tinted containers. */
private fun materialScheme(h: HColors) = if (!h.dark) lightColorScheme(
    primary = h.accent, onPrimary = h.onBand, primaryContainer = h.accent, onPrimaryContainer = h.onBand,
    secondary = h.band(0), onSecondary = h.onBand, secondaryContainer = h.band(0), onSecondaryContainer = h.onBand,
    tertiary = h.band(5), onTertiary = h.onBand, tertiaryContainer = h.band(5), onTertiaryContainer = h.onBand,
    background = h.bg, onBackground = h.ink, surface = h.bg, onSurface = h.ink, surfaceVariant = h.bg, onSurfaceVariant = h.ink2,
    surfaceTint = Color.Transparent, outline = h.line, outlineVariant = h.line, error = h.bad, onError = h.onOkBad,
    surfaceContainerLowest = h.bg, surfaceContainerLow = h.bg, surfaceContainer = h.bg, surfaceContainerHigh = h.bg, surfaceContainerHighest = h.bg,
    inverseSurface = h.ink, inverseOnSurface = h.bg,
) else darkColorScheme(
    primary = h.text(4), onPrimary = Color.Black, primaryContainer = h.accent, onPrimaryContainer = h.onBand,
    secondary = h.text(0), onSecondary = Color.Black, secondaryContainer = h.band(0), onSecondaryContainer = h.onBand,
    tertiary = h.text(5), onTertiary = Color.Black, tertiaryContainer = h.band(5), onTertiaryContainer = h.onBand,
    background = h.bg, onBackground = h.ink, surface = h.bg, onSurface = h.ink, surfaceVariant = h.bg, onSurfaceVariant = h.ink2,
    surfaceTint = Color.Transparent, outline = h.line, outlineVariant = h.line, error = Color(0xFFFF8A80), onError = Color.Black,
    surfaceContainerLowest = h.bg, surfaceContainerLow = h.bg, surfaceContainer = h.bg, surfaceContainerHigh = h.bg, surfaceContainerHighest = h.bg,
    inverseSurface = h.ink, inverseOnSurface = h.bg,
)

private fun materialType(ff: FontFamily, bold: Boolean): Typography {
    val body = if (bold) FontWeight.Bold else FontWeight.Medium
    fun s(size: Int, line: Int, w: FontWeight = body) = TextStyle(fontFamily = ff, fontSize = size.sp, lineHeight = line.sp, fontWeight = w, textAlign = TextAlign.Start)
    val b = FontWeight.Bold
    return Typography(
        displayLarge = s(28, 36, b), displayMedium = s(26, 34, b), displaySmall = s(24, 32, b),
        headlineLarge = s(21, 29, b), headlineMedium = s(20, 28, b), headlineSmall = s(18, 26, b),
        titleLarge = s(17, 25, b), titleMedium = s(16, 24, b), titleSmall = s(15, 22, b),
        bodyLarge = s(16, 27), bodyMedium = s(15, 25), bodySmall = s(14, 23),
        labelLarge = s(14, 20, b), labelMedium = s(13, 19, b), labelSmall = s(13, 18, b),
    )
}

private val HShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(6.dp), medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp), extraLarge = RoundedCornerShape(12.dp),
)

/**
 * Theme of the Hanofer layer. [textScale] is the «اندازه متن» of small-screen mode. Never less than 1 px per dp
 * (see the file comment), and Persian / RTL always.
 */
@Composable
fun HanoferTheme(dark: Boolean, fontFamily: FontFamily, textScale: Float, prefs: ReadPrefs, content: @Composable () -> Unit) {
    val h = if (dark) HDark else HLight
    ir.moalem28.app.ui.components.AppIcons.bind(androidx.compose.ui.platform.LocalContext.current.resources)
    val d = LocalDensity.current
    val density = remember(d.density, d.fontScale, textScale) { Density(maxOf(1f, d.density), d.fontScale * textScale) }
    val type = remember(fontFamily, prefs.bold) { hType(fontFamily, prefs.bold) }
    val scheme = remember(h) { materialScheme(h) }
    val mtype = remember(fontFamily, prefs.bold) { materialType(fontFamily, prefs.bold) }
    // Drawing code of reused screens (mind-map branches, code cues, More colours) follows these solid hues.
    val harmony = remember(h) { List(8) { h.text(it) } }
    if (Harmony.colors != harmony) Harmony.colors = harmony
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        var cx = view.context
        while (cx is android.content.ContextWrapper && cx !is android.app.Activity) cx = cx.baseContext
        (cx as? android.app.Activity)?.window?.let { w ->
            WindowCompat.getInsetsController(w, view).apply { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
        }
    }
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides density,
        // Lesson text is right-aligned here whatever «تراز متن» says: justify opens wide gaps on a 220-px column.
        LocalReadPrefs provides prefs.copy(align = "right"),
        LocalH provides h,
        LocalHType provides type,
    ) {
        MaterialTheme(colorScheme = scheme, typography = mtype, shapes = HShapes) {
            @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides h.ink,
                androidx.compose.material3.LocalRippleConfiguration provides androidx.compose.material3.RippleConfiguration(color = h.ink),
                content = content,
            )
        }
    }
}

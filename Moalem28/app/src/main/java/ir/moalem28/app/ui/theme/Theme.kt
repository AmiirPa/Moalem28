package ir.moalem28.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalem28.app.R

/** Bundled Persian typeface. */
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_black, FontWeight.Black),
)

// Default accent: a vivid Persian turquoise on warm neutrals.
private val Accent = Color(0xFF00796B)
private val AccentDark = Color(0xFF6FDCCB)

private val LightScheme = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4F1EF),
    onPrimaryContainer = Color(0xFF0E3B36),
    secondary = Accent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDF1F0),
    onSecondaryContainer = Color(0xFF1C2B29),
    tertiary = Accent,
    onTertiary = Color.White,
    background = Color(0xFFFAFAF8),
    onBackground = Color(0xFF1B1C1B),
    surface = Color(0xFFFAFAF8),
    onSurface = Color(0xFF1B1C1B),
    surfaceVariant = Color(0xFFF1F2F0),
    onSurfaceVariant = Color(0xFF63676A),
    surfaceTint = Color.Transparent,
    outline = Color(0xFFD3D7D5),
    outlineVariant = Color(0xFFE6E8E6),
    error = Color(0xFFB0412F),
    onError = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F7F5),
    surfaceContainer = Color(0xFFF4F5F3),
    surfaceContainerHigh = Color(0xFFEFF0EE),
    surfaceContainerHighest = Color(0xFFEAEBE9),
)

private val DarkScheme = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF06302A),
    primaryContainer = Color(0xFF1D3834),
    onPrimaryContainer = Color(0xFFCDEAE5),
    secondary = AccentDark,
    onSecondary = Color(0xFF06302A),
    secondaryContainer = Color(0xFF232826),
    onSecondaryContainer = Color(0xFFDDE4E2),
    tertiary = AccentDark,
    onTertiary = Color(0xFF06302A),
    background = Color(0xFF121413),
    onBackground = Color(0xFFE4E6E4),
    surface = Color(0xFF121413),
    onSurface = Color(0xFFE4E6E4),
    surfaceVariant = Color(0xFF1C1F1E),
    onSurfaceVariant = Color(0xFFA4AAA7),
    surfaceTint = Color.Transparent,
    outline = Color(0xFF3B403E),
    outlineVariant = Color(0xFF2A2E2D),
    error = Color(0xFFEFA594),
    onError = Color(0xFF3B0D05),
    surfaceContainerLowest = Color(0xFF0E100F),
    surfaceContainerLow = Color(0xFF161817),
    surfaceContainer = Color(0xFF181B1A),
    surfaceContainerHigh = Color(0xFF1F2221),
    surfaceContainerHighest = Color(0xFF262A28),
)

/** Vivid "correct" / "wrong" colours that keep contrast in light and dark themes. */
val ColorScheme.success: Color get() = if (background.luminance() < 0.5f) Color(0xFF7BD88F) else Color(0xFF1E8E3E)
val ColorScheme.danger: Color get() = if (background.luminance() < 0.5f) Color(0xFFFF8A80) else Color(0xFFD32F2F)
val ColorScheme.isDark: Boolean get() = background.luminance() < 0.5f

/** Reading preferences available everywhere. */
data class ReadPrefs(
    val bold: Boolean = false,
    val highlight: Boolean = true,
    val underline: Boolean = true,
    val align: String = "justify",
    /** Highlight hue in degrees (0..360); presets live in [HighlightPresets]. */
    val hlHue: Float = 52f,
) {
    val textAlign: androidx.compose.ui.text.style.TextAlign get() = when (align) {
        "right" -> androidx.compose.ui.text.style.TextAlign.Right
        "left" -> androidx.compose.ui.text.style.TextAlign.Left
        "center" -> androidx.compose.ui.text.style.TextAlign.Center
        else -> androidx.compose.ui.text.style.TextAlign.Justify
    }
}
val LocalReadPrefs = staticCompositionLocalOf { ReadPrefs() }

/** Colour palettes: id, Persian name, accent for light, accent for dark. */
data class Palette(val id: String, val name: String, val light: Color, val dark: Color)
val Palettes = listOf(
    Palette("firooze", "فیروزه‌ای", Color(0xFF00796B), Color(0xFF6FDCCB)),
    Palette("lajvard", "لاجوردی", Color(0xFF2747C4), Color(0xFF9DB4FF)),
    Palette("zomorrod", "زمردی", Color(0xFF1B8A3A), Color(0xFF8BE0A0)),
    Palette("banafsh", "بنفش", Color(0xFF7B3FD0), Color(0xFFD0B0FF)),
    Palette("golbahi", "گلبهی", Color(0xFFC2185B), Color(0xFFFF9EC2)),
    Palette("narenji", "نارنجی", Color(0xFFC2410C), Color(0xFFFFB27A)),
    Palette("kahroba", "کهربایی", Color(0xFF8F5F00), Color(0xFFFFCF5C)),
    Palette("anari", "اناری", Color(0xFFB3261E), Color(0xFFFF9C93)),
    Palette("nili", "نیلی", Color(0xFF3949AB), Color(0xFFA9B4FF)),
    Palette("ghahve", "قهوه‌ای", Color(0xFF795548), Color(0xFFE0BBA8)),
    Palette("zoghal", "زغالی", Color(0xFF37474F), Color(0xFFB0BEC5)),
)

private fun tinted(base: ColorScheme, accentIn: Color, dark: Boolean): ColorScheme {
    val bg0 = base.background
    fun mixRaw(t: Float) = lerp(bg0, accentIn, t)
    val bg = mixRaw(if (dark) 0.03f else 0.018f)
    // One family: the accent, a desaturated twin (secondary) and a near neighbour (tertiary, +14°),
    // each kept at ≥4.5:1 on the background so they can be used for text.
    // Text sits on the background and on cards (surfaceContainer), so colours are checked against the
    // card surface, the less contrasting of the two.
    val card = mixRaw(if (dark) 0.08f else 0.055f)
    val accent = fixContrast(accentIn, card, 4.5f)
    val on = readableOn(accent)
    fun mix(t: Float) = lerp(bg0, accent, t)
    val sec = fixContrast(shiftHueSat(accent, 0f, 0.55f), card, 4.5f)
    val ter = fixContrast(shiftHueSat(accent, 14f, 0.75f), card, 4.5f)
    val pc = mix(if (dark) 0.26f else 0.16f)
    val sc = lerp(bg0, sec, if (dark) 0.22f else 0.14f)
    val tc = lerp(bg0, ter, if (dark) 0.22f else 0.14f)
    fun onC(c: Color, container: Color) = fixContrast(if (dark) lerp(c, Color.White, 0.6f) else lerp(c, Color.Black, 0.55f), container, 4.5f)
    val ink = base.onBackground
    return base.copy(
        primary = accent, onPrimary = on,
        primaryContainer = pc, onPrimaryContainer = onC(accent, pc),
        secondary = sec, onSecondary = readableOn(sec),
        secondaryContainer = sc, onSecondaryContainer = onC(sec, sc),
        tertiary = ter, onTertiary = readableOn(ter),
        tertiaryContainer = tc, onTertiaryContainer = onC(ter, tc),
        background = bg,
        surface = bg,
        surfaceContainerLow = mix(if (dark) 0.06f else 0.04f),
        surfaceContainer = mix(if (dark) 0.08f else 0.055f),
        surfaceVariant = mix(if (dark) 0.09f else 0.07f),
        // Visible borders: outline ≥3:1 (non-text), outlineVariant a clear but quiet divider.
        outline = fixContrast(lerp(bg, ink, 0.38f), bg, 3f),
        outlineVariant = fixContrast(lerp(bg, ink, 0.18f), bg, 1.6f),
    )
}

private fun typography(ff: FontFamily, bold: Boolean, align: androidx.compose.ui.text.style.TextAlign): Typography {
    val body = if (bold) FontWeight.SemiBold else FontWeight.Normal
    fun s(size: Int, line: Int, w: FontWeight = body) =
        TextStyle(fontFamily = ff, fontSize = size.sp, lineHeight = line.sp, fontWeight = w)
    val b = if (bold) FontWeight.Black else FontWeight.Bold
    return Typography(
        displayLarge = s(52, 64, b),
        displayMedium = s(44, 56, b),
        displaySmall = s(34, 46, b),
        headlineLarge = s(28, 40, b),
        headlineMedium = s(25, 36, b),
        headlineSmall = s(22, 34, b),
        titleLarge = s(19, 30, b),
        titleMedium = s(16, 27, b),
        titleSmall = s(15, 24, if (bold) FontWeight.Bold else FontWeight.Medium),
        bodyLarge = s(16, 30).copy(textAlign = align),
        bodyMedium = s(14, 25).copy(textAlign = align),
        bodySmall = s(13, 22).copy(textAlign = align),
        labelLarge = s(14, 20, if (bold) FontWeight.Bold else FontWeight.Medium),
        labelMedium = s(12, 18, if (bold) FontWeight.Bold else FontWeight.Medium),
        labelSmall = s(11, 16, if (bold) FontWeight.Bold else FontWeight.Medium),
    )
}

/**
 * Small-screen mode (240×320 keypad phones): tighter line heights, smaller headings, and no thin weights:
 * body text is Medium (SemiBold with «متن پررنگ»), headings Bold.
 */
private fun compactTypography(ff: FontFamily, bold: Boolean, align: androidx.compose.ui.text.style.TextAlign): Typography {
    val body = if (bold) FontWeight.SemiBold else FontWeight.Medium
    fun s(size: Int, line: Int, w: FontWeight = body) =
        TextStyle(fontFamily = ff, fontSize = size.sp, lineHeight = line.sp, fontWeight = w)
    val b = FontWeight.Bold
    return Typography(
        displayLarge = s(30, 38, b),
        displayMedium = s(26, 34, b),
        displaySmall = s(23, 31, b),
        headlineLarge = s(21, 29, b),
        headlineMedium = s(19, 27, b),
        headlineSmall = s(18, 26, b),
        titleLarge = s(16, 24, b),
        titleMedium = s(15, 22, b),
        titleSmall = s(14, 21, b),
        bodyLarge = s(15, 25).copy(textAlign = align),
        bodyMedium = s(14, 23).copy(textAlign = align),
        bodySmall = s(13, 21).copy(textAlign = align),
        labelLarge = s(14, 19, b),
        labelMedium = s(12, 17, b),
        labelSmall = s(11, 15, FontWeight.Medium),
    )
}

/** Higher contrast for small, dim TFT screens: pure background, darker secondary text, stronger borders. */
private fun highContrast(c: ColorScheme, dark: Boolean): ColorScheme {
    val bg = if (dark) Color.Black else Color.White
    val ink = if (dark) Color.White else Color(0xFF0B0C0B)
    return c.copy(
        background = bg, surface = bg, onBackground = ink, onSurface = ink,
        onSurfaceVariant = lerp(c.onSurfaceVariant, ink, 0.6f),
        surfaceContainerLow = lerp(bg, c.primary, if (dark) 0.10f else 0.05f),
        surfaceContainer = lerp(bg, c.primary, if (dark) 0.13f else 0.07f),
        outline = lerp(c.outline, ink, 0.45f),
        outlineVariant = lerp(c.outlineVariant, ink, 0.35f),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun Moalem28Theme(
    dark: Boolean,
    fontFamily: FontFamily,
    fontScale: Float,
    paletteId: String = "firooze",
    customColor: Long = 0xFF00897BL,
    prefs: ReadPrefs = ReadPrefs(),
    compact: Boolean = false,
    content: @Composable () -> Unit,
) {
    val d = LocalDensity.current
    val ctx = LocalContext.current
    ir.moalem28.app.ui.components.AppIcons.bind(ctx.resources)
    val base = if (dark) DarkScheme else LightScheme
    // Perf: the scheme and typography are rebuilt only when their inputs change. They used to be new objects on
    // every recomposition of the root (every saved setting / progress tick), which made MaterialTheme invalidate
    // every Text and colour reader in the whole app.
    val scheme0 = remember(dark, paletteId, customColor, ctx) { when {
        paletteId == "dynamic" && android.os.Build.VERSION.SDK_INT >= 31 ->
            (if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)).let {
                // Keep the dynamic scheme in one family too: no unrelated tertiary hue.
                it.copy(
                    surfaceTint = Color.Transparent,
                    tertiary = it.secondary, onTertiary = it.onSecondary,
                    tertiaryContainer = it.secondaryContainer, onTertiaryContainer = it.onSecondaryContainer,
                )
            }
        paletteId == "custom" -> {
            val c = Color(customColor.toInt())
            tinted(base, if (dark) lerp(c, Color.White, 0.45f) else c, dark)
        }
        else -> {
            val p = Palettes.firstOrNull { it.id == paletteId } ?: Palettes.first()
            tinted(base, if (dark) p.dark else p.light, dark)
        }
    } }
    val scheme = remember(scheme0, compact, dark) { if (compact) highContrast(scheme0, dark) else scheme0 }
    // Publish the harmony for drawing code (Vivid) and match the system bar icons to the theme.
    val harmonyNow = remember(scheme.primary, scheme.surfaceContainer, dark) { harmonyList(scheme.primary, dark, scheme.surfaceContainer) }
    if (Harmony.colors != harmonyNow) Harmony.colors = harmonyNow
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            var cx = view.context
            while (cx is android.content.ContextWrapper && cx !is android.app.Activity) cx = cx.baseContext
            (cx as? android.app.Activity)?.window?.let { w ->
                WindowCompat.getInsetsController(w, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
        }
    }
    val density = remember(d.density, d.fontScale, fontScale) { Density(d.density, d.fontScale * fontScale) }
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides density,
        LocalReadPrefs provides prefs,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = remember(fontFamily, prefs.bold, prefs.textAlign, compact) {
                if (compact) compactTypography(fontFamily, prefs.bold, prefs.textAlign) else typography(fontFamily, prefs.bold, prefs.textAlign)
            },
            shapes = AppShapes,
        ) {
            // Text outside a Surface (e.g. the first-run job picker) inherits this colour,
            // so it stays readable in dark mode instead of defaulting to black.
            // Keypad phones: a strong focus highlight on every Material button / item (D-pad focus must be obvious).
            @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
            CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides scheme.onBackground,
                androidx.compose.material3.LocalRippleConfiguration provides
                    if (compact) androidx.compose.material3.RippleConfiguration(rippleAlpha = CompactRipple) else androidx.compose.material3.RippleConfiguration(),
                content = content,
            )
        }
    }
}

private val CompactRipple = androidx.compose.material.ripple.RippleAlpha(draggedAlpha = 0.16f, focusedAlpha = 0.42f, hoveredAlpha = 0.08f, pressedAlpha = 0.24f)

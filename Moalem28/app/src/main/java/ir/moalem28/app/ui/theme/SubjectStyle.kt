package ir.moalem28.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/*
 * Per-subject visual identity (v2.5 «گرافیک»): every subject has its own clearly different hue, the same in the
 * regular UI and in the Hanofer layer (whose [ir.moalem28.app.ui.hanofer.HHues] use the same ten bands in the
 * same order). Subjects of one domain never share a hue, so a screen of subjects reads as a set of colours instead
 * of one tinted family. The icon of each subject lives in ui/components (subjectIcon).
 *
 * Three tones per hue:
 *  - band  : deep, saturated; white text on it is ≥4.5:1 (gradient headers, emblems, filled buttons)
 *  - band2 : the gradient partner of band (≈ +24° hue), also ≥4.5:1 with white
 *  - text  : the hue as text / strokes on the page (band in light theme, its light twin in dark), ≥4.5:1 on cards
 */

/** Ten saturated bands (blue, green, red, purple, teal, orange, magenta, indigo, brown, cyan). */
val IdentityBands = listOf(
    Color(0xFF1565C0), Color(0xFF2E7D32), Color(0xFFC62828), Color(0xFF6A1B9A), Color(0xFF00695C),
    Color(0xFFBF360C), Color(0xFFAD1457), Color(0xFF283593), Color(0xFF8B4513), Color(0xFF00727F),
)

/** Light twins of [IdentityBands] for text on dark backgrounds. */
val IdentityTwins = listOf(
    Color(0xFF7DBBFF), Color(0xFF7DD87F), Color(0xFFFF8A80), Color(0xFFD59CFF), Color(0xFF4FD8C4),
    Color(0xFFFFAB80), Color(0xFFFF80B8), Color(0xFFA5AEFF), Color(0xFFFFC266), Color(0xFF5CE1EE),
)

object SubjectIdentity {
    /** Band slot of each subject (index into [IdentityBands]); siblings in a domain all differ. */
    private val slots = mapOf(
        // عمومی
        "g_maaref" to 1, "g_info" to 9, "g_law" to 8, "g_iq" to 5, "g_ict" to 0, "g_eng" to 7, "g_fa" to 6, "g_math" to 4,
        // تخصصی مشترک
        "s_asnad" to 2, "s_teach" to 5, "s_edpsy" to 3, "s_measure" to 0, "s_dev" to 6, "s_tech" to 4,
        // آموزگار ابتدایی
        "p_quran" to 1, "p_math" to 0, "p_science" to 4, "p_farsi" to 6, "p_social" to 5,
        // مشاور
        "c_psychopath" to 2, "c_principles" to 9, "c_theory" to 3, "c_psychometric" to 7,
        // مربی تربیتی
        "t_goals" to 5, "t_role" to 0, "t_care" to 2, "t_religion" to 1,
        // علوم دفاعی
        "d_defa_1" to 8, "d_defa_2" to 7, "d_defa_3" to 2, "d_defa_4" to 1,
    )

    /** Slot for [id]: the table above, else the registered order (stable), else a hash. */
    fun slot(id: String): Int {
        slots[id]?.let { return it }
        val n = IdentityBands.size
        return ((SubjectPalette.slot(id) % n) + n) % n
    }

    fun band(id: String): Color = IdentityBands[slot(id)]

    /** Gradient partner of [band]: the hue turned by +24°, kept dark enough for white text. */
    fun band2(id: String): Color = band2Of(band(id))

    fun text(id: String, dark: Boolean, bg: Color): Color =
        fixContrast(if (dark) IdentityTwins[slot(id)] else IdentityBands[slot(id)], bg, 4.5f)
}

private val band2Cache = java.util.concurrent.ConcurrentHashMap<Color, Color>()

/** +24° hue partner of a deep [c], ≥4.5:1 with white text. */
fun band2Of(c: Color): Color = band2Cache.getOrPut(c) { fixContrast(shiftHueSat(c, 24f, 1f), Color.White, 4.5f) }

/** All tones of one subject, for drawing code. */
@Immutable
data class SubjectTones(val band: Color, val band2: Color, val text: Color, val onBand: Color = Color.White)

@Composable
@ReadOnlyComposable
fun subjectTones(id: String): SubjectTones = MaterialTheme.colorScheme.let { cs ->
    // Perf (v2.5.2): one instance per (hue slot, theme surface), so tiles get the same (equal *and* identical) tones
    // object on every composition and no contrast search runs while a grid scrolls.
    val k = TonesKey(SubjectIdentity.slot(id), cs.isDark, cs.surfaceContainer.value) // by slot: tones depend only on it
    SubjectTonesCache[k] ?: SubjectTones(SubjectIdentity.band(id), SubjectIdentity.band2(id), SubjectIdentity.text(id, cs.isDark, cs.surfaceContainer))
        .also { if (SubjectTonesCache.size < 512) SubjectTonesCache[k] = it }
}

/** Tones for a colour that is not a subject (home tiles, callouts): [base] is a deep band colour. */
@Composable
@ReadOnlyComposable
fun tonesOf(base: Color): SubjectTones = MaterialTheme.colorScheme.let { cs ->
    val k = TonesKey(base.value, cs.isDark, cs.surfaceContainer.value)
    BaseTonesCache[k] ?: run {
        val deep = fixContrast(base, Color.White, 4.5f)
        val twin = if (cs.isDark) mixSrgb(deep, Color.White, 0.45f) else deep
        SubjectTones(deep, band2Of(deep), fixContrast(twin, cs.surfaceContainer, 4.5f))
    }.also { if (BaseTonesCache.size < 512) BaseTonesCache[k] = it }
}

private data class TonesKey(val id: Any, val dark: Boolean, val surface: ULong)
private val SubjectTonesCache = java.util.concurrent.ConcurrentHashMap<TonesKey, SubjectTones>()
private val BaseTonesCache = java.util.concurrent.ConcurrentHashMap<TonesKey, SubjectTones>()

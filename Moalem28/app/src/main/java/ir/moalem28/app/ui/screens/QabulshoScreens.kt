package ir.moalem28.app.ui.screens

import ir.moalem28.app.ui.components.AppIcons
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.QDoc
import ir.moalem28.app.data.QIndex
import ir.moalem28.app.data.QLesson
import ir.moalem28.app.data.QQ
import ir.moalem28.app.data.QSubRef
import ir.moalem28.app.data.QSubject
import ir.moalem28.app.data.Qabulsho
import ir.moalem28.app.ui.components.FactSheet
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.theme.isDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * «اپ‌های قبول شو»: three separate apps inside معلم ۲۸, each under its exact Bazaar name and drawn in its own
 * look (the app's own logo and brand colour, cream pages, white cards, Vazirmatn), modelled on the original apps.
 * Routes: qhub → qapp/{app} → qsub/{app}/{sid} → qch/{app}/{sid}/{ci} → qles/{app}/{sid}/{ci}/{li}
 *         qquiz/{app}/{sid}/{ci}/{li} (ci = -1: the whole subject) · qdocs/{app}/{res|iv}
 */

// ───────────────────────── look ─────────────────────────

/** Brand colours read from each app's own icon. */
private fun brandOf(appId: String): Color = when (appId) {
    "dastgahejraei" -> Color(0xFFBD580C)
    "amoozegari" -> Color(0xFF4F0F7A)
    else -> Color(0xFF147A78)
}

private val Cream = Color(0xFFF6F1EE)
private val Gold = Color(0xFFF6C443)

/** The app's own colour scheme; follows معلم ۲۸'s night mode. */
@Composable
private fun QSkin(appId: String, content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.isDark
    val b = brandOf(appId)
    val scheme = if (dark) {
        val p = lerp(b, Color.White, 0.35f)
        darkColorScheme(
            primary = p, onPrimary = Color(0xFF111111), primaryContainer = lerp(b, Color.Black, 0.45f), onPrimaryContainer = Color.White,
            secondary = p, tertiary = Color(0xFFE0A93B), background = Color(0xFF141312), onBackground = Color(0xFFEDE7E3),
            surface = Color(0xFF1E1C1B), onSurface = Color(0xFFEDE7E3), surfaceVariant = Color(0xFF2A2725), onSurfaceVariant = Color(0xFFB9B1AC),
            surfaceContainer = Color(0xFF242120), surfaceContainerLow = Color(0xFF1E1C1B), surfaceContainerHigh = Color(0xFF2C2927),
            outline = Color(0xFF4A4542), error = Color(0xFFFF8A80),
        )
    } else {
        lightColorScheme(
            primary = b, onPrimary = Color.White, primaryContainer = lerp(b, Color.White, 0.86f), onPrimaryContainer = lerp(b, Color.Black, 0.35f),
            secondary = b, tertiary = Color(0xFFB7791F), background = Cream, onBackground = Color(0xFF1F1B18),
            surface = Color.White, onSurface = Color(0xFF1F1B18), surfaceVariant = Color(0xFFF1EBE7), onSurfaceVariant = Color(0xFF6E6560),
            surfaceContainer = Color(0xFFF3EEEA), surfaceContainerLow = Color.White, surfaceContainerHigh = Color(0xFFEDE6E1),
            outline = Color(0xFFE3DAD4), error = Color(0xFFC62828),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)
}

private val imgCache = HashMap<String, ImageBitmap>()

@Composable
private fun assetBitmap(path: String): ImageBitmap? {
    val ctx = LocalContext.current
    val v by produceState(synchronized(imgCache) { imgCache[path] }, path) {
        if (value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching { ctx.assets.open(path).use { BitmapFactory.decodeStream(it).asImageBitmap() } }.getOrNull()
                ?.also { synchronized(imgCache) { imgCache[path] = it } }
        }
    }
    return v
}

/** The app's real launcher icon (assets/qabulsho/<app>/app.png). */
@Composable
private fun AppIcon(appId: String, size: androidx.compose.ui.unit.Dp) {
    val bmp = assetBitmap("qabulsho/$appId/app.png")
    val shape = RoundedCornerShape(size * 0.24f)
    if (bmp != null) Image(bmp, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
    else Box(Modifier.size(size).clip(shape).background(brandOf(appId)))
}

@Composable
private fun qIndex(appId: String): QIndex? {
    val ctx = LocalContext.current
    val v by produceState<QIndex?>(null, appId) { value = withContext(Dispatchers.IO) { Qabulsho.index(ctx, appId) } }
    return v
}

@Composable
private fun qSubject(appId: String, sid: String): Pair<Boolean, QSubject?> {
    val ctx = LocalContext.current
    val v by produceState<Pair<Boolean, QSubject?>>(false to null, appId, sid) { value = true to withContext(Dispatchers.IO) { Qabulsho.subject(ctx, appId, sid) } }
    return v
}

/** A page of the app: cream background, title on the right, back arrow on the left (like the original). */
@Composable
private fun QPage(
    appId: String,
    title: String,
    onBack: () -> Unit,
    titleLead: (@Composable () -> Unit)? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    body: LazyListScope.() -> Unit,
) = QSkin(appId) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(cs.background).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            titleLead?.let { it(); Spacer(Modifier.width(10.dp)) }
            Text(title.fa(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.onBackground,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                // Not auto-mirrored: the original app shows ← on the left even in Persian.
                @Suppress("DEPRECATION")
                Icon(Icons.Rounded.ArrowBack, contentDescription = "بازگشت", tint = cs.onBackground)
            }
        }
        header?.let { Column(Modifier.fillMaxWidth()) { it() } }
        LazyColumn(
            Modifier.fillMaxSize(), state = rememberLazyListState(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            body()
            item(key = "__ins") { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

/** White rounded card (the original's list card). [outlined] = warm outline (cards that were locked / highlighted). */
@Composable
private fun QCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, pad: androidx.compose.ui.unit.Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.widthIn(max = 720.dp).fillMaxWidth().clip(shape).background(cs.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(pad),
        content = content,
    )
}

/** Soft rounded icon tile (brand tint), as on the right of every original list row. */
@Composable
private fun QTile(icon: ImageVector, size: androidx.compose.ui.unit.Dp = 44.dp, color: Color = MaterialTheme.colorScheme.primary) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(color.copy(alpha = 0.13f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = color, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
private fun Chevron() {
    // ‹ points left (towards «forward» in RTL), as in the original rows.
    @Suppress("DEPRECATION")
    Icon(Icons.Rounded.KeyboardArrowLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(26.dp))
}

/** A list row: icon tile on the right, title + meta, chevron on the left. */
@Composable
private fun QRow(title: String, meta: String, icon: ImageVector, onClick: () -> Unit) {
    QCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QTile(icon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title.trim().fa(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                if (meta.isNotBlank()) Text(meta.fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(6.dp))
            Chevron()
        }
    }
}

@Composable
private fun QPill(text: String, icon: ImageVector? = null, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.clip(CircleShape).background(if (selected) cs.primary else cs.primary.copy(alpha = 0.10f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, null, tint = if (selected) cs.onPrimary else cs.primary, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text.fa(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (selected) cs.onPrimary else cs.primary)
    }
}

@Composable
private fun SectionHead(text: String) {
    Text(text.fa(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(top = 8.dp, bottom = 2.dp, start = 4.dp))
}

/** «۶ خلاصه | ۲۸۵ نکته | ۳۲۸ تست» card. */
@Composable
private fun StatsCard(vararg stats: Pair<Int, String>) {
    QCard(pad = 16.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            stats.forEachIndexed { i, (n, l) ->
                if (i > 0) Box(Modifier.width(1.dp).height(36.dp).background(MaterialTheme.colorScheme.outline))
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(n.fa(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                    Text(l, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Brand «شروع مطالعه» button with the round play badge. */
@Composable
private fun StartButton(title: String, sub: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.widthIn(max = 720.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(cs.primary).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = cs.onPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(sub.fa(), color = cs.onPrimary.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(46.dp).clip(CircleShape).background(cs.onPrimary.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, tint = cs.onPrimary, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun Loading() {
    Column(Modifier.fillMaxWidth().padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(8.dp))
        Text("در حال بارگذاری…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun subjectIcon(id: String, past: Boolean): ImageVector = when {
    past -> AppIcons.Past
    "zaban" in id || "english" in id -> AppIcons.subject("g_eng")
    "islamic" in id -> AppIcons.subject("g_maaref")
    "quran" in id -> AppIcons.subject("p_quran")
    "general" in id || "motaleat" in id -> AppIcons.subject("g_info")
    "law" in id || "asnad" in id -> AppIcons.subject("g_law")
    "intelligence" in id || "ravan" in id -> AppIcons.subject("s_edpsy")
    "computer" in id || "fanavari" in id -> AppIcons.subject("g_ict")
    "persian" in id || "farsi" in id -> AppIcons.subject("g_fa")
    "math" in id || "riazi" in id -> AppIcons.subject("g_math")
    "olum" in id -> AppIcons.subject("p_science")
    "tarbiat" in id -> AppIcons.subject("t_role")
    "ravesh" in id -> AppIcons.subject("s_teach")
    "sanjesh" in id -> AppIcons.subject("s_measure")
    else -> AppIcons.NavLessons
}

/** Deep cover colours of the subject tiles (the original's dark cover cards). */
private val Covers = listOf(0xFF2F5F66, 0xFF3A4A5E, 0xFF7A5C2A, 0xFF3D3F6E, 0xFF5B3B5E, 0xFF2E5B45, 0xFF6B3A32, 0xFF35566E).map { Color(it) }

// ───────────────────────── hub (معلم ۲۸ side) ─────────────────────────

/** The section: three cards, one per app, each with its real icon, opening that app on its own. */
@Composable
fun QHubScreen(nav: NavHostController) {
    val ctx = LocalContext.current
    val indexes by produceState<List<QIndex?>>(emptyList()) {
        value = withContext(Dispatchers.IO) { Qabulsho.apps.map { Qabulsho.index(ctx, it.id) } }
    }
    ScreenList(title = "اپ‌های قبول شو", subtitle = "سه اپلیکیشن کامل، هر کدام جدا", onBack = { nav.popBackStack() }) {
        Qabulsho.apps.forEachIndexed { i, app ->
            item(key = "app_${app.id}") {
                val idx = indexes.getOrNull(i)
                // The original app itself when this phone can run it; otherwise the built-in version.
                FancyCard(onClick = { if (!ir.moalem28.app.qflutter.QFlutter.open(ctx, app.id)) nav.go("qapp/${app.id}") }, accent = brandOf(app.id)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.id, 60.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (idx != null) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${idx.subjectCount.fa()} درس • ${idx.n.fa()} تست" + (if (idx.interview != null) " • مصاحبه" else ""),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        item(key = "note") {
            Text(
                "محتوای کامل هر سه اپ، بدون قفل. فقط برای استفاده شخصی.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

// ───────────────────────── one app ─────────────────────────

/** The app's home (its «منابع»): brand header with logo, section tabs, subject cover grid, resources, interview. */
@Composable
fun QAppScreen(appId: String, nav: NavHostController) {
    val idx = qIndex(appId)
    val app = Qabulsho.apps.firstOrNull { it.id == appId }
    var tab by rememberSaveable(appId) { mutableStateOf(0) }
    QPage(
        appId, title = idx?.name ?: app?.name ?: "قبول شو", onBack = { nav.popBackStack() },
        titleLead = { AppIcon(appId, 34.dp) },
    ) {
        if (idx == null) { item(key = "ld") { Loading() }; return@QPage }
        item(key = "hero") { AppHero(appId, idx) }
        val tabs = idx.groups.map { it.t } + listOfNotNull(if (idx.interview != null) "مصاحبه" else null)
        item(key = "tabs") {
            Row(Modifier.widthIn(max = 720.dp).fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, t -> QPill(t, selected = tab == i, onClick = { tab = i }) }
            }
        }
        val g = idx.groups.getOrNull(tab)
        if (g != null) {
            item(key = "gh$tab") { SectionHead(g.t) }
            g.s.chunked(2).forEachIndexed { r, pair ->
                item(key = "row${tab}_$r") {
                    Row(Modifier.widthIn(max = 720.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEachIndexed { k, s -> CoverTile(s, Covers[(r * 2 + k + tab * 3) % Covers.size], Modifier.weight(1f)) { nav.go("qsub/$appId/${s.id}") } }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (tab == 0) idx.resources?.let { res ->
                item(key = "res") { QRow(res.t.ifBlank { "منابع آزمون" }, "کتاب‌ها و امتیاز هر درس، طبق دفترچه", Icons.Rounded.MenuBook) { nav.go("qdocs/$appId/res") } }
            }
        } else if (idx.interview != null) {
            item(key = "ivh") { SectionHead(idx.interview.t) }
            item(key = "iv") { QRow("راهنمای کامل مصاحبه", "${idx.interview.i.size.fa()} بخش • امتیازها، مدارک، سؤال و پاسخ، ایفای نقش", Icons.Rounded.RecordVoiceOver) { nav.go("qdocs/$appId/iv") } }
        }
    }
}

/** Brand header card: logo, catalogue title and totals (like the original «پیشخوان» card). */
@Composable
private fun AppHero(appId: String, idx: QIndex) {
    val cs = MaterialTheme.colorScheme
    val b = brandOf(appId)
    Column(
        Modifier.widthIn(max = 720.dp).fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(b, lerp(b, Color.Black, 0.25f)))).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("منابع", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                Text(idx.catalog.ifBlank { idx.name }, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(buildAnnotatedString {
                    val n = idx.name
                    val k = n.lastIndexOf("قبول شو")
                    if (k >= 0) { append(n.substring(0, k)); withStyle(SpanStyle(color = Gold, fontWeight = FontWeight.Black)) { append("قبول شو") } } else append(n)
                }, color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                assetBitmap("qabulsho/$appId/logo.png")?.let { Image(it, null, Modifier.size(58.dp), contentScale = ContentScale.Fit) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chapters = idx.groups.sumOf { g -> g.s.sumOf { it.nc } }
            listOf(Icons.Rounded.MenuBook to "${idx.subjectCount.fa()}" to "درس", Icons.Rounded.Layers to chapters.fa() to "فصل", Icons.Rounded.Quiz to idx.n.fa() to "تست",
                Icons.Rounded.LockOpen to "همه" to "باز").forEach { (ic, label) ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.14f)).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(ic.first, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text(ic.second, color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(label, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/** Subject cover card: deep colour tile with a big icon, title and «N بخش · M تست» under it. */
@Composable
private fun CoverTile(s: QSubRef, col: Color, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(cs.surface).clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1.35f).background(Brush.linearGradient(listOf(lerp(col, Color.White, 0.12f), lerp(col, Color.Black, 0.25f)))),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(subjectIcon(s.id, s.x == "past"), null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(s.t.fa(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text("${s.nc.fa()} بخش • ${s.n.fa()} تست", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}

// ───────────────────────── subject / chapter ─────────────────────────

/** A subject, like the original subject page: title + icon, progress line, stats, «شروع مطالعه», chapters. */
@Composable
fun QSubjectScreen(appId: String, sid: String, nav: NavHostController) {
    val idx = qIndex(appId)
    val (done, sub) = qSubject(appId, sid)
    val ref = idx?.subjectRef(sid)
    QPage(appId, title = "", onBack = { nav.popBackStack() }) {
        if (sub == null) { item(key = "ld") { if (done) Text("این درس پیدا نشد.", Modifier.padding(20.dp)) else Loading() }; return@QPage }
        val lessons = sub.c.flatMap { it.l }
        val nSum = lessons.sumOf { it.s.size }
        val nTip = lessons.sumOf { it.k.size }
        val nQ = lessons.sumOf { it.q.size }
        item(key = "head") {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(sub.t.fa(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    QTile(subjectIcon(sid, ref?.x == "past"), 52.dp)
                }
                ref?.d?.takeIf { it.isNotBlank() }?.let { Spacer(Modifier.height(8.dp)); Text(it.fa(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("۰٪ پیشرفت", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outline))
                }
            }
        }
        item(key = "stats") { StatsCard(nSum to "خلاصه", nTip to "نکته", nQ to "تست") }
        val first = sub.c.firstOrNull()
        if (first != null) item(key = "start") { StartButton("شروع مطالعه", first.l.firstOrNull()?.t ?: first.t) { nav.go("qles/$appId/$sid/0/0") } }
        item(key = "chips") {
            Row(Modifier.widthIn(max = 720.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (nQ > 0) QPill("همه تست‌ها ${nQ.fa()}", Icons.Rounded.Quiz, onClick = { nav.go("qquiz/$appId/$sid/-1/0") })
                if (nTip > 0) QPill("همه نکته‌ها ${nTip.fa()}", Icons.Rounded.Lightbulb)
            }
        }
        item(key = "booksh") { SectionHead(if (ref?.x == "past") "دفترچه و درس‌ها" else "کتاب‌ها و منابع") }
        sub.c.forEachIndexed { ci, ch ->
            item(key = "c$ci") {
                val q = ch.l.sumOf { it.q.size }
                QRow(ch.t, "${ch.l.size.fa()} بخش • ${q.fa()} تست", if (ref?.x == "past") Icons.Rounded.History else Icons.Rounded.MenuBook) {
                    nav.go(if (ch.l.size == 1) "qles/$appId/$sid/$ci/0" else "qch/$appId/$sid/$ci")
                }
            }
        }
    }
}

/** A chapter with several sections (جلسه‌ها). */
@Composable
fun QChapterScreen(appId: String, sid: String, ci: Int, nav: NavHostController) {
    val (done, sub) = qSubject(appId, sid)
    val ch = sub?.c?.getOrNull(ci)
    QPage(appId, title = ch?.t ?: "", onBack = { nav.popBackStack() }) {
        if (ch == null) { item(key = "ld") { if (done) Text("پیدا نشد.", Modifier.padding(20.dp)) else Loading() }; return@QPage }
        item(key = "stats") { StatsCard(ch.l.sumOf { it.s.size } to "خلاصه", ch.l.sumOf { it.k.size } to "نکته", ch.l.sumOf { it.q.size } to "تست") }
        ch.l.forEachIndexed { li, l ->
            item(key = "l$li") {
                val parts = listOfNotNull(
                    if (l.s.isNotEmpty()) "${l.s.size.fa()} خلاصه" else null,
                    if (l.k.isNotEmpty()) "${l.k.size.fa()} نکته" else null,
                    if (l.q.isNotEmpty()) "${l.q.size.fa()} تست" else null,
                )
                QCard(onClick = { nav.go("qles/$appId/$sid/$ci/$li") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                            Text((li + 1).fa(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.t.trim().fa(), fontWeight = FontWeight.Bold)
                            Text(parts.joinToString(" • "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Chevron()
                    }
                }
            }
        }
    }
}

// ───────────────────────── lesson ─────────────────────────

/** A lesson with the original's three icon tabs: خلاصه · نکات · تست‌ها. */
@Composable
fun QLessonScreen(appId: String, sid: String, ci: Int, li: Int, nav: NavHostController) {
    val (done, sub) = qSubject(appId, sid)
    val l = sub?.c?.getOrNull(ci)?.l?.getOrNull(li)
    val tabs = l?.let { buildList { if (it.s.isNotEmpty() || it.r.isNotEmpty()) add(0); if (it.k.isNotEmpty()) add(1); if (it.q.isNotEmpty()) add(2) } } ?: emptyList()
    var tab by rememberSaveable(appId, sid, ci, li) { mutableStateOf(-1) }
    val cur = tab.takeIf { it in tabs } ?: tabs.firstOrNull() ?: 0
    QPage(
        appId, title = l?.t?.trim() ?: "", onBack = { nav.popBackStack() },
        header = {
            if (l != null) LessonTabs(cur, l) { tab = it }
        },
    ) {
        if (l == null) { item(key = "ld") { if (done) Text("این بخش پیدا نشد.", Modifier.padding(20.dp)) else Loading() }; return@QPage }
        when (cur) {
            0 -> {
                l.s.forEachIndexed { i, d -> item(key = "s$i") { PaperCard(d) } }
                if (l.r.isNotEmpty()) {
                    item(key = "rh") { SectionHead("مرور سریع و فرمول‌ها") }
                    l.r.forEachIndexed { i, d -> item(key = "r$i") { TipCard(d, null, Icons.Rounded.Functions) } }
                }
            }
            1 -> l.k.forEachIndexed { i, d -> item(key = "k$i") { TipCard(d, i, Icons.Rounded.Lightbulb) } }
            else -> {
                item(key = "qstart") { StartButton("شروع تست", "${l.q.size.fa()} سؤال با پاسخ تشریحی") { nav.go("qquiz/$appId/$sid/$ci/$li") } }
                l.q.take(60).forEachIndexed { i, q -> item(key = "qp$i") { QuestionPreview(i, q) } }
                if (l.q.size > 60) item(key = "qmore") {
                    Text("${(l.q.size - 60).fa()} سؤال دیگر در «شروع تست»", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
private fun LessonTabs(cur: Int, l: QLesson, onTab: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(cs.surface)) {
        Row(Modifier.fillMaxWidth()) {
            listOf(Triple(0, "خلاصه", Icons.Rounded.MenuBook), Triple(1, "نکات", Icons.Rounded.Lightbulb), Triple(2, "تست‌ها", Icons.Rounded.HelpOutline)).forEach { (i, label, ic) ->
                val enabled = when (i) { 0 -> l.s.isNotEmpty() || l.r.isNotEmpty(); 1 -> l.k.isNotEmpty(); else -> l.q.isNotEmpty() }
                val sel = cur == i
                val col = when { sel -> cs.primary; enabled -> cs.onSurfaceVariant; else -> cs.onSurfaceVariant.copy(alpha = 0.35f) }
                Column(
                    Modifier.weight(1f).then(if (enabled) Modifier.clickable { onTab(i) } else Modifier).padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(ic, null, tint = col, modifier = Modifier.size(24.dp))
                    Text(label, color = col, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.width(44.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (sel) cs.primary else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(cs.outline))
    }
}

/** Summary on warm «paper», as in the original reader. */
@Composable
private fun PaperCard(d: QDoc) {
    val cs = MaterialTheme.colorScheme
    val paper = if (cs.isDark) Color(0xFF221F1A) else Color(0xFFFFFBF2)
    val shape = RoundedCornerShape(14.dp)
    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().clip(shape).background(paper).border(1.dp, cs.outline, shape).padding(16.dp)) {
        if (d.t.isNotBlank()) {
            Text(d.t.fa(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.primary)
            Spacer(Modifier.height(10.dp))
        }
        FactSheet(d.b, accent = cs.primary, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Test-tip card with the «مهم» badge. */
@Composable
private fun TipCard(d: QDoc, n: Int?, icon: ImageVector) {
    val cs = MaterialTheme.colorScheme
    QCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(CircleShape).background(cs.error.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = cs.error, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
                Text(if (n != null) "مهم • ${(n + 1).fa()}" else "مرور", color = cs.error, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (d.t.isNotBlank() && d.t.trim() != d.b.trim()) {
            Spacer(Modifier.height(8.dp))
            Text(d.t.fa(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(6.dp))
        FactSheet(d.b, accent = cs.primary)
    }
}

private val Letters = listOf("الف", "ب", "ج", "د", "ه", "و")

@Composable
private fun QuestionPreview(i: Int, q: QQ) {
    var open by rememberSaveable(q.q) { mutableStateOf(false) }
    QCard(onClick = { open = !open }) {
        Text("${(i + 1).fa()}. ${q.q.fa()}", fontWeight = FontWeight.SemiBold, maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
        if (open) { Spacer(Modifier.height(10.dp)); QuestionBody(q, revealed = true, picked = -1, onPick = null, showPrompt = false) }
    }
}

@Composable
private fun QuestionBody(q: QQ, revealed: Boolean, picked: Int, onPick: ((Int) -> Unit)?, showPrompt: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    val green = Color(0xFF2E7D32)
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        q.p?.let { PaperCard(QDoc("متن", it)) }
        if (showPrompt) Text(q.q.fa(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        q.o.forEachIndexed { i, o ->
            val right = revealed && i == q.a
            val wrong = revealed && i == picked && i != q.a
            val shape = RoundedCornerShape(14.dp)
            val bg = when { right -> green.copy(alpha = 0.10f); wrong -> cs.error.copy(alpha = 0.10f); else -> cs.surfaceContainer }
            val br = when { right -> green; wrong -> cs.error; else -> Color.Transparent }
            Row(
                Modifier.fillMaxWidth().clip(shape).background(bg).border(1.dp, br, shape)
                    .then(if (onPick != null && !revealed) Modifier.clickable { onPick(i) } else Modifier)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(cs.surface), contentAlignment = Alignment.Center) {
                    Text(Letters.getOrElse(i) { (i + 1).fa() }, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.width(10.dp))
                Text(o.fa(), modifier = Modifier.weight(1f))
                if (right) Icon(Icons.Rounded.CheckCircle, null, tint = green)
                if (wrong) Icon(Icons.Rounded.Cancel, null, tint = cs.error)
            }
        }
        if (revealed) {
            val ok = picked >= 0 && picked == q.a
            val shape = RoundedCornerShape(14.dp)
            Column(Modifier.fillMaxWidth().clip(shape).background(if (ok || picked < 0) green.copy(alpha = 0.07f) else cs.error.copy(alpha = 0.06f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (picked >= 0) Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (ok) Icons.Rounded.CheckCircleOutline else Icons.Rounded.HighlightOff, null, tint = if (ok) green else cs.error, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(if (ok) "آفرین، درست جواب دادی" else "پاسخ تو درست نبود", color = if (ok) green else cs.error, fontWeight = FontWeight.Bold)
                }
                if (q.a in q.o.indices) {
                    Text("گزینه صحیح", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text("${Letters.getOrElse(q.a) { "" }}) ${q.o[q.a]}".fa(), style = MaterialTheme.typography.bodyMedium)
                }
                q.e?.takeIf { it.isNotBlank() }?.let { Text(if (q.o.isEmpty()) "پاسخ تشریحی" else "توضیح پاسخ", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge); FactSheet(it) }
                q.t?.takeIf { it.isNotBlank() }?.let { Text("نکته تستی", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, color = cs.tertiary); Text(it.fa(), style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}

// ───────────────────────── quiz ─────────────────────────

/** Quiz like the original: number strip, one question card, instant answer, قبلی / بعدی at the bottom. */
@Composable
fun QQuizScreen(appId: String, sid: String, ci: Int, li: Int, nav: NavHostController) {
    val (done, sub) = qSubject(appId, sid)
    val qs = remember(sub, ci, li) {
        if (ci < 0) sub?.c?.flatMap { c -> c.l.flatMap { it.q } }.orEmpty() else sub?.c?.getOrNull(ci)?.l?.getOrNull(li)?.q.orEmpty()
    }
    val title = if (ci < 0) sub?.t ?: "" else sub?.c?.getOrNull(ci)?.l?.getOrNull(li)?.t?.trim() ?: ""
    var pos by rememberSaveable(appId, sid, ci, li) { mutableStateOf(0) }
    var picks by rememberSaveable(appId, sid, ci, li) { mutableStateOf(listOf<Int>()) }
    var shown by rememberSaveable(appId, sid, ci, li) { mutableStateOf(false) }
    val finished = qs.isNotEmpty() && pos >= qs.size
    QSkin(appId) {
        val cs = MaterialTheme.colorScheme
        Column(Modifier.fillMaxSize().background(cs.background)) {
            Box(Modifier.weight(1f)) {
                QPage(appId, title = title, onBack = { nav.popBackStack() }, header = {
                    if (qs.isNotEmpty() && !finished) {
                        Column(Modifier.fillMaxWidth().background(cs.surface).padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text("سؤال ${(pos + 1).fa()} از ${qs.size.fa()} • ${picks.count { it >= 0 }.fa()} پاسخ", style = MaterialTheme.typography.labelLarge, color = cs.primary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(cs.outline)) {
                                Box(Modifier.fillMaxWidth((pos + 1f) / qs.size).fillMaxHeight().clip(CircleShape).background(cs.primary))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val from = (pos - 3).coerceAtLeast(0); val to = (from + 12).coerceAtMost(qs.size)
                                for (k in from until to) {
                                    val p = picks.getOrNull(k) ?: -1
                                    val bg = when { k == pos -> cs.primary; p >= 0 && p == qs[k].a -> Color(0xFF2E7D32).copy(alpha = 0.15f); p >= 0 -> cs.error.copy(alpha = 0.12f); else -> cs.surfaceContainer }
                                    Box(Modifier.size(32.dp).clip(CircleShape).background(bg).clickable { pos = k; shown = false }, contentAlignment = Alignment.Center) {
                                        Text((k + 1).fa(), style = MaterialTheme.typography.labelMedium, color = if (k == pos) cs.onPrimary else cs.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }) {
                    if (sub == null) { item(key = "ld") { if (done) Text("تستی پیدا نشد.", Modifier.padding(20.dp)) else Loading() }; return@QPage }
                    if (qs.isEmpty()) { item(key = "none") { Text("این بخش تست ندارد.", Modifier.padding(20.dp)) }; return@QPage }
                    if (finished) {
                        val gradable = qs.indices.filter { qs[it].a >= 0 }
                        val right = gradable.count { picks.getOrNull(it) == qs[it].a }
                        val wrong = gradable.count { (picks.getOrNull(it) ?: -1) >= 0 && picks[it] != qs[it].a }
                        val pct = if (gradable.isEmpty()) 0 else (right * 3 - wrong) * 100 / (gradable.size * 3)
                        item(key = "res") {
                            QCard(pad = 18.dp) {
                                Text("کارنامه", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                                Spacer(Modifier.height(10.dp))
                                Text("${pct.fa()}٪", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = cs.primary)
                                Text("درصد با احتساب نمره منفی", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            }
                        }
                        item(key = "st") { StatsCard(right to "درست", wrong to "غلط", (gradable.size - right - wrong) to "نزده") }
                        item(key = "again") { StartButton("دوباره از اول", "${qs.size.fa()} سؤال") { pos = 0; picks = emptyList(); shown = false } }
                        return@QPage
                    }
                    val q = qs[pos]
                    val picked = picks.getOrNull(pos) ?: -1
                    item(key = "q$pos") {
                        QCard(pad = 16.dp) {
                            q.y?.let { Text(it.fa(), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant); Spacer(Modifier.height(4.dp)) }
                            QuestionBody(q, shown || picked >= 0, picked, onPick = { i -> picks = List(maxOf(picks.size, pos + 1)) { k -> if (k == pos) i else picks.getOrNull(k) ?: -1 } })
                        }
                    }
                }
            }
            if (qs.isNotEmpty() && !finished) {
                val picked = picks.getOrNull(pos) ?: -1
                Row(
                    Modifier.fillMaxWidth().background(cs.surface).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    BarButton("بعدی", filled = true, modifier = Modifier.weight(1.3f)) { pos++; shown = false }
                    if (!shown && picked < 0) BarButton("پاسخ", modifier = Modifier.weight(1f)) { shown = true }
                    BarButton("قبلی", enabled = pos > 0, modifier = Modifier.weight(1f)) { pos--; shown = false }
                }
            }
        }
    }
}

@Composable
private fun BarButton(text: String, filled: Boolean = false, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.height(48.dp).clip(shape).background(if (filled) cs.primary else Color.Transparent).border(1.dp, if (filled) cs.primary else cs.outline, shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontWeight = FontWeight.Bold, color = when { filled -> cs.onPrimary; enabled -> cs.onSurface; else -> cs.onSurfaceVariant.copy(alpha = 0.4f) })
    }
}

// ───────────────────────── resources / interview ─────────────────────────

/** «منابع آزمون، طبق دفترچه» (res) or the interview guide (iv). */
@Composable
fun QDocsScreen(appId: String, kind: String, nav: NavHostController) {
    val idx = qIndex(appId)
    val d = if (kind == "iv") idx?.interview else idx?.resources
    QPage(appId, title = if (kind == "iv") "مصاحبه" else (d?.t?.ifBlank { null } ?: "منابع آزمون"), onBack = { nav.popBackStack() }) {
        if (d == null) { item(key = "ld") { Loading() }; return@QPage }
        if (kind == "res") {
            d.i.forEachIndexed { i, doc -> item(key = "d$i") { ResourceCard(doc) { sid -> nav.go("qsub/$appId/$sid") } } }
            return@QPage
        }
        item(key = "ivt") { Text(d.t.fa(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) }
        var lastGroup: String? = null
        d.i.forEachIndexed { i, doc ->
            val g = doc.g
            if (g != null && g != lastGroup) item(key = "g$i") { SectionHead(g) }
            lastGroup = g
            val title = if (g != null) doc.t.removePrefix(g).removePrefix(" — ").ifBlank { doc.t } else doc.t
            item(key = "d$i") { DocCard(title, doc.b, open0 = i == 0) }
        }
    }
}

/** One resource: title, «عمومی» / «۲۶ امتیاز» pills, the books, and a link to the subject. */
@Composable
private fun ResourceCard(doc: QDoc, onOpen: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val lines = doc.b.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val pills = lines.firstOrNull()?.takeIf { "·" in it || "امتیاز" in it }?.split("·")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
    val books = if (pills.isEmpty()) lines else lines.drop(1)
    QCard(pad = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(doc.t.fa(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            QTile(Icons.Rounded.MenuBook, 36.dp)
        }
        if (pills.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { pills.forEach { QPill(it) } }
        }
        Spacer(Modifier.height(8.dp))
        books.forEach { b ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.AutoStories, null, tint = cs.primary, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                Spacer(Modifier.width(8.dp))
                Text(b.removePrefix("• ").fa(), style = MaterialTheme.typography.bodyMedium)
            }
        }
        doc.s?.let { sid ->
            Spacer(Modifier.height(8.dp))
            Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpen(sid) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("مطالعه «${doc.t}»".fa(), color = cs.primary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Chevron()
            }
        }
    }
}

@Composable
private fun DocCard(title: String, body: String, open0: Boolean) {
    var open by rememberSaveable(title) { mutableStateOf(open0) }
    val cs = MaterialTheme.colorScheme
    QCard(onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QTile(Icons.Rounded.RecordVoiceOver, 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(title.fa(), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = cs.onSurfaceVariant)
        }
        if (open) { Spacer(Modifier.height(10.dp)); FactSheet(body, accent = cs.primary) }
    }
}

package ir.moalem28.app.ui.screens

import ir.moalem28.app.ui.components.dpadExitField
import ir.moalem28.app.ui.components.compactDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import ir.moalem28.app.ui.components.AppChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import ir.moalem28.app.ui.components.DigitsTransformation
import ir.moalem28.app.data.latinDigits
import androidx.compose.material3.Switch
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import ir.moalem28.app.ui.theme.Palettes
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Typeface
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.AdaptiveGrid
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.theme.HighlightPresets
import ir.moalem28.app.ui.theme.highlightColors
import ir.moalem28.app.ui.theme.isDark
import ir.moalem28.app.ui.theme.readableOn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.theme.Vazirmatn
import java.io.File

@Composable
fun SettingsScreen(st: UserState, vm: AppViewModel, nav: NavHostController) {
    val fonts by vm.fonts.collectAsStateWithLifecycle()
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importFont(uri) }
    var showReset by remember { mutableStateOf(false) }

    ScreenList(title = "ظاهر و تنظیمات", subtitle = "حالت شب، رنگ‌ها، فونت و متن", onBack = { nav.popBackStack() }) {
        item { SectionTitle("صفحه کوچک") }
        item { SmallScreenCard(st, vm) }
        item { SectionTitle("حالت نمایش") }
        item {
            WrapRow(Modifier.padding(horizontal = 16.dp)) {
                listOf(0 to "خودکار", 1 to "روز", 2 to "شب").forEach { (m, l) ->
                    AppChip(selected = st.darkMode == m, onClick = { vm.setDark(m) }, label = { Text(l.fa()) })
                }
            }
        }
        item { SectionTitle("انیمیشن و حرکت") }
        item {
            FancyCard {
                ToggleRow("کاهش حرکت", st.reduceMotion) { vm.setReduceMotion(it) }
                Text(
                    if (st.reduceMotion) "انیمیشن‌های تزئینی خاموش است و جابه‌جایی صفحه‌ها فقط یک محو شدن کوتاه است."
                    else "جابه‌جایی نرم صفحه‌ها، ورود پله‌ای کارت‌ها، شمارنده‌ها و افکت‌های آزمون روشن است. اگر گوشی کند است یا حرکت اذیتت می‌کند، روشنش کن.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val sysReduce by ir.moalem28.app.MainActivity.systemReduceMotion.collectAsStateWithLifecycle()
                if (sysReduce && !st.reduceMotion) Text(
                    "انیمیشن‌های گوشی در تنظیمات سیستم خاموش است؛ برنامه هم حرکت را کم می‌کند.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item { SectionTitle("پالت رنگی") }
        item {
            FancyCard {
                val dyn = android.os.Build.VERSION.SDK_INT >= 31
                val swatchCount = Palettes.size + if (dyn) 1 else 0
                AdaptiveGrid(swatchCount, minCell = 64.dp, spacing = 6.dp, maxColumns = 6) { i ->
                    if (dyn && i == 0) Swatch("پویا", Brush.sweepGradient(listOf(Color(0xFFE57373), Color(0xFFFFD54F), Color(0xFF81C784), Color(0xFF64B5F6), Color(0xFFBA68C8), Color(0xFFE57373))), st.paletteId == "dynamic") { vm.setPalette("dynamic") }
                    else {
                        val p = Palettes[if (dyn) i - 1 else i]
                        Swatch(p.name, Brush.linearGradient(listOf(p.light, p.dark)), st.paletteId == p.id) { vm.setPalette(p.id) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("رنگ دلخواه", fontWeight = FontWeight.Bold)
                var hue by remember { mutableFloatStateOf(FloatArray(3).also { android.graphics.Color.colorToHSV(st.customColor.toInt(), it) }[0]) }
                val custom = Color.hsv(hue, 0.62f, 0.62f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HueSlider(hue, { hue = it }, Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(34.dp).clip(CircleShape).background(custom).border(2.dp, if (st.paletteId == "custom") MaterialTheme.colorScheme.onBackground else Color.Transparent, CircleShape))
                }
                OutlinedButton(onClick = { vm.setCustomColor(custom.toArgb().toLong() and 0xFFFFFFFFL) }) { Text("استفاده از این رنگ") }
            }
        }
        item { SectionTitle("اعداد و چینش متن") }
        item {
            FancyCard {
                Text("شکل اعداد در کل برنامه", fontWeight = FontWeight.Bold)
                WrapRow(Modifier.padding(vertical = 6.dp)) {
                    listOf("fa" to "فارسی ۱۲۳", "ar" to "عربی ١٢٣", "en" to "انگلیسی 123").forEach { (k, l) ->
                        AppChip(selected = st.digits == k, onClick = { vm.setDigits(k) }, label = { Text(l.fa()) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("چینش متن‌ها", fontWeight = FontWeight.Bold)
                WrapRow(Modifier.padding(vertical = 6.dp)) {
                    listOf("justify" to "تراز (دوطرفه)", "right" to "راست‌چین", "center" to "وسط‌چین", "left" to "چپ‌چین").forEach { (k, l) ->
                        AppChip(selected = st.align == k, onClick = { vm.setAlign(k) }, label = { Text(l.fa()) })
                    }
                }
                Text("نمونه: معلم خوب با ${"28".fa()} درس و ${"1406".fa()} ساعت تمرین، آینده می‌سازد. این جمله نشان می‌دهد متن درسنامه با چینش انتخابی چطور دیده می‌شود.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        }
        item { SectionTitle("نوشتار درسنامه") }
        item {
            FancyCard {
                ToggleRow("پررنگ (بولد) کردن همه نوشته‌ها", st.boldText) { vm.setBold(it) }
                ToggleRow("هایلایت نکات مهم", st.highlight) { vm.setHighlight(it) }
                ToggleRow("زیر نکات مهم خط بکش", st.underline) { vm.setUnderline(it) }
                Text("نکات مهم = بخش‌های پررنگ متن و کادرهای «نکته تستی». بین فصل‌ها با کشیدن انگشت به چپ و راست جابه‌جا شو.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
            }
        }
        item { SectionTitle("رنگ هایلایت") }
        item { HighlightPicker(st, vm) }
        item { SectionTitle("فونت") }
        item {
            FancyCard {
                Text("فونت‌های نصب‌شده", fontWeight = FontWeight.Black)
                Spacer(Modifier.height(6.dp))
                FontRow("وزیرمتن (پیش‌فرض)", Vazirmatn, st.font.isBlank(), onSelect = { vm.setFont("") }, onDelete = null)
                fonts.forEach { name ->
                    val fam = remember(name) {
                        runCatching { FontFamily(Typeface(android.graphics.Typeface.createFromFile(File(vm.fontDir, name)))) }.getOrDefault(FontFamily.Default)
                    }
                    FontRow(name, fam, st.font == name, onSelect = { vm.setFont(name) }, onDelete = { vm.deleteFont(name) })
                }
                Spacer(Modifier.height(10.dp))
                Button(onClick = { fontPicker.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream", "*/*")) }) {
                    Icon(Icons.Rounded.FontDownload, null); Spacer(Modifier.width(6.dp)); Text("افزودن فونت از گوشی (TTF/OTF)")
                }
                Text("مثلاً فونت‌های ایران‌سنس، یکان، شبنم، صمیم یا هر فونت فارسی دیگری که داری.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(12.dp))
                var scale by remember(st.fontScale) { mutableFloatStateOf(st.fontScale) }
                Text("اندازه متن: ${(scale * 100).toInt().fa()}٪", fontWeight = FontWeight.Bold)
                Slider(value = scale, onValueChange = { scale = it }, onValueChangeFinished = { vm.setFontScale(scale) }, valueRange = 0.85f..1.35f)
            }
        }
        item { SectionTitle("اطلاعات من") }
        item {
            FancyCard {
                var name by remember(st.name) { mutableStateOf(st.name) }
                var target by remember(st.target) { mutableStateOf(st.target) }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("نام (برای خوشامد)") }, singleLine = true, modifier = Modifier.fillMaxWidth().dpadExitField())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = target, onValueChange = { target = it.latinDigits() }, label = { Text("تاریخ تقریبی آزمون (مثلاً ${"1406/05/02".fa()})") }, singleLine = true, visualTransformation = DigitsTransformation, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Ascii), modifier = Modifier.fillMaxWidth().dpadExitField())
                val valid = Jalali.parse(target) != null
                if (!valid) Text("تاریخ معتبر نیست؛ به شکل سال/ماه/روز بنویس (مثلاً ۱۴۰۶/۰۵/۰۲)؛ اعداد فارسی یا انگلیسی فرقی ندارد", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.setName(name.trim()); if (valid) vm.setTarget(target.trim()) }) { Text("ذخیره") }
            }
        }
        item {
            FancyCard(accent = MaterialTheme.colorScheme.error) {
                Text("پاک کردن پیشرفت", fontWeight = FontWeight.Black)
                Text("سرفصل‌های خوانده‌شده، سابقه آزمون‌ها، سؤال‌های غلط، تیک‌های پلنر و دقیقه‌های مطالعه پاک می‌شود.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { showReset = true }, modifier = Modifier.padding(top = 6.dp)) { Text("پاک کردن") }
            }
        }
    }
    if (showReset) {
        AlertDialog(
            properties = ir.moalem28.app.ui.components.compactDialogProps(), modifier = Modifier.compactDialog(),
            onDismissRequest = { showReset = false },
            confirmButton = { TextButton(onClick = { vm.resetProgress(); showReset = false }) { Text("بله، پاک کن") } },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("انصراف") } },
            title = { Text("مطمئنی؟") },
            text = { Text("این کار برگشت‌پذیر نیست.") },
        )
    }
}

@Composable
private fun FontRow(name: String, family: FontFamily, selected: Boolean, onSelect: () -> Unit, onDelete: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onSelect).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name.fa(), style = MaterialTheme.typography.labelMedium)
            Text("معلم خوب، آینده می‌سازد ۱۲۳", fontFamily = family, style = MaterialTheme.typography.titleMedium.copy(fontFamily = family))
        }
        if (selected) Pill("فعال")
        if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "حذف", tint = MaterialTheme.colorScheme.error) }
    }
}


@Composable
private fun Swatch(name: String, brush: Brush, selected: Boolean, checkTint: Color = Color.White, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp)) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(brush)
                .border(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onBackground, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (selected) Icon(Icons.Rounded.Check, null, tint = checkTint) }
        Text(name.fa(), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!on) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label.fa(), modifier = Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = onChange)
    }
}


/** Highlight colour chooser: six preset swatches, a free hue slider and a live preview of a lesson snippet. */
@Composable
private fun HighlightPicker(st: UserState, vm: AppViewModel) {
    val cs = MaterialTheme.colorScheme
    var hue by remember(st.hlHue) { mutableFloatStateOf(st.hlHue) }
    val hl = highlightColors(hue, cs.isDark)
    FancyCard(accent = hl.stroke) {
        Text("رنگ نکات مهم و کادرهای «نکته تستی»", fontWeight = FontWeight.Bold)
        if (!st.highlight) Text("هایلایت خاموش است؛ برای دیدن رنگ، «هایلایت نکات مهم» را روشن کن.", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        AdaptiveGrid(HighlightPresets.size, minCell = 64.dp, spacing = 6.dp, maxColumns = 6) { i ->
            val p = HighlightPresets[i]
            val c = highlightColors(p.hue, cs.isDark)
            val sel = kotlin.math.abs(((hue - p.hue + 540f) % 360f) - 180f) < 1.5f
            Swatch(p.name, Brush.linearGradient(listOf(c.bg, c.stroke)), sel, checkTint = c.fg) { hue = p.hue; vm.setHighlightHue(p.hue) }
        }
        Spacer(Modifier.height(10.dp))
        Text("رنگ دلخواه (چرخه رنگ)", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            HueSlider(hue, { hue = it }, Modifier.weight(1f), onDone = { vm.setHighlightHue(hue) }, light = true)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(34.dp).clip(CircleShape).background(hl.bg).border(2.dp, hl.stroke, CircleShape))
        }
        Spacer(Modifier.height(10.dp))
        Text("پیش‌نمایش", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant)
        // Same marker styles as the lesson text: ==highlight==, **accent bold**, __accent underline__.
        val marks = ir.moalem28.app.ui.components.inlineMarks(cs.primary, tintBold = true)
        Text(
            ir.moalem28.app.ui.components.styledInline(
                "طبق نظریه پیاژه، کودک در مرحله ==عملیات عینی== (حدود ${"7".fa()} تا ${"11".fa()} سالگی) به **نگهداری ذهنی** و __برگشت‌پذیری__ می‌رسد.",
                marks,
            ),
            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        val boxBg = if (st.highlight) hl.soft else cs.primary.copy(alpha = 0.07f)
        val stroke = if (st.highlight) hl.stroke else cs.primary.copy(alpha = 0.5f)
        Column(
            Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(boxBg)
                .border(1.5.dp, stroke, RoundedCornerShape(14.dp)).padding(12.dp),
        ) {
            Text("نکته تستی", fontWeight = FontWeight.Black, color = if (cs.isDark) hl.stroke else ir.moalem28.app.ui.components.lerpColor(hl.stroke, Color.Black, 0.35f), style = MaterialTheme.typography.labelLarge)
            Text("کادر نکته‌های تستی هم با همین رنگ نمایش داده می‌شود.", style = MaterialTheme.typography.bodyMedium)
        }
        val ratio = ir.moalem28.app.ui.theme.contrast(hl.bg, hl.fg)
        Text("کنتراست متن هایلایت: ${String.format(java.util.Locale.US, "%.1f", ratio).fa()} به ۱" + if (ratio >= 4.5f) " ✓ خوانا" else "", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
    }
}

/** A rainbow hue slider (0..360). Drawn left→right regardless of RTL so the colour wheel reads naturally. */
@Composable
private fun HueSlider(hue: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, onDone: () -> Unit = {}, light: Boolean = false) {
    val stops = remember(light) { (0..12).map { Color.hsv(it * 30f % 360f, if (light) 0.55f else 0.75f, if (light) 1f else 0.85f) } }
    // pointerInput(Unit) keeps its first lambdas: read the callbacks through updated state, or after the first
    // change (which re-creates the caller's remembered hue) drags updated a stale state and the thumb froze.
    val change by androidx.compose.runtime.rememberUpdatedState(onChange)
    val done by androidx.compose.runtime.rememberUpdatedState(onDone)
    androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier.height(40.dp).fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures { o -> change((o.x / size.width).coerceIn(0f, 1f) * 359f); done() }
                }
                .pointerInput(Unit) {
                    detectDragGestures(onDragEnd = { done() }) { ch, _ -> change((ch.position.x / size.width).coerceIn(0f, 1f) * 359f) }
                }
                .semantics { contentDescription = "انتخاب رنگ دلخواه" },
        ) {
            val h = 14.dp.toPx(); val top = (size.height - h) / 2
            drawRoundRect(Brush.horizontalGradient(stops), Offset(0f, top), androidx.compose.ui.geometry.Size(size.width, h), CornerRadius(h / 2))
            val x = (hue / 359f).coerceIn(0f, 1f) * size.width
            val r = 13.dp.toPx()
            val cx = x.coerceIn(r, size.width - r)
            drawCircle(Color.Black.copy(alpha = 0.18f), r + 1.dp.toPx(), Offset(cx, size.height / 2 + 1.dp.toPx()))
            drawCircle(Color.White, r, Offset(cx, size.height / 2))
            drawCircle(Color.hsv(hue.coerceIn(0f, 359f), if (light) 0.55f else 0.75f, if (light) 1f else 0.85f), r - 3.dp.toPx(), Offset(cx, size.height / 2))
        }
    }
}


/**
 * «حالت صفحه کوچک (هانوفر ۵۳۰۰ و گوشی‌های دکمه‌ای)»: auto / on / off, plus its own text size (85–130%).
 * Auto turns on only for very small screens: smallest width < 360dp and a short side of ≤ 480 px (never on regular phones).
 */
@Composable
private fun SmallScreenCard(st: UserState, vm: AppViewModel) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val auto = remember(cfg.smallestScreenWidthDp, cfg.densityDpi) { ir.moalem28.app.ui.components.Compact.autoDetect(ctx) }
    val on = ir.moalem28.app.ui.components.Compact.on
    FancyCard {
        Text("حالت صفحه کوچک (هانوفر ۵۳۰۰ و گوشی‌های دکمه‌ای)", fontWeight = FontWeight.Bold)
        WrapRow(Modifier.padding(vertical = 4.dp), spacing = 6.dp) {
            listOf(0 to "خودکار", 1 to "روشن", 2 to "خاموش").forEach { (m, l) ->
                AppChip(selected = st.smallMode == m, onClick = { vm.setSmallMode(m) }, label = { Text(l) })
            }
        }
        Text(
            (if (on) "روشن است: چیدمان فشرده، متن پررنگ‌تر، رنگ‌های پرکنتراست، بدون انیمیشن؛ با دکمه‌های جهت جابه‌جا شو، OK برای انتخاب، ۱ تا ۴ برای زبانه‌ها."
            else "خاموش است.") + if (st.smallMode == 0) " (خودکار: این صفحه ${if (auto) "کوچک" else "کوچک نیست"} — عرض ${cfg.screenWidthDp.fa()}dp)" else "",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (on) {
            Spacer(Modifier.height(6.dp))
            var scale by remember(st.smallTextScale) { mutableFloatStateOf(st.smallTextScale) }
            Text("اندازه متن در این حالت: ${(scale * 100).toInt().fa()}٪", fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // −/+ buttons too: a keypad cannot drag a slider.
                OutlinedButton(onClick = { scale = (scale - 0.05f).coerceAtLeast(0.85f); vm.setSmallTextScale(scale) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) { Text("−") }
                Slider(value = scale, onValueChange = { scale = it }, onValueChangeFinished = { vm.setSmallTextScale(scale) }, valueRange = 0.85f..1.3f, modifier = Modifier.weight(1f).padding(horizontal = 4.dp))
                OutlinedButton(onClick = { scale = (scale + 0.05f).coerceAtMost(1.3f); vm.setSmallTextScale(scale) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)) { Text("+") }
            }
        }
    }
}

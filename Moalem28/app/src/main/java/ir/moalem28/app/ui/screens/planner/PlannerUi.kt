package ir.moalem28.app.ui.screens.planner

import ir.moalem28.app.ui.components.compactDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.planner.BlockLink
import ir.moalem28.app.data.planner.DayFlag
import ir.moalem28.app.data.planner.Intensity
import ir.moalem28.app.data.planner.LogStatus
import ir.moalem28.app.data.planner.PBlock
import ir.moalem28.app.data.planner.PKind
import ir.moalem28.app.data.planner.Phase
import ir.moalem28.app.data.planner.Track
import ir.moalem28.app.data.planner.WindowKind
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.Vivid
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.screens.quizRoute
import java.time.LocalDate

// ----------------------------------------------------------------- labels & colours

fun hhmm(min: Int): String = String.format(java.util.Locale.US, "%02d:%02d", ((min / 60) % 24 + 24) % 24, ((min % 60) + 60) % 60).fa()

fun hm(m: Int): String = (if (m >= 60) "${m / 60} ساعت" + (if (m % 60 > 0) " و ${m % 60} دقیقه" else "") else "$m دقیقه").fa()

fun vivid(i: Int): Color = Vivid[((i % Vivid.size) + Vivid.size) % Vivid.size]

fun kindColor(k: PKind): Color = when (k) {
    PKind.STUDY -> vivid(0)
    PKind.LESSON_TEST, PKind.SUBJECT_TEST -> vivid(3)
    PKind.REVIEW, PKind.QUICK -> vivid(1)
    PKind.WEEKLY_TEST, PKind.MOCK -> vivid(4)
    PKind.SUMMARY -> vivid(2)
    PKind.BUFFER -> vivid(6)
    PKind.FH_STUDY, PKind.FH_TEST, PKind.FH_REVIEW -> vivid(5)
}

fun kindLabel(k: PKind): String = when (k) {
    PKind.STUDY -> "مطالعه"
    PKind.LESSON_TEST -> "تست فصل"
    PKind.REVIEW -> "مرور"
    PKind.QUICK -> "جلسه کوتاه"
    PKind.SUBJECT_TEST -> "تست موضوعی"
    PKind.WEEKLY_TEST -> "آزمون هفتگی"
    PKind.MOCK -> "آزمون جامع"
    PKind.BUFFER -> "جبرانی"
    PKind.SUMMARY -> "جمع‌بندی"
    PKind.FH_STUDY -> "فرهنگیان"
    PKind.FH_TEST -> "تست فرهنگیان"
    PKind.FH_REVIEW -> "مرور فرهنگیان"
}

fun flagLabel(f: DayFlag): String = when (f) {
    DayFlag.BUSY -> "روز شلوغ"
    DayFlag.SICK -> "بیمار"
    DayFlag.EXTRA_CLASS -> "کلاس اضافه"
    DayFlag.SCHOOL_EXAM -> "امتحان مدرسه"
    DayFlag.OFF -> "تعطیل / بدون مطالعه"
}

fun flagHint(f: DayFlag): String = when (f) {
    DayFlag.BUSY -> "نصف وقت این روز؛ بقیه کارها به روزهای بعد می‌رود."
    DayFlag.SICK -> "فقط یک مرور ۱۰ دقیقه‌ای اختیاری؛ همه چیز جابه‌جا می‌شود."
    DayFlag.EXTRA_CLASS -> "ساعت پایان مدرسه جلو می‌رود و پنجره‌های بعدازظهر کوتاه می‌شوند."
    DayFlag.SCHOOL_EXAM -> "حدود ۶۰٪ وقت، بدون جلسه کوتاه بین کلاس‌ها (مراقبت/تصحیح)."
    DayFlag.OFF -> "این روز هیچ مطالعه‌ای چیده نمی‌شود."
}

fun intensityLabel(i: Intensity) = when (i) { Intensity.LIGHT -> "سبک"; Intensity.NORMAL -> "معمولی"; Intensity.INTENSE -> "فشرده" }

fun windowLabel(k: WindowKind) = when (k) {
    WindowKind.MORNING -> "صبح (قبل از مدرسه)"; WindowKind.AFTERNOON -> "بعدازظهر"; WindowKind.EVENING -> "عصر"; WindowKind.NIGHT -> "شب"
}

fun levelLabel(l: Int) = when { l < 0 -> "ضعیف"; l > 0 -> "قوی"; else -> "متوسط" }

fun phaseColor(p: Phase): Color = when (p) { Phase.FOUNDATION -> vivid(0); Phase.DEEP -> vivid(1); Phase.TESTS -> vivid(3); Phase.FINAL -> vivid(4) }

fun dayTitle(epochDay: Long, today: Long): String {
    val d = LocalDate.ofEpochDay(epochDay)
    val pre = when (epochDay - today) { 0L -> "امروز، "; 1L -> "فردا، "; else -> "" }
    return (pre + Jalali.format(d)).fa()
}

fun shortDay(epochDay: Long): String {
    val d = LocalDate.ofEpochDay(epochDay)
    val j = Jalali.of(d)
    return "${Jalali.dayNames[Jalali.weekIndex(d)]} ${j[2]}".fa()
}

/** Navigation route for a block link (null = nothing to open). */
fun routeOf(l: BlockLink?): String? = when (l) {
    null -> null
    is BlockLink.Lesson -> if (l.mode == 0) "lesson/${l.subjectId}/${l.index}" else "lessonm/${l.subjectId}/${l.index}/${l.mode}"
    is BlockLink.Quiz -> quizRoute(l.key, l.n)
    is BlockLink.Notes -> "notes/${l.subjectId}"
    is BlockLink.Flash -> "flash/${l.subjectId}"
    BlockLink.Past -> "past"
    BlockLink.Timer -> "timer"
}

// ----------------------------------------------------------------- time input

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var pick by remember { mutableStateOf(false) }
    Row(modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = { onChange((value - 15).coerceAtLeast(0)) }, enabled = enabled) { Icon(Icons.Rounded.Remove, "۱۵ دقیقه زودتر") }
        Text(
            hhmm(value),
            Modifier.clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled) { pick = true }
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)).padding(horizontal = 10.dp, vertical = 6.dp),
            fontWeight = FontWeight.Bold,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = { onChange((value + 15).coerceAtMost(24 * 60 - 5)) }, enabled = enabled) { Icon(Icons.Rounded.Add, "۱۵ دقیقه دیرتر") }
    }
    if (pick) {
        val state = rememberTimePickerState(initialHour = (value / 60) % 24, initialMinute = value % 60, is24Hour = true)
        AlertDialog(
            properties = ir.moalem28.app.ui.components.compactDialogProps(), modifier = Modifier.compactDialog(),
            onDismissRequest = { pick = false },
            confirmButton = { TextButton(onClick = { onChange(state.hour * 60 + state.minute); pick = false }) { Text("تأیید") } },
            dismissButton = { TextButton(onClick = { pick = false }) { Text("انصراف") } },
            title = { Text(label) },
            text = {
                // the clock face is drawn left-to-right
                androidx.compose.runtime.CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { TimePicker(state = state) }
            },
        )
    }
}

@Composable
fun MinutesStepper(label: String, value: Int, onChange: (Int) -> Unit, step: Int = 5, min: Int = 5, max: Int = 300) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        IconButton(onClick = { onChange((value - step).coerceAtLeast(min)) }) { Icon(Icons.Rounded.Remove, "کمتر") }
        Text(hm(value), fontWeight = FontWeight.Bold)
        IconButton(onClick = { onChange((value + step).coerceAtMost(max)) }) { Icon(Icons.Rounded.Add, "بیشتر") }
    }
}

// ----------------------------------------------------------------- block card

data class BlockActions(
    val onCheck: (Boolean) -> Unit,
    val onOpen: () -> Unit,
    val onPartial: () -> Unit,
    val onPostpone: () -> Unit,
    val onMove: () -> Unit,
    val onDuration: () -> Unit,
    val onLock: () -> Unit,
    val onUp: (() -> Unit)?,
    val onDown: (() -> Unit)?,
    val onDrop: (() -> Unit)?,
    val onDragEnd: (Float) -> Unit,
    val onDrag: (Float) -> Unit,
)

@Composable
fun BlockCard(b: PBlock, a: BlockActions, dragging: Boolean, canOpen: Boolean, editable: Boolean) {
    val col = kindColor(b.kind)
    var menu by remember { mutableStateOf(false) }
    val done = b.done
    Row(
        Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .background(col.copy(alpha = if (dragging) 0.28f else if (done) 0.05f else 0.12f))
            .border(if (dragging) 2.dp else 1.dp, col.copy(alpha = if (dragging) 0.9f else 0.35f), RoundedCornerShape(16.dp))
            .clickable(enabled = canOpen, onClick = a.onOpen).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = done, onCheckedChange = a.onCheck)
        Column(Modifier.weight(1f)) {
            WrapRow(spacing = 6.dp) {
                Text("${hhmm(b.start)}–${hhmm(b.end)}", style = MaterialTheme.typography.labelMedium, color = col, fontWeight = FontWeight.Bold)
                Pill(kindLabel(b.kind), col)
                if (b.short) Pill("بین کلاس‌ها", vivid(7))
                if (b.locked) Pill("قفل", MaterialTheme.colorScheme.tertiary)
                else if (b.pinned) Pill("جابه‌جاشده", MaterialTheme.colorScheme.secondary)
                if (b.overdue) Pill("عقب‌افتاده", MaterialTheme.colorScheme.error)
                if (b.status == LogStatus.PARTIAL) Pill("نیمه: ${hm(b.doneMinutes)}", vivid(2))
                if (b.track == Track.FH && b.kind != PKind.FH_STUDY && b.kind != PKind.FH_TEST && b.kind != PKind.FH_REVIEW) Pill("فرهنگیان", vivid(5))
            }
            Text(
                b.title.fa(), fontWeight = FontWeight.Bold,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text("${hm(b.minutes)} • ${b.detail}".fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (editable) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "گزینه‌ها") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (canOpen) DropdownMenuItem(text = { Text("باز کردن در اپ") }, onClick = { menu = false; a.onOpen() })
                    DropdownMenuItem(text = { Text("انجام شد، ولی نه کامل…") }, onClick = { menu = false; a.onPartial() })
                    DropdownMenuItem(text = { Text("رد کن / بعداً (به روز بعد)") }, onClick = { menu = false; a.onPostpone() })
                    DropdownMenuItem(text = { Text("انتقال به روز دیگر…") }, onClick = { menu = false; a.onMove() })
                    DropdownMenuItem(text = { Text("تغییر مدت…") }, onClick = { menu = false; a.onDuration() })
                    DropdownMenuItem(text = { Text(if (b.locked) "باز کردن قفل" else "قفل همین روز و ساعت") }, leadingIcon = { Icon(Icons.Rounded.Lock, null) }, onClick = { menu = false; a.onLock() })
                    a.onUp?.let { f -> DropdownMenuItem(text = { Text("جلوتر (زودتر)") }, onClick = { menu = false; f() }) }
                    a.onDown?.let { f -> DropdownMenuItem(text = { Text("عقب‌تر (دیرتر)") }, onClick = { menu = false; f() }) }
                    a.onDrop?.let { f -> HorizontalDivider(); DropdownMenuItem(text = { Text("حذف از برنامه", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; f() }) }
                }
            }
            if (a.onUp != null || a.onDown != null) {
                // long-press and drag to reorder
                Icon(
                    Icons.Rounded.DragIndicator, "برای جابه‌جایی نگه دار و بکش",
                    tint = col,
                    modifier = Modifier.size(36.dp).padding(6.dp).pointerInput(b.key) {
                        var acc = 0f
                        detectDragGesturesAfterLongPress(
                            onDragStart = { acc = 0f },
                            onDrag = { change, delta -> change.consume(); acc += delta.y; a.onDrag(acc) },
                            onDragEnd = { a.onDragEnd(acc); acc = 0f },
                            onDragCancel = { a.onDragEnd(0f); acc = 0f },
                        )
                    },
                )
            }
        }
    }
}

// ----------------------------------------------------------------- dialogs

@Composable
fun PartialDialog(b: PBlock, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var v by remember { mutableIntStateOf((b.minutes / 2).coerceAtLeast(5)) }
    AlertDialog(
        properties = ir.moalem28.app.ui.components.compactDialogProps(), modifier = Modifier.compactDialog(),
        onDismissRequest = onDismiss,
        title = { Text("چقدرش را خواندی؟") },
        text = {
            Column {
                Text(b.title.fa(), fontWeight = FontWeight.Bold)
                Text("${hm(v)} از ${hm(b.minutes)}", Modifier.padding(top = 8.dp))
                Slider(value = v.toFloat(), onValueChange = { v = ((it / 5).toInt() * 5).coerceIn(5, maxOf(5, b.minutes)) }, valueRange = 5f..b.minutes.coerceAtLeast(6).toFloat())
                Text("باقی‌مانده خودکار به روزهای بعد می‌رود.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(v) }) { Text("ثبت") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
fun DurationDialog(b: PBlock, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var v by remember { mutableIntStateOf(b.minutes) }
    AlertDialog(
        properties = ir.moalem28.app.ui.components.compactDialogProps(), modifier = Modifier.compactDialog(),
        onDismissRequest = onDismiss,
        title = { Text("مدت این بلوک") },
        text = {
            Column {
                Text(b.title.fa(), fontWeight = FontWeight.Bold)
                MinutesStepper("مدت", v, { v = it }, step = 5, min = 5, max = 240)
                WrapRow(spacing = 6.dp) { listOf(10, 15, 25, 45, 60, 90).forEach { m -> AppChip(selected = v == m, onClick = { v = m }, label = { Text(m.fa()) }) } }
                Text("۱۰ تا ۲۵ دقیقه برای زنگ تفریح و ساعت خالی مناسب است.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onSave(v) }) { Text("ثبت") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
fun MoveDialog(b: PBlock, days: List<Long>, today: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var sel by remember { mutableStateOf(b.date) }
    AlertDialog(
        properties = ir.moalem28.app.ui.components.compactDialogProps(), modifier = Modifier.compactDialog(),
        onDismissRequest = onDismiss,
        title = { Text("انتقال به روز دیگر") },
        text = {
            Column {
                Text(b.title.fa(), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                WrapRow(spacing = 6.dp) {
                    days.forEach { d -> AppChip(selected = sel == d, onClick = { sel = d }, label = { Text(if (d == today) "امروز" else shortDay(d)) }) }
                }
                Text("بقیه برنامه خودش را با این تغییر تنظیم می‌کند.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = { TextButton(onClick = { onSave(sel) }) { Text("انتقال") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

// ----------------------------------------------------------------- guide

val PlannerGuide: List<Pair<String, List<String>>> = listOf(
    "تنظیم برای یک روز تدریس" to listOf(
        "در «تنظیمات › ویرایش کامل»، برای هر روز هفته ساعت شروع و پایان مدرسه را جدا بزن (مثلاً شنبه ۷:۳۰ تا ۱۲:۳۰، دوشنبه تا ۱۳:۱۵). جمعه را «بدون مدرسه» بگذار.",
        "زنگ‌های تفریح و ساعت‌های خالی‌ات را به «فاصله‌های بین کلاس» اضافه کن؛ پلنر در آن‌ها جلسه‌های ۱۰ تا ۲۵ دقیقه‌ای مرور و کدینگ می‌گذارد.",
        "پنجره‌های مطالعه را واقعی بزن: بعد از مدرسه یک ساعت برای ناهار و استراحت خالی بگذار؛ شب را تا قبل از ساعت خواب.",
        "اگر صبح قبل از مدرسه ذهنت تازه است، پنجره «صبح» را روشن کن؛ پلنر آنجا درس سنگین می‌گذارد.",
        "شدت «معمولی» یعنی حدود ۸۰٪ پنجره‌ها مطالعه است و بقیه استراحت بین جلسه‌ها؛ اگر خسته‌ای «سبک» بزن.",
    ),
    "روزهای غیرعادی" to listOf(
        "روز شلوغ، بیمار، کلاس اضافه یا امتحان مدرسه را با دکمه‌های بالای روز بزن؛ کارهایی که جا نمی‌شوند خودشان به روزهای بعد می‌روند.",
        "یک بلوک را با «رد کن / بعداً» به فردا بفرست، با «انتقال» به روز دیگر ببر، یا با نگه‌داشتن و کشیدن دستگیره ترتیبش را عوض کن.",
        "اگر کلاسی ثابت داری (مثلاً کلاس تقویتی سه‌شنبه‌ها)، بلوک آن ساعت را «قفل» کن تا هیچ تغییری جابه‌جایش نکند.",
        "«محاسبه دوباره» جابه‌جایی‌های دستی و تعویق‌ها را از امروز به بعد پاک می‌کند و برنامه را تازه می‌چیند؛ قفل‌ها، مدت‌ها و تیک‌ها می‌مانند.",
    ),
    "پلنر چطور وقت را تقسیم می‌کند" to listOf(
        "سهم هر درس = امتیاز آن در آزمون (از سهم حیطه و تعداد سؤال) × ضعف تو (ضعیف ۱٫۵، متوسط ۱، قوی ۰٫۶) × عقب‌ماندگی دو هفته اخیر.",
        "وقت بین ماده ۲۸ و کنکور فرهنگیان با نسبت انتخابی تو (پیش‌فرض ۷۰/۳۰) تقسیم می‌شود؛ در فاز تست و جمع‌بندی، سهم ماده ۲۸ خودکار بیشتر می‌شود (قابل خاموش کردن).",
        "هر فصل خوانده‌شده ۱، ۳، ۷ و ۲۱ روز بعد مرور می‌شود؛ مرورهای کوتاه اول در زنگ‌های تفریح جا می‌گیرند.",
        "یک روز در هفته آزمون هفتگی و آخرین آن روز در هر ماه شمسی آزمون جامع (دفترچه ادوار) است؛ یک روز هم وقت جبرانی دارد.",
        "فازها: پایه‌سازی ← مطالعه عمیق ← تست و مرور (۷۵ روز آخر) ← جمع‌بندی نهایی (۳۰ روز آخر).",
    ),
    "ثبت پیشرفت" to listOf(
        "بعد از هر بلوک تیکش را بزن؛ اگر نصفه ماند «انجام شد، ولی نه کامل» را بزن تا باقی‌اش برنامه‌ریزی شود.",
        "در «پیشرفت» درصد اجرای برنامه این هفته، دقیقه‌های هر درس، زنجیره روزهای پیاپی و درس‌های عقب‌مانده را می‌بینی.",
        "تا وقتی تاریخ رسمی آزمون را وارد نکرده‌ای، پلنر با یک تاریخ فرضی کار می‌کند و کنار شمارش معکوس «فرضی» می‌نویسد؛ تاریخ را فقط از اطلاعیه رسمی بردار.",
    ),
)

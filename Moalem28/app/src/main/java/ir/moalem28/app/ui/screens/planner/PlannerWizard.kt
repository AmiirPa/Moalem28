package ir.moalem28.app.ui.screens.planner

import ir.moalem28.app.ui.components.dpadExitField
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.UserState
import ir.moalem28.app.data.planner.DayProfile
import ir.moalem28.app.data.planner.FhSubject
import ir.moalem28.app.data.planner.Intensity
import ir.moalem28.app.data.planner.PlanEngine
import ir.moalem28.app.data.planner.PlannerConfig
import ir.moalem28.app.data.planner.PlannerDefaults
import ir.moalem28.app.data.planner.StudyWindow
import ir.moalem28.app.data.planner.TimeRange
import ir.moalem28.app.data.planner.WindowKind
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.Bullet
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.fa
import java.time.LocalDate

private val wizardJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
private val ConfigSaver = androidx.compose.runtime.saveable.Saver<PlannerConfig, String>(
    save = { wizardJson.encodeToString(PlannerConfig.serializer(), it) },
    restore = { runCatching { wizardJson.decodeFromString(PlannerConfig.serializer(), it) }.getOrNull() },
)

private val StepTitles = listOf("تاریخ آزمون", "ساعت‌های مدرسه", "وقت‌های مطالعه و خواب", "شدت و تقسیم وقت", "درس‌های ماده ۲۸", "کنکور فرهنگیان")

/** Setup wizard of the planner. Works on a local copy; nothing is saved until «ساختن برنامه». */
@Composable
fun PlannerWizard(initial: PlannerConfig, c: Content, st: UserState, onDone: (PlannerConfig) -> Unit, onCancel: (() -> Unit)?) {
    // survives rotation / process death: the config is serialised to JSON
    var cfg by rememberSaveable(stateSaver = ConfigSaver) { mutableStateOf(initial) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var dayIdx by rememberSaveable { mutableIntStateOf(0) }
    val last = StepTitles.size - 1

    fun setDay(i: Int, f: (DayProfile) -> DayProfile) {
        cfg = cfg.copy(days = cfg.days.mapIndexed { k, d -> if (k == i) f(d) else d })
    }

    ScreenList(
        title = "تنظیم برنامه‌ریز",
        subtitle = "مرحله ${step + 1} از ${StepTitles.size}: ${StepTitles[step]}".fa(),
        onBack = onCancel,
        header = {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { (step + 1f) / StepTitles.size }, modifier = Modifier.fillMaxWidth())
        },
    ) {
        when (step) {
            0 -> item(key = "w0") {
                var text by remember { mutableStateOf(cfg.examDate) }
                var ph by remember { mutableStateOf(cfg.placeholderDate.ifBlank { Jalali.of(LocalDate.now().plusDays(240)).let { "${it[0]}/${"%02d".format(it[1])}/${"%02d".format(it[2])}" } }) }
                val unknown = cfg.examDate.isBlank()
                FancyCard {
                    Text("تاریخ آزمون ماده ۲۸", fontWeight = FontWeight.Black)
                    Text("فقط تاریخی را بزن که در اطلاعیه رسمی اعلام شده. اگر هنوز اعلام نشده، «اعلام نشده» را روشن بگذار؛ پلنر با یک تاریخ فرضی کار می‌کند و همه‌جا «فرضی» می‌نویسد.", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Text("تاریخ هنوز اعلام نشده", Modifier.weight(1f))
                        Switch(unknown, { on -> cfg = if (on) cfg.copy(examDate = "") else cfg.copy(examDate = text.ifBlank { ph }) ; if (!on && text.isBlank()) text = ph })
                    }
                    if (!unknown) {
                        OutlinedTextField(
                            value = text, onValueChange = { text = it; cfg = cfg.copy(examDate = it.trim()) },
                            label = { Text("تاریخ رسمی (مثل ۱۴۰۶/۰۵/۰۲)") }, singleLine = true, modifier = Modifier.fillMaxWidth().dpadExitField(),
                            isError = Jalali.parse(text) == null,
                            // Persian digits on screen whatever was typed or stored (was «1406/۰۵/۲۰»: Latin year, Persian rest).
                            visualTransformation = ir.moalem28.app.ui.components.DigitsTransformation,
                            supportingText = { Text(Jalali.parse(text)?.let { Jalali.format(it).fa() } ?: "تاریخ شمسی معتبر وارد کن") },
                        )
                    } else {
                        OutlinedTextField(
                            value = ph, onValueChange = { ph = it; cfg = cfg.copy(placeholderDate = it.trim()) },
                            label = { Text("تاریخ فرضی برای برنامه‌ریزی") }, singleLine = true, modifier = Modifier.fillMaxWidth().dpadExitField(),
                            isError = Jalali.parse(ph) == null,
                            // Persian digits on screen whatever was typed or stored (was «1406/۰۵/۲۰»: Latin year, Persian rest).
                            visualTransformation = ir.moalem28.app.ui.components.DigitsTransformation,
                            supportingText = { Text(Jalali.parse(ph)?.let { "فرضی: " + Jalali.format(it).fa() } ?: "تاریخ شمسی معتبر وارد کن") },
                        )
                        if (Jalali.parse(st.target) != null) TextButton(onClick = { ph = st.target; cfg = cfg.copy(placeholderDate = st.target) }) {
                            Text("استفاده از تاریخ هدف تنظیمات اپ (${st.target})".fa(), textAlign = androidx.compose.ui.text.style.TextAlign.Start)
                        }
                    }
                }
            }
            1 -> {
                item(key = "w1days") { DayPicker(dayIdx) { dayIdx = it } }
                item(key = "w1") {
                    val d = cfg.days[dayIdx]
                    FancyCard {
                        Text(Jalali.dayNames[dayIdx], fontWeight = FontWeight.Black)
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("این روز مدرسه دارم", Modifier.weight(1f)); Switch(d.school, { v -> setDay(dayIdx) { it.copy(school = v) } }) }
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("روز استراحت کامل (بدون مطالعه)", Modifier.weight(1f)); Switch(d.rest, { v -> setDay(dayIdx) { it.copy(rest = v) } }) }
                        if (d.school) {
                            TimeField("شروع مدرسه", d.schoolStart, { v -> setDay(dayIdx) { it.copy(schoolStart = v, schoolEnd = maxOf(it.schoolEnd, v + 30)) } })
                            TimeField("پایان مدرسه", d.schoolEnd, { v -> setDay(dayIdx) { it.copy(schoolEnd = maxOf(v, it.schoolStart + 30)) } })
                            Spacer(Modifier.height(6.dp))
                            Text("فاصله‌های بین کلاس (زنگ تفریح / ساعت خالی)", fontWeight = FontWeight.Bold)
                            Text("در این فاصله‌ها جلسه ۱۰ تا ۲۵ دقیقه‌ای مرور و کدینگ گذاشته می‌شود.", style = MaterialTheme.typography.bodySmall)
                            d.gaps.forEachIndexed { gi, g ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        TimeField("از", g.start, { v -> setDay(dayIdx) { p -> p.copy(gaps = p.gaps.mapIndexed { k, x -> if (k == gi) TimeRange(v, maxOf(x.end, v + 5)) else x }) } })
                                        TimeField("تا", g.end, { v -> setDay(dayIdx) { p -> p.copy(gaps = p.gaps.mapIndexed { k, x -> if (k == gi) TimeRange(x.start, maxOf(v, x.start + 5)) else x }) } })
                                    }
                                    IconButton(onClick = { setDay(dayIdx) { p -> p.copy(gaps = p.gaps.filterIndexed { k, _ -> k != gi }) } }) { Icon(Icons.Rounded.Delete, "حذف") }
                                }
                            }
                            TextButton(onClick = {
                                setDay(dayIdx) { p -> val s = (p.gaps.lastOrNull()?.end ?: p.schoolStart + 90) + 45; p.copy(gaps = p.gaps + TimeRange(s, s + 15)) }
                            }) { Icon(Icons.Rounded.Add, null); Text(" افزودن فاصله") }
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            val src = cfg.days[dayIdx]
                            cfg = cfg.copy(days = cfg.days.map { o -> if (o.school && src.school) o.copy(schoolStart = src.schoolStart, schoolEnd = src.schoolEnd, gaps = src.gaps) else o })
                        }) { Text("همین ساعت‌ها برای همه روزهای مدرسه") }
                    }
                }
            }
            2 -> {
                item(key = "w2sleep") {
                    FancyCard {
                        Text("خواب", fontWeight = FontWeight.Black)
                        TimeField("ساعت خواب", cfg.sleepStart, { cfg = cfg.copy(sleepStart = it) })
                        TimeField("ساعت بیداری", cfg.wakeTime, { cfg = cfg.copy(wakeTime = it) })
                        Text("هیچ بلوکی در ساعت خواب گذاشته نمی‌شود. خواب کافی جزو برنامه است.", style = MaterialTheme.typography.bodySmall)
                    }
                }
                item(key = "w2days") { DayPicker(dayIdx) { dayIdx = it } }
                item(key = "w2") {
                    val d = cfg.days[dayIdx]
                    FancyCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Jalali.dayNames[dayIdx], Modifier.weight(1f), fontWeight = FontWeight.Black)
                            Pill("وقت مفید: " + hm(PlanEngine.capacityOf(d, null, cfg)))
                        }
                        if (d.rest) Text("این روز استراحت کامل است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        WindowKind.entries.forEach { k ->
                            val w = d.windows.firstOrNull { it.kind == k } ?: StudyWindow(k, 0, 0, false)
                            fun upd(nw: StudyWindow) = setDay(dayIdx) { p -> p.copy(windows = p.windows.filter { it.kind != k } + nw) }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(windowLabel(k), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                Switch(w.enabled, { on ->
                                    val base = if (w.end > w.start) w else when (k) {
                                        WindowKind.MORNING -> StudyWindow(k, 5 * 60 + 50, 6 * 60 + 40)
                                        WindowKind.AFTERNOON -> StudyWindow(k, 14 * 60 + 30, 16 * 60 + 30)
                                        WindowKind.EVENING -> StudyWindow(k, 17 * 60, 19 * 60)
                                        WindowKind.NIGHT -> StudyWindow(k, 20 * 60 + 30, 22 * 60)
                                    }
                                    upd(base.copy(enabled = on))
                                })
                            }
                            if (w.enabled) {
                                TimeField("از", w.start, { v -> upd(w.copy(start = v, end = maxOf(w.end, v + 15))) })
                                TimeField("تا", w.end, { v -> upd(w.copy(end = maxOf(v, w.start + 15))) })
                            }
                        }
                        if (d.school) Text("بخشی از پنجره که با مدرسه یا خواب هم‌پوشانی دارد خودکار حذف می‌شود.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = {
                            val src = cfg.days[dayIdx]
                            cfg = cfg.copy(days = cfg.days.map { o -> if (o.school == src.school) o.copy(windows = src.windows) else o })
                        }) { Text(if (d.school) "همین پنجره‌ها برای همه روزهای مدرسه" else "همین پنجره‌ها برای همه روزهای بدون مدرسه") }
                    }
                }
                item(key = "w2total") {
                    val week = (0..6).sumOf { PlanEngine.capacityOf(cfg.days[it], null, cfg) }
                    FancyCard { Text("جمع وقت مفید هفته: ${hm(week)}", fontWeight = FontWeight.Bold) }
                }
            }
            3 -> item(key = "w3") {
                FancyCard {
                    Text("شدت برنامه", fontWeight = FontWeight.Black)
                    WrapRow(spacing = 6.dp) { Intensity.entries.forEach { i -> AppChip(selected = cfg.intensity == i, onClick = { cfg = cfg.copy(intensity = i) }, label = { Text(intensityLabel(i)) }) } }
                    Text(
                        when (cfg.intensity) {
                            Intensity.LIGHT -> "جلسه‌های ۳۰ دقیقه‌ای، حدود ۶۰٪ پنجره‌ها پر می‌شود."
                            Intensity.NORMAL -> "جلسه‌های ۴۵ دقیقه‌ای، حدود ۸۰٪ پنجره‌ها پر می‌شود."
                            Intensity.INTENSE -> "جلسه‌های ۵۵ دقیقه‌ای، حدود ۹۵٪ پنجره‌ها پر می‌شود."
                        }.fa(), style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("تقسیم وقت: ماده ۲۸ ${cfg.splitA28.fa()}٪ • کنکور فرهنگیان ${(100 - cfg.splitA28).fa()}٪", fontWeight = FontWeight.Black)
                    Slider(value = cfg.splitA28.toFloat(), onValueChange = { cfg = cfg.copy(splitA28 = (it / 5).toInt() * 5) }, valueRange = 0f..100f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("نزدیک آزمون سهم ماده ۲۸ خودکار بیشتر شود", Modifier.weight(1f)); Switch(cfg.adaptSplit, { cfg = cfg.copy(adaptSplit = it) })
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("روز آزمون هفتگی", fontWeight = FontWeight.Bold)
                    WrapRow(spacing = 6.dp) { Jalali.dayNames.forEachIndexed { i, n -> AppChip(selected = cfg.testDay == i, onClick = { cfg = cfg.copy(testDay = i) }, label = { Text(n) }) } }
                    Text("آخرین روز آزمون هر ماه شمسی، آزمون جامع (دفترچه کامل ادوار) است.", style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("آزمون جامع ماهانه", Modifier.weight(1f)); Switch(cfg.monthlyMock, { cfg = cfg.copy(monthlyMock = it) }) }
                    Spacer(Modifier.height(8.dp))
                    Text("روز جبرانی (بافر)", fontWeight = FontWeight.Bold)
                    WrapRow(spacing = 6.dp) {
                        AppChip(selected = cfg.bufferDay == -1, onClick = { cfg = cfg.copy(bufferDay = -1) }, label = { Text("ندارد") })
                        Jalali.dayNames.forEachIndexed { i, n -> AppChip(selected = cfg.bufferDay == i, onClick = { cfg = cfg.copy(bufferDay = i) }, label = { Text(n) }) }
                    }
                    if (cfg.bufferDay >= 0) MinutesStepper("مدت جبرانی", cfg.bufferMinutes, { cfg = cfg.copy(bufferMinutes = it) }, step = 5, min = 15, max = 120)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("۱۰ تست بعد از هر فصل", Modifier.weight(1f)); Switch(cfg.lessonTests, { cfg = cfg.copy(lessonTests = it) }) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("جلسه کوتاه در زنگ تفریح", Modifier.weight(1f)); Switch(cfg.shortSessions, { cfg = cfg.copy(shortSessions = it) }) }
                    Text("سرعت مطالعه", fontWeight = FontWeight.Bold)
                    WrapRow(spacing = 6.dp) { listOf(80 to "آرام", 110 to "معمولی", 150 to "سریع").forEach { (w, l) -> AppChip(selected = cfg.wpm == w, onClick = { cfg = cfg.copy(wpm = w) }, label = { Text(l) }) } }
                }
            }
            4 -> {
                item(key = "w4h") {
                    FancyCard {
                        Text("کدام درس‌ها ضعیف یا قوی هستند؟", fontWeight = FontWeight.Black)
                        Text("درس ضعیف ۱٫۵ برابر وقت می‌گیرد و درس قوی ۰٫۶ برابر. رشته هدف: ${c.job(st.jobId)?.title ?: "—"}".fa(), style = MaterialTheme.typography.bodySmall)
                    }
                }
                c.domainsFor(st.jobId).forEach { d ->
                    item(key = "w4d_${d.id}") {
                        FancyCard {
                            Text(d.title.fa(), fontWeight = FontWeight.Black)
                            d.subjects.filter { c.notesFor(it.id) != null }.forEach { s ->
                                val lv = cfg.levels[s.id] ?: 0
                                Column(Modifier.padding(top = 6.dp)) {
                                    Text(s.title.fa(), fontWeight = FontWeight.Bold)
                                    WrapRow(spacing = 6.dp) { listOf(-1, 0, 1).forEach { l -> AppChip(selected = lv == l, onClick = { cfg = cfg.copy(levels = cfg.levels + (s.id to l)) }, label = { Text(levelLabel(l)) }, color = if (l < 0) MaterialTheme.colorScheme.error else if (l > 0) vivid(1) else MaterialTheme.colorScheme.primary) } }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item(key = "w5h") {
                    FancyCard {
                        Text("درس‌های کنکور فرهنگیان", fontWeight = FontWeight.Black)
                        Text("اپ برای کنکور درسنامه ندارد؛ پلنر برای این درس‌ها بلوک مطالعه از کتاب خودت می‌گذارد. فهرست زیر فقط نقطه شروع است: درس‌ها، تعداد بخش و وزن را با دفترچه رسمی گروه و سال خودت تطبیق بده.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        Text("فهرست آماده", fontWeight = FontWeight.Bold)
                        WrapRow(spacing = 6.dp) {
                            listOf("humanities" to "علوم انسانی", "experimental" to "تجربی", "math" to "ریاضی", "custom" to "خالی").forEach { (g, l) ->
                                AppChip(selected = cfg.fhGroup == g, onClick = { cfg = cfg.copy(fhGroup = g, fhSubjects = if (g == "custom") emptyList() else PlannerDefaults.fhPreset(g)) }, label = { Text(l) })
                            }
                        }
                        MinutesStepper("مدت هر بخش", cfg.fhChapterMinutes, { cfg = cfg.copy(fhChapterMinutes = it) }, step = 5, min = 20, max = 120)
                    }
                }
                cfg.fhSubjects.forEachIndexed { i, s ->
                    item(key = "w5s_${s.id}") {
                        fun upd(n: FhSubject) { cfg = cfg.copy(fhSubjects = cfg.fhSubjects.mapIndexed { k, x -> if (k == i) n else x }) }
                        FancyCard(accent = vivid(5)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = s.title, onValueChange = { upd(s.copy(title = it)) }, singleLine = true, label = { Text("نام درس") }, modifier = Modifier.weight(1f).dpadExitField())
                                IconButton(onClick = { cfg = cfg.copy(fhSubjects = cfg.fhSubjects.filterIndexed { k, _ -> k != i }) }) { Icon(Icons.Rounded.Delete, "حذف") }
                            }
                            MinutesStepperCount("تعداد بخش/فصل", s.chapters) { upd(s.copy(chapters = it)) }
                            Text("وزن (ضریب)", style = MaterialTheme.typography.labelMedium)
                            WrapRow(spacing = 6.dp) { (1..4).forEach { w -> AppChip(selected = s.weight == w, onClick = { upd(s.copy(weight = w)) }, label = { Text(w.fa()) }) } }
                            val lv = cfg.levels[s.id] ?: 0
                            WrapRow(spacing = 6.dp) { listOf(-1, 0, 1).forEach { l -> AppChip(selected = lv == l, onClick = { cfg = cfg.copy(levels = cfg.levels + (s.id to l)) }, label = { Text(levelLabel(l)) }) } }
                        }
                    }
                }
                item(key = "w5add") {
                    TextButton(onClick = { cfg = cfg.copy(fhSubjects = cfg.fhSubjects + FhSubject("fh_u${System.currentTimeMillis()}", "درس جدید", 8, 1)) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Icon(Icons.Rounded.Add, null); Text(" افزودن درس")
                    }
                }
            }
        }
        item(key = "wnav") {
            val examOk = cfg.examDate.isBlank() && (cfg.placeholderDate.isBlank() || Jalali.parse(cfg.placeholderDate) != null) || Jalali.parse(cfg.examDate) != null
            Column(Modifier.padding(16.dp)) {
                if (step == 0 && !examOk) Text("تاریخ را درست وارد کن (مثل ۱۴۰۶/۰۵/۰۲).", color = MaterialTheme.colorScheme.error)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step > 0) OutlinedButton(onClick = { step-- }) { Text("قبلی") }
                    Spacer(Modifier.weight(1f))
                    if (step < last) Button(onClick = { step++ }, enabled = step != 0 || examOk) { Text("بعدی") }
                    else Button(onClick = { onDone(cfg) }, enabled = examOk) { Text("ساختن برنامه") }
                }
                if (step < last) TextButton(onClick = { onDone(cfg) }, enabled = examOk) { Text("ذخیره و ساختن برنامه با همین تنظیمات") }
            }
        }
        item(key = "wtip") {
            FancyCard(accent = MaterialTheme.colorScheme.tertiary) {
                Text("راهنمای کوتاه", fontWeight = FontWeight.Bold)
                PlannerGuide.first().second.take(3).forEach { Bullet(it) }
            }
        }
    }
}

@Composable
private fun DayPicker(sel: Int, onSel: (Int) -> Unit) {
    WrapRow(Modifier.padding(horizontal = 16.dp), spacing = 6.dp) {
        Jalali.dayNames.forEachIndexed { i, n -> AppChip(selected = sel == i, onClick = { onSel(i) }, label = { Text(n) }) }
    }
}

@Composable
private fun MinutesStepperCount(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        IconButton(onClick = { onChange((value - 1).coerceAtLeast(1)) }) { Icon(Icons.Rounded.Remove, "کمتر") }
        Text(value.fa(), fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp))
        IconButton(onClick = { onChange((value + 1).coerceAtMost(60)) }) { Icon(Icons.Rounded.Add, "بیشتر") }
    }
}

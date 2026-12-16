package ir.moalem28.app.ui.screens

import ir.moalem28.app.ui.components.dpadExitField
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.BlockKind
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.Planner
import ir.moalem28.app.data.UserState
import ir.moalem28.app.data.planner.DayFlag
import ir.moalem28.app.data.planner.Intensity
import ir.moalem28.app.data.planner.PBlock
import ir.moalem28.app.data.planner.PDay
import ir.moalem28.app.data.planner.PKind
import ir.moalem28.app.data.planner.Phase
import ir.moalem28.app.data.planner.PlannerConfig
import ir.moalem28.app.data.planner.PlannerData
import ir.moalem28.app.data.planner.PlannerDefaults
import ir.moalem28.app.data.planner.PlannerInputs
import ir.moalem28.app.data.planner.PlannerViewModel
import ir.moalem28.app.data.planner.Schedule
import ir.moalem28.app.data.planner.Track
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.Bullet
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ProgressRing
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.SmoothBar
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.screens.planner.BlockActions
import ir.moalem28.app.ui.screens.planner.BlockCard
import ir.moalem28.app.ui.screens.planner.DurationDialog
import ir.moalem28.app.ui.screens.planner.MinutesStepper
import ir.moalem28.app.ui.screens.planner.MoveDialog
import ir.moalem28.app.ui.screens.planner.PartialDialog
import ir.moalem28.app.ui.screens.planner.PlannerGuide
import ir.moalem28.app.ui.screens.planner.PlannerWizard
import ir.moalem28.app.ui.screens.planner.dayTitle
import ir.moalem28.app.ui.screens.planner.flagHint
import ir.moalem28.app.ui.screens.planner.flagLabel
import ir.moalem28.app.ui.screens.planner.hhmm
import ir.moalem28.app.ui.screens.planner.hm
import ir.moalem28.app.ui.screens.planner.intensityLabel
import ir.moalem28.app.ui.screens.planner.kindLabel
import ir.moalem28.app.ui.screens.planner.levelLabel
import ir.moalem28.app.ui.screens.planner.phaseColor
import ir.moalem28.app.ui.screens.planner.routeOf
import ir.moalem28.app.ui.screens.planner.shortDay
import ir.moalem28.app.ui.screens.planner.vivid
import ir.moalem28.app.ui.screens.planner.kindColor as pKindColor
import java.time.LocalDate

/** One-letter weekday labels for the week chart. */
private val DayInitials = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

private val PlannerTabs = listOf("امروز", "هفته", "پیشرفت", "تنظیمات", "راهنما")

/** Blocks the user may reorder inside a day (locked, school-gap and buffer blocks keep their time). */
private fun PBlock.reorderable() = !locked && !short && kind != PKind.BUFFER

@Composable
fun PlannerScreen(c: Content, st: UserState, vm: AppViewModel, nav: NavHostController) {
    val pvm: PlannerViewModel = viewModel()
    val data by pvm.data.collectAsStateWithLifecycle()
    val sched by pvm.schedule.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    LaunchedEffect(c, st.jobId, st.planDone, st.planRev, today) {
        pvm.bind(PlannerInputs(c, st.jobId, st.planDone, st.planRev, today))
    }
    val d = data
    if (d == null) {
        ScreenList(title = "برنامه‌ریز مطالعه", subtitle = "در حال بارگذاری…") {}
        return
    }
    if (!d.config.setupDone) {
        val first = d.config.createdDay == 0L
        val init = remember(d.config.createdDay) {
            if (first) d.config.copy(days = PlannerDefaults.days(st.thursdaySchool), testDay = if (st.thursdaySchool) 6 else 5, bufferDay = if (st.thursdaySchool) 5 else 6)
            else d.config
        }
        PlannerWizard(
            initial = init, c = c, st = st,
            onDone = { pvm.finishSetup(it) },
            onCancel = if (first) null else ({ pvm.updateConfig { it.copy(setupDone = true) } }),
        )
        return
    }
    PlannerMain(c, st, vm, nav, pvm, d, sched)
}

@Composable
private fun PlannerMain(c: Content, st: UserState, vm: AppViewModel, nav: NavHostController, pvm: PlannerViewModel, d: PlannerData, s: Schedule?) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    var partialFor by remember { mutableStateOf<PBlock?>(null) }
    var durationFor by remember { mutableStateOf<PBlock?>(null) }
    var moveFor by remember { mutableStateOf<PBlock?>(null) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    val busy by pvm.busy.collectAsStateWithLifecycle()

    val subtitle = if (s == null) "در حال چیدن برنامه…" else
        "${c.job(st.jobId)?.title ?: ""} • ${s.daysLeft.coerceAtLeast(0)} روز تا آزمون" + if (s.examUserSet) "" else " (تاریخ فرضی)"

    ScreenList(
        title = "برنامه‌ریز مطالعه",
        subtitle = subtitle.fa(),
        header = {
            Spacer(Modifier.height(10.dp))
            WrapRow { PlannerTabs.forEachIndexed { i, l -> AppChip(selected = tab == i, onClick = { tab = i }, label = { Text(l) }) } }
        },
    ) {
        if (s == null) {
            item(key = "loading") { FancyCard { Text("در حال چیدن برنامه…") } }
            return@ScreenList
        }
        val off = dayOffset.coerceIn(0, s.days.lastIndex.coerceAtLeast(0))
        when (tab) {
            0 -> todayTab(s, d, off, { dayOffset = it }, busy, pvm, nav, vm, st,
                dragKey, dragY, heights,
                onDrag = { k, y -> dragKey = k; dragY = y },
                onDragEnd = { day, k, y ->
                    dragKey = null; dragY = 0f
                    val keys = day.blocks.map { it.key }
                    val movable = day.blocks.filter { it.reorderable() }.map { it.key }
                    val i = movable.indexOf(k)
                    if (i >= 0) {
                        var off = y; var t = i
                        if (off > 0) while (t < movable.lastIndex && off > (heights[movable[t + 1]] ?: 200) / 2f) { off -= heights[movable[t + 1]] ?: 200; t++ }
                        else while (t > 0 && -off > (heights[movable[t - 1]] ?: 200) / 2f) { off += heights[movable[t - 1]] ?: 200; t-- }
                        if (t != i) {
                            val m = movable.toMutableList(); m.add(t, m.removeAt(i))
                            pvm.reorder(day.date, m + keys.filter { it !in m })
                        }
                    }
                },
                onPartial = { partialFor = it }, onDuration = { durationFor = it }, onMove = { moveFor = it },
            )
            1 -> weekTab(s) { i -> dayOffset = i; tab = 0 }
            2 -> progressTab(s, d, st, c, nav)
            3 -> settingsTab(d, st, pvm)
            else -> guideTab()
        }
    }

    partialFor?.let { b -> PartialDialog(b, { partialFor = null }) { m -> pvm.setPartial(b, m); partialFor = null } }
    durationFor?.let { b -> DurationDialog(b, { durationFor = null }) { m -> pvm.setDuration(b, m); durationFor = null } }
    moveFor?.let { b ->
        val days = s?.days?.map { it.date }?.take(14).orEmpty()
        MoveDialog(b, days, s?.today ?: b.date, { moveFor = null }) { day -> pvm.moveTo(b, day, null); moveFor = null }
    }
}

// ================================================================== today

private fun LazyListScope.todayTab(
    s: Schedule, d: PlannerData, dayOffset: Int, setOffset: (Int) -> Unit, busy: Boolean,
    pvm: PlannerViewModel, nav: NavHostController, vm: AppViewModel, st: UserState,
    dragKey: String?, dragY: Float, heights: MutableMap<String, Int>,
    onDrag: (String, Float) -> Unit, onDragEnd: (PDay, String, Float) -> Unit,
    onPartial: (PBlock) -> Unit, onDuration: (PBlock) -> Unit, onMove: (PBlock) -> Unit,
) {
    item(key = "count") { CountdownCard(s, d.config) }
    val day = s.days.getOrNull(dayOffset)
    item(key = "nav") {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { if (dayOffset > 0) setOffset(dayOffset - 1) }, enabled = dayOffset > 0) { Icon(Icons.Rounded.ChevronRight, "روز قبل") }
            Column(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(day?.let { dayTitle(it.date, s.today) } ?: "", textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                if (dayOffset > 0) Text("برگشت به امروز", Modifier.clip(CircleShape).clickable { setOffset(0) }.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            FilledTonalIconButton(onClick = { if (dayOffset < s.days.lastIndex) setOffset(dayOffset + 1) }, enabled = dayOffset < s.days.lastIndex) { Icon(Icons.Rounded.ChevronLeft, "روز بعد") }
        }
    }
    if (day == null) {
        item(key = "noday") { FancyCard { Text("روزی تا آزمون نمانده یا تاریخ آزمون گذشته است. تاریخ را در «تنظیمات» عوض کن.") } }
        return
    }
    item(key = "daysum") {
        val done = day.doneMinutes
        FancyCard(accent = phaseColor(day.phase)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(if (day.planned == 0) 0f else done.toFloat() / day.planned, modifier = Modifier.size(70.dp), stroke = 7.dp) {
                    Text("${(if (day.planned == 0) 0 else done * 100 / day.planned).fa()}٪", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("برنامه: ${hm(day.planned)}", fontWeight = FontWeight.Black)
                    Text("وقت مفید این روز: ${hm(day.capacity)}", style = MaterialTheme.typography.bodySmall)
                    day.school?.let { Text("مدرسه ${hhmm(it.start)} تا ${hhmm(it.end)}", style = MaterialTheme.typography.bodySmall) }
                    WrapRow(spacing = 6.dp) {
                        Pill(day.phase.title, phaseColor(day.phase))
                        if (day.rest) Pill("روز استراحت", vivid(6))
                        day.flag?.let { Pill(flagLabel(it), MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
    item(key = "flags") {
        FancyCard {
            Text("امروز چه خبر است؟", fontWeight = FontWeight.Bold)
            WrapRow(spacing = 6.dp) {
                DayFlag.entries.forEach { f ->
                    AppChip(selected = day.flag == f, onClick = { pvm.setFlag(day.date, if (day.flag == f) null else f) }, label = { Text(flagLabel(f)) }, color = if (f == DayFlag.SICK) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
            }
            day.flag?.let { Text(flagHint(it) + " بقیه هفته خودکار دوباره چیده شد.", style = MaterialTheme.typography.bodySmall) }
            WrapRow(Modifier.padding(top = 6.dp), spacing = 8.dp) {
                OutlinedButton(onClick = { pvm.recompute() }, enabled = !busy) { Icon(Icons.Rounded.Refresh, null); Text(" محاسبه دوباره") }
                Button(onClick = { nav.go("timer") }) { Icon(Icons.Rounded.Timer, null); Text(" تایمر") }
            }
        }
    }
    if (day.blocks.isEmpty()) item(key = "empty") {
        FancyCard { Text(if (day.rest || day.flag == DayFlag.OFF || day.flag == DayFlag.SICK) "امروز استراحت کن؛ برنامه خودش را تنظیم کرده." else "برای این روز پنجره مطالعه‌ای تعریف نشده. در «تنظیمات › ویرایش کامل» پنجره اضافه کن.") }
    }
    val editable = day.date >= s.today
    val movable = day.blocks.filter { it.reorderable() }.map { it.key }
    items(day.blocks, key = { it.key }) { b ->
        val dragging = dragKey == b.key
        val mi = movable.indexOf(b.key)
        val canMove = editable && mi >= 0
        fun swap(to: Int) {
            val m = movable.toMutableList(); m.add(to, m.removeAt(mi))
            pvm.reorder(day.date, m + day.blocks.map { it.key }.filter { it !in m })
        }
        val actions = BlockActions(
            onCheck = { on ->
                pvm.setDone(b, on)?.let { (lid, all) ->
                    if (all) vm.markLesson(lid, true) else if (!on && lid in st.planDone) vm.markLesson(lid, false)
                }
            },
            onOpen = { routeOf(b.link)?.let { nav.go(it) } },
            onPartial = { onPartial(b) }, onPostpone = { pvm.postpone(b) }, onMove = { onMove(b) },
            onDuration = { onDuration(b) }, onLock = { pvm.toggleLock(b) },
            onUp = if (canMove && mi > 0) ({ swap(mi - 1) }) else null,
            onDown = if (canMove && mi < movable.lastIndex) ({ swap(mi + 1) }) else null,
            onDrop = if (b.generic) ({ pvm.drop(b) }) else null,
            onDrag = { y -> onDrag(b.key, y) },
            onDragEnd = { y -> onDragEnd(day, b.key, y) },
        )
        Box(
            Modifier.onSizeChanged { heights[b.key] = it.height }
                .zIndex(if (dragging) 1f else 0f)
                .graphicsLayer { translationY = if (dragging) dragY else 0f },
        ) { BlockCard(b, actions, dragging, routeOf(b.link) != null, editable) }
    }
    item(key = "legend") {
        Text(
            "نگه‌داشتن و کشیدن دستگیره کنار هر بلوک ترتیب را عوض می‌کند؛ منوی ⋮ برای رد کردن، انتقال، مدت و قفل است.",
            Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CountdownCard(s: Schedule, cfg: PlannerConfig) {
    val pc = phaseColor(s.phase)
    FancyCard(accent = pc) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(92.dp)) {
                Text(s.daysLeft.coerceAtLeast(0).fa(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = pc)
                Text("روز تا آزمون", style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(Jalali.format(s.exam).fa(), fontWeight = FontWeight.Bold)
                Text(
                    if (s.examUserSet) "تاریخ را خودت وارد کرده‌ای" else "تاریخ فرضی — تاریخ رسمی را هنوز وارد نکرده‌ای",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (s.examUserSet) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                )
                WrapRow(Modifier.padding(top = 4.dp), spacing = 6.dp) {
                    Pill("فاز: ${s.phase.title}", pc)
                    if (cfg.fhSubjects.isNotEmpty()) Pill("ماده ۲۸ ${s.splitEffective}٪ • فرهنگیان ${100 - s.splitEffective}٪", vivid(5))
                    if (s.streak > 0) Pill("زنجیره ${s.streak} روز", vivid(2))
                }
            }
        }
        Text(s.phase.hint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        // phase timeline
        Row(Modifier.padding(top = 8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Phase.entries.forEach { p ->
                val on = p == s.phase
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(phaseColor(p).copy(alpha = if (on) 1f else 0.25f)))
                    Text(p.title, style = MaterialTheme.typography.labelSmall, fontWeight = if (on) FontWeight.Bold else null, maxLines = 1)
                }
            }
        }
        Text(
            "تست و مرور از ${Jalali.format(s.exam.minusDays(75))} • جمع‌بندی از ${Jalali.format(s.exam.minusDays(30))}".fa(),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text("فصل‌های ماده ۲۸: ${s.lessonsDone.fa()} از ${s.lessonsTotal.fa()}" + (if (s.fhTotal > 0) " • بخش‌های فرهنگیان: ${s.fhDone.fa()} از ${s.fhTotal.fa()}" else ""), style = MaterialTheme.typography.bodySmall)
        s.newFinish?.let { Text("پایان دور اول فصل‌ها (پیش‌بینی): ${Jalali.format(it).fa()}", style = MaterialTheme.typography.bodySmall) }
        if (s.extraPerDay > 0) Text("برای رسیدن، روزی حدود ${hm(s.extraPerDay)} وقت بیشتر لازم است (یا شدت را بالا ببر).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        s.warnings.forEach { Bullet(it, MaterialTheme.colorScheme.error) }
        if (s.reviewsDue > 0) Text("مرورهای سررسیده: ${s.reviewsDue.fa()}", style = MaterialTheme.typography.labelSmall)
    }
}

// ================================================================== week

private fun LazyListScope.weekTab(s: Schedule, openDay: (Int) -> Unit) {
    val week = s.days.take(7)
    item(key = "wchart") {
        val maxCap = (week.maxOfOrNull { maxOf(it.capacity, it.planned) } ?: 1).coerceAtLeast(1)
        FancyCard {
            Text("هفت روز پیش رو: ${hm(week.sumOf { it.planned })}", fontWeight = FontWeight.Black)
            val a28 = week.sumOf { d -> d.blocks.filter { it.track == Track.A28 }.sumOf { it.minutes } }
            val fh = week.sumOf { d -> d.blocks.filter { it.track == Track.FH }.sumOf { it.minutes } }
            if (fh > 0) Text("ماده ۲۸: ${hm(a28)} • فرهنگیان: ${hm(fh)}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().heightIn(min = 130.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceEvenly) {
                week.forEachIndexed { i, d ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { openDay(i) }) {
                        Column(Modifier.height(100.dp), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                            PKind.entries.reversed().forEach { k ->
                                val m = d.blocks.filter { it.kind == k }.sumOf { it.minutes }
                                if (m > 0) Box(Modifier.width(18.dp).height((100f * m / maxCap).coerceAtLeast(2f).dp).background(pKindColor(k)))
                            }
                        }
                        Text(DayInitials[d.weekday], style = MaterialTheme.typography.labelSmall, maxLines = 1, fontWeight = if (i == 0) FontWeight.Black else null)
                        if (d.flag != null) Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error))
                    }
                }
            }
            WrapRow(Modifier.padding(top = 6.dp), spacing = 10.dp) {
                listOf(PKind.STUDY, PKind.LESSON_TEST, PKind.REVIEW, PKind.SUMMARY, PKind.WEEKLY_TEST, PKind.BUFFER, PKind.FH_STUDY).forEach { k ->
                    Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(CircleShape).background(pKindColor(k))); Text(" ${kindLabel(k)}", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
    items(week.size, key = { "wd${week[it].date}" }) { i ->
        val d = week[i]
        FancyCard(accent = if (i == 0) vivid(0) else MaterialTheme.colorScheme.primary, onClick = { openDay(i) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(dayTitle(d.date, s.today), fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Text("${hm(d.planned)} از ${hm(d.capacity)}", style = MaterialTheme.typography.labelMedium)
            }
            WrapRow(spacing = 6.dp) {
                d.school?.let { Pill("مدرسه ${hhmm(it.start)}–${hhmm(it.end)}", vivid(7)) }
                d.flag?.let { Pill(flagLabel(it), MaterialTheme.colorScheme.error) }
                if (d.rest) Pill("استراحت", vivid(6))
            }
            d.blocks.forEach { b ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(pKindColor(b.kind)))
                    Text(" ${hhmm(b.start)} ${kindLabel(b.kind)}: ${b.title}".fa(), style = MaterialTheme.typography.bodySmall, color = if (b.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

// ================================================================== progress

private fun LazyListScope.progressTab(s: Schedule, d: PlannerData, st: UserState, c: Content, nav: NavHostController) {
    val w = s.week
    item(key = "prep") {
        FancyCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(w.percent / 100f, modifier = Modifier.size(86.dp), stroke = 8.dp) { Text("${w.percent.fa()}٪", fontWeight = FontWeight.Black) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("گزارش ۷ روز اخیر", fontWeight = FontWeight.Black)
                    Text("اجرا: ${hm(w.done)} از ${hm(w.planned)} برنامه", style = MaterialTheme.typography.bodySmall)
                    if (w.fhDone > 0 || w.a28Done > 0) {
                        val tot = (w.a28Done + w.fhDone).coerceAtLeast(1)
                        Text("تقسیم واقعی: ماده ۲۸ ${(w.a28Done * 100 / tot).fa()}٪ • فرهنگیان ${(w.fhDone * 100 / tot).fa()}٪", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("زنجیره: ${s.streak.fa()} روز • بهترین: ${s.bestStreak.fa()} روز", style = MaterialTheme.typography.bodySmall)
                }
            }
            val maxV = (w.dayBars.maxOfOrNull { maxOf(it.second.first, it.second.second) } ?: 1).coerceAtLeast(1)
            Row(Modifier.padding(top = 10.dp).fillMaxWidth().height(80.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceEvenly) {
                w.dayBars.forEach { (day, pd) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.height(64.dp)) {
                            Box(Modifier.width(7.dp).height((64f * pd.first / maxV).coerceAtLeast(2f).dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)))
                            Spacer(Modifier.width(2.dp))
                            Box(Modifier.width(7.dp).height((64f * pd.second / maxV).coerceAtLeast(2f).dp).background(MaterialTheme.colorScheme.primary))
                        }
                        Text(DayInitials[Jalali.weekIndex(LocalDate.ofEpochDay(day))], style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text("ستون کم‌رنگ: برنامه • ستون پررنگ: انجام‌شده", style = MaterialTheme.typography.labelSmall)
        }
    }
    item(key = "pbehind") {
        FancyCard(accent = if (w.behind.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) {
            if (w.behind.isEmpty()) Text("هیچ درسی این هفته عقب نمانده (یا هنوز داده کافی نیست).", fontWeight = FontWeight.Bold)
            else {
                Text("درس‌های عقب‌مانده این هفته", fontWeight = FontWeight.Black)
                w.behind.take(6).forEach { (t, p) -> Bullet("${t}: ${p}٪ برنامه انجام شد".fa(), MaterialTheme.colorScheme.error) }
                Text("پلنر سهم این درس‌ها را در روزهای بعد خودکار بیشتر کرده و کارهای ناتمامشان را جلو آورده است.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    item(key = "psubt") { SectionTitle("هر درس: پیشرفت، دقیقه‌ها و سهم وقت") }
    val totShare = s.subjects.sumOf { it.share }.coerceAtLeast(0.0001)
    items(s.subjects.size, key = { "ps" + s.subjects[it].id }) { i ->
        val x = s.subjects[i]
        val timer = st.subjectMinutes[x.id] ?: 0
        Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp).clickable(enabled = x.track == Track.A28) { nav.go("notes/${x.id}") }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(x.title.fa(), modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text("${x.done.fa()}/${x.total.fa()}", style = MaterialTheme.typography.labelMedium)
            }
            SmoothBar(if (x.total == 0) 0f else x.done.toFloat() / x.total, color = if (x.track == Track.FH) vivid(5) else ir.moalem28.app.ui.theme.subjectColor(x.id))
            WrapRow(Modifier.padding(top = 2.dp), spacing = 6.dp) {
                Text("پلنر: ${hm(x.minutesDone)}" + (if (timer > 0) " • تایمر: ${hm(timer)}" else "") + " • سهم وقت ${((x.share / totShare) * 100).toInt().fa()}٪", style = MaterialTheme.typography.labelSmall)
                if (x.level != 0) Pill(levelLabel(x.level), if (x.level < 0) MaterialTheme.colorScheme.error else vivid(1))
                if (x.behind > 0.3f) Pill("عقب", MaterialTheme.colorScheme.error)
                if (x.track == Track.FH) Pill("فرهنگیان", vivid(5))
            }
        }
    }
    item(key = "pheat") {
        SectionTitle("مطالعه ۸ هفته اخیر (پلنر)")
        val perDay = remember(d.log) { HashMap<Long, Int>().also { m -> d.log.values.forEach { m[it.date] = (m[it.date] ?: 0) + it.minutes } } }
        FancyCard {
            val maxM = (perDay.values.maxOrNull() ?: 1).coerceAtLeast(1)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                (7 downTo 0).forEach { wk ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        (0..6).forEach { dd ->
                            val day = s.today - (wk * 7 + (6 - dd))
                            val m = perDay[day] ?: 0
                            Box(Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(if (m == 0) MaterialTheme.colorScheme.outline.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f + 0.75f * m / maxM)))
                        }
                    }
                }
            }
            Text("هر خانه یک روز؛ پررنگ‌تر یعنی دقیقه بیشتر از بلوک‌های تیک‌خورده.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

// ================================================================== settings

private fun LazyListScope.settingsTab(d: PlannerData, st: UserState, pvm: PlannerViewModel) {
    val cfg = d.config
    item(key = "sexam") {
        var text by remember(cfg.examDate) { mutableStateOf(cfg.examDate) }
        FancyCard {
            Text("تاریخ آزمون", fontWeight = FontWeight.Black)
            Text(if (cfg.examDate.isBlank()) "الان تاریخ فرضی است. فقط تاریخ اعلام‌شده رسمی را وارد کن." else "تاریخ واردشده توسط تو.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(
                value = text, onValueChange = { text = it }, singleLine = true, modifier = Modifier.fillMaxWidth().dpadExitField(),
                label = { Text("تاریخ رسمی (خالی = اعلام نشده)") },
                isError = text.isNotBlank() && Jalali.parse(text) == null,
                supportingText = { Text(if (text.isBlank()) "خالی: برنامه با تاریخ فرضی" else Jalali.parse(text)?.let { Jalali.format(it).fa() } ?: "تاریخ شمسی معتبر نیست") },
            )
            WrapRow(spacing = 8.dp) {
                Button(onClick = { pvm.updateConfig { it.copy(examDate = text.trim()) } }, enabled = text.isBlank() || Jalali.parse(text) != null) { Text("ثبت") }
            }
        }
    }
    item(key = "squick") {
        FancyCard {
            Text("تنظیم سریع", fontWeight = FontWeight.Black)
            Text("شدت", fontWeight = FontWeight.Bold)
            WrapRow(spacing = 6.dp) { Intensity.entries.forEach { i -> AppChip(selected = cfg.intensity == i, onClick = { pvm.updateConfig { it.copy(intensity = i) } }, label = { Text(intensityLabel(i)) }) } }
            var split by remember(cfg.splitA28) { mutableIntStateOf(cfg.splitA28) }
            Text("ماده ۲۸ ${split.fa()}٪ • کنکور فرهنگیان ${(100 - split).fa()}٪", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Slider(value = split.toFloat(), onValueChange = { split = (it / 5).toInt() * 5 }, onValueChangeFinished = { pvm.updateConfig { it.copy(splitA28 = split) } }, valueRange = 0f..100f)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("نزدیک آزمون سهم ماده ۲۸ بیشتر شود", Modifier.weight(1f)); Switch(cfg.adaptSplit, { v -> pvm.updateConfig { it.copy(adaptSplit = v) } }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("جلسه کوتاه بین کلاس‌ها", Modifier.weight(1f)); Switch(cfg.shortSessions, { v -> pvm.updateConfig { it.copy(shortSessions = v) } }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("۱۰ تست بعد از هر فصل", Modifier.weight(1f)); Switch(cfg.lessonTests, { v -> pvm.updateConfig { it.copy(lessonTests = v) } }) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("آزمون جامع ماهانه", Modifier.weight(1f)); Switch(cfg.monthlyMock, { v -> pvm.updateConfig { it.copy(monthlyMock = v) } }) }
            Text("روز آزمون هفتگی", fontWeight = FontWeight.Bold)
            WrapRow(spacing = 6.dp) { Jalali.dayNames.forEachIndexed { i, n -> AppChip(selected = cfg.testDay == i, onClick = { pvm.updateConfig { it.copy(testDay = i) } }, label = { Text(n) }) } }
            Text("روز جبرانی", fontWeight = FontWeight.Bold)
            WrapRow(spacing = 6.dp) {
                AppChip(selected = cfg.bufferDay == -1, onClick = { pvm.updateConfig { it.copy(bufferDay = -1) } }, label = { Text("ندارد") })
                Jalali.dayNames.forEachIndexed { i, n -> AppChip(selected = cfg.bufferDay == i, onClick = { pvm.updateConfig { it.copy(bufferDay = i) } }, label = { Text(n) }) }
            }
            MinutesStepper("مدت کلاس اضافه", cfg.extraClassMinutes, { v -> pvm.updateConfig { it.copy(extraClassMinutes = v) } }, step = 15, min = 15, max = 240)
        }
    }
    item(key = "ssum") {
        FancyCard {
            Text("خلاصه تنظیمات", fontWeight = FontWeight.Black)
            Bullet("خواب ${hhmm(cfg.sleepStart)} تا ${hhmm(cfg.wakeTime)}")
            cfg.days.forEachIndexed { i, p ->
                val school = if (p.school) "مدرسه ${hhmm(p.schoolStart)}–${hhmm(p.schoolEnd)}" + (if (p.gaps.isNotEmpty()) "، ${p.gaps.size.fa()} فاصله بین کلاس" else "") else "بدون مدرسه"
                Bullet("${Jalali.dayNames[i]}: " + (if (p.rest) "استراحت کامل" else "$school • وقت مفید ${hm(ir.moalem28.app.data.planner.PlanEngine.capacityOf(p, null, cfg))}"))
            }
            Bullet("درس‌های کنکور فرهنگیان: ${cfg.fhSubjects.size.fa()}")
            Spacer(Modifier.height(8.dp))
            Button(onClick = { pvm.reopenSetup() }) { Text("ویرایش کامل (مدرسه، پنجره‌ها، درس‌ها)") }
        }
    }
    item(key = "sreset") {
        var ask by remember { mutableStateOf(false) }
        FancyCard(accent = MaterialTheme.colorScheme.error) {
            Text("شروع دوباره", fontWeight = FontWeight.Black)
            Text("تیک‌ها، جابه‌جایی‌ها، قفل‌ها و گزارش‌های پلنر پاک می‌شود؛ تنظیمات می‌ماند.", style = MaterialTheme.typography.bodySmall)
            if (!ask) OutlinedButton(onClick = { ask = true }) { Text("پاک کردن پیشرفت پلنر") }
            else WrapRow {
                Button(onClick = { pvm.resetProgress(); ask = false }) { Text("بله، پاک کن") }
                OutlinedButton(onClick = { ask = false }) { Text("انصراف") }
            }
        }
    }
}

// ================================================================== guide

private fun LazyListScope.guideTab() {
    item(key = "gtitle") { SectionTitle("راهنمای برنامه‌ریز") }
    PlannerGuide.forEachIndexed { i, (title, lines) ->
        item(key = "g$i") {
            val col = vivid(i)
            FancyCard(accent = col) {
                Text(title, fontWeight = FontWeight.Black, color = col)
                Spacer(Modifier.height(4.dp))
                lines.forEach { Bullet(it, col) }
            }
        }
    }
}

@Composable
fun HourlyPlannerScreen(c: Content, st: UserState, vm: AppViewModel, nav: NavHostController) {
    val job = c.job(st.jobId)
    var day by rememberSaveable { mutableIntStateOf(Jalali.weekIndex(LocalDate.now())) }
    val blocks = Planner.generate(day, st.schoolEnd, st.thursdaySchool, job)
    val weekTotal = (0..6).sumOf { Planner.studyMinutes(Planner.generate(it, st.schoolEnd, st.thursdaySchool, job)) }

    ScreenList(
        title = "برنامه ساعتی روز", onBack = { nav.popBackStack() },
        subtitle = "مدرسه ۵ صبح تا ${st.schoolEnd.fa()} • هفته‌ای حدود ${(weekTotal / 60).fa()} ساعت مطالعه",
        header = {
            Spacer(Modifier.height(12.dp))
            Text("مدرسه‌ات چه ساعتی تمام می‌شود؟",  fontWeight = FontWeight.Bold)
            WrapRow {
                listOf(14, 15, 16).forEach { h ->
                    AppChip(selected = st.schoolEnd == h, onClick = { vm.setSchoolEnd(h) }, label = { Text("ساعت ${h.fa()}") })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("پنجشنبه‌ها مدرسه دارم",  modifier = Modifier.weight(1f))
                Switch(checked = st.thursdaySchool, onCheckedChange = { vm.setThursday(it) })
            }
        },
    ) {
        item {
            WrapRow(Modifier.padding(horizontal = 16.dp), spacing = 6.dp) {
                Jalali.dayNames.forEachIndexed { i, n -> AppChip(selected = day == i, onClick = { day = i }, label = { Text(n.fa()) }) }
            }
        }
        item { SectionTitle("${Jalali.dayNames[day]} — ${if (Planner.isSchoolDay(day, st.thursdaySchool)) "روز مدرسه" else "روز تعطیل"}") }
        items(blocks) { b ->
            // The connector line stretches to the card's real height (IntrinsicSize), at any font scale.
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(26.dp).fillMaxHeight()) {
                    Box(Modifier.padding(top = 4.dp).size(14.dp).clip(CircleShape).background(kindColor(b.kind)))
                    Box(Modifier.width(2.dp).weight(1f).background(ir.moalem28.app.ui.components.compactBrush(Brush.verticalGradient(listOf(kindColor(b.kind).copy(alpha = 0.5f), kindColor(b.kind).copy(alpha = 0.1f))), kindColor(b.kind).copy(alpha = 0.5f))))
                }
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(kindColor(b.kind).copy(alpha = if (b.kind == BlockKind.STUDY || b.kind == BlockKind.TEST) 0.14f else 0.07f))
                        .padding(12.dp),
                ) {
                    Text("${Planner.hhmm(b.start)} تا ${Planner.hhmm(b.end).fa()}".fa(), style = MaterialTheme.typography.labelLarge, color = kindColor(b.kind), fontWeight = FontWeight.Bold)
                    Text(b.title.fa(), fontWeight = FontWeight.Bold)
                    if (b.detail.isNotBlank()) ir.moalem28.app.ui.components.FactSheet(b.detail, kindColor(b.kind), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            FancyCard {
                Text("چرا این چیدمان؟", fontWeight = FontWeight.Black)
                Bullet("بلوک اول (ذهن تازه بعد از استراحت) برای سنگین‌ترین درس: تخصصی شغل هدف.")
                Bullet("بلوک دوم برای حیطه اختصاصی که با رشته روانشناسی‌ات هم‌پوشانی دارد.")
                Bullet("شب: تست زمان‌دار عمومی و مرور لایتنر؛ خواب ۲۱:۳۰ چون ساعت ۴:۱۵ بیدار می‌شوی.".fa())
                Bullet("جمعه: آزمون جامع هفتگی و برنامه‌ریزی هفته بعد.")
                Spacer(Modifier.height(6.dp))
                Pill("سهم هر حیطه در رشته‌ات را در «بیشتر › رشته‌ها» ببین")
            }
        }
        item { SectionTitle("مسیر تا آزمون") }
        items(c.phases.size) { i ->
            val p = c.phases[i]; val pc = SectionColors[i % SectionColors.size]
            FancyCard(accent = pc) {
                Text(p.title.fa(), fontWeight = FontWeight.Black, color = pc)
                Spacer(Modifier.height(6.dp))
                TipItems(p.items, pc)
            }
        }
    }
}

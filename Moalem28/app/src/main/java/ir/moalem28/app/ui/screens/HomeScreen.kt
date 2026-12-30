package ir.moalem28.app.ui.screens

import androidx.compose.ui.draw.shadow
import ir.moalem28.app.ui.components.AppIcons
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.BlockKind
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.Planner
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.AdaptiveGrid
import ir.moalem28.app.ui.components.EmptyState
import ir.moalem28.app.ui.components.pressable
import ir.moalem28.app.ui.theme.isDark
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import ir.moalem28.app.ui.components.IconBadge
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ProgressRing
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go
import ir.moalem28.app.data.Sharing
import ir.moalem28.app.ui.components.ShareBadge
import ir.moalem28.app.ui.components.StaggerIndex
import ir.moalem28.app.ui.components.animatedInt
import ir.moalem28.app.ui.components.staggerIn
import ir.moalem28.app.ui.components.bandBackground
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun kindColor(k: BlockKind): Color {
    val cs = MaterialTheme.colorScheme
    return when (k) {
        BlockKind.STUDY -> cs.primary
        BlockKind.TEST -> cs.tertiary
        BlockKind.REVIEW -> cs.secondary
        BlockKind.SCHOOL -> ir.moalem28.app.ui.theme.harmony(3)
        BlockKind.REST, BlockKind.LIFE -> cs.onSurfaceVariant
        BlockKind.SLEEP -> ir.moalem28.app.ui.theme.harmony(7)
    }
}

@Composable
fun HomeScreen(c: Content, st: UserState, nav: NavHostController) {
    val today = LocalDate.now()
    val target = Jalali.parse(st.target)
    val daysLeft = target?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    // Progress over the user's own path (general + shared + their job's domain), not over every job's topics,
    // which could never reach 100٪.
    val topicIds = remember(c, st.jobId) { c.domainsFor(st.jobId).flatMap { d -> d.subjects.flatMap { s -> s.topics.map { it.id } } }.toHashSet() }
    val progress = remember(topicIds, st.done) { if (topicIds.isEmpty()) 0f else st.done.count { it in topicIds }.toFloat() / topicIds.size }
    val job = c.job(st.jobId)
    val dayIdx = Jalali.weekIndex(today)
    val blocks = Planner.generate(dayIdx, st.schoolEnd, st.thursdaySchool, job)
    val weekStart = today.minusDays(dayIdx.toLong())
    val weekMinutes = (0..6).sumOf { st.dayMinutes[weekStart.plusDays(it.toLong()).toString()] ?: 0 }
    val avgQuiz = if (st.quiz.isEmpty()) null else st.quiz.take(10).map { it.percent }.average()
    val tip = if (c.tips.isEmpty()) "" else c.tips[today.dayOfYear % c.tips.size]

    val cs = MaterialTheme.colorScheme
    ScreenList(
        title = if (st.name.isBlank()) "سلام" else "سلام ${st.name}",
        subtitle = Jalali.format(today).fa(),
        // v2.6: the app mark (launcher icon) as the header illustration; none on small screens.
        trailing = if (ir.moalem28.app.ui.components.Compact.on) null else ({ ir.moalem28.app.ui.components.AppMark(Modifier.size(52.dp).shadow(6.dp, androidx.compose.foundation.shape.RoundedCornerShape(30), ambientColor = cs.primary, spotColor = cs.primary)) }),
    ) {
        item {
            FancyCard(accent = cs.primary) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    // Art only when there is room for it beside the text; the ring is always shown.
                    val roomy = maxWidth >= 330.dp
                    val ring = if (maxWidth < 260.dp) 64.dp else 76.dp
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (daysLeft != null && daysLeft >= 0) "${daysLeft.fa()} روز" else "—",
                                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = cs.primary,
                            )
                            Text("تا آزمون (تخمینی ${st.target.fa()})", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                            Spacer(Modifier.height(8.dp))
                            val wm = animatedInt(weekMinutes)
                            val aq = animatedInt(avgQuiz?.toInt() ?: 0)
                            Text("این هفته ${wm.fa()} دقیقه مطالعه" + (avgQuiz?.let { " • میانگین تست ${aq.fa()}٪" } ?: ""), style = MaterialTheme.typography.bodySmall)
                        }
                        if (roomy && !ir.moalem28.app.ui.components.Compact.on) ir.moalem28.app.ui.components.BookArt(76.dp)
                        Spacer(Modifier.width(6.dp))
                        ProgressRing(progress, modifier = Modifier.size(ring), stroke = 7.dp) {
                            Text("${animatedInt((progress * 100).toInt(), 1300).fa()}٪", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
        item {
            val tiles = remember { quickTiles() }
            val small = ir.moalem28.app.ui.components.Compact.on
            AdaptiveGrid(tiles.size, minCell = if (small) 60.dp else 72.dp, modifier = Modifier.padding(horizontal = if (small) 6.dp else 12.dp, vertical = if (small) 2.dp else 4.dp), spacing = if (small) 4.dp else 6.dp, maxColumns = 8) { i ->
                val (l, ic, r) = tiles[i]
                // v2.5: every tile has its own hue (they were all shades of the accent).
                QuickTile(l, ic, ir.moalem28.app.ui.theme.IdentityBands[TileHues[i % TileHues.size]], Modifier.fillMaxWidth()) { nav.go(r) }
            }
        }
        // v2.5: this week (bars per day, streak, lessons, quizzes) — or a drawn «start here» when nothing yet.
        item(key = "week") {
            val ws = remember(st.dayMinutes, st.planDone, st.quiz, today) { weekStats(st, today, dayIdx) }
            WeekCard(ws, nav)
        }
        // v2.5: a ring per subject of the user's own path (lessons read), tap → the subject.
        item(key = "rings_t") { SectionTitle("پیشرفت درس‌های من") }
        item(key = "rings") {
            val subs = remember(c, st.jobId) { c.domainsFor(st.jobId).flatMap { it.subjects } }
            val small = ir.moalem28.app.ui.components.Compact.on
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = if (small) 6.dp else 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(if (small) 4.dp else 8.dp),
            ) {
                subs.forEachIndexed { i, s ->
                    val n = c.notesFor(s.id)
                    val p = remember(st.planDone, st.done, s.id) { subjectProgress(c, st, s.id) }
                    StaggerIndex(i) {
                        ir.moalem28.app.ui.components.SubjectRingCard(
                            s.id, s.title, p,
                            line = if (n != null) "${n.lessons.size.fa()} فصل" else "${s.topics.size.fa()} سرفصل",
                            modifier = Modifier.staggerIn(),
                        ) { nav.go("subject/${s.id}") }
                    }
                }
            }
        }
        // «اپ‌های قبول شو»: the three Qabulsho apps, each opened as its own app.
        item(key = "qabulsho") {
            FancyCard(onClick = { nav.go("qhub") }, accent = cs.primary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(AppIcons.Qabul, cs.primary, 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("اپ‌های قبول شو", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("آموزش و پرورش • دستگاه‌های اجرایی • آموزگاری", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
        // «با مدرک روانشناسی در کدام رشته‌ها؟» — counts come from Job.psychEligible.
        val psych = ir.moalem28.app.ui.screens.psychCounts(c)
        val psychTotal = ir.moalem28.app.ui.screens.PsychGroups.sumOf { psych[it] ?: 0 }
        if (psychTotal > 0) item(key = "psych") {
            FancyCard(onClick = { nav.go("psych") }, accent = cs.tertiary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(AppIcons.subject("s_edpsy"), cs.tertiary, 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("با مدرک روانشناسی در کدام رشته‌ها می‌توانم شرکت کنم؟", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            ir.moalem28.app.ui.screens.PsychGroups.filter { (psych[it] ?: 0) > 0 }.joinToString(" • ") { "${(psych[it] ?: 0).fa()} ${it.label}" },
                            style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        // «مشاوره»: ماده ۲۸ یا فرهنگیان، سربازی، بومی، ظرفیت‌ها، منابع (content.json "advice").
        if (c.advice.isNotEmpty()) item(key = "advice") {
            FancyCard(onClick = { nav.go("advice") }, accent = cs.secondary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(AppIcons.Advice, cs.secondary, 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("مشاوره: ماده ۲۸ یا فرهنگیان؟", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("سربازی، بومی بودن، ظرفیت شهرستان‌ها، برنامه‌ی موازی و منابع", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
        val common = Sharing.commonToAll(c)
        if (common.isNotEmpty()) {
            item(key = "common_t") {
                Row(Modifier.fillMaxWidth().padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("دروس مشترک همه رشته‌ها", Modifier.weight(1f), color = cs.primary)
                    Text("همه دروس", style = MaterialTheme.typography.labelMedium, color = cs.primary, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp).clip(CircleShape).clickable { nav.go("domains") }.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            item(key = "common_r") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    common.forEachIndexed { i, s ->
                        val tn = ir.moalem28.app.ui.theme.subjectTones(s.id)
                        StaggerIndex(i) {
                            // v2.5: a gradient band in the subject's colours with its emblem, then the title.
                            Column(
                                Modifier.width(118.dp).staggerIn().pressable(onClick = { nav.go("subject/${s.id}") }).clip(RoundedCornerShape(18.dp))
                                    .background(cs.surfaceContainer)
                                    .border(1.dp, tn.text.copy(alpha = 0.30f), RoundedCornerShape(18.dp)),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(Modifier.fillMaxWidth().height(if (ir.moalem28.app.ui.components.Compact.on) 40.dp else 54.dp).bandBackground(tn), contentAlignment = Alignment.Center) {
                                    Icon(ir.moalem28.app.ui.components.subjectIcon(s.id), null, tint = tn.onBand, modifier = Modifier.size(if (ir.moalem28.app.ui.components.Compact.on) 24.dp else 30.dp))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(s.title.fa(), Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
            item(key = "common_n") {
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShareBadge(Sharing.of(c, common.first().id))
                    Spacer(Modifier.width(6.dp))
                    Text("این ${common.size.fa()} درس در آزمون همه رشته‌ها می‌آید؛ اول این‌ها را محکم کن.", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }
        }
        item { SectionTitle("امروز، ${Jalali.dayNames[dayIdx]}") }
        item {
            FancyCard(onClick = { nav.go("planner") }, accent = cs.secondary) {
                val study = blocks.filter { it.kind == BlockKind.STUDY || it.kind == BlockKind.TEST || it.kind == BlockKind.REVIEW }
                if (study.isEmpty()) EmptyState(AppIcons.Plan, "امروز برنامه مطالعه‌ای نداری", "برای تنظیم برنامه بزن.")
                study.forEach { b ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(kindColor(b.kind)))
                        Spacer(Modifier.width(8.dp))
                        // Fixed time column: wraps onto two lines at large font scales instead of squeezing the title.
                        Text(
                            "${Planner.hhmm(b.start)}–${Planner.hhmm(b.end)}".fa(),
                            style = MaterialTheme.typography.labelMedium, color = kindColor(b.kind), fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(92.dp),
                        )
                        Text(b.title.fa(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        if (tip.isNotBlank()) item {
            FancyCard(accent = cs.tertiary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.TabTips, null, tint = cs.tertiary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("نکته امروز", style = MaterialTheme.typography.labelLarge, color = cs.tertiary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(4.dp))
                ir.moalem28.app.ui.components.FactSheet(tip, cs.tertiary)
            }
        }
    }
}

@Composable
private fun QuickTile(label: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val c = color
    val compact = ir.moalem28.app.ui.components.Compact.on
    val shape = RoundedCornerShape(if (compact) 12.dp else 20.dp)
    // v2.6: a soft lift and a faint wash of the tile's own hue (normal mode; small mode stays solid and flat).
    val wash = remember(c) { androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.copy(alpha = 0.10f), Color.Transparent)) }
    Column(
        modifier.fillMaxHeight().staggerIn().pressable(onClick)
            .then(if (compact || cs.isDark) Modifier else Modifier.shadow(2.dp, shape, ambientColor = c.copy(alpha = 0.28f), spotColor = c.copy(alpha = 0.28f)))
            .clip(shape)
            .background(cs.surfaceContainer)
            .then(if (compact) Modifier else Modifier.background(wash))
            .border(1.dp, if (compact) cs.outlineVariant else c.copy(alpha = if (cs.isDark) 0.40f else 0.22f), shape)
            .padding(vertical = if (ir.moalem28.app.ui.components.Compact.on) 5.dp else 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val small = ir.moalem28.app.ui.components.Compact.on
        ir.moalem28.app.ui.components.ColorEmblem(icon, c, if (small) 28.dp else 40.dp)
        Spacer(Modifier.height(if (small) 2.dp else 6.dp))
        Text(label.fa(), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
    }
}

/** The home quick tiles (label, icon, route); icons come from the AppIcons cache. */
private fun quickTiles() = listOf(
    Triple("درسنامه", AppIcons.Notes, "notes"),
    Triple("تست", AppIcons.Test, "quiz"),
    Triple("ادوار", AppIcons.Past, "past"),
    Triple("تایمر", AppIcons.Timer, "timer"),
    Triple("برنامه", AppIcons.Plan, "planner"),
    Triple("دروس", AppIcons.Subjects, "domains"),
    Triple("منابع", AppIcons.Books, "books"),
    Triple("ظاهر", AppIcons.Theme, "settings"),
)

/** Identity-band slots of the home quick tiles (green, purple, brown, orange, blue, teal, indigo, magenta). */
private val TileHues = intArrayOf(1, 3, 8, 5, 0, 4, 7, 6)

/**
 * «این هفته»: study minutes per day as bars (today in the gradient), streak / lessons / quiz chips. With no activity
 * yet, a drawn sprout and one line that points at the timer and the lessons.
 */
@Composable
private fun WeekCard(ws: WeekStats, nav: NavHostController) {
    val cs = MaterialTheme.colorScheme
    val small = ir.moalem28.app.ui.components.Compact.on
    val tones = ir.moalem28.app.ui.theme.tonesOf(ir.moalem28.app.ui.theme.IdentityBands[5])
    FancyCard(onClick = { nav.go("timer") }, accent = tones.text) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("این هفته", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            Text("${animatedInt(ws.weekMinutes).fa()} دقیقه", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = tones.text)
        }
        Spacer(Modifier.height(if (small) 4.dp else 8.dp))
        if (ws.empty) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ir.moalem28.app.ui.components.SeedlingArt(76.dp)
                if (!small) Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("هنوز مطالعه‌ای ثبت نشده", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("تایمر را بزن یا اولین فصل را بخوان و «این فصل را خواندم» را تیک بزن؛ نمودار هفته و زنجیره روزها از همین‌جا رشد می‌کند.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
            }
            return@FancyCard
        }
        ir.moalem28.app.ui.components.WeekBars(ws.minutes, ws.today, tones, height = if (small) 48.dp else 80.dp)
        Spacer(Modifier.height(if (small) 4.dp else 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(if (small) 4.dp else 6.dp), modifier = Modifier.fillMaxWidth()) {
            ir.moalem28.app.ui.components.StatChip(AppIcons.TabFreq, "${ws.streak}", "روز پیاپی", ir.moalem28.app.ui.theme.IdentityBands[2], Modifier.weight(1f))
            ir.moalem28.app.ui.components.StatChip(AppIcons.Notes, "${ws.lessonsWeek}", "فصل این هفته", ir.moalem28.app.ui.theme.IdentityBands[1], Modifier.weight(1f))
            ir.moalem28.app.ui.components.StatChip(AppIcons.Test, "${ws.quizzesWeek}", "آزمون", ir.moalem28.app.ui.theme.IdentityBands[3], Modifier.weight(1f))
        }
    }
}

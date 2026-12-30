package ir.moalem28.app.ui.hanofer

import ir.moalem28.app.ui.components.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ir.moalem28.app.PendingRoute
import ir.moalem28.app.TabKeys
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Jalali
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.digitFor
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.stripInline
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.screens.BooksScreen
import ir.moalem28.app.ui.screens.DomainsScreen
import ir.moalem28.app.ui.screens.ExamsScreen
import ir.moalem28.app.ui.screens.InterviewScreen
import ir.moalem28.app.ui.screens.JobsScreen
import ir.moalem28.app.ui.screens.PlannerScreen
import ir.moalem28.app.ui.screens.SettingsScreen
import ir.moalem28.app.ui.screens.SubjectScreen
import ir.moalem28.app.ui.screens.TimerScreen
import ir.moalem28.app.ui.theme.SubjectPalette
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Number keys 1–4 for the current screen when the bottom bar is hidden (e.g. quiz options). */
object HKeys {
    var digit: ((Int) -> Boolean)? = null
}

private data class HTab(val route: String, val label: String, val iconOf: () -> ImageVector) { val icon: ImageVector get() = iconOf() }

private val HTabs = listOf(
    HTab("home", "خانه") { AppIcons.NavHome },
    HTab("notes", "درسنامه") { AppIcons.NavLessons },
    HTab("quiz", "آزمون") { AppIcons.NavQuiz },
    HTab("more", "بیشتر") { AppIcons.NavMore },
)

/**
 * Root of the Hanofer layer (small-screen mode). Same routes as the regular app, so links, the Pomodoro
 * notification and the tests work unchanged; the key screens are the layer's own, the rest (planner, books, …)
 * are the regular screens drawn with the layer's solid colours and type. No page transitions (MT6737).
 */
@Composable
fun HanoferRoot(vm: AppViewModel) {
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val loadError by vm.loadError.collectAsStateWithLifecycle()
    val c = content
    if (c == null || !st.loaded) { HSplash(loadError); return }
    remember(c) { SubjectPalette.register(c.allSubjects.map { it.id }); 0 }
    if (!st.jobChosen) { HJobPick(c, vm); return }
    val nav = rememberNavController()
    val pending by PendingRoute.value.collectAsStateWithLifecycle()
    LaunchedEffect(pending) { pending?.let { r -> runCatching { nav.go(r) }; PendingRoute.value.value = null } }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = HTabs.any { it.route == route }
    val onTab: (Int) -> Unit = { i ->
        nav.navigate(HTabs[i].route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val tabNow = rememberUpdatedState(onTab)
    DisposableEffect(showBar) {
        val handler: (Int) -> Boolean = { i -> if (showBar && i in HTabs.indices) { tabNow.value(i); true } else HKeys.digit?.invoke(i) ?: false }
        TabKeys.handler = handler
        onDispose { if (TabKeys.handler === handler) TabKeys.handler = null }
    }
    Column(Modifier.fillMaxSize().background(H.c.bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            NavHost(
                nav, startDestination = "home", modifier = Modifier.fillMaxSize(),
                enterTransition = { androidx.compose.animation.EnterTransition.None }, exitTransition = { androidx.compose.animation.ExitTransition.None },
                popEnterTransition = { androidx.compose.animation.EnterTransition.None }, popExitTransition = { androidx.compose.animation.ExitTransition.None },
            ) {
                composable("home") { HHome(c, st, nav) }
                composable("more") { HMore(nav) }
                composable("notes") { HNotesHome(c, st, nav) }
                composable("notes/{id}") { e -> HNotesSubject(c, st, e.arguments?.getString("id").orEmpty(), nav) }
                composable("codes/{id}") { e -> HSubjectCodes(c, e.arguments?.getString("id").orEmpty(), nav) }
                composable("lesson/{id}/{i}") { e -> HLesson(c, st, vm, e.arguments?.getString("id").orEmpty(), e.arguments?.getString("i")?.toIntOrNull() ?: 0, 0, nav) }
                composable("lessonm/{id}/{i}/{m}") { e ->
                    HLesson(c, st, vm, e.arguments?.getString("id").orEmpty(), e.arguments?.getString("i")?.toIntOrNull() ?: 0, e.arguments?.getString("m")?.toIntOrNull() ?: 0, nav)
                }
                composable("quiz") { HQuizHome(c, st, nav) }
                composable("quizrun/{sid}/{n}") { e -> HQuizRun(c, st, vm, e.arguments?.getString("sid").orEmpty(), e.arguments?.getString("n")?.toIntOrNull() ?: 10, nav) }
                composable("flash/{id}") { e -> HFlash(c, e.arguments?.getString("id").orEmpty(), nav) }
                composable("past") { HPastHome(c, st, nav) }
                composable("past/{id}") { e -> HPastExam(c, e.arguments?.getString("id").orEmpty(), nav) }
                composable("settings") { HSettings(st, vm, nav) }
                // Regular screens, drawn with the layer's colours and type (forms and planners the keypad still reaches).
                composable("settings/full") { SettingsScreen(st, vm, nav) }
                composable("quizset/{id}") { e -> ir.moalem28.app.ui.screens.QuizSetupScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), nav) }
                composable("subject/{id}") { e -> SubjectScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), nav) }
                composable("domains") { DomainsScreen(c, st, nav) }
                composable("planner") { PlannerScreen(c, st, vm, nav) }
                composable("hourly") { ir.moalem28.app.ui.screens.HourlyPlannerScreen(c, st, vm, nav) }
                composable("books") { BooksScreen(c, st, vm, nav) }
                composable("books/{id}") { e -> BooksScreen(c, st, vm, nav, focusId = e.arguments?.getString("id")) }
                composable("advice") { ir.moalem28.app.ui.screens.AdviceScreen(c, nav) }
                composable("exams") { ExamsScreen(c, nav) }
                composable("jobs") { JobsScreen(c, st, vm, nav) }
                composable("interview") { InterviewScreen(c, nav) }
                composable("timer") { TimerScreen(c, st, vm, nav) }
                composable("psych") { ir.moalem28.app.ui.screens.PsychRouteScreen(c, st, vm, nav) }
                composable("job/{id}") { e -> ir.moalem28.app.ui.screens.JobDetailScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), nav) }
            }
        }
        if (showBar) HBottomBar(route, onTab)
    }
}

/** Bottom bar: 4 tabs, icon (20dp) + label, number key printed on each; current tab solid accent. */
@Composable
private fun HBottomBar(route: String?, onTab: (Int) -> Unit) {
    val h = H.c
    Column(Modifier.fillMaxWidth().background(h.bg)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(h.accent))
        Row(Modifier.fillMaxWidth().height(42.dp).padding(2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            HTabs.forEachIndexed { i, t ->
                val sel = route == t.route
                val src = remember { MutableInteractionSource() }
                val f by src.collectIsFocusedAsState()
                val fg = if (f) h.onMark else if (sel) h.onBand else h.ink
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(HShape).background(if (f) h.mark else if (sel) h.accent else h.bg)
                        .clickable(interactionSource = src, indication = ripple(), role = Role.Tab) { onTab(i) }
                        .semantics { contentDescription = t.label },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = fg, modifier = Modifier.size(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(digitFor('1' + i).toString(), style = H.t.bar, color = fg)
                        Spacer(Modifier.width(3.dp))
                        Text(t.label, style = H.t.bar, color = fg, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun HSplash(error: String?) {
    val h = H.c
    Column(Modifier.fillMaxSize().background(h.bg).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        HSquare(h.accent, AppIcons.NavLessons, size = 48.dp)
        Spacer(Modifier.height(10.dp))
        Text("معلم ۲۸", style = H.t.big, color = h.textFor(h.accent))
        Text("مسیر معلمی ۱۴۰۶", style = H.t.small, color = h.ink2)
        Spacer(Modifier.height(10.dp))
        Text(error ?: "در حال بارگذاری…", style = H.t.small, color = if (error != null) h.bad else h.ink, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HJobPick(c: Content, vm: AppViewModel) {
    HScreen(title = "برای کدام رشته می‌خوانی؟", subtitle = "بعداً از «بیشتر» قابل تغییر است") {
        items(c.jobs, key = { it.id }) { j -> HRow(j.title, H.c.band(c.jobs.indexOf(j)), onClick = { vm.setJob(j.id) }, number = (c.jobs.indexOf(j) + 1).toString()) }
    }
}

/** Home: days to the exam, progress, one column of colourful entries, tip of the day. */
@Composable
private fun HHome(c: Content, st: UserState, nav: NavHostController) {
    val h = H.c; val t = H.t
    val today = LocalDate.now()
    val daysLeft = Jalali.parse(st.target)?.let { ChronoUnit.DAYS.between(today, it).toInt() }
    val topicIds = remember(c, st.jobId) { c.domainsFor(st.jobId).flatMap { d -> d.subjects.flatMap { s -> s.topics.map { it.id } } }.toHashSet() }
    val progress = remember(topicIds, st.done) { if (topicIds.isEmpty()) 0f else st.done.count { it in topicIds }.toFloat() / topicIds.size }
    val tip = if (c.tips.isEmpty()) "" else c.tips[today.dayOfYear % c.tips.size]
    // Perf (v2.5.2): built once per content (it was rebuilt, with its icon lookups, on every recomposition).
    val entries = remember(c) { listOf(
        Triple("درسنامه", AppIcons.Notes, "notes") to "متن درس‌ها، کدینگ و نقشه ذهنی",
        Triple("تست و آزمون", AppIcons.Test, "quiz") to "تست هر درس، آزمون جامع، غلط‌های من",
        Triple("سؤالات ادوار", AppIcons.Past, "past") to "دفترچه‌های سال‌های قبل",
        Triple("برنامه مطالعه", AppIcons.Plan, "planner") to "برنامه روزانه و مرورها",
        Triple("تایمر", AppIcons.Timer, "timer") to "پومودورو و ثبت دقیقه‌ها",
        Triple("منابع", AppIcons.Books, "books") to "کتاب‌ها و نحوه خواندن",
        Triple("مشاوره", AppIcons.Advice, "advice") to "ماده ۲۸ یا فرهنگیان، سربازی، بومی",
        Triple("ظاهر و تنظیمات", AppIcons.Theme, "settings") to "حالت شب، اندازه متن",
    ).filter { it.first.third != "advice" || c.advice.isNotEmpty() } }
    HScreen(title = if (st.name.isBlank()) "سلام" else "سلام ${st.name}", subtitle = Jalali.format(today), band = h.accent) {
        item(key = "days") {
            HFrame(Modifier.padding(horizontal = HPadH, vertical = 4.dp).fillMaxWidth(), onClick = { nav.go("planner") }, frame = h.accent, frameWidth = 2.dp) { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (daysLeft != null && daysLeft >= 0) daysLeft.fa() else "—", style = t.big, color = if (f) h.onMark else h.textFor(h.accent))
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text("روز تا آزمون", style = t.bodyBold, color = if (f) h.onMark else h.ink)
                        Text("تخمینی ${st.target}".fa(), style = t.small, color = if (f) h.onMark else h.ink2)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("پیشرفت سرفصل‌ها: ${(progress * 100).toInt().fa()}٪", style = t.small, color = if (f) h.onMark else h.ink)
                Spacer(Modifier.height(3.dp))
                HProgress(progress, h.band(1), height = 8.dp)
            }
        }
        items(entries.size, key = { "e$it" }, contentType = { "entry" }) { i ->
            val (e, desc) = entries[i]
            HRow(e.first, h.band(i), onClick = { nav.go(e.third) }, sub = desc, icon = e.second, titleLines = 1)
        }
        // v2.5: this week in solid bars (no gradients / alpha: the TN panel bands them) + streak, tap → timer.
        item(key = "week") {
            val ws = remember(st.dayMinutes, st.planDone, st.quiz, today) { ir.moalem28.app.ui.screens.weekStats(st, today, Jalali.weekIndex(today)) }
            val band = h.band(5)
            HFrame(Modifier.padding(horizontal = HPadH, vertical = 4.dp).fillMaxWidth(), onClick = { nav.go("timer") }, frame = band, frameWidth = 2.dp) { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("این هفته", style = t.bodyBold, color = if (f) h.onMark else h.ink, modifier = Modifier.weight(1f))
                    Text("${ws.weekMinutes} دقیقه".fa(), style = t.label, color = if (f) h.onMark else h.textFor(band))
                }
                HWeekBars(ws.minutes, ws.today, if (f) h.onMark else h.textFor(band), if (f) h.onMark else h.line)
                Text(
                    "زنجیره ${ws.streak} روز • ${ws.lessonsWeek} فصل • ${ws.quizzesWeek} آزمون".fa(),
                    style = t.small, color = if (f) h.onMark else h.ink2,
                )
            }
        }
        if (tip.isNotBlank()) item(key = "tip") {
            HBox("نکته امروز", h.tip) { Text(stripInline(tip).fa(), style = t.small, color = h.ink) }
        }
    }
}

/** «بیشتر»: one column of entries in different hues. */
@Composable
private fun HMore(nav: NavHostController) {
    val entries = listOf(
        Triple("پلنر مطالعه", AppIcons.Plan, "planner") to "برنامه روزانه بعد از مدرسه",
        Triple("برنامه ساعتی", Icons.Rounded.Schedule, "hourly") to "ساعت‌به‌ساعت امروز",
        Triple("تایمر پومودورو", AppIcons.Timer, "timer") to "تمرکز و ثبت دقیقه‌های مطالعه",
        Triple("حیطه‌ها و سرفصل‌ها", AppIcons.Subjects, "domains") to "تیک زدن سرفصل‌های خوانده‌شده",
        Triple("منابع و کتاب‌ها", AppIcons.Books, "books") to "نام کتاب، نویسنده و محدوده",
        Triple("سؤالات ادوار", AppIcons.Past, "past") to "دفترچه‌های سال‌های قبل",
        Triple("تاریخچه و وضعیت آزمون", Icons.Rounded.Lightbulb, "exams") to "برگزارکننده، ساختار و تغییرات",
        Triple("رشته‌های مجاز", Icons.Rounded.WorkOutline, "jobs") to "شغل‌ها و انتخاب رشته",
        Triple("مصاحبه و مدارک", Icons.Rounded.RecordVoiceOver, "interview") to "مراحل بعد از قبولی",
        Triple("مشاوره", AppIcons.Advice, "advice") to "ماده ۲۸ یا فرهنگیان، سربازی، بومی",
        Triple("تنظیمات", AppIcons.Theme, "settings") to "حالت شب، اندازه متن، حالت صفحه کوچک",
    )
    HScreen(title = "بیشتر") {
        items(entries.size, key = { entries[it].first.third }) { i ->
            val (e, desc) = entries[i]
            HRow(e.first, H.c.band(i), onClick = { nav.go(e.third) }, sub = desc, icon = e.second, titleLines = 1)
        }
    }
}

/** Seven solid bars (Saturday … Friday); today full colour, other days framed only; empty days a 2px tick. */
@Composable
private fun HWeekBars(minutes: List<Int>, today: Int, color: Color, line: Color) {
    val max = (minutes.maxOrNull() ?: 0).coerceAtLeast(30)
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(34.dp).padding(vertical = 3.dp)) {
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        val slot = size.width / 7
        val bw = slot * 0.5f
        for (i in 0 until 7) {
            val x = (if (rtl) size.width - slot * (i + 1) else slot * i) + (slot - bw) / 2
            val m = minutes.getOrElse(i) { 0 }
            if (m <= 0) { drawRect(line, androidx.compose.ui.geometry.Offset(x, size.height - 2f), androidx.compose.ui.geometry.Size(bw, 2f)); continue }
            val hh = (size.height * m / max).coerceAtLeast(4f)
            val tl = androidx.compose.ui.geometry.Offset(x, size.height - hh)
            val sz = androidx.compose.ui.geometry.Size(bw, hh)
            if (i == today) drawRect(color, tl, sz) else drawRect(color, tl, sz, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
        }
    }
}

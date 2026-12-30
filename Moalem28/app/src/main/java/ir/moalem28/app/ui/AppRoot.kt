package ir.moalem28.app.ui

import androidx.compose.foundation.background
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import ir.moalem28.app.ui.components.Motion
import ir.moalem28.app.ui.components.focusRing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ir.moalem28.app.ui.components.pulse
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ir.moalem28.app.data.AppViewModel
import androidx.compose.runtime.setValue
import ir.moalem28.app.data.psychFit
import ir.moalem28.app.ui.screens.BooksScreen
import ir.moalem28.app.ui.screens.DomainsScreen
import ir.moalem28.app.ui.screens.ExamsScreen
import ir.moalem28.app.ui.screens.FlashScreen
import ir.moalem28.app.ui.screens.HomeScreen
import ir.moalem28.app.ui.screens.InterviewScreen
import ir.moalem28.app.ui.screens.JobsScreen
import ir.moalem28.app.ui.screens.MoreScreen
import ir.moalem28.app.ui.screens.PlannerScreen
import ir.moalem28.app.ui.screens.QuizHomeScreen
import ir.moalem28.app.ui.screens.QuizRunScreen
import ir.moalem28.app.ui.screens.SettingsScreen
import ir.moalem28.app.ui.screens.SubjectScreen
import ir.moalem28.app.ui.screens.TimerScreen
import ir.moalem28.app.ui.screens.NotesHomeScreen
import ir.moalem28.app.ui.screens.NotesSubjectScreen
import ir.moalem28.app.ui.screens.LessonScreen
import ir.moalem28.app.ui.screens.PastHomeScreen
import ir.moalem28.app.ui.screens.PastExamScreen

// v2.6: icons from the custom duotone set (resolved lazily: the set is bound to Resources by the theme).
private data class Tab(val route: String, val label: String, val iconOf: () -> ImageVector) { val icon: ImageVector get() = iconOf() }

private val tabs = listOf(
    Tab("home", "خانه") { ir.moalem28.app.ui.components.AppIcons.NavHome },
    Tab("notes", "درسنامه") { ir.moalem28.app.ui.components.AppIcons.NavLessons },
    Tab("quiz", "آزمون") { ir.moalem28.app.ui.components.AppIcons.NavQuiz },
    Tab("more", "بیشتر") { ir.moalem28.app.ui.components.AppIcons.NavMore },
)

fun NavHostController.go(route: String) = navigate(route) { launchSingleTop = true }

@Composable
fun AppRoot(vm: AppViewModel) {
    val nav = rememberNavController()
    val content by vm.content.collectAsStateWithLifecycle()
    val st by vm.state.collectAsStateWithLifecycle()
    val loadError by vm.loadError.collectAsStateWithLifecycle()
    val c = content
    // Wait for both the content and the saved settings, so a returning user never sees the job picker /
    // default theme flash, and a new user never skips the job picker.
    if (c == null || !st.loaded) {
        Splash(loadError); return
    }
    androidx.compose.runtime.remember(c) { ir.moalem28.app.ui.theme.SubjectPalette.register(c.allSubjects.map { it.id }); 0 }
    if (!st.jobChosen) {
        JobPick(c, vm); return
    }
    // Route requested from outside (Pomodoro notification → timer screen).
    val pending by ir.moalem28.app.PendingRoute.value.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(pending) {
        pending?.let { r -> runCatching { nav.go(r) }; ir.moalem28.app.PendingRoute.value.value = null }
    }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = tabs.any { it.route == route }
    val cs = MaterialTheme.colorScheme
    val onTab: (Tab) -> Unit = { t ->
        nav.navigate(t.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    // Keypad phones: number keys 1–4 switch tabs while the bottom bar is shown.
    val tabNow = androidx.compose.runtime.rememberUpdatedState(onTab)
    androidx.compose.runtime.DisposableEffect(showBar) {
        val h: (Int) -> Boolean = { i -> if (showBar && i in tabs.indices) { tabNow.value(tabs[i]); true } else false }
        ir.moalem28.app.TabKeys.handler = h
        onDispose { if (ir.moalem28.app.TabKeys.handler === h) ir.moalem28.app.TabKeys.handler = null }
    }
    // Cap the label size so large font scales never clip the bar.
    val fs = LocalDensity.current.fontScale
    val labelStyle = MaterialTheme.typography.labelMedium.let { it.copy(fontSize = it.fontSize * (minOf(fs, 1.3f) / fs)) }
    BoxWithConstraints(Modifier.fillMaxSize().background(cs.background)) {
        val wide = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
            if (wide && showBar && !ir.moalem28.app.ui.components.Compact.on) {
                NavigationRail(
                    containerColor = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxHeight(),
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                ) {
                    Spacer(Modifier.weight(1f))
                    tabs.forEach { t ->
                        NavigationRailItem(
                            selected = route == t.route, onClick = { onTab(t) },
                            icon = { TabIcon(t, route == t.route) },
                            label = { Text(t.label, style = labelStyle, maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = cs.primaryContainer, selectedIconColor = cs.onPrimaryContainer, selectedTextColor = cs.primary,
                                unselectedIconColor = cs.onSurfaceVariant, unselectedTextColor = cs.onSurfaceVariant,
                            ),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showBar && ir.moalem28.app.ui.components.Compact.on) CompactBar(route, onTab)
                    else if (showBar && !wide) {
                        NavigationBar(containerColor = cs.surfaceContainerLow, tonalElevation = 0.dp) {
                            tabs.forEach { t ->
                                NavigationBarItem(
                                    selected = route == t.route,
                                    onClick = { onTab(t) },
                                    icon = { TabIcon(t, route == t.route) },
                                    label = { Text(t.label, style = labelStyle, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = cs.primaryContainer,
                                        selectedIconColor = cs.onPrimaryContainer,
                                        selectedTextColor = cs.primary,
                                        unselectedIconColor = cs.onSurfaceVariant,
                                        unselectedTextColor = cs.onSurfaceVariant,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { pad ->
                NavHost(
                    nav, startDestination = "home", modifier = Modifier.padding(pad).consumeWindowInsets(pad),
                    // Page transitions. Between bottom tabs: a soft cross-fade with a tiny zoom. Into a detail page:
                    // the new page slides in from the reading-forward side (left in RTL) while the old one drifts
                    // and fades; back reverses it. «کاهش حرکت» turns all of this into a quick fade.
                    enterTransition = {
                        when {
                            Motion.reduce -> fadeIn(tween(120))
                            isTabSwitch(initialState.destination.route, targetState.destination.route) -> fadeIn(tween(260, delayMillis = 60)) + scaleIn(tween(320), initialScale = 0.96f)
                            else -> fadeIn(tween(280)) + slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { w -> -w / 4 }
                        }
                    },
                    exitTransition = {
                        when {
                            Motion.reduce -> fadeOut(tween(90))
                            isTabSwitch(initialState.destination.route, targetState.destination.route) -> fadeOut(tween(140))
                            else -> fadeOut(tween(220)) + slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { w -> w / 8 } + scaleOut(tween(340), targetScale = 0.97f)
                        }
                    },
                    popEnterTransition = {
                        when {
                            Motion.reduce -> fadeIn(tween(120))
                            isTabSwitch(initialState.destination.route, targetState.destination.route) -> fadeIn(tween(260, delayMillis = 60)) + scaleIn(tween(320), initialScale = 0.96f)
                            else -> fadeIn(tween(280)) + slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { w -> w / 8 } + scaleIn(tween(340), initialScale = 0.97f)
                        }
                    },
                    popExitTransition = {
                        when {
                            Motion.reduce -> fadeOut(tween(90))
                            isTabSwitch(initialState.destination.route, targetState.destination.route) -> fadeOut(tween(140))
                            else -> fadeOut(tween(220)) + slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { w -> -w / 4 }
                        }
                    },
                ) {
                    composable("home") { HomeScreen(c, st, nav) }
                    composable("domains") { DomainsScreen(c, st, nav) }
                    composable("planner") { PlannerScreen(c, st, vm, nav) }
                    composable("hourly") { ir.moalem28.app.ui.screens.HourlyPlannerScreen(c, st, vm, nav) }
                    composable("quiz") { QuizHomeScreen(c, st, nav) }
                    composable("quizset/{id}") { e -> ir.moalem28.app.ui.screens.QuizSetupScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), nav) }
                    composable("more") { MoreScreen(nav) }
                    composable("subject/{id}") { e -> SubjectScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), nav) }
                    composable("flash/{id}") { e -> FlashScreen(c, e.arguments?.getString("id").orEmpty(), nav) }
                    composable("quizrun/{sid}/{n}") { e ->
                        QuizRunScreen(c, st, vm, e.arguments?.getString("sid").orEmpty(), e.arguments?.getString("n")?.toIntOrNull() ?: 10, nav)
                    }
                    composable("books") { BooksScreen(c, st, vm, nav) }
                    composable("books/{id}") { e -> BooksScreen(c, st, vm, nav, focusId = e.arguments?.getString("id")) }
                    composable("advice") { ir.moalem28.app.ui.screens.AdviceScreen(c, nav) }
                    composable("exams") { ExamsScreen(c, nav) }
                    composable("jobs") { JobsScreen(c, st, vm, nav) }
                    composable("interview") { InterviewScreen(c, nav) }
                    composable("timer") { TimerScreen(c, st, vm, nav) }
                    composable("psych") { ir.moalem28.app.ui.screens.PsychRouteScreen(c, st, vm, nav) }
                    composable("job/{id}") { e -> ir.moalem28.app.ui.screens.JobDetailScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), nav) }
                    composable("notes") { NotesHomeScreen(c, st, nav) }
                    composable("notes/{id}") { e -> NotesSubjectScreen(c, st, e.arguments?.getString("id").orEmpty(), nav) }
                    composable("codes/{id}") { e -> ir.moalem28.app.ui.screens.SubjectCodesScreen(c, e.arguments?.getString("id").orEmpty(), nav) }
                    composable("lesson/{id}/{i}") { e -> LessonScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), e.arguments?.getString("i")?.toIntOrNull() ?: 0, nav) }
                    composable("lessonm/{id}/{i}/{m}") { e ->
                        LessonScreen(c, st, vm, e.arguments?.getString("id").orEmpty(), e.arguments?.getString("i")?.toIntOrNull() ?: 0, nav, e.arguments?.getString("m")?.toIntOrNull() ?: 0)
                    }
                    composable("past") { PastHomeScreen(c, st, nav) }
                    composable("past/{id}") { e -> PastExamScreen(c, e.arguments?.getString("id").orEmpty(), nav) }
                    composable("settings") { SettingsScreen(st, vm, nav) }
                    // «اپ‌های قبول شو»: three separate apps inside معلم ۲۸
                    composable("qhub") { ir.moalem28.app.ui.screens.QHubScreen(nav) }
                    composable("qapp/{a}") { e -> ir.moalem28.app.ui.screens.QAppScreen(e.arguments?.getString("a").orEmpty(), nav) }
                    composable("qsub/{a}/{s}") { e -> ir.moalem28.app.ui.screens.QSubjectScreen(e.arguments?.getString("a").orEmpty(), e.arguments?.getString("s").orEmpty(), nav) }
                    composable("qch/{a}/{s}/{c}") { e -> ir.moalem28.app.ui.screens.QChapterScreen(e.arguments?.getString("a").orEmpty(), e.arguments?.getString("s").orEmpty(), e.arguments?.getString("c")?.toIntOrNull() ?: 0, nav) }
                    composable("qles/{a}/{s}/{c}/{l}") { e ->
                        ir.moalem28.app.ui.screens.QLessonScreen(e.arguments?.getString("a").orEmpty(), e.arguments?.getString("s").orEmpty(), e.arguments?.getString("c")?.toIntOrNull() ?: 0, e.arguments?.getString("l")?.toIntOrNull() ?: 0, nav)
                    }
                    composable("qquiz/{a}/{s}/{c}/{l}") { e ->
                        ir.moalem28.app.ui.screens.QQuizScreen(e.arguments?.getString("a").orEmpty(), e.arguments?.getString("s").orEmpty(), e.arguments?.getString("c")?.toIntOrNull() ?: 0, e.arguments?.getString("l")?.toIntOrNull() ?: 0, nav)
                    }
                    composable("qdocs/{a}/{k}") { e -> ir.moalem28.app.ui.screens.QDocsScreen(e.arguments?.getString("a").orEmpty(), e.arguments?.getString("k").orEmpty(), nav) }
                }
            }
        }
        // Content scrolls under a solid status-bar strip instead of under the clock.
        ir.moalem28.app.ui.components.StatusBarScrim(Modifier.align(Alignment.TopCenter))
    }
}

/**
 * Small-screen bottom bar (240×320 keypad phones): 44dp instead of 80dp, icon + short label, a solid
 * highlight for the current tab and a focus ring for the D-pad. Each label carries its number key (۱–۴).
 */
@Composable
private fun CompactBar(route: String?, onTab: (Tab) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(cs.surfaceContainer).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(cs.outline))
        Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 2.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            tabs.forEachIndexed { i, t ->
                val sel = route == t.route
                val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .focusRing(src, shape)
                        .clip(shape)
                        .background(if (sel) cs.primary else Color.Transparent)
                        .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), onClick = { onTab(t) })
                        .semantics { contentDescription = t.label },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val fg = if (sel) cs.onPrimary else cs.onSurface
                    Icon(t.icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                    Text("${ir.moalem28.app.ui.components.digitFor('1' + i)} ${t.label}", color = fg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

private fun isTabSwitch(from: String?, to: String?): Boolean = tabs.any { it.route == from } && tabs.any { it.route == to }

/** Bottom-bar / rail icon: pops with a little bounce and tilt when it becomes selected. */
@Composable
private fun TabIcon(t: Tab, selected: Boolean) {
    val s by animateFloatAsState(if (selected) 1.18f else 1f, if (Motion.reduce) tween(0) else spring(dampingRatio = 0.45f, stiffness = 500f), label = "tabIcon")
    // Tilt only while the spring is still bouncing; settles upright.
    Icon(t.icon, contentDescription = t.label, modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s; rotationZ = if (selected) (s - 1.18f) * -60f else 0f })
}


@Composable
private fun Splash(error: String? = null) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(cs.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ir.moalem28.app.ui.components.AppMark(Modifier.size(96.dp).pulse(amount = 0.04f))
            // Always Persian on the splash: it shows before the in-app language applies, so the system locale would otherwise pick "Teacher 28".
            Text("معلم ۲۸", color = cs.primary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("مسیر معلمی ۱۴۰۶", color = cs.onSurfaceVariant)
            if (error != null) {
                Text(error, color = cs.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 24.dp))
                return@Column
            }
            CircularProgressIndicator(color = cs.primary, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
            // skeleton cards while the content loads
            Column(Modifier.widthIn(max = 320.dp).padding(horizontal = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ir.moalem28.app.ui.components.ShimmerBlock(height = 54.dp)
                ir.moalem28.app.ui.components.ShimmerBlock(height = 18.dp)
                ir.moalem28.app.ui.components.ShimmerBlock(Modifier.padding(end = 60.dp), height = 18.dp)
            }
        }
    }
}

@Composable
private fun JobPick(c: ir.moalem28.app.data.Content, vm: AppViewModel) {
    val cs = MaterialTheme.colorScheme
    var psych: Boolean by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = psych) { psych = false }
    if (psych) {
        // In the first-run picker there is no job detail to open: a tap picks the job.
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            ir.moalem28.app.ui.screens.PsychEligibleScreen(c, null, onBack = { psych = false }, onOpen = null, onPick = { vm.setJob(it.id) })
        }
        return
    }
    Column(
        Modifier.fillMaxSize().background(cs.background).safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(24.dp).wrapContentWidth().widthIn(max = 640.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("برای کدام رشته می‌خوانی؟", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("فقط درس‌ها و سؤال‌های همین رشته نمایش داده می‌شود. بعداً از «بیشتر › رشته‌ها» قابل تغییر است.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
        if (c.jobs.any { it.psychFit in ir.moalem28.app.ui.screens.PsychGroups }) {
            ir.moalem28.app.ui.components.FancyCard(modifier = Modifier, onClick = { psych = true }, accent = cs.tertiary) {
                Text("مدرک روانشناسی داری؟", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = cs.tertiary)
                Text("ببین با مدرک روانشناسی در کدام رشته‌ها می‌توانی شرکت کنی", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.size(10.dp))
        }
        c.jobs.forEach { j ->
            ir.moalem28.app.ui.components.FancyCard(modifier = Modifier, onClick = { vm.setJob(j.id) }) {
                Text(j.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

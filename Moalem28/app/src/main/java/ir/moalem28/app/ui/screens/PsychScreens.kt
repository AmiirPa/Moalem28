package ir.moalem28.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.Job
import ir.moalem28.app.data.PsychFit
import ir.moalem28.app.data.UserState
import ir.moalem28.app.data.psychFit
import ir.moalem28.app.data.psychParts
import ir.moalem28.app.ui.components.EmptyState
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.components.FactSheet
import ir.moalem28.app.ui.components.cardGrid
import ir.moalem28.app.ui.components.gridColumns
import ir.moalem28.app.ui.components.plainOf

/** Groups shown on the psychology screen, in order. Everything is read from Job.psychEligible. */
val PsychGroups = listOf(PsychFit.SURE, PsychFit.CONDITIONAL, PsychFit.PROBABLE)

/** Fit levels in the theme's family: sure = primary, conditional = tertiary, probable = secondary, rest neutral. */
@Composable
fun psychColor(f: PsychFit): Color = when (f) {
    PsychFit.SURE -> MaterialTheme.colorScheme.primary
    PsychFit.CONDITIONAL -> MaterialTheme.colorScheme.tertiary
    PsychFit.PROBABLE -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun groupHint(f: PsychFit): String = when (f) {
    PsychFit.SURE -> "در جدول شرایط احراز، روانشناسی برای این رشته‌ها آمده است."
    PsychFit.CONDITIONAL -> "شرکت ممکن است ولی شرط دارد (مثلاً فقط کارشناسی ارشد، گرایش خاص یا دوره لازم)."
    PsychFit.PROBABLE -> "نشانه‌هایی هست ولی قطعی نیست؛ حتماً در دفترچه بررسی کن."
    else -> ""
}

/** Counts per group, for the Home card. */
private var psychMemo: Pair<Content, Map<PsychFit, Int>>? = null

/** Perf (v2.4): memoised per content instance (psychFit parses every job's text; Home called it on every recomposition). */
fun psychCounts(c: Content): Map<PsychFit, Int> =
    psychMemo?.takeIf { it.first === c }?.second ?: c.jobs.groupingBy { it.psychFit }.eachCount().also { psychMemo = c to it }

/**
 * «با مدرک روانشناسی در کدام رشته‌ها می‌توانم شرکت کنم؟»
 * [onOpen] opens a job's detail (null inside the first-run job picker, where a tap picks the job).
 */
@Composable
fun PsychEligibleScreen(
    c: Content,
    currentJobId: String?,
    onBack: (() -> Unit)?,
    onOpen: ((Job) -> Unit)?,
    onPick: (Job) -> Unit,
) {
    val groups = remember(c) { c.jobs.groupBy { it.psychFit } }
    val eligible = PsychGroups.sumOf { groups[it]?.size ?: 0 }
    val unknown = groups[PsychFit.UNKNOWN].orEmpty()
    val no = groups[PsychFit.NO]?.size ?: 0
    var showUnknown by rememberSaveable { mutableStateOf(false) }
    val cols = if (gridColumns() >= 2) 2 else 1
    ScreenList(
        title = "با مدرک روانشناسی کجا؟",
        subtitle = "با مدرک روانشناسی در کدام رشته‌ها می‌توانم شرکت کنم؟",
        onBack = onBack,
        trailing = { Icon(Icons.Rounded.Psychology, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp)) },
    ) {
        item(key = "disclaimer") {
            FancyCard(accent = MaterialTheme.colorScheme.tertiary) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("شرایط احراز را با دفترچه سال آزمون تطبیق بده.", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "این فهرست از اطلاعات ثبت‌شده در برنامه (جدول‌های شرایط احراز سال‌های قبل) ساخته شده و ممکن است در دفترچه جدید تغییر کند.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                // Wraps at large font scales; groups with no job are left out (e.g. when every job is «قطعی»).
                ir.moalem28.app.ui.components.WrapRow(spacing = 6.dp) {
                    PsychGroups.filter { (groups[it]?.size ?: 0) > 0 }.forEach { f -> Pill("${f.label}: ${(groups[f]?.size ?: 0).fa()}", psychColor(f)) }
                }
            }
        }
        if (eligible == 0) {
            item(key = "empty") {
                EmptyState(Icons.Rounded.SearchOff, "رشته‌ای با مدرک روانشناسی ثبت نشده", "اطلاعات شرایط احراز در نسخه فعلی محتوا نیامده است؛ دفترچه آزمون را ببین.")
            }
        }
        PsychGroups.forEach { f ->
            val list = groups[f].orEmpty()
            if (list.isNotEmpty()) {
                item(key = "h_${f.name}") {
                    SectionTitle("${f.label} (${list.size.fa()})", color = psychColor(f))
                    Text(groupHint(f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))
                }
                cardGrid(list, cols, key = { "j_${it.id}" }) { j -> PsychJobRow(j, f, j.id == currentJobId, onOpen, onPick) }
            }
        }
        if (unknown.isNotEmpty()) {
            item(key = "unk_h") {
                TextButton(onClick = { showUnknown = !showUnknown }, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text((if (showUnknown) "پنهان کردن" else "نمایش") + " ${unknown.size.fa()} رشته بررسی‌نشده")
                }
            }
            if (showUnknown) cardGrid(unknown, cols, key = { "u_${it.id}" }) { j -> PsychJobRow(j, PsychFit.UNKNOWN, j.id == currentJobId, onOpen, onPick) }
        }
        if (no > 0) item(key = "no") {
            Text(
                "${no.fa()} رشته دیگر طبق اطلاعات برنامه با مدرک روانشناسی مجاز نیست.",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun PsychJobRow(j: Job, f: PsychFit, selected: Boolean, onOpen: ((Job) -> Unit)?, onPick: (Job) -> Unit) {
    val col = psychColor(f)
    val (head, body) = j.psychParts
    FancyCard(
        modifier = Modifier.semantics { contentDescription = "${j.title}، ${f.label}. ${plainOf(j.psychEligible)}" },
        onClick = { if (onOpen != null) onOpen(j) else onPick(j) },
        accent = col,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(j.title.fa(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            Pill(f.label, col)
        }
        // The verdict before «—» is itself the condition for «فقط …» rows; «بله» needs no repeat.
        if (head.isNotBlank() && !head.startsWith("بله")) Text(head.fa(), color = col, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        if (body.isNotBlank()) FactSheet(body, col, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        if (selected) Pill("✓ شغل هدف من")
        else OutlinedButton(onClick = { onPick(j) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (onOpen == null) "انتخاب این رشته" else "انتخاب به‌عنوان شغل هدف")
        }
    }
}

/** Route «psych». */
@Composable
fun PsychRouteScreen(c: Content, st: UserState, vm: AppViewModel, nav: NavHostController) {
    PsychEligibleScreen(
        c, st.jobId, onBack = { nav.popBackStack() },
        onOpen = { j -> nav.navigate("job/${j.id}") { launchSingleTop = true } },
        onPick = { j -> vm.setJob(j.id) },
    )
}

/** Route «job/{id}»: one job's details. */
@Composable
fun JobDetailScreen(c: Content, st: UserState, vm: AppViewModel, id: String, nav: NavHostController) {
    val j = c.job(id)
    if (j == null) { NotFoundScreen(nav, "این رشته پیدا نشد"); return }
    ScreenList(title = j.title, subtitle = "گروه: ${j.group}".fa(), onBack = { nav.popBackStack() }) {
        item { JobInfoCard(j, st.jobId == j.id) { vm.setJob(j.id) } }
    }
}

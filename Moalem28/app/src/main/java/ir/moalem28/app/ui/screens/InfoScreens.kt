package ir.moalem28.app.ui.screens

import ir.moalem28.app.ui.components.dpadExitField
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import ir.moalem28.app.ui.components.AppChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.Content
import ir.moalem28.app.data.psychFit
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.Bullet
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.IconBadge
import ir.moalem28.app.ui.components.Pill
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.SectionTitle
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.FactSheet
import ir.moalem28.app.ui.components.cardGrid
import ir.moalem28.app.ui.components.gridColumns
import ir.moalem28.app.ui.components.hasMarkup
import ir.moalem28.app.ui.theme.isDark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.MenuBook

/** Attention colour (notes, «check before buying»): the theme's tertiary, a near neighbour of the accent. */
private val orange: Color @Composable get() = MaterialTheme.colorScheme.tertiary
private val MoreColors: List<Color> get() = ir.moalem28.app.ui.theme.Harmony.colors

@Composable
fun MoreScreen(nav: NavHostController) {
    val cols = gridColumns()
    val entries = listOf(
        Triple("اپ‌های قبول شو", Icons.Rounded.Apps, "qhub") to "سه اپلیکیشن کامل، هر کدام جدا",
        Triple("پلنر مطالعه", Icons.Rounded.CalendarMonth, "planner") to "برنامه روزانه بعد از مدرسه",
        Triple("تایمر پومودورو", Icons.Rounded.Timer, "timer") to "تمرکز و ثبت دقیقه‌های مطالعه",
        Triple("حیطه‌ها و سرفصل‌ها", Icons.Rounded.CollectionsBookmark, "domains") to "تیک زدن سرفصل‌های خوانده‌شده",
        Triple("منابع و کتاب‌ها", Icons.Rounded.MenuBook, "books") to "نام کتاب، نویسنده و محدوده",
        Triple("تاریخچه و وضعیت آزمون", Icons.Rounded.History, "exams") to "برگزارکننده، ساختار، تاریخ‌ها و تغییرات هر سال",
        Triple("رشته‌های مجاز", Icons.Rounded.WorkOutline, "jobs") to "شغل‌های مجاز با لیسانس روانشناسی",
        Triple("مصاحبه و مدارک", Icons.Rounded.RecordVoiceOver, "interview") to "مراحل بعد از قبولی",
        Triple("مشاوره", Icons.Rounded.Psychology, "advice") to "ماده ۲۸ یا فرهنگیان، سربازی، بومی، ظرفیت‌ها، منابع",
        Triple("تنظیمات", Icons.Rounded.Palette, "settings") to "حالت شب، فونت و اندازه متن",
    )
    ScreenList(title = "بیشتر", subtitle = "") {
        cardGrid(entries.withIndex().toList(), cols, key = { it.value.first.third }) { (i, e) ->
            val (t, desc) = e
            val col = MoreColors[i % MoreColors.size]
            FancyCard(onClick = { nav.go(t.third) }, accent = col) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(t.second, col)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.first.fa(), fontWeight = FontWeight.Bold)
                        Text(desc.fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun BooksScreen(c: Content, st: UserState, vm: AppViewModel, nav: NavHostController, focusId: String? = null) {
    // Opened for one book (from «مشاوره» or a subject screen): show only it until «همه منابع» is tapped.
    var focus by rememberSaveable { mutableStateOf(focusId?.takeIf { id -> c.book(id) != null }) }
    val cols = gridColumns()
    val ctx = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    // Saveable: the system file picker may recreate the activity before it returns.
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val id = pending
        if (uri != null && id != null) vm.attachBook(id, uri)
        pending = null
    }
    val job = c.job(st.jobId)
    val bookDomain = remember(c) {
        c.books.associate { b -> b.id to c.visibleDomains.filter { d -> d.subjects.any { b.id in it.bookIds } }.map { it.id } }
    }
    // Persian-normalised (ي/ك, نیم‌فاصله) and case-insensitive, like the notes search.
    val nq = ir.moalem28.app.data.normFa(query).lowercase()
    val list = if (focus != null) c.books.filter { it.id == focus } else c.books.filter { b ->
        (nq.isBlank() || listOf(b.title, b.author, b.publisher).any { ir.moalem28.app.data.normFa(it).lowercase().contains(nq) }) &&
            when (filter) {
                "all" -> true
                "mine" -> bookDomain[b.id].orEmpty().any { it == "general" || it == "shared" || it == job?.domainId }
                else -> filter in bookDomain[b.id].orEmpty()
            }
    }
    ScreenList(
        title = "منابع و کتاب‌ها", subtitle = "${c.books.size.fa()} منبع از دفترچه‌های ۱۴۰۲ تا ۱۴۰۴", onBack = { nav.popBackStack() },
        header = {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary) },
                placeholder = { Text("جست‌وجوی کتاب، نویسنده یا ناشر", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                modifier = Modifier.fillMaxWidth().dpadExitField(),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onBackground, unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                    focusedBorderColor = MaterialTheme.colorScheme.onBackground, unfocusedBorderColor = MaterialTheme.colorScheme.outline, cursorColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
    ) {
        if (focus != null) item(key = "focus") {
            WrapRow(Modifier.padding(horizontal = 16.dp), spacing = 6.dp) {
                AppChip(selected = true, onClick = { focus = null }, label = { Text("نمایش همه منابع") })
            }
        }
        if (focus == null) item {
            // Only domains that have books (and that some job is examined in): no chips that lead to an empty list.
            val withBooks = remember(c) { bookDomain.values.flatten().toSet() }
            val filters = listOf("all" to "همه", "mine" to "مسیر من") + c.visibleDomains.filter { it.id in withBooks }.map { it.id to it.title.replace("حیطه ", "") }
            WrapRow(Modifier.padding(horizontal = 16.dp), spacing = 6.dp) {
                filters.forEach { (id, label) -> AppChip(selected = filter == id, onClick = { filter = id }, label = { Text(label.fa()) }) }
            }
        }
        item {
            FancyCard(accent = orange) {
                FactSheet(c.meta.disclaimer, orange, style = MaterialTheme.typography.bodySmall)
            }
        }
        cardGrid(list, cols, key = { it.id }) { b ->
            val uri = st.bookUris[b.id]
            FancyCard {
                Text(b.title.fa(), fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                Spacer(Modifier.height(4.dp))
                BookFacts(b, MaterialTheme.colorScheme.primary)
                if (b.howToStudy.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    // Composed only while open (AnimatedVisibility), so 82 long guides cost nothing while closed.
                    ir.moalem28.app.ui.components.Collapsible("نحوه خواندن این کتاب", initiallyOpen = b.id == focusId) {
                        FactSheet(b.howToStudy, MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (!b.verified) Pill("قبل از خرید با دفترچه چک شود", orange, Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(8.dp))
                WrapRow {
                    if (uri != null) {
                        Button(onClick = {
                            runCatching {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), "application/pdf")
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                                )
                            }.onFailure { Toast.makeText(ctx, "برنامه‌ای برای باز کردن PDF پیدا نشد", Toast.LENGTH_SHORT).show() }
                        }) { Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(6.dp)); Text("باز کردن") }
                        TextButton(onClick = { vm.detachBook(b.id) }) { Text("حذف پیوست") }
                    } else {
                        OutlinedButton(onClick = { pending = b.id; picker.launch(arrayOf("application/pdf")) }) {
                            Icon(Icons.Rounded.PictureAsPdf, null); Spacer(Modifier.width(6.dp)); Text("پیوست PDF خودم")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExamsScreen(c: Content, nav: NavHostController) {
    val cols = gridColumns()
    ScreenList(title = "بررسی ادوار آزمون", subtitle = "ماده ۲۸ — برگزارکننده، ساختار، تاریخ‌ها و تغییرات", onBack = { nav.popBackStack() }) {
        cardGrid(c.exams, if (cols >= 2) 2 else 1, key = { it.year }) { e ->
            val color = when (e.status) {
                "برگزار شد" -> MaterialTheme.colorScheme.primary
                "برگزار نشد" -> MaterialTheme.colorScheme.error
                else -> orange
            }
            FancyCard(accent = color) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.year.fa(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = color, modifier = Modifier.weight(1f))
                    // A long status may take at most half the row instead of squeezing the year to nothing.
                    if (e.status.isNotBlank()) Pill(e.status, color, Modifier.weight(1f, fill = false))
                }
                if (e.organizer.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    FactSheet("برگزارکننده: ${e.organizer}", color, style = MaterialTheme.typography.bodySmall)
                }
                // Each list under its own coloured sub-header; every item may itself carry FactSheet markup.
                ExamSection("تاریخ‌ها", "📅", e.dates, MaterialTheme.colorScheme.primary)
                ExamSection("ساختار و ضرایب", "🧮", e.structure, MaterialTheme.colorScheme.secondary)
                ExamSection("تغییرات", "🔄", e.changes, MaterialTheme.colorScheme.tertiary)
            }
        }
        item {
            FancyCard(accent = orange) {
                Text("درباره برگزارکننده", fontWeight = FontWeight.Black)
                Text("برگزارکننده هر دوره در کارت همان سال آمده است. برگزارکننده و زمان آزمون ۱۴۰۶ را فقط از دفترچه رسمی همان سال ملاک قرار بده.".fa(), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun JobsScreen(c: Content, st: UserState, vm: AppViewModel, nav: NavHostController) {
    val cols = gridColumns()
    ScreenList(title = "رشته‌ها و شغل‌ها", subtitle = "شرایط، سهم بخش‌ها و وضعیت مدرک روانشناسی — کد دقیق را در دفترچه سال آزمون چک کن", onBack = { nav.popBackStack() }) {
        item(key = "psych") {
            FancyCard(onClick = { nav.go("psych") }, accent = MaterialTheme.colorScheme.tertiary) {
                Text("با مدرک روانشناسی در کدام رشته‌ها می‌توانم شرکت کنم؟", fontWeight = FontWeight.Black)
                Text("فهرست قطعی، با شرط و احتمالی", style = MaterialTheme.typography.bodySmall)
            }
        }
        cardGrid(c.jobs, if (cols >= 2) 2 else 1, key = { it.id }) { j -> JobInfoCard(j, st.jobId == j.id) { vm.setJob(j.id) } }
        // Read from the data (was a fixed «دبیری و هنرآموزی» card that contradicted a دبیر job in the list).
        val notEligible = c.jobs.count { it.psychFit == ir.moalem28.app.data.PsychFit.NO }
        if (notEligible > 0) item(key = "no_psych") {
            FancyCard(accent = orange) {
                Text("رشته‌های غیرمجاز برای روانشناسی", fontWeight = FontWeight.Black)
                Text("${notEligible.fa()} رشته از این فهرست طبق اطلاعات برنامه با مدرک روانشناسی مجاز نیست؛ برچسب «مدرک روانشناسی» هر کارت را ببین.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** One job: title, group, select button, psychology eligibility, note and the parts chart. */
@Composable
fun JobInfoCard(j: ir.moalem28.app.data.Job, selected: Boolean, onPick: () -> Unit) {
    FancyCard(accent = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline) {
        Text(j.title.fa(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
        Text("گروه: ${j.group.fa()}", style = MaterialTheme.typography.labelMedium)
        // Full-width select button below the title, so long titles never squeeze it.
        Spacer(Modifier.height(6.dp))
        if (selected) Pill("✓ شغل هدف من")
        else OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth()) { Text("انتخاب به‌عنوان شغل هدف") }
        Spacer(Modifier.height(6.dp))
        val fit = j.psychFit
        Text("مدرک روانشناسی: " + fit.label, color = psychColor(fit), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(4.dp))
        FactSheet(j.psychEligible, psychColor(fit), style = MaterialTheme.typography.bodyMedium)
        if (j.note.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            FactSheet(j.note, MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodySmall)
        }
        if (j.parts.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("سهم بخش‌های تخصصی", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            PartsChart(j.parts.map { it.title to it.points })
        }
    }
}

@Composable
private fun PartsChart(parts: List<Pair<String, Int>>) {
    val max = (parts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1).toFloat()
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.tertiary)
    Column(Modifier.padding(top = 6.dp)) {
        parts.forEachIndexed { i, (name, pts) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                Text(name.fa(), style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.42f).padding(end = 6.dp))
                val col = colors[i % colors.size]
                Canvas(Modifier.weight(0.58f).height(16.dp)) {
                    drawRoundRect(col.copy(alpha = 0.15f), size = size, cornerRadius = CornerRadius(20f, 20f))
                    drawRoundRect(col, topLeft = Offset(size.width * (1f - pts / max), 0f), size = Size(size.width * pts / max, size.height), cornerRadius = CornerRadius(20f, 20f))
                }
                Text(" ${pts.fa()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun InterviewScreen(c: Content, nav: NavHostController) {
    val cols = gridColumns()
    ScreenList(title = "مصاحبه و مدارک", subtitle = "از کتبی تا حکم معلمی", onBack = { nav.popBackStack() }) {
        cardGrid(c.interview.withIndex().toList(), cols, key = { "${it.index}" }) { (i, s) ->
            val col = SectionColors[i % SectionColors.size]
            FancyCard(accent = col) {
                Text(s.title.fa(), fontWeight = FontWeight.Black, color = col)
                Spacer(Modifier.height(6.dp))
                TipItems(s.items, col)
            }
        }
    }
}

@Composable
fun MiniIcon(icon: ImageVector) {
    Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
    }
}


/** Distinct colours for consecutive info sections (interview steps, planner phases). */
val SectionColors: List<Color> get() = ir.moalem28.app.ui.theme.Harmony.colors

/**
 * A TipSection's items: plain one-liners are grouped as one bullet list; items with FactSheet markup
 * (tables, «key: value», callouts…) are rendered as their own boxes.
 */
@Composable
fun TipItems(items: List<String>, color: Color) {
    val text = items.joinToString("\n") { if (hasMarkup(it) || it.startsWith("- ") || it.startsWith("• ")) it else "- $it" }
    FactSheet(text, color)
}

@Composable
private fun ExamSection(title: String, emoji: String, items: List<String>, color0: Color) {
    if (items.isEmpty()) return
    val color = color0
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.clip(RoundedCornerShape(10.dp)).background(ir.moalem28.app.ui.theme.containerOf(color)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji)
        Spacer(Modifier.width(6.dp))
        Text(title, fontWeight = FontWeight.Black, color = ir.moalem28.app.ui.theme.onContainerOf(color), style = MaterialTheme.typography.titleSmall)
    }
    Spacer(Modifier.height(6.dp))
    TipItems(items, color)
}

/** Author / publisher / scope / note of a book as one tidy fact card (scope or note may carry markup). */
@Composable
fun BookFacts(b: ir.moalem28.app.data.Book, color: Color) {
    val facts = buildList {
        if (b.author.isNotBlank()) add("نویسنده/مؤلف: ${b.author}")
        if (b.translator.isNotBlank()) add("مترجم: ${b.translator}")
        if (b.editor.isNotBlank()) add("ویراستار: ${b.editor}")
        if (b.publisher.isNotBlank()) add("ناشر: ${b.publisher}")
        if (b.imprint.isNotBlank()) add("ناشر/ویراست: ${b.imprint}")
        if (b.city.isNotBlank()) add("شهر: ${b.city}")
        if (b.firstYear.isNotBlank()) add("سال نخست: ${b.firstYear}")
        if (b.latestEdition.isNotBlank()) add("آخرین چاپ: ${b.latestEdition}")
        if (b.isbn.isNotBlank()) add("شابک: ${b.isbn}")
        if (b.pages.isNotBlank()) add("تعداد صفحات: ${b.pages}")
        if (b.originalTitle.isNotBlank()) add("عنوان اصلی: ${b.originalTitle}")
        if (b.originalYear.isNotBlank()) add("سال اصلی: ${b.originalYear}")
        if (b.scope.isNotBlank() && !hasMarkup(b.scope)) add("محدوده: ${b.scope.replace("\n", " ")}")
    }
    if (facts.isNotEmpty()) FactSheet(facts.joinToString("\n"), color, style = MaterialTheme.typography.bodySmall)
    if (b.scope.isNotBlank() && hasMarkup(b.scope)) {
        Spacer(Modifier.height(6.dp))
        FactSheet("## محدوده\n" + b.scope, color, style = MaterialTheme.typography.bodySmall)
    }
    if (b.note.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        FactSheet(if (hasMarkup(b.note)) b.note else "> " + b.note, color, style = MaterialTheme.typography.bodySmall)
    }
}

/** «محدوده» of a book on the subject screen. */
@Composable
fun BookScope(scope: String, color: Color) {
    if (hasMarkup(scope)) FactSheet("## محدوده\n$scope", color, style = MaterialTheme.typography.bodySmall)
    else FactSheet("محدوده: $scope", color, style = MaterialTheme.typography.bodySmall)
}

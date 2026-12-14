package ir.moalem28.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.Content
import ir.moalem28.app.ui.components.AppChip
import ir.moalem28.app.ui.components.EmptyState
import ir.moalem28.app.ui.components.FactSheet
import ir.moalem28.app.ui.components.FancyCard
import ir.moalem28.app.ui.components.ScreenList
import ir.moalem28.app.ui.components.WrapRow
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go

/**
 * «مشاوره»: long counselling content from content.json "advice".
 * Performance: every section header and every block of an open section is its own LazyColumn item,
 * so only the blocks on screen are composed; closed sections compose nothing but their header.
 */
@Composable
fun AdviceScreen(c: Content, nav: NavHostController) {
    val sections = c.advice
    // Open sections by id (saveable as a joined string so it survives rotation and process death).
    var openIds by rememberSaveable { mutableStateOf(sections.firstOrNull()?.id.orEmpty()) }
    val open = openIds.split(',').filter { it.isNotBlank() }.toSet()
    fun toggle(id: String) {
        openIds = (if (id in open) open - id else open + id).joinToString(",")
    }
    ScreenList(
        title = "مشاوره",
        subtitle = "ماده ۲۸ یا فرهنگیان، سربازی، بومی، ظرفیت‌ها، منابع",
        onBack = { nav.popBackStack() },
    ) {
        if (sections.isEmpty()) {
            item(key = "empty") { EmptyState(Icons.Rounded.MenuBook, "محتوای مشاوره در این نسخه نیست", "", MaterialTheme.colorScheme.primary) }
            return@ScreenList
        }
        // Quick index: tap a chip to open that section.
        item(key = "index") {
            WrapRow(Modifier.padding(horizontal = 16.dp), spacing = 6.dp) {
                sections.forEach { s ->
                    AppChip(selected = s.id in open, onClick = { toggle(s.id) }, label = { Text((s.emoji + " " + s.title).trim().fa()) })
                }
            }
        }
        sections.forEachIndexed { si, s ->
            val col = SectionColors[si % SectionColors.size]
            val isOpen = s.id in open
            item(key = "h_${s.id}", contentType = "advice_header") {
                FancyCard(onClick = { toggle(s.id) }, accent = col) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (s.emoji.isNotBlank()) { Text(s.emoji, style = MaterialTheme.typography.titleLarge); Spacer(Modifier.width(10.dp)) }
                        Column(Modifier.weight(1f)) {
                            Text(s.title.fa(), fontWeight = FontWeight.Black, color = col)
                            if (s.summary.isNotBlank()) Text(s.summary.fa(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (isOpen) {
                s.blocks.forEachIndexed { bi, b ->
                    item(key = "b_${s.id}_$bi", contentType = "advice_block") {
                        FancyCard(accent = col) {
                            FactSheet(b.text, col)
                            val linked = b.books.mapNotNull { c.book(it) }
                            if (linked.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                Text("کتاب‌های این بخش در «منابع و کتاب‌ها»:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                WrapRow(spacing = 6.dp) {
                                    linked.forEach { bk ->
                                        AppChip(
                                            selected = false, onClick = { nav.go("books/${bk.id}") },
                                            label = { Text(("📘 " + bk.title.substringBefore(':').substringBefore('(').substringBefore('—').trim().take(40)).fa()) },
                                            color = col,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "foot") {
            Text(
                "ملاک نهایی همیشه متن دفترچه‌ی سال آزمون است. مواردی که «(با منبع چک شود)» دارند تأیید رسمی نشده‌اند.".fa(),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
    }
}

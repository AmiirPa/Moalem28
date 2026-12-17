package ir.moalem28.app.ui.smallphone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.data.UserState
import ir.moalem28.app.ui.components.Compact
import ir.moalem28.app.ui.components.fa
import ir.moalem28.app.ui.go

/**
 * Settings of the layer: only what matters on a 240×320 keypad phone, each as a row of big choices
 * (no sliders: a keypad cannot drag). Colours, fonts and the rest stay one row away («تنظیمات کامل»).
 */
@Composable
fun HSettings(st: UserState, vm: AppViewModel, nav: NavHostController) {
    val h = H.c; val t = H.t
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val auto = remember(cfg.smallestScreenWidthDp, cfg.densityDpi) { Compact.autoDetect(ctx) }
    val c0 = h.band(0); val c1 = h.band(3); val c2 = h.band(1); val c3 = h.band(5)
    HScreen(title = "ظاهر و تنظیمات", subtitle = "حالت صفحه کوچک (گوشی دکمه‌ای)", onBack = { nav.popBackStack() }) {
        item(key = "dark") {
            HBox("حالت نمایش", c0) {
                HSegments(listOf("خودکار", "روز", "شب"), st.darkMode.coerceIn(0, 2), c0) { vm.setDark(it) }
            }
        }
        item(key = "size") {
            HBox("اندازه متن: ${(st.smallTextScale * 100).toInt().fa()}٪", c1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    HButton("کوچک‌تر −", c1, filled = false, modifier = Modifier.weight(1f)) { vm.setSmallTextScale(st.smallTextScale - 0.05f) }
                    HButton("بزرگ‌تر +", c1, modifier = Modifier.weight(1f)) { vm.setSmallTextScale(st.smallTextScale + 0.05f) }
                }
                Spacer(Modifier.height(4.dp))
                Text("نمونه متن درس با این اندازه", style = t.body, color = h.ink)
            }
        }
        item(key = "read") {
            HBox("متن درس", c2) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HChip(if (st.highlight) "هایلایت ✓" else "هایلایت", st.highlight, c2, Modifier.weight(1f)) { vm.setHighlight(!st.highlight) }
                    HChip(if (st.boldText) "پررنگ ✓" else "پررنگ", st.boldText, c2, Modifier.weight(1f)) { vm.setBold(!st.boldText) }
                }
                Spacer(Modifier.height(4.dp))
                HSegments(listOf("ارقام فارسی", "ارقام لاتین"), if (st.digits == "fa") 0 else 1, c2) { vm.setDigits(if (it == 0) "fa" else "en") }
            }
        }
        item(key = "small") {
            HBox("حالت صفحه کوچک", c3) {
                HSegments(listOf("خودکار", "روشن", "خاموش"), st.smallMode.coerceIn(0, 2), c3) { vm.setSmallMode(it) }
                Spacer(Modifier.height(3.dp))
                Text(
                    "رابط مخصوص گوشی کوچک: متن درشت، رنگ‌های یکدست و پرکنتراست، بدون انیمیشن. دکمه‌های جهت برای حرکت، OK برای انتخاب، ۱ تا ۴ برای زبانه‌ها و گزینه‌های تست." +
                        if (st.smallMode == 0) " خودکار: این صفحه ${if (auto) "کوچک است" else "کوچک نیست"} (${cfg.screenWidthDp.fa()}dp)." else "",
                    style = t.small, color = h.ink,
                )
            }
        }
        item(key = "full") {
            HRow("تنظیمات کامل", h.band(7), onClick = { nav.go("settings/full") }, icon = Icons.Rounded.Palette, sub = "رنگ، فونت، نام، برنامه مدرسه و بقیه")
        }
    }
}

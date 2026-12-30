package ir.moalem28.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import ir.moalem28.app.data.Pomodoro
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.moalem28.app.data.AppViewModel
import ir.moalem28.app.ui.AppRoot
import ir.moalem28.app.ui.theme.Moalem28Theme
import ir.moalem28.app.ui.theme.Vazirmatn
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Pomodoro.init(applicationContext)
        if (savedInstanceState == null) takeRoute(intent)
        setContent { App() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        takeRoute(intent)
    }

    override fun onResume() {
        super.onResume()
        // Finish a Pomodoro phase that ended while the app was in the background, and follow the system
        // «animation scale» setting (0 = animations off → reduce motion).
        Pomodoro.tick(applicationContext)
        systemReduceMotion.value = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }

    /**
     * Keypad phones (small-screen mode): keys the UI did not use. D-pad up/down scroll the visible list when focus
     * cannot move further; number keys 1–4 switch the bottom tabs.
     */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        // Keypad phones: make sure the Compose view holds the window focus, so the first D-pad press already
        // moves the focus ring into the screen instead of being dropped.
        // Only when nothing inside it has focus yet (v2.4.2): asking again while the inner Compose view holds the
        // focus moved it to the outer ComposeView and dropped the focused element (seen in the D-pad test).
        if (ir.moalem28.app.ui.components.Compact.on && currentFocus == null && event.action == android.view.KeyEvent.ACTION_DOWN) {
            findViewById<android.view.ViewGroup>(android.R.id.content)?.getChildAt(0)?.let { v -> if (!v.hasFocus()) { v.isFocusable = true; v.requestFocus() } }
        }
        if (super.dispatchKeyEvent(event)) return true
        if (!ir.moalem28.app.ui.components.Compact.on || event.action != android.view.KeyEvent.ACTION_DOWN) return false
        return when (event.keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_DOWN -> ir.moalem28.app.ui.components.KeyScroll.target?.invoke(1) ?: false
            android.view.KeyEvent.KEYCODE_DPAD_UP -> ir.moalem28.app.ui.components.KeyScroll.target?.invoke(-1) ?: false
            in android.view.KeyEvent.KEYCODE_1..android.view.KeyEvent.KEYCODE_4 ->
                TabKeys.handler?.invoke(event.keyCode - android.view.KeyEvent.KEYCODE_1) ?: false
            else -> false
        }
    }

    private fun takeRoute(i: Intent?) {
        i?.getStringExtra(Pomodoro.EXTRA_ROUTE)?.let { PendingRoute.value.value = it; i.removeExtra(Pomodoro.EXTRA_ROUTE) }
    }

    companion object {
        /** True when the system has animations turned off (Developer options / Accessibility «Remove animations»). */
        val systemReduceMotion = MutableStateFlow(false)
    }
}

/** Number-key tab switching (1–4), registered by AppRoot while the bottom bar is shown. */
object TabKeys {
    var handler: ((Int) -> Boolean)? = null
}

/** A route requested from outside (e.g. tapping the Pomodoro notification); consumed by AppRoot. */
object PendingRoute {
    val value = MutableStateFlow<String?>(null)
}

@Composable
private fun App() {
    val vm: AppViewModel = viewModel()
    val st by vm.state.collectAsStateWithLifecycle()
    val fonts by vm.fonts.collectAsStateWithLifecycle()
    val msg by vm.message.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val sysReduce by MainActivity.systemReduceMotion.collectAsStateWithLifecycle()

    // Perf marks (logcat «M28Perf»): the first frame that shows content (not the splash), once per process.
    val ready by androidx.compose.runtime.produceState(false) { vm.content.first { it != null }; value = true }
    if (ready) LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos { }
        ir.moalem28.app.data.Perf.mark("ui.firstContentFrame")
        runCatching { (ctx as? android.app.Activity)?.reportFullyDrawn() }
    }

    LaunchedEffect(msg) {
        msg?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show(); vm.consumeMessage() }
    }

    val family: FontFamily = remember(st.font, fonts) {
        if (st.font.isBlank()) Vazirmatn
        else runCatching {
            val f = File(vm.fontDir, st.font)
            if (!f.exists()) Vazirmatn else FontFamily(Typeface(android.graphics.Typeface.createFromFile(f)))
        }.getOrElse { Vazirmatn }
    }
    val dark = when (st.darkMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    // «حالت صفحه کوچک»: decided from the setting and the screen (auto: only < 360dp wide AND ≤ 480 px short side — never on regular phones).
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val compact = remember(st.smallMode, cfg.smallestScreenWidthDp, cfg.densityDpi, cfg.screenWidthDp) {
        ir.moalem28.app.ui.components.Compact.resolve(st.smallMode, ctx)
    }
    if (ir.moalem28.app.ui.components.Compact.on != compact) ir.moalem28.app.ui.components.Compact.on = compact
    androidx.compose.runtime.SideEffect {
        ir.moalem28.app.ui.components.NumStyle.mode = st.digits
        // Small-screen mode also drops decorative motion (cheaper on MT6737-class phones).
        ir.moalem28.app.ui.components.Motion.reduce = st.reduceMotion || sysReduce || compact
    }
    val prefs = ir.moalem28.app.ui.theme.ReadPrefs(bold = st.boldText, highlight = st.highlight, underline = st.underline, align = st.align, hlHue = st.hlHue)
    // Small-screen mode (v2.4.3): the dedicated Hanofer 5300 layer (ui/hanofer) with its own theme and key screens.
    if (compact) {
        ir.moalem28.app.ui.hanofer.HanoferTheme(dark = dark, fontFamily = family, textScale = st.smallTextScale, prefs = prefs) {
            ir.moalem28.app.ui.hanofer.HanoferRoot(vm)
        }
        return
    }
    Moalem28Theme(
        dark = dark, fontFamily = family, fontScale = if (compact) st.smallTextScale else st.fontScale, compact = compact,
        paletteId = st.paletteId, customColor = st.customColor,
        prefs = ir.moalem28.app.ui.theme.ReadPrefs(bold = st.boldText, highlight = st.highlight, underline = st.underline, align = st.align, hlHue = st.hlHue),
    ) {
        AppRoot(vm)
    }
}

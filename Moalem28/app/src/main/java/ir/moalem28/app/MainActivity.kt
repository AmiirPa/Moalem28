package ir.moalem28.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import ir.moalem28.app.data.Pomodoro
import kotlinx.coroutines.flow.MutableStateFlow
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

    private fun takeRoute(i: Intent?) {
        i?.getStringExtra(Pomodoro.EXTRA_ROUTE)?.let { PendingRoute.value.value = it; i.removeExtra(Pomodoro.EXTRA_ROUTE) }
    }

    companion object {
        /** True when the system has animations turned off (Developer options / Accessibility «Remove animations»). */
        val systemReduceMotion = MutableStateFlow(false)
    }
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
    androidx.compose.runtime.SideEffect {
        ir.moalem28.app.ui.components.NumStyle.mode = st.digits
        ir.moalem28.app.ui.components.Motion.reduce = st.reduceMotion || sysReduce
    }
    Moalem28Theme(
        dark = dark, fontFamily = family, fontScale = st.fontScale,
        paletteId = st.paletteId, customColor = st.customColor,
        prefs = ir.moalem28.app.ui.theme.ReadPrefs(bold = st.boldText, highlight = st.highlight, underline = st.underline, align = st.align, hlHue = st.hlHue),
    ) {
        AppRoot(vm)
    }
}

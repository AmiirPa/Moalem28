package ir.moalem28.app.qflutter

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import com.github.dart_lang.jni.JniPlugin
import com.github.dart_lang.jni_flutter.JniFlutterPlugin
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.FlutterShellArgs
import java.io.File

/*
 * «اپ‌های قبول شو», the real thing: each original app (its own compiled Flutter UI, unchanged, with its
 * unlocked content) runs inside معلم ۲۸ on the exact Flutter engine it was built with.
 *  - assets/qflutter/<id>/libapp.so          the app's compiled UI (copied to private storage on first open)
 *  - assets/qflutter/<id>/flutter_assets/    its content, fonts and images
 *  - each app runs in its own process (":qf_<id>") with its own private storage, so the three never mix.
 * Made by tools/prepare_qflutter.sh; without those files (or on a phone that is not 64-bit ARM, which the
 * original apps never supported) the section falls back to the built-in screens.
 */
object QFlutter {
    data class Info(val id: String, val pkg: String, val version: String, val build: String, val activity: Class<*>)

    val apps = listOf(
        Info("ap1406", "ir.qabulsho.azmoonestekhdam.ap1406", "1.1.13", "29", QfAp1406Activity::class.java),
        Info("dastgahejraei", "ir.qabulsho.dastgahejraei", "1.0.1", "2", QfDastgahActivity::class.java),
        Info("amoozegari", "ir.qabulsho.amoozegari", "1.0.10", "11", QfAmoozegariActivity::class.java),
    )

    fun info(id: String) = apps.firstOrNull { it.id == id }

    /** True when this phone can run the original app [id] and its files are in this build. */
    fun available(ctx: Context, id: String): Boolean {
        if (!Build.SUPPORTED_ABIS.contains("arm64-v8a")) return false
        return runCatching { ctx.assets.open("qflutter/$id/libapp.so").close(); true }.getOrDefault(false)
    }

    fun open(ctx: Context, id: String): Boolean {
        val i = info(id) ?: return false
        if (!available(ctx, id)) return false
        return runCatching { ctx.startActivity(Intent(ctx, i.activity)); true }.getOrDefault(false)
    }

    /** Copies the app's compiled UI to private storage (the engine only loads it from there). */
    fun prepareLib(app: Context, id: String): String {
        val out = File(app.filesDir, "libapp_$id.so")
        val stamp = File(app.filesDir, "libapp_$id.stamp")
        val pi = app.packageManager.getPackageInfo(app.packageName, 0)
        val want = "${pi.lastUpdateTime}"
        if (out.exists() && stamp.exists() && stamp.readText() == want) return out.absolutePath
        val tmp = File(app.filesDir, "libapp_$id.so.tmp")
        app.assets.open("qflutter/$id/libapp.so").use { inp -> tmp.outputStream().use { inp.copyTo(it, 1 shl 16) } }
        if (!tmp.renameTo(out)) { out.delete(); tmp.renameTo(out) }
        stamp.writeText(want)
        return out.absolutePath
    }

    /** ":qf_<id>" → id, else null (معلم ۲۸'s own process). */
    fun idOfProcess(name: String?): String? = name?.substringAfter(":qf_", "")?.takeIf { it.isNotEmpty() }

    fun processName(): String? = if (Build.VERSION.SDK_INT >= 28) Application.getProcessName()
    else runCatching { File("/proc/self/cmdline").readText().trimEnd('\u0000') }.getOrNull()
}

/**
 * The app object: in the three Qabulsho processes it gives each app its own private folders, the way it had
 * them as a separate app; in معلم ۲۸'s own process it changes nothing.
 */
class QApp : Application() {
    override fun attachBaseContext(base: Context) {
        val id = QFlutter.idOfProcess(QFlutter.processName())
        super.attachBaseContext(if (id != null) QDataContext(base, id) else base)
    }
}

/** Private storage of one Qabulsho app: <data>/qf/<id>/… */
class QDataContext(base: Context, private val id: String) : ContextWrapper(base) {
    private val root: File by lazy { File(base.filesDir.parentFile, "qf/$id").apply { mkdirs() } }
    private fun sub(name: String) = File(root, name).apply { mkdirs() }

    override fun getDataDir(): File = root
    override fun getFilesDir(): File = sub("files")
    override fun getCacheDir(): File = sub("cache")
    override fun getCodeCacheDir(): File = sub("code_cache")
    override fun getNoBackupFilesDir(): File = sub("no_backup")
    override fun getDir(name: String, mode: Int): File = sub("app_$name")
    override fun getDatabasePath(name: String): File =
        if (name.startsWith(File.separator)) File(name) else File(sub("databases"), name)
    override fun deleteDatabase(name: String): Boolean = getDatabasePath(name).delete()
    override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
        super.getSharedPreferences("qf_${id}_$name", mode)
}

/** One original app on its own engine. */
abstract class QFlutterActivity : FlutterActivity() {
    abstract val appId: String
    private var lib: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        lib = QFlutter.prepareLib(applicationContext, appId)
        super.onCreate(savedInstanceState)
    }

    override fun getAppBundlePath(): String = "qflutter/$appId/flutter_assets"
    override fun getFlutterShellArgs(): FlutterShellArgs = FlutterShellArgs(arrayOf("--aot-shared-library-name=$lib"))
    override fun getCachedEngineId(): String? = null
    override fun shouldHandleDeeplinking(): Boolean = false

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        // Not super: the original plugin list is replaced by these (same channels, same answers).
        flutterEngine.plugins.add(JniPlugin())
        flutterEngine.plugins.add(JniFlutterPlugin())
        QPlugins.register(this, flutterEngine, QFlutter.info(appId)!!)
    }
}

class QfAp1406Activity : QFlutterActivity() { override val appId = "ap1406" }
class QfDastgahActivity : QFlutterActivity() { override val appId = "dastgahejraei" }
class QfAmoozegariActivity : QFlutterActivity() { override val appId = "amoozegari" }

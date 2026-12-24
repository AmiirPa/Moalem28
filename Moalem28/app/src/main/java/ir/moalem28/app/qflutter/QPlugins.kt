package ir.moalem28.app.qflutter

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteCursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteProgram
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.WindowManager
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.BasicMessageChannel
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.StandardMessageCodec
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.Executors

/*
 * The Android side of the plugins the original Qabulsho apps use, answering on the same channels with the same
 * replies as the originals: sqflite, shared_preferences, package_info_plus, url_launcher, flutter_timezone,
 * flutter_tts, wakelock_plus, flutter_local_notifications, and the apps' own Bazaar channels (Bazaar features
 * answer "not installed", the same as on a phone without Bazaar). Paths come from package:jni (JniFlutterPlugin).
 */
object QPlugins {
    fun register(activity: Activity, engine: FlutterEngine, app: QFlutter.Info) {
        val m = engine.dartExecutor.binaryMessenger
        val ctx = activity.applicationContext
        Sqflite(ctx).attach(m)
        Prefs(ctx).attach(m)
        PackageInfo(ctx, app).attach(m)
        UrlLauncher(activity).attach(m)
        Tts(ctx).attach(m)
        Wakelock(activity).attach(m)
        simple(m, "flutter_timezone") { c, r ->
            when (c.method) {
                "getLocalTimezone" -> r.success(TimeZone.getDefault().id)
                "getAvailableTimezones" -> r.success(TimeZone.getAvailableIDs().toList())
                else -> r.notImplemented()
            }
        }
        simple(m, "dexterous.com/flutter/local_notifications") { c, r ->
            when (c.method) {
                "initialize", "requestNotificationsPermission", "requestExactAlarmsPermission", "areNotificationsEnabled",
                "canScheduleExactNotifications", "requestFullScreenIntentPermission" -> r.success(true)
                "getNotificationAppLaunchDetails" -> r.success(mapOf("notificationLaunchedApp" to false))
                "pendingNotificationRequests", "getActiveNotifications", "getNotificationChannels" -> r.success(emptyList<Any>())
                else -> r.success(null)
            }
        }
        simple(m, "miguelruivo.flutter.plugins.filepicker") { _, r -> r.success(null) }
        for (ch in listOf("estekhdam/bazaar_purchase", "estekhdam/bazaar_services")) simple(m, ch) { c, r ->
            when (c.method) {
                "checkAppUpdate" -> r.success(null)
                "openAppPage", "openReviewPage", "openBazaarInstallOrUpdate" -> {
                    runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://cafebazaar.ir/app/${app.pkg}"))) }
                    r.success(true)
                }
                "queryPurchasedProducts", "getPurchasedProducts", "getPurchases" -> r.success(emptyList<Any>())
                else -> r.error("bazaar_not_installed", "not installed", null)
            }
        }
        simple(m, "estekhdam/study_alarm") { _, r -> r.success(null) }
    }

    private fun simple(m: BinaryMessenger, name: String, h: (MethodCall, MethodChannel.Result) -> Unit) {
        MethodChannel(m, name).setMethodCallHandler { c, r -> runCatching { h(c, r) }.onFailure { r.error("error", it.message, null) } }
    }

    /** Pigeon codec: custom classes (type ≥ 128) arrive as a list of their fields. */
    object PigeonCodec : StandardMessageCodec() {
        override fun readValueOfType(type: Byte, buffer: ByteBuffer): Any? =
            if ((type.toInt() and 0xff) >= 128) readValue(buffer) else super.readValueOfType(type, buffer)
        override fun writeValue(stream: ByteArrayOutputStream, value: Any?) {
            if (value is PigeonObj) { stream.write(value.type); writeValue(stream, value.fields) } else super.writeValue(stream, value)
        }
    }
    class PigeonObj(val type: Int, val fields: List<Any?>)

    /** Registers pigeon handlers: [api].[method] → handler(args) returning the value (wrapped as [value]). */
    fun pigeon(m: BinaryMessenger, api: String, methods: Map<String, (List<Any?>) -> Any?>) {
        for ((name, fn) in methods) {
            BasicMessageChannel(m, "dev.flutter.pigeon.$api.$name", PigeonCodec).setMessageHandler { msg, reply ->
                val args = (msg as? List<*>)?.toList() ?: emptyList()
                try { reply.reply(listOf(fn(args))) } catch (t: Throwable) { reply.reply(listOf("error", t.toString(), null)) }
            }
        }
    }
}

// ───────────────────────── sqflite ─────────────────────────

private class Sqflite(private val ctx: Context) {
    private val dbs = HashMap<Int, SQLiteDatabase>()
    private val paths = HashMap<Int, String>()
    private var next = 1
    private val exec = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun attach(m: BinaryMessenger) {
        MethodChannel(m, "com.tekartik.sqflite").setMethodCallHandler { c, r ->
            exec.execute {
                val out = runCatching { handle(c) }
                main.post {
                    out.fold({ if (it === NI) r.notImplemented() else r.success(it) }, { r.error("sqlite_error", it.message ?: it.toString(), null) })
                }
            }
        }
    }

    private object NI

    private fun db(c: MethodCall): SQLiteDatabase = dbs[(c.argument<Number>("id"))?.toInt() ?: -1] ?: error("database_closed")

    private fun handle(c: MethodCall): Any? = when (c.method) {
        "getPlatformVersion" -> "Android ${android.os.Build.VERSION.RELEASE}"
        "getDatabasesPath" -> ctx.getDatabasePath("tekartik_sqflite.db").parentFile!!.also { it.mkdirs() }.absolutePath
        "debugMode", "debug", "options" -> null
        "databaseExists" -> File(c.argument<String>("path")!!).exists()
        "deleteDatabase" -> { val p = c.argument<String>("path")!!; dbs.entries.filter { paths[it.key] == p }.forEach { it.value.close(); dbs.remove(it.key) }; SQLiteDatabase.deleteDatabase(File(p)); null }
        "openDatabase" -> {
            val path = c.argument<String>("path")!!
            val ro = c.argument<Boolean>("readOnly") == true
            val existing = paths.entries.firstOrNull { it.value == path && dbs[it.key]?.isOpen == true }?.key
            if (existing != null && c.argument<Boolean>("singleInstance") != false) mapOf("id" to existing, "recovered" to true)
            else {
                if (path != ":memory:") File(path).parentFile?.mkdirs()
                val db = if (path == ":memory:") SQLiteDatabase.create(null)
                else SQLiteDatabase.openDatabase(path, null, if (ro) SQLiteDatabase.OPEN_READONLY else SQLiteDatabase.CREATE_IF_NECESSARY)
                val id = next++; dbs[id] = db; paths[id] = path
                mapOf("id" to id)
            }
        }
        "closeDatabase" -> { val id = c.argument<Number>("id")!!.toInt(); dbs.remove(id)?.close(); paths.remove(id); null }
        "execute", "insert", "update", "query" -> run(db(c), c.method, c.argument("sql")!!, c.argument<List<Any?>>("arguments"))
        "batch" -> {
            val db = db(c)
            val ops = c.argument<List<Map<String, Any?>>>("operations").orEmpty()
            val noResult = c.argument<Boolean>("noResult") == true
            val cont = c.argument<Boolean>("continueOnError") == true
            val res = ArrayList<Any?>()
            for (op in ops) {
                try {
                    @Suppress("UNCHECKED_CAST")
                    val v = run(db, op["method"] as String, op["sql"] as String, op["arguments"] as List<Any?>?)
                    res.add(mapOf("result" to v))
                } catch (t: Throwable) {
                    if (!cont) throw t
                    res.add(mapOf("error" to mapOf("code" to "sqlite_error", "message" to (t.message ?: ""))))
                }
            }
            if (noResult) null else res
        }
        else -> NI
    }

    private fun bind(p: SQLiteProgram, args: List<Any?>?) {
        args?.forEachIndexed { i, v ->
            val k = i + 1
            when (v) {
                null -> p.bindNull(k)
                is Boolean -> p.bindLong(k, if (v) 1 else 0)
                is Int -> p.bindLong(k, v.toLong())
                is Long -> p.bindLong(k, v)
                is Number -> p.bindDouble(k, v.toDouble())
                is ByteArray -> p.bindBlob(k, v)
                is String -> p.bindString(k, v)
                else -> p.bindString(k, v.toString())
            }
        }
    }

    private fun run(db: SQLiteDatabase, kind: String, sql: String, args: List<Any?>?): Any? {
        if (kind == "query") {
            val cur = db.rawQueryWithFactory({ _, driver, table, q -> bind(q, args); SQLiteCursor(driver, table, q) }, sql, null, null)
            cur.use {
                val cols = it.columnNames.toList()
                val rows = ArrayList<List<Any?>>()
                while (it.moveToNext()) rows.add(List(cols.size) { i ->
                    when (it.getType(i)) {
                        Cursor.FIELD_TYPE_INTEGER -> it.getLong(i)
                        Cursor.FIELD_TYPE_FLOAT -> it.getDouble(i)
                        Cursor.FIELD_TYPE_STRING -> it.getString(i)
                        Cursor.FIELD_TYPE_BLOB -> it.getBlob(i)
                        else -> null
                    }
                })
                return mapOf("columns" to cols, "rows" to rows)
            }
        }
        val st = db.compileStatement(sql)
        st.use {
            bind(it, args)
            return when (kind) {
                "insert" -> { val id = it.executeInsert(); if (id == -1L) null else id }
                "update" -> it.executeUpdateDelete()
                else -> { it.execute(); null }
            }
        }
    }
}

// ───────────────────────── shared_preferences ─────────────────────────

private class Prefs(ctx: Context) {
    private val legacy = ctx.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
    private val async = ctx.getSharedPreferences("FlutterSharedPreferencesAsync", Context.MODE_PRIVATE)
    private val LIST = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGxpc3Qu!"

    private fun read(p: android.content.SharedPreferences, k: String): Any? = when (val v = p.all[k]) {
        is String -> if (v.startsWith(LIST)) JSONArray(v.removePrefix(LIST)).let { a -> List(a.length()) { a.getString(it) } } else v
        else -> v
    }
    private fun write(p: android.content.SharedPreferences, k: String, v: Any?) {
        val e = p.edit()
        when (v) {
            null -> e.remove(k)
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putLong(k, v.toLong())
            is Long -> e.putLong(k, v)
            is Double -> e.putString(k, "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBEb3VibGUu" + v)
            is List<*> -> e.putString(k, LIST + JSONArray(v).toString())
            else -> e.putString(k, v.toString())
        }
        e.apply()
    }
    private fun decodeDouble(v: Any?): Any? = if (v is String && v.startsWith("VGhpcyBpcyB0aGUgcHJlZml4IGZvciBEb3VibGUu")) v.removePrefix("VGhpcyBpcyB0aGUgcHJlZml4IGZvciBEb3VibGUu").toDoubleOrNull() else v

    fun attach(m: BinaryMessenger) {
        // Legacy API (SharedPreferences.getInstance): keys carry their "flutter." prefix.
        QPlugins.pigeon(m, "shared_preferences_android.SharedPreferencesApi", mapOf(
            "getAll" to { a -> val prefix = a.getOrNull(0) as? String ?: ""; @Suppress("UNCHECKED_CAST") val allow = (a.getOrNull(1) as? List<String>)?.toSet()
                legacy.all.keys.filter { it.startsWith(prefix) && (allow == null || it in allow) }.associateWith { decodeDouble(read(legacy, it)) } },
            "remove" to { a -> legacy.edit().remove(a[0] as String).apply(); true },
            "clear" to { a -> val prefix = a.getOrNull(0) as? String ?: ""; @Suppress("UNCHECKED_CAST") val allow = (a.getOrNull(1) as? List<String>)?.toSet()
                val e = legacy.edit(); legacy.all.keys.filter { it.startsWith(prefix) && (allow == null || it in allow) }.forEach { e.remove(it) }; e.apply(); true },
            "setBool" to { a -> write(legacy, a[0] as String, a[1]); true },
            "setInt" to { a -> write(legacy, a[0] as String, (a[1] as Number).toLong()); true },
            "setDouble" to { a -> write(legacy, a[0] as String, (a[1] as Number).toDouble()); true },
            "setString" to { a -> write(legacy, a[0] as String, a[1]); true },
            "setEncodedStringList" to { a -> legacy.edit().putString(a[0] as String, a[1] as String).apply(); true },
            "setDeprecatedStringList" to { a -> write(legacy, a[0] as String, a[1]); true },
        ))
        // Async API (SharedPreferencesAsync / WithCache): last argument is the options object.
        QPlugins.pigeon(m, "shared_preferences_android.SharedPreferencesAsyncApi", mapOf(
            "setBool" to { a -> write(async, a[0] as String, a[1]); null },
            "setString" to { a -> write(async, a[0] as String, a[1]); null },
            "setInt" to { a -> write(async, a[0] as String, (a[1] as Number).toLong()); null },
            "setDouble" to { a -> write(async, a[0] as String, (a[1] as Number).toDouble()); null },
            "setEncodedStringList" to { a -> async.edit().putString(a[0] as String, a[1] as String).apply(); null },
            "setDeprecatedStringList" to { a -> write(async, a[0] as String, a[1]); null },
            "getString" to { a -> read(async, a[0] as String) as? String },
            "getBool" to { a -> read(async, a[0] as String) as? Boolean },
            "getDouble" to { a -> decodeDouble(read(async, a[0] as String)) as? Double },
            "getInt" to { a -> (read(async, a[0] as String) as? Number)?.toLong() },
            "getPlatformEncodedStringList" to { a -> read(async, a[0] as String) as? List<*> },
            "getStringList" to { _ -> null },
            "clear" to { a -> @Suppress("UNCHECKED_CAST") val allow = (a.getOrNull(0) as? List<String>)?.toSet()
                val e = async.edit(); async.all.keys.filter { allow == null || it in allow }.forEach { e.remove(it) }; e.apply(); null },
            "getAll" to { a -> @Suppress("UNCHECKED_CAST") val allow = (a.getOrNull(0) as? List<String>)?.toSet()
                async.all.keys.filter { allow == null || it in allow }.associateWith { decodeDouble(read(async, it)) } },
            "getKeys" to { a -> @Suppress("UNCHECKED_CAST") val allow = (a.getOrNull(0) as? List<String>)?.toSet()
                async.all.keys.filter { allow == null || it in allow } },
        ))
    }
}

// ───────────────────────── package_info_plus ─────────────────────────

private class PackageInfo(private val ctx: Context, private val app: QFlutter.Info) {
    fun attach(m: BinaryMessenger) {
        MethodChannel(m, "dev.fluttercommunity.plus/package_info").setMethodCallHandler { c, r ->
            if (c.method != "getAll") return@setMethodCallHandler r.notImplemented()
            val pi = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0) }.getOrNull()
            r.success(mapOf(
                "appName" to (QFlutter.apps.indexOf(app).let { listOf("آموزش و پرورش قبول شو", "آزمون استخدامی دستگاه‌های اجرایی قبول شو", "آموزگاری آموزش و پرورش قبول شو").getOrElse(it) { "قبول شو" } }),
                "packageName" to app.pkg, "version" to app.version, "buildNumber" to app.build,
                "buildSignature" to "", "installerStore" to "com.farsitel.bazaar",
                "installTime" to (pi?.firstInstallTime ?: 0L).toString(), "updateTime" to (pi?.lastUpdateTime ?: 0L).toString(),
            ))
        }
    }
}

// ───────────────────────── url_launcher ─────────────────────────

private class UrlLauncher(private val act: Activity) {
    private fun open(url: String): Boolean = try {
        act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: ActivityNotFoundException) { false } catch (_: Throwable) { false }

    fun attach(m: BinaryMessenger) {
        QPlugins.pigeon(m, "url_launcher_android.UrlLauncherApi", mapOf(
            "canLaunchUrl" to { a -> Intent(Intent.ACTION_VIEW, Uri.parse(a[0] as String)).resolveActivity(act.packageManager) != null || (a[0] as String).startsWith("http") },
            "launchUrl" to { a -> open(a[0] as String) },
            "openUrlInApp" to { a -> open(a[0] as String) },
            "supportsCustomTabs" to { _ -> false },
            "closeWebView" to { _ -> null },
        ))
    }
}

// ───────────────────────── flutter_tts ─────────────────────────

private class Tts(private val ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var ch: MethodChannel? = null
    private val main = Handler(Looper.getMainLooper())
    private var rate = 0.5f; private var pitch = 1f; private var volume = 1f
    private var pendingSpeak: MethodChannel.Result? = null
    private var awaitDone = false

    private fun ensure() {
        if (tts != null) return
        tts = TextToSpeech(ctx) { st -> ready = st == TextToSpeech.SUCCESS; if (ready) tts?.language = Locale.US }.apply {
            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) { main.post { ch?.invokeMethod("speak.onStart", true) } }
                override fun onDone(id: String?) { main.post { ch?.invokeMethod("speak.onComplete", true); pendingSpeak?.success(1); pendingSpeak = null } }
                @Deprecated("Deprecated in Java") override fun onError(id: String?) { main.post { ch?.invokeMethod("speak.onError", "error"); pendingSpeak?.success(0); pendingSpeak = null } }
            })
        }
    }

    fun attach(m: BinaryMessenger) {
        ch = MethodChannel(m, "flutter_tts").also { c ->
            c.setMethodCallHandler { call, r ->
                ensure()
                when (call.method) {
                    "speak" -> {
                        val text = (call.arguments as? String) ?: call.argument<String>("text") ?: ""
                        tts?.setSpeechRate(rate * 2f); tts?.setPitch(pitch)
                        val p = android.os.Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume) }
                        val ok = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, p, "q${System.nanoTime()}") == TextToSpeech.SUCCESS
                        if (awaitDone && ok) pendingSpeak = r else r.success(if (ok) 1 else 0)
                    }
                    "stop" -> { tts?.stop(); pendingSpeak?.success(1); pendingSpeak = null; r.success(1) }
                    "pause" -> { tts?.stop(); r.success(1) }
                    "setLanguage" -> { val l = (call.arguments as? String) ?: "en-US"; tts?.language = Locale.forLanguageTag(l); r.success(1) }
                    "setSpeechRate" -> { rate = (call.arguments as? Number)?.toFloat() ?: rate; r.success(1) }
                    "setPitch" -> { pitch = (call.arguments as? Number)?.toFloat() ?: pitch; r.success(1) }
                    "setVolume" -> { volume = (call.arguments as? Number)?.toFloat() ?: volume; r.success(1) }
                    "awaitSpeakCompletion" -> { awaitDone = call.arguments as? Boolean ?: false; r.success(1) }
                    "isLanguageAvailable" -> r.success(true)
                    "getLanguages" -> r.success(listOf("en-US", "en-GB", "fa-IR"))
                    "getVoices" -> r.success(emptyList<Any>())
                    "getDefaultEngine", "getDefaultVoice" -> r.success(null)
                    "getEngines" -> r.success(emptyList<Any>())
                    "getMaxSpeechInputLength" -> r.success(4000)
                    else -> r.success(1)
                }
            }
        }
    }
}

// ───────────────────────── wakelock_plus ─────────────────────────

private class Wakelock(private val act: Activity) {
    private var on = false
    fun attach(m: BinaryMessenger) {
        QPlugins.pigeon(m, "wakelock_plus_platform_interface.WakelockPlusApi", mapOf(
            "toggle" to { a ->
                val en = ((a.getOrNull(0) as? List<*>)?.getOrNull(0) as? Boolean) ?: false
                on = en
                act.runOnUiThread { if (en) act.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else act.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                null
            },
            "isEnabled" to { _ -> QPlugins.PigeonObj(129, listOf(on)) },
        ))
    }
}

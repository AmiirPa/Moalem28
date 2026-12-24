package ir.moalem28.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream

/*
 * «اپ‌های قبول شو»: the full content of the three Qabulsho apps, each shown as its own app inside معلم ۲۸.
 * Assets: assets/qabulsho/<appId>/index.json (app name, groups, subject list, resources, interview)
 * and one file per subject (chapters → lessons → summary / test tips / quick review / questions).
 * Built by tools/build_qabulsho.py. Files are read lazily, only when a screen needs them, and cached.
 */

@Serializable
data class QIndex(
    val id: String,
    val name: String,
    val catalog: String = "",
    val groups: List<QGroup> = emptyList(),
    val resources: QDocs? = null,
    val interview: QDocs? = null,
    val n: Int = 0,
) {
    val subjectCount: Int get() = groups.sumOf { it.s.size }
    fun subjectRef(id: String): QSubRef? = groups.firstNotNullOfOrNull { g -> g.s.firstOrNull { it.id == id } }
}

@Serializable data class QGroup(val t: String, val s: List<QSubRef> = emptyList())
@Serializable data class QSubRef(val id: String, val t: String, val d: String = "", val x: String = "study", val n: Int = 0, val nc: Int = 0)
@Serializable data class QDocs(val t: String = "", val i: List<QDoc> = emptyList())
@Serializable data class QDoc(val t: String = "", val b: String = "", val g: String? = null, val s: String? = null)

@Serializable data class QSubject(val id: String, val t: String, val c: List<QChapter> = emptyList())
@Serializable data class QChapter(val t: String, val l: List<QLesson> = emptyList())
@Serializable
data class QLesson(
    val t: String,
    val s: List<QDoc> = emptyList(),   // درسنامه
    val k: List<QDoc> = emptyList(),   // نکات تستی
    val r: List<QDoc> = emptyList(),   // مرور سریع / فرمول‌ها
    val q: List<QQ> = emptyList(),     // تست‌ها
)
@Serializable
data class QQ(
    val q: String,
    val o: List<String> = emptyList(),
    val a: Int = -1,
    val p: String? = null,  // passage (reading text)
    val e: String? = null,  // explanation / answer
    val t: String? = null,  // test tip
    val y: String? = null,  // year
)

/** One of the three apps, in display order; [name] is the app's exact name on Bazaar. */
data class QApp(val id: String, val name: String)

object Qabulsho {
    val apps = listOf(
        QApp("ap1406", "آموزش و پرورش قبول شو"),
        QApp("dastgahejraei", "آزمون استخدامی دستگاه‌های اجرایی قبول شو"),
        QApp("amoozegari", "آموزگاری آموزش و پرورش قبول شو"),
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val indexCache = HashMap<String, QIndex>()
    // Subject files can be large (the English subject ~10 MB): keep only the last few in memory.
    private val subjectCache = object : LinkedHashMap<String, QSubject>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, QSubject>?) = size > 3
    }

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    fun index(ctx: Context, appId: String): QIndex? = synchronized(indexCache) {
        indexCache[appId] ?: runCatching {
            ctx.assets.open("qabulsho/$appId/index.json").use { json.decodeFromStream<QIndex>(it) }
        }.getOrNull()?.also { indexCache[appId] = it }
    }

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    fun subject(ctx: Context, appId: String, subjectId: String): QSubject? = synchronized(subjectCache) {
        val key = "$appId/$subjectId"
        subjectCache[key] ?: runCatching {
            ctx.assets.open("qabulsho/$appId/$subjectId.json").use { json.decodeFromStream<QSubject>(it) }
        }.getOrNull()?.also { subjectCache[key] = it }
    }
}

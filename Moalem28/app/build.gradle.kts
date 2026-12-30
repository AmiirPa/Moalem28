import java.util.Properties
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

/** Engine build of the original Qabulsho apps (read from their libflutter.so). */
val QFLUTTER_ENGINE = "cf636b1dfb818dd6a3ff16e390e93b1a036969c8"

android {
    namespace = "ir.moalem28.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "ir.moalem28.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 28
        versionName = "2.5.2"
        vectorDrawables { useSupportLibrary = true }
    }

    // Release signing: the keystore and its passwords are NOT kept in this repository.
    // Put them in a git-ignored keystore.properties at the project root (storeFile, storePassword, keyAlias,
    // keyPassword) or set MOALEM28_KEYSTORE, MOALEM28_STORE_PASSWORD, MOALEM28_KEY_ALIAS, MOALEM28_KEY_PASSWORD.
    // Without them the build falls back to the local debug key.
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun signingValue(prop: String, env: String): String? =
        (keystoreProps.getProperty(prop) ?: System.getenv(env))?.takeIf { it.isNotBlank() }
    val releaseStoreFile = signingValue("storeFile", "MOALEM28_KEYSTORE")
    signingConfigs {
        if (releaseStoreFile != null) {
            create("app") {
                storeFile = file(releaseStoreFile)
                storePassword = signingValue("storePassword", "MOALEM28_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "MOALEM28_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "MOALEM28_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        // The APK given to users is the RELEASE build (tools/build_apk.sh): R8-optimised, resources shrunk,
        // not debuggable, with the Compose libraries' baseline profiles (ProfileInstaller) so the UI code is
        // AOT-compiled instead of interpreted. A debug build of a Compose app is several times slower (no R8,
        // debuggable = no ART optimisations, Compose runtime checks), which made scrolling and swiping janky.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = (signingConfigs.findByName("app") ?: signingConfigs.getByName("debug"))
        }
        debug {
            signingConfig = (signingConfigs.findByName("app") ?: signingConfigs.getByName("debug"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    // notes.json and content.json are split at build time (task splitNotes, below): only their pieces go into the APK. The rest of the
    // pattern is aapt's default.
    androidResources { ignoreAssetsPattern = "!notes.json:!content.json:!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~" }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
        jniLibs { useLegacyPackaging = false }
    }
    // The original apps' compiled UI and content (not in git): made by tools/prepare_qflutter.sh into app/qflutter/.
    // Without it the build still works and the section falls back to the built-in screens.
    sourceSets["main"].assets.srcDir("qflutter/assets")
    sourceSets["main"].jniLibs.srcDir("qflutter/jniLibs")
    // JVM screenshot + smoke tests (Robolectric native graphics; tools/screens.sh). Test-only: nothing here
    // reaches the release APK.
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { t ->
                t.maxHeapSize = "2g"
                t.systemProperty("robolectric.graphicsMode", "NATIVE")
                t.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                (project.findProperty("screensDir") as String?)?.let { t.systemProperty("screens.dir", it) }
                t.testLogging { events("passed", "failed", "skipped"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
                t.outputs.upToDateWhen { false }
            }
        }
    }
}

/**
 * Perf (v2.5.2): splits assets/notes.json (≈22 MB, written by the content pipeline) into what the app reads at
 * start-up and what it reads per lesson, so a cold start no longer parses every lesson text:
 *   notes_idx.json   subjects → lessons: id, title, ref, counts (codes / key points / cloze / frequent), mind-map flag,
 *                    body word count and the «اگر فقط ۱۰ دقیقه» flag (≈0.2 MB)
 *   notes_q.json     lesson ref → lesson questions (added to the quiz pool in the background)
 *   nb/<ref>.md      the lesson body (plain text, no JSON parsing)
 *   nx/<ref>.json    codes, mindmap, key_points, cloze, frequent of that lesson
 *   content_core.json  content.json without "books" (the first screen does not need the ≈0.45 MB book list)
 *   content_books.json {"books": [...]} (read in the background with past.json)
 * notes.json / content.json stay the source of truth in the repo and are left out of the APK (androidResources below).
 * The app still reads an un-split notes.json / content.json when no split files are packaged (ContentRepo).
 */
abstract class SplitNotesTask : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val notes: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val content: RegularFileProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction fun split() {
        val out = outputDir.get().asFile
        out.deleteRecursively(); File(out, "nb").mkdirs(); File(out, "nx").mkdirs()
        @Suppress("UNCHECKED_CAST")
        val subjects = groovy.json.JsonSlurper().parse(notes.get().asFile, "UTF-8") as List<Map<String, Any?>>
        val gen = groovy.json.JsonGenerator.Options().disableUnicodeEscaping().build()
        val heavy = listOf("codes", "mindmap", "key_points", "cloze", "frequent")
        var ref = 0
        val qs = LinkedHashMap<String, Any?>()
        val index = subjects.map { sn ->
            @Suppress("UNCHECKED_CAST")
            val lessons = (sn["lessons"] as? List<Map<String, Any?>>).orEmpty().map { l ->
                val r = ref++
                val body = l["body"] as? String ?: ""
                File(out, "nb/$r.md").writeText(body, Charsets.UTF_8)
                val detail = LinkedHashMap<String, Any?>()
                for (k in heavy) l[k]?.let { detail[k] = it }
                File(out, "nx/$r.json").writeText(gen.toJson(detail), Charsets.UTF_8)
                (l["questions"] as? List<*>)?.takeIf { it.isNotEmpty() }?.let { qs[r.toString()] = it }
                // Same rules as Lesson.words / hasMindmap / hasQuickBox in the app (Kotlin Char.isWhitespace).
                var words = 0; var inWord = false
                for (ch in body) { val ws = Character.isWhitespace(ch) || Character.isSpaceChar(ch); if (!ws && !inWord) words++; inWord = !ws }
                @Suppress("UNCHECKED_CAST") val mm = l["mindmap"] as? Map<String, Any?>
                val hasMind = mm != null && ((mm["t"] as? String).orEmpty().isNotBlank() || (mm["c"] as? List<*>).orEmpty().isNotEmpty())
                linkedMapOf<String, Any?>(
                    "id" to l["id"], "title" to l["title"], "ref" to r,
                    "nc" to (l["codes"] as? List<*>).orEmpty().size, "mm" to hasMind,
                    "nk" to (l["key_points"] as? List<*>).orEmpty().size, "nz" to (l["cloze"] as? List<*>).orEmpty().size,
                    "nf" to (l["frequent"] as? List<*>).orEmpty().size, "frequent_total" to (l["frequent_total"] ?: 0),
                    "w" to words, "q10" to (body.contains("اگر فقط ۱۰ دقیقه") || body.contains("اگر فقط 10 دقیقه")),
                )
            }
            linkedMapOf<String, Any?>("subjectId" to sn["subjectId"], "title" to (sn["title"] ?: ""), "summary" to (sn["summary"] ?: ""), "lessons" to lessons)
        }
        File(out, "notes_idx.json").writeText(gen.toJson(index), Charsets.UTF_8)
        File(out, "notes_q.json").writeText(gen.toJson(qs), Charsets.UTF_8)
        @Suppress("UNCHECKED_CAST")
        val content = groovy.json.JsonSlurper().parse(this.content.get().asFile, "UTF-8") as Map<String, Any?>
        File(out, "content_core.json").writeText(gen.toJson(content.filterKeys { it != "books" }), Charsets.UTF_8)
        File(out, "content_books.json").writeText(gen.toJson(mapOf("books" to (content["books"] ?: emptyList<Any>()))), Charsets.UTF_8)
        logger.lifecycle("splitNotes: ${subjects.size} subjects, $ref lessons")
    }
}

val splitNotes = tasks.register<SplitNotesTask>("splitNotes") {
    notes.set(layout.projectDirectory.file("src/main/assets/notes.json"))
    content.set(layout.projectDirectory.file("src/main/assets/content.json"))
    outputDir.set(layout.buildDirectory.dir("generated/notesSplit"))
}
androidComponents {
    onVariants { v -> v.sources.assets?.addGeneratedSourceDirectory(splitNotes, SplitNotesTask::outputDir) }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
    implementation("androidx.navigation:navigation-compose:2.8.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1")
    // Installs the bundled baseline profiles (Compose, app) at install/first launch: smoother first runs.
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    // «اپ‌های قبول شو»: the original apps' own Flutter UI runs inside معلم ۲۸ on this exact engine build
    // (the one they were compiled with). The engine library (libflutter.so, stripped, taken from the apps
    // themselves), their compiled UI and their content come from tools/prepare_qflutter.sh.
    implementation("io.flutter:flutter_embedding_release:1.0.0-$QFLUTTER_ENGINE")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // --- tests only (tools/screens.sh): not on the release/debug runtime classpath ---
    testImplementation(composeBom)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.test.ext:junit-ktx:1.2.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
}

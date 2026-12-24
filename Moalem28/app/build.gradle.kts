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
        versionCode = 26
        versionName = "2.5.0"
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

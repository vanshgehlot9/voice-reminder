import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun envOrLocal(key: String, fallback: String = ""): String =
    (System.getenv(key) ?: localProps.getProperty(key) ?: fallback).trim()

val rhiviiBaseUrl = envOrLocal("RHIVII_BASE_URL")
val supabaseUrl = envOrLocal("SUPABASE_URL")
val supabaseAnonKey = envOrLocal("SUPABASE_ANON_KEY")

android {
    namespace = "com.voicereminder"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.voicereminder"
        // minSdk 24 = Android 7.0 — covers ~94% of active Android devices
        // Critical for low-end device support
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // Loaded strictly from local.properties / environment variables (no hardcoded URLs or keys in code)
        buildConfigField("String", "BASE_URL", "\"$rhiviiBaseUrl\"")
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")

        // Build for modern 64-bit Android phones only — drops unused x86/x86_64/armeabi-v7a
        // native libs (~125 MB savings from Sherpa-ONNX & ONNX Runtime).
        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        // Increase timeout for slow networks (2G/3G on low-end devices)
        buildConfigField("Long", "NETWORK_TIMEOUT_SECONDS", "120L")
    }

    buildTypes {
        debug {
            isDebuggable = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "BASE_URL", "\"$rhiviiBaseUrl\"")
            buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
            buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
            buildConfigField("Long", "NETWORK_TIMEOUT_SECONDS", "120L")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Keep ONNX model assets uncompressed so AssetManager loads them cleanly & fast
    androidResources {
        noCompress += listOf("onnx")
    }

    // Reduce APK size — important for low-end device storage
    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
            )
        }
        // Required for Android 15+ (16 KB page alignment)
        jniLibs {
            useLegacyPackaging = false
        }
    }
}

dependencies {
    // Offline zero-beep wake-word engine (100% free & open-source Sherpa-ONNX)
    implementation(files("libs/sherpa-onnx-2.0.4.aar"))

    // AndroidX Core & Splash Screen
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)

    // Rive Animation Runtime
    implementation(libs.rive.android)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Compose (BOM keeps all Compose versions aligned)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons)
    debugImplementation(libs.androidx.ui.tooling)

    // Room — local database (offline-first, no cloud dependency)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Network — Retrofit + OkHttp + Moshi
    implementation(libs.retrofit)
    implementation(libs.retrofit.moshi)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.moshi.kotlin)

    // WorkManager — reliable background tasks (survives Doze mode on cheap devices)
    implementation(libs.androidx.work.runtime.ktx)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Wake Word Engine
    implementation(libs.picovoice.porcupine)
}

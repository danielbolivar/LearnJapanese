import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

android {
    namespace = "io.github.danielbolivar.learnjapanese"
    compileSdk = libs.versions.compileSdk.get().toInt()
    // Compose 1.13 needs Android API 37.1 or later.
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "io.github.danielbolivar.learnjapanese"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        // The release workflow passes -PversionCode=<run number>; local and debug builds use 1.
        versionCode = (findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = "0.1.$versionCode"
    }

    androidResources {
        // The content bundle is read straight from the APK; keep it uncompressed.
        noCompress += listOf("db", "opus")
        localeFilters += listOf("en", "es")
    }

    // Release builds are signed with the project key so each one installs over the last
    // (needed for self-updates). The key comes from repository secrets in CI.
    val keystore = System.getenv("SIGNING_KEYSTORE_FILE")?.let(::file)
    if (keystore != null) {
        signingConfigs.create("release") {
            storeFile = keystore
            storePassword = System.getenv("SIGNING_PASSWORD")
            keyAlias = "learnjapanese"
            keyPassword = System.getenv("SIGNING_PASSWORD")
        }
    }

    buildTypes {
        getByName("debug") {
            // Debug builds install next to the released app instead of clashing with it.
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget = JvmTarget.fromTarget("17")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("io.github.danielbolivar.learnjapanese:engine")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.kotlinx.coroutines.android)

    // Android's built-in Kotlin doesn't pick kotlin-test's JUnit flavor on its own.
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.junit)
}

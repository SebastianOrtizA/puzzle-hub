import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "app.puzzles"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.sebastianortiz.puzzlehub" // permanent once on Play; brand-free on purpose (see docs/brand/name-and-icon.md)
        minSdk = 26
        targetSdk = 36
        // CI release workflow sets these (commit count, tag); local builds fall back to the defaults.
        versionCode = System.getenv("TINTA_VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("TINTA_VERSION_NAME") ?: "0.9.0"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("direct") { dimension = "distribution" } // GitHub APK / F-Droid: no network, no Play code
        create("play") { dimension = "distribution" }   // Play AAB: adds billing via :tipjar:play (later)
    }

    // Upload key: from git-ignored keystore.properties (storeFile, storePassword, keyAlias, keyPassword) or TINTA_KEYSTORE,
    // TINTA_KEYSTORE_PASSWORD, TINTA_KEY_ALIAS, TINTA_KEY_PASSWORD. Without either, release builds stay unsigned (CI, F-Droid).
    val keystoreProps = Properties().apply {
        rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    }

    fun signingValue(prop: String, env: String): String? = keystoreProps.getProperty(prop) ?: System.getenv(env)

    val uploadStore = signingValue("storeFile", "TINTA_KEYSTORE")
    signingConfigs {
        if (uploadStore != null) {
            create("release") {
                storeFile = file(uploadStore)
                storePassword = signingValue("storePassword", "TINTA_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "TINTA_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "TINTA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    androidResources {
        localeFilters += listOf("en", "es", "pt-rBR", "fr", "it")
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":core:board"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:engine"))
    implementation(project(":feature:hub"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:stats"))
    implementation(project(":games:switches:engine"))
    implementation(project(":games:switches:ui"))
    implementation(project(":games:binary:engine"))
    implementation(project(":games:binary:ui"))
    implementation(project(":games:solitaire:engine"))
    implementation(project(":games:solitaire:ui"))
    implementation(project(":games:stars:engine"))
    implementation(project(":games:stars:ui"))
    implementation(project(":games:freecell:engine"))
    implementation(project(":games:freecell:ui"))
    implementation(project(":games:codebreaker:engine"))
    implementation(project(":games:codebreaker:ui"))
    implementation(project(":games:killer:engine"))
    implementation(project(":games:killer:ui"))
    implementation(project(":games:pixel:engine"))
    implementation(project(":games:pixel:ui"))
    implementation(project(":games:sudoku:engine"))
    implementation(project(":games:sudoku:ui"))
    implementation(project(":games:mines:engine"))
    implementation(project(":games:mines:ui"))
    implementation(project(":games:merge:engine"))
    implementation(project(":games:merge:ui"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    "baselineProfile"(project(":benchmark"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.puzzles.core.designsystem"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

val generateTokens = tasks.register<GenerateTokensTask>("generateTokens") {
    tokensFile.set(rootProject.layout.projectDirectory.file("design/tokens/tokens.json"))
    outputDir.set(layout.buildDirectory.dir("generated/tokens"))
    resDir.set(layout.buildDirectory.dir("generated/tokenRes"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.kotlin?.addGeneratedSourceDirectory(generateTokens, GenerateTokensTask::outputDir)
        variant.sources.res?.addGeneratedSourceDirectory(generateTokens, GenerateTokensTask::resDir)
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    api(libs.compose.ui)
    api(libs.compose.material3)
    testImplementation(libs.junit)
}

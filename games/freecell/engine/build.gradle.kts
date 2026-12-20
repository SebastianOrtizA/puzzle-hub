plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

kotlin {
    jvm()
    // iOS targets are added at the May 2027 Compose Multiplatform spike, not before.
    sourceSets {
        // kotlinx.serialization: Apache-2.0, F-Droid compatible.
        commonMain.dependencies {
            api(project(":core:engine"))
            // Card numbering (suit * 13 + rank) is shared with Klondike.
            api(project(":games:solitaire:engine"))
        }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

detekt {
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
}

// The plain `detekt` task has no sources in a KMP module; run the type-resolved JVM tasks from `check`.
tasks.named("check") { dependsOn("detektMainJvm", "detektTestJvm") }

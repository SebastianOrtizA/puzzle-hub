plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvm()
    // iOS targets are added at the May 2027 Compose Multiplatform spike, not before.
    sourceSets {
        // kotlinx.serialization: Apache-2.0, F-Droid compatible.
        commonMain.dependencies { api(libs.kotlinx.serialization.json) }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

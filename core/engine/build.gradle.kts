plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm()
    // iOS targets are added at the May 2027 Compose Multiplatform spike, not before.
    sourceSets {
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}

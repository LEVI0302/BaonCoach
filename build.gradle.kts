// Top-level build file — plugin versions only, applied in the app module.
// NOTE (AGP 9.5): Kotlin support is built into the Android Gradle Plugin,
// so there is deliberately NO org.jetbrains.kotlin.android plugin here.
// The Compose compiler plugin below (2.4.21) aligns the Kotlin Gradle
// Plugin version automatically. See AI_LOG.md Bug #1.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
}

// The Android plugin compiles Kotlin itself. This line selects the Kotlin version it uses,
// which must match the Compose compiler plugin below.
buildscript {
    dependencies {
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}

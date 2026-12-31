plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// A permanent signing key for test builds. It is supplied by GitHub secrets and never stored
// in this repository. Without it, Android's temporary debug key is used.
val testKeystore: String? = System.getenv("TEST_KEYSTORE_FILE")

ksp {
    // Saves a description of the database layout, needed to upgrade it safely later.
    arg("room.schemaLocation", "$projectDir/schemas")
}

android {
    namespace = "com.isaacthevibecoder.focusdiscipline"

    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.isaacthevibecoder.focusdiscipline"
        minSdk = 26 // Android 8.0
        targetSdk = 36
        versionCode = 4
        versionName = "0.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (testKeystore != null) {
            getByName("debug") {
                storeFile = file(testKeystore)
                storePassword = System.getenv("TEST_KEYSTORE_PASSWORD")
                keyAlias = "focus-test"
                keyPassword = System.getenv("TEST_KEYSTORE_PASSWORD")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true // gives the About section the version number
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)

    testImplementation(libs.junit)

    androidTestImplementation(composeBom)
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}

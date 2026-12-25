// Release signing comes from the environment (GitHub Actions secrets), never from the repo.
val signingKeystore: String? = providers.environmentVariable("SIGNING_KEYSTORE_PATH").orNull
val releaseVersionName: String = providers.gradleProperty("versionName").orNull ?: "1.0.0"
val releaseVersionCode: Int = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.xp2z.backbeat"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.xp2z.backbeat"
        minSdk = 35
        targetSdk = 36
        versionCode = releaseVersionCode
        versionName = releaseVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (signingKeystore != null) {
            create("release") {
                storeFile = file(signingKeystore)
                storePassword = providers.environmentVariable("SIGNING_STORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("SIGNING_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("SIGNING_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            if (signingKeystore != null) signingConfig = signingConfigs.getByName("release")
            // Optimize the whole app. Limiting R8 to androidx/kotlin packages made it
            // rewrite Kotlin collection classes that app code extends, which crashed
            // the release build at startup (IllegalAccessError).
            optimization {
                enable = true
            }
        }
    }
    buildFeatures {
        compose = true
    }
    // No encrypted Google Play dependency metadata in the APK (F-Droid rejects it,
    // and only Google can read it).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(files("libs/glyph-matrix-sdk-2.0.aar"))
    implementation(libs.androidx.core.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

// Release signing comes from the environment (GitHub Actions secrets), never from the repo.
val signingKeystore: String? = providers.environmentVariable("SIGNING_KEYSTORE_PATH").orNull
val releaseVersionName: String = providers.gradleProperty("versionName").orNull ?: "1.0.0"
val releaseVersionCode: Int = providers.gradleProperty("versionCode").orNull?.toInt() ?: 1

/**
 * Downloads a file once and checks its SHA-256. Nothing's Glyph Matrix SDK is
 * closed source and may not be redistributed, so it is fetched from Nothing's
 * own repository at build time instead of being committed here.
 */
abstract class DownloadVerified : DefaultTask() {
    @get:Input abstract val url: Property<String>
    @get:Input abstract val sha256: Property<String>
    @get:OutputFile abstract val output: RegularFileProperty

    @TaskAction
    fun download() {
        val target = output.get().asFile
        if (target.isFile && sha256Of(target) == sha256.get()) return
        target.parentFile.mkdirs()
        val part = File(target.path + ".part")
        URI(url.get()).toURL().openStream().use { input ->
            part.outputStream().use { input.copyTo(it) }
        }
        val actual = sha256Of(part)
        if (actual != sha256.get()) {
            part.delete()
            throw GradleException("Checksum mismatch for ${url.get()}: expected ${sha256.get()}, got $actual")
        }
        Files.move(part.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

val glyphSdk = tasks.register<DownloadVerified>("downloadGlyphSdk") {
    // Pinned to an exact commit of Nothing-Developer-Programme/GlyphMatrix-Developer-Kit.
    url.set(
        "https://raw.githubusercontent.com/Nothing-Developer-Programme/GlyphMatrix-Developer-Kit/" +
            "a65d8e1d13e796919894e54ce43f93d939cdb34c/glyph-matrix-sdk-2.0.aar",
    )
    sha256.set("be00ee9cd7115f6b11984c6e31fe98e298fb726940d1555063610685ef3bbf29")
    output.set(layout.projectDirectory.file("libs/glyph-matrix-sdk-2.0.aar"))
}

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

// AAR transforms don't always pick up the task dependency from files(provider),
// so make sure the SDK is downloaded before anything in the build reads it.
tasks.named("preBuild") { dependsOn(glyphSdk) }

dependencies {
    implementation(files(glyphSdk.flatMap { it.output }))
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
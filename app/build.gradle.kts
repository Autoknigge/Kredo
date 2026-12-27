plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// AdMob-IDs von Kredo (öffentliche Kennungen). Überschreibbar per GitHub-Secrets ADMOB_APP_ID / ADMOB_BANNER_ID / ADMOB_OPEN_ID.
// Überschreibbar per GitHub-Secrets ADMOB_APP_ID / ADMOB_BANNER_ID / ADMOB_OPEN_ID.
val admobAppId: String =
    (project.findProperty("ADMOB_APP_ID") as String?)?.takeIf { it.isNotBlank() }
        ?: "ca-app-pub-7178658520690671~9141117050"
val admobBannerId: String =
    (project.findProperty("ADMOB_BANNER_ID") as String?)?.takeIf { it.isNotBlank() }
        ?: "ca-app-pub-7178658520690671/4376322645"
val admobNativeId: String =
    (project.findProperty("ADMOB_NATIVE_ID") as String?)?.takeIf { it.isNotBlank() }
        ?: "ca-app-pub-7178658520690671/6908127345"
val admobInterId: String =
    (project.findProperty("ADMOB_INTER_ID") as String?)?.takeIf { it.isNotBlank() }
        ?: "ca-app-pub-7178658520690671/2517932524"
val admobOpenId: String =
    (project.findProperty("ADMOB_OPEN_ID") as String?)?.takeIf { it.isNotBlank() }
        ?: "ca-app-pub-7178658520690671/2471766929"

// Testversion (TEST_BUILD=true): eigene App neben der Store-Version (andere Paketkennung, anderer Name),
// mit Googles Test-Werbung, damit eigene Klicks keine echte Werbung auslösen.
val testBuild: Boolean = project.findProperty("TEST_BUILD") == "true"

val ksFile = project.findProperty("KEYSTORE_FILE") as String?
val ksPassword = project.findProperty("KEYSTORE_PASSWORD") as String?
val ksAlias = project.findProperty("KEY_ALIAS") as String?
val ksKeyPassword = project.findProperty("KEY_PASSWORD") as String?
val hasSigning = !ksFile.isNullOrBlank() && !ksPassword.isNullOrBlank() &&
    !ksAlias.isNullOrBlank() && !ksKeyPassword.isNullOrBlank()

android {
    namespace = "de.autoknigge.kredo"
    compileSdk = 36

    defaultConfig {
        applicationId = if (testBuild) "de.autoknigge.kredo.test" else "de.autoknigge.kredo"
        minSdk = 29
        targetSdk = 36
        // Version zählt mit jedem Commit auf main: 1.0, 1.1 … 1.9, 2.0 (Play Store verlangt steigende Codes).
        val commits = runCatching {
            providers.exec { commandLine("git", "rev-list", "--count", "HEAD") }
                .standardOutput.asText.get().trim().toInt()
        }.getOrDefault(0)
        val step = (commits - 1).coerceAtLeast(0)
        versionCode = 100 + commits
        versionName = "${1 + step / 10}.${step % 10}"

        manifestPlaceholders["appLabel"] = if (testBuild) "Kredo Test" else "Kredo Immorechner"
        manifestPlaceholders["admobAppId"] = if (testBuild) "ca-app-pub-3940256099942544~3347511713" else admobAppId
        buildConfigField("String", "ADMOB_BANNER_ID", "\"${if (testBuild) "ca-app-pub-3940256099942544/9214589741" else admobBannerId}\"")
        buildConfigField("String", "ADMOB_OPEN_ID", "\"${if (testBuild) "ca-app-pub-3940256099942544/9257395921" else admobOpenId}\"")
        buildConfigField("String", "ADMOB_INTER_ID", "\"${if (testBuild) "ca-app-pub-3940256099942544/1033173712" else admobInterId}\"")
        buildConfigField("String", "ADMOB_NATIVE_ID", "\"${if (testBuild) "ca-app-pub-3940256099942544/2247696110" else admobNativeId}\"")
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (hasSigning) {
            create("release") {
                storeFile = file(ksFile!!)
                storePassword = ksPassword
                keyAlias = ksAlias
                keyPassword = ksKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
}

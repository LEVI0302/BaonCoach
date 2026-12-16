import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// --- Gemini key injection (Guidelines: "Zero Leaked Secrets") -----------------
// The key is read ONLY from local.properties (git-ignored), never hardcoded in
// source. It lands in BuildConfig at build time. The user can also type a key
// in the in-app Settings screen, which then overrides BuildConfig on-device.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun escapedProperty(name: String, default: String): String {
    val raw = localProperties.getProperty(name, default) ?: default
    return "\"" + raw.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}

android {
    namespace = "com.dorsu.baoncoach"
    // Compose 1.13 (BOM 2026.12) needs the 37.1 minor SDK at compile time;
    // AGP downloads platforms;android-37.1 automatically on first sync.
    // targetSdk stays 37. minSdk 26 (Android 8.0) is the guideline minimum.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.dorsu.baoncoach"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        buildConfigField("String", "GEMINI_API_KEY", escapedProperty("GEMINI_API_KEY", ""))
        buildConfigField(
            "String", "GEMINI_MODEL",
            escapedProperty("GEMINI_MODEL", "gemini-3.5-flash-lite")
        )
    }

    buildTypes {
        release {
            // Debug APK is the classroom submission artifact (unsigned release
            // APKs do not install). Signing is covered in README §7.
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}

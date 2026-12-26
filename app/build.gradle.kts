plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.vegasatech.ads"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.vegasatech.ads"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("BUILD_NUMBER") ?: "1").toInt()
        versionName = "1.0." + (System.getenv("BUILD_NUMBER") ?: "1")
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("test") {
            storeFile = rootProject.file("keystore/test.jks")
            storePassword = "vegasa123"
            keyAlias = "vegasa"
            keyPassword = "vegasa123"
        }
        // The Play Store upload key: made once by GitHub and locked with the owner's own password (GitHub secret
        // UPLOAD_KEY_PASSWORD, never written anywhere else). Used only for the Play Store file (gradle bundleRelease -Pupload).
        if (project.hasProperty("upload")) create("upload") {
            storeFile = rootProject.file("keystore/upload.jks")
            storePassword = System.getenv("UPLOAD_KEY_PASSWORD")
            keyAlias = "upload"
            keyPassword = System.getenv("UPLOAD_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            buildConfigField("boolean", "DEMO", "false")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName(if (project.hasProperty("upload")) "upload" else "test")
        }
        debug {
            // Screenshot build: can open any screen with sample data (used by GitHub to take pictures).
            buildConfigField("boolean", "DEMO", "true")
            applicationIdSuffix = ".demo"
            signingConfig = signingConfigs.getByName("test")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    // Crash reports: sends why the app crashed (and the phone model) to Firebase. Does nothing until Firebase is set up.
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-crashlytics")
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.palette:palette-ktx:1.0.0")
    implementation("androidx.webkit:webkit:1.12.1")   // story videos: the styles are web pages the app plays and records
    implementation("com.google.android.gms:play-services-mlkit-text-recognition:19.0.1")
    implementation("com.android.billingclient:billing:8.3.0")
    implementation("com.google.android.play:review-ktx:2.0.2")   // Google's own rating pop-up after the first shared ad
    implementation("com.google.zxing:core:3.5.3")   // the WhatsApp QR code on the "Cinema + QR" design
}

// Crash reports turn on only when Firebase's settings file is present. GitHub writes it from the secret
// GOOGLE_SERVICES_JSON before building; without it the app builds and runs exactly as before, just without reports.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
    // The screenshot build (debug, package ...ads.demo) isn't in Firebase: leave crash reports out of it only
    tasks.matching { it.name.contains("Debug") && (it.name.contains("GoogleServices") || it.name.contains("Crashlytics")) }
        .configureEach { enabled = false }
}

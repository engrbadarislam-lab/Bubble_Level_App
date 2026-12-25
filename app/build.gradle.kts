import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    // No org.jetbrains.kotlin.android here: AGP 9 compiles Kotlin itself (built-in Kotlin).
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
}

android {
    namespace = "com.lw.bubble.level"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.lw.bubble.level"
        minSdk = 24
        targetSdk = 37
        versionCode = 10
        versionName = "1.1.0"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            // R8: code shrinking + obfuscation + resource shrinking.
            // Crashlytics plugin uploads the mapping file automatically for this build.
            isMinifyEnabled = true
            isShrinkResources = true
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
        jniLibs {
            // Uncompressed .so files allow 16 KB zip alignment (AGP default);
            // set explicitly so a future AGP change can't silently revert it.
            useLegacyPackaging = false
        }
    }
}

// Replaces the old android { kotlinOptions { } } block (removed with built-in Kotlin).
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.navigation:navigation-compose:2.8.2")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Room (notes + tasks persistence)
    // 2.7.x: required for KSP2, which AGP 9 / KSP 2.2.10-2.0.2 uses. 2.6.1 breaks there.
    val room = "2.7.2"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    // CameraX — keep >= 1.4.x (16 KB page-size aligned .so)
    val cameraX = "1.4.2"
    implementation("androidx.camera:camera-core:$cameraX")
    implementation("androidx.camera:camera-camera2:$cameraX")
    implementation("androidx.camera:camera-lifecycle:$cameraX")
    implementation("androidx.camera:camera-view:$cameraX")

    // Ads: AdMob + UMP consent
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    implementation("com.google.android.ump:user-messaging-platform:3.0.0")

    // App-open ads need to observe the process lifecycle
    implementation("androidx.lifecycle:lifecycle-process:2.8.6")

    // Play Billing (subscriptions + lifetime) — 9.1.0 is the latest, satisfies Play's 8.0.0+ rule
    implementation("com.android.billingclient:billing:9.1.0")

    // Per-app language (needed for the in-app language picker)
    implementation("androidx.appcompat:appcompat:1.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-config")

    implementation("com.google.android.play:app-update-ktx:2.1.0")
    implementation("com.google.android.play:review:2.0.2")

    implementation("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.6.0")
    implementation("com.google.android.play:review-ktx:2.0.2")

    configurations.configureEach {
        exclude(group = "com.google.android.gms", module = "play-services-ads")
        exclude(group = "com.google.android.gms", module = "play-services-ads-lite")
    }
}
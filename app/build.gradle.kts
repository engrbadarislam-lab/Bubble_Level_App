plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
}

android {
    namespace = "com.lw.bubble.level"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lw.bubble.level"
        minSdk = 24
        targetSdk = 36
        versionCode = 7
        versionName = "1.0.7"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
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
    kotlinOptions {
        jvmTarget = "17"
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
            // Uncompressed .so files let the loader mmap them directly, which is
            // what allows 16 KB zip alignment. AGP 8.5.1+ then aligns them to 16 KB
            // automatically. We're on AGP 8.6.1, so this is the default — set
            // explicitly so a future AGP change can't silently revert it.
            useLegacyPackaging = false
        }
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
    val room = "2.6.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    // CameraX (laser level camera preview)
    // 1.4.0 is the FIRST release whose libimage_processing_util_jni.so is built
    // with 16 KB ELF alignment. 1.3.x ships a 4 KB-aligned .so, which is exactly
    // what Play's "does not support 16 KB memory page sizes" error is complaining
    // about. Do not drop below 1.4.x.
    val cameraX = "1.4.2"
    implementation("androidx.camera:camera-core:$cameraX")
    implementation("androidx.camera:camera-camera2:$cameraX")
    implementation("androidx.camera:camera-lifecycle:$cameraX")
    implementation("androidx.camera:camera-view:$cameraX")

    // Ads: AdMob + UMP consent
    implementation("com.google.android.gms:play-services-ads:23.3.0")
    implementation("com.google.android.ump:user-messaging-platform:3.0.0")

    // NOTE ON META AUDIENCE NETWORK MEDIATION — deliberately NOT added yet.
    // Meta's SDK only became 16 KB page-size compliant at FAN 6.20.0. The adapter
    // that bundles it (6.21.0.0) requires Google Mobile Ads 24.7+, so adding Meta
    // means bumping play-services-ads from 23.3.0 to 24.x at the same time.
    // Adding the older adapter (6.17.0.0 / FAN 6.17) would fail Play's 16 KB check.
    // See README for the upgrade path.

    // App-open ads need to observe the process lifecycle
    implementation("androidx.lifecycle:lifecycle-process:2.8.6")

    // Play Billing (subscriptions + lifetime)
    implementation("com.android.billingclient:billing:9.1.0")

    // Per-app language (needed for the in-app language picker)
    implementation("androidx.appcompat:appcompat:1.7.0")

    debugImplementation("androidx.compose.ui:ui-tooling")


    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-crashlytics")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-config")

    implementation("com.google.android.play:app-update-ktx:2.1.0")
    implementation("com.google.android.play:review:2.0.2")


}

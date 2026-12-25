// Top-level build file. Plugin versions declared here, applied in :app.
plugins {
    id("com.android.application") version "9.5.0" apply false
    // AGP 9 has built-in Kotlin: org.jetbrains.kotlin.android is REMOVED.
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.0" apply false
    // KSP 2.3.x supports AGP 9 built-in Kotlin. 2.2.10-2.0.x adds its generated
    // dirs via kotlin.sourceSets, which AGP 9 rejects ("kotlin.sourceSets DSL ... not allowed").
    id("com.google.devtools.ksp") version "2.3.12" apply false

    id("com.google.gms.google-services") version "4.4.4" apply false
    id("com.google.firebase.crashlytics") version "3.0.7" apply false
}
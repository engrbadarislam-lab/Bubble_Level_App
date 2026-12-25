# ---------------------------------------------------------------------------
# Bubble Level — R8 rules (minify + resource shrinking are ON for release)
#
# AdMob, UMP, Play Billing, Firebase, Room, CameraX, Play Core and AndroidX all
# ship their own consumer R8 rules inside their AARs. Do NOT add blanket
# "-keep class com.x.** { *; }" rules for them: that blocks obfuscation and is
# what pushed the Play "Obfuscation" score down to 1%.
# ---------------------------------------------------------------------------

# --- Crashlytics: readable stack traces (mapping file is uploaded by the plugin) ---
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keep public class * extends java.lang.Exception

# Generic signatures / annotations (needed by reflection-based libraries)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# --- Room (generated *_Impl classes are found by name) ---
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# --- Warnings only, no keeps ---
-dontwarn com.google.android.gms.**
-dontwarn com.android.billingclient.**
-dontwarn androidx.room.paging.**
-dontwarn androidx.camera.**
-dontwarn kotlinx.coroutines.**
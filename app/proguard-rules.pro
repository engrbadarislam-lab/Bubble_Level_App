# ---------------------------------------------------------------------------
# Bubble Level — ProGuard / R8
# minifyEnabled is currently false, but these are here so that flipping it on
# for release doesn't silently break ads, billing or Room.
# ---------------------------------------------------------------------------
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses,EnclosingMethod

# --- AdMob / Play Services ---
-keep class com.google.android.gms.ads.** { *; }
-keep class com.google.android.ump.** { *; }
-dontwarn com.google.android.gms.**

# --- Play Billing ---
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.**

# --- Room ---
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# --- CameraX ---
-dontwarn androidx.camera.**

# Kotlin coroutines
-dontwarn kotlinx.coroutines.**

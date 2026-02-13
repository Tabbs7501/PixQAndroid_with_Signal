# ── PixQ ProGuard Rules ──

# Keep line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ── Signal Protocol ──
-keep class org.whispersystems.** { *; }
-keep class org.signal.** { *; }
-dontwarn org.whispersystems.**
-dontwarn org.signal.**

# ── Firebase ──
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# ── App Models (prevent stripping data classes used by Firebase) ──
-keep class com.example.pixqandroid.model.** { *; }
-keep class com.example.pixqandroid.data.** { *; }
-keep class com.example.pixqandroid.signal.** { *; }

# ── Compose ──
-dontwarn androidx.compose.**

# ── Coil (image loading) ──
-dontwarn coil.**

# ── Kotlin serialization / reflection ──
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes InnerClasses

# ── Biometric ──
-keep class androidx.biometric.** { *; }

# ── Prevent stripping of crypto classes used by PBKDF2 ──
-keep class javax.crypto.** { *; }
-keep class javax.crypto.spec.** { *; }

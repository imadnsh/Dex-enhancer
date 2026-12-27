# R8 / ProGuard rules for DeXLink (minimal safe keep rules)

# Keep line numbers only if needed for crash diagnostics (commented for smallest size)
#-keepattributes SourceFile,LineNumberTable

# Preserve Compose / Kotlin metadata only where required
-dontwarn androidx.datastore.**
-dontwarn org.jetbrains.annotations.**
-dontwarn coil.**
-keep class androidx.datastore.preferences.protobuf.** { *; }

# Keep model classes referenced cleanly
-keep class com.example.model.** { *; }

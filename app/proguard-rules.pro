# Keep Gson model classes (reflection-based serialization)
-keep class com.bunc.tv.data.model.** { *; }
-keepattributes Signature
-keepattributes *Annotation*

# Retrofit
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
# Signed builds: KEYSTORE_* secrets set 2026-11-29

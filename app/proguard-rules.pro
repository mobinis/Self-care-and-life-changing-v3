# BloomQuest ProGuard / R8 Rules

# Preserve Kotlin Serialization, Annotations, and WebView JS Bridges
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.example.selfcarehero.MainActivity$BloomQuestJsInterface { *; }
-keep class com.example.selfcarehero.model.** { *; }
-keep class androidx.webkit.** { *; }

-dontwarn kotlinx.serialization.**
-keepclassmembers class * {
    @kotlinx.serialization.SerialInfo <fields>;
    @kotlinx.serialization.InternalSerializationApi <fields>;
}
-keep class kotlinx.serialization.json.** { *; }

# Room Database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Coroutines
-dontwarn kotlinx.coroutines.**

# Firebase / Credentials
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.**

# ONNX Runtime Android
-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# WebView JS Bridge
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface

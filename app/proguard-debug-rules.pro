# BloomQuest Debug R8 Shrinking Rules (strips dead dependencies without obfuscation)
-dontobfuscate
-dontoptimize

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,JavascriptInterface,SourceFile,LineNumberTable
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

-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

-dontwarn kotlinx.coroutines.**
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.**

-keep class ai.onnxruntime.** { *; }
-dontwarn ai.onnxruntime.**

-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

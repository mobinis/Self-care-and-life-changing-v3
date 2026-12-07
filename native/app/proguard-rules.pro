# ProGuard / R8 keep rules for Self-Care Hero Native (Release v3.0.0)
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep Kotlinx Serialization models, serializers, and companions intact under R8
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.selfcarehero.nativeapp.domain.**$$serializer { *; }
-keep,includedescriptorclasses class com.selfcarehero.nativeapp.plugins.**$$serializer { *; }
-keep,includedescriptorclasses class com.selfcarehero.nativeapp.alarms.**$$serializer { *; }
-keepclassmembers class com.selfcarehero.nativeapp.domain.** {
    *** Companion;
}
-keepclassmembers class com.selfcarehero.nativeapp.plugins.** {
    *** Companion;
}
-keepclassmembers class com.selfcarehero.nativeapp.alarms.** {
    *** Companion;
}
-keepclasseswithmembers class com.selfcarehero.nativeapp.domain.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.selfcarehero.nativeapp.plugins.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class com.selfcarehero.nativeapp.alarms.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.selfcarehero.nativeapp.domain.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.selfcarehero.nativeapp.plugins.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.selfcarehero.nativeapp.alarms.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.selfcarehero.nativeapp.domain.** { *; }
-keep @kotlinx.serialization.Serializable class com.selfcarehero.nativeapp.plugins.** { *; }
-keep @kotlinx.serialization.Serializable class com.selfcarehero.nativeapp.alarms.** { *; }

# Keep Room database, entities, DAOs, and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class com.selfcarehero.nativeapp.data.** { *; }
-keep @androidx.room.Dao interface com.selfcarehero.nativeapp.data.** { *; }
-keep class com.selfcarehero.nativeapp.data.AppDatabase_Impl { *; }
-keep class com.selfcarehero.nativeapp.data.SanctuaryDao_Impl { *; }

# Keep Manifest-registered Application, Activities, Services, Receivers, and Home-Screen Widget Provider
-keep public class com.selfcarehero.nativeapp.SelfCareHeroApp { *; }
-keep public class com.selfcarehero.nativeapp.MainActivity { *; }
-keep public class com.selfcarehero.nativeapp.alarms.HardAlarmActivity { *; }
-keep public class com.selfcarehero.nativeapp.alarms.AlarmRingingService { *; }
-keep public class com.selfcarehero.nativeapp.alarms.AlarmReceiver { *; }
-keep public class com.selfcarehero.nativeapp.alarms.BootReceiver { *; }
-keep public class com.selfcarehero.nativeapp.alarms.AlarmWatchdogWorker { *; }
-keep public class com.selfcarehero.nativeapp.alarms.NudgeAlarmWorker { *; }
-keep public class com.selfcarehero.nativeapp.widget.SelfCareHeroWidgetProvider { *; }

# Keep DataStore protobuf/preferences helpers
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Strip verbose/debug/info logs from release APKs (MASVS logging hygiene)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

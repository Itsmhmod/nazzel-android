# Nazzel Mobile R8 / ProGuard Rules

# Keep Kotlinx Serialization generated serializers & data models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.itsmhmod.nazzel.data.**$$serializer { *; }
-keepclassmembers class com.itsmhmod.nazzel.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.itsmhmod.nazzel.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.itsmhmod.nazzel.data.** { *; }

# Keep youtubedl-android & its Jackson / Apache Commons reflection classes
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.commons.**
-dontwarn javax.naming.**
-dontwarn javax.xml.**
-dontwarn java.beans.**

# Keep Coil image loader & OkHttp
-keep class coil.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

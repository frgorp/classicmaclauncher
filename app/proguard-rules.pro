# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.skyatelier.launcher.model.**$$serializer { *; }
-keepclassmembers class com.skyatelier.launcher.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.skyatelier.launcher.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

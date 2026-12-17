# Keep kotlinx.serialization metadata if shrinking is enabled in a future release.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class dev.daytoday.android.model.**$$serializer { *; }
-keepclassmembers class dev.daytoday.android.model.** {
    *** Companion;
}
-keepclasseswithmembers class dev.daytoday.android.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

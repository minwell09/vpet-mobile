# Keep VPet data/model classes & enums for JSON serialization and reflection safety
-keep class com.vpet.mobile.model.** { *; }
-keep class com.vpet.mobile.data.AtlasManifest { *; }
-keep class com.vpet.mobile.data.ManifestFileInfo { *; }
-keep class com.vpet.mobile.ui.components.UiIconRect { *; }
-keep class com.vpet.mobile.ui.components.LoadedUiIconPack { *; }

# Kotlinx Serialization / JSON safety rules (future-proof if added)
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.vpet.mobile.**$$serializer { *; }
-keepclassmembers class com.vpet.mobile.** {
    *** Companion;
}
-keepclasseswithmembers class com.vpet.mobile.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Preserve Android Services, Activities, and BroadcastReceivers declared in manifest
-keep class com.vpet.mobile.MainActivity { *; }
-keep class com.vpet.mobile.VPetApplication { *; }
-keep class com.vpet.mobile.service.FloatingPetService { *; }

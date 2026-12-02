# R8 / ProGuard keep rules for OhmBench (io.appfactory.ohmbench)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.ohmbench.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.ohmbench.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.ohmbench.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Room Database, Entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.ohmbench.data.local.db.** { *; }

# Jetpack Glance AppWidget & Quick Settings TileService
-keep class io.appfactory.ohmbench.platform.OhmBenchWidget { *; }
-keep class io.appfactory.ohmbench.platform.OhmBenchWidgetReceiver { *; }
-keep class io.appfactory.ohmbench.platform.ResistorDecoderTileService { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }

# Domain enums and models referenced by reflection / valueOf
-keep enum io.appfactory.ohmbench.domain.model.** { *; }
-keep enum io.appfactory.ohmbench.platform.** { *; }
-keep enum io.appfactory.ohmbench.data.local.** { *; }

# Firebase Auth, Firestore & AI Logic + Credential Manager (Play flavor only; harmless no-op in FOSS)
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn androidx.credentials.**
-dontwarn io.ktor.**
-dontwarn io.grpc.**
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepclassmembers class com.google.firebase.firestore.** { *; }

# Coroutines
-dontwarn kotlinx.coroutines.debug.**

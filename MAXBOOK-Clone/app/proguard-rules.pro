# NEXBOOK ProGuard / R8 Keep Rules

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Firestore models annotated with @Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * { *; }

# Kotlinx Serialization
-keepattributes RuntimeVisibleAnnotations
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclassmembers class com.nexbook.business.** {
    @kotlinx.serialization.Serializable <fields>;
    kotlinx.serialization.KSerializer Companion;
}

# Room entities and database
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Credential Manager & Google Identity
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# ML Kit Barcode Scanning
-dontwarn com.google.mlkit.**

# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve attributes for reflection, annotations, and generic signatures
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Preserve Room database entities, converters, and DAOs
-keep class com.example.dopravce.data.** { *; }
-dontwarn androidx.room.paging.**

# Preserve all game data models and state classes (used with Room and Moshi/Kotlin reflection)
-keep class com.example.dopravce.model.** { *; }
-keep class com.example.dopravce.story.** { *; }

# Preserve line numbers for readable stack traces in Play Console ANR/crash reporting
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Google Play Games Services
-keep class com.google.android.gms.games.** { *; }

# Suppress annotations warnings
-dontwarn javax.annotation.**

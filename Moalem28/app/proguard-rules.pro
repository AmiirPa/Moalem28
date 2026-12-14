# Release build: R8 (minify) + resource shrinking are ON (see build.gradle.kts).
# kotlinx.serialization: keep generated serializers of every @Serializable class in the app (any package,
# so models added later outside ir.moalem28.app.data are covered too). The library also ships its own rules.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers class ir.moalem28.app.** { *** Companion; }
-keepclasseswithmembers class ir.moalem28.app.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class ir.moalem28.app.**$$serializer { *; }
-keepclassmembers @kotlinx.serialization.Serializable class ir.moalem28.app.** { <fields>; <init>(...); }
# Pomodoro receiver / activity are referenced from the manifest (kept automatically); nothing uses reflection.
# Readable crash stack traces from user reports.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

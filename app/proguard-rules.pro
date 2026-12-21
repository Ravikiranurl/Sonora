# Sonora ProGuard Rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlinx.serialization.** { *; }
-keep class com.sonora.music.data.innertube.** { *; }
-keep class com.sonora.music.data.lyrics.** { *; }
-keep class com.sonora.music.domain.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

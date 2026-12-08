# Keep rules for My TV release shrinking (R8)
-keep class com.example.data.local.** { *; }
-keep class com.example.tv.TvLauncherActivity { *; }
-keep class com.example.tv.HomeKeyAccessibilityService { *; }
-keepattributes *Annotation*
-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.serialization.**

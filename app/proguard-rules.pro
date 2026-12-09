# Keep rules for My TV release shrinking (R8)
-keep class com.example.data.local.** { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.tv.TvLauncherActivity { *; }
-keep class com.example.tv.TvCleanProgressActivity { *; }
-keep class com.example.tv.HomeKeyAccessibilityService { *; }

# Firebase Core, Initialization, AI Logic & App Check (critical for compact release APK)
-keep class com.google.firebase.provider.FirebaseInitProvider { *; }
-keep class com.google.firebase.components.ComponentDiscoveryService { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-keep class com.google.firebase.FirebaseApp { *; }
-keep class com.google.firebase.FirebaseOptions { *; }
-keep class com.google.firebase.FirebaseOptions$Builder { *; }
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }

# Kotlinx Serialization (used by Firebase AI Logic & Navigation)
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.google.firebase.ai.**$$serializer { *; }

-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.serialization.**
-dontwarn com.google.android.recaptcha.**

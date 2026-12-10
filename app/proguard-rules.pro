# ==============================================================================
# R8 / ProGuard Security Hardening, Obfuscation & Anti-Tamper Rules
# (Requirements #58, #59, #60, #69)
# ==============================================================================

# 1. Strip all debug/verbose/info logging in Release builds so internal logic,
#    Device IDs, and security checks never leak to logcat (Requirement #58)
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# 2. Aggressive class, method, field, and package obfuscation (Requirements #59, #60)
-repackageclasses 'o'
-allowaccessmodification
-overloadaggressively

# 3. Anti-Tamper & Security Guard Keep Rules (Requirement #69):
#    Keep entrypoints required for stack-trace hook inspection & anti-reflection checks
#    while allowing internal helper methods to be obfuscated.
-keepclassmembers class com.example.security.IntegrityManager {
    public void enforceStartupGateOrTerminate();
    public com.example.security.SecurityAuditReport runFull108LayerAudit(boolean);
}
-keepclassmembers class com.example.security.SecureVault {
    public java.lang.String getOrCreateHardwareBoundDeviceId();
}

# 4. Keep rules for My TV Room entities, models & Android TV components
-keep class com.example.data.local.** { *; }
-keep class com.example.data.model.** { *; }
-keep class com.example.tv.TvLauncherActivity { *; }
-keep class com.example.tv.TvCleanProgressActivity { *; }
-keep class com.example.tv.HomeKeyAccessibilityService { *; }

# 5. Firebase Core, Initialization, AI Logic & App Check
-keep class com.google.firebase.provider.FirebaseInitProvider { *; }
-keep class com.google.firebase.components.ComponentDiscoveryService { *; }
-keep class * implements com.google.firebase.components.ComponentRegistrar { *; }
-keep class com.google.firebase.FirebaseApp { *; }
-keep class com.google.firebase.FirebaseOptions { *; }
-keep class com.google.firebase.FirebaseOptions$Builder { *; }
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }

# 6. Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.google.firebase.ai.**$$serializer { *; }

-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.serialization.**
-dontwarn com.google.android.recaptcha.**

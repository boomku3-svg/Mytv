package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions

private const val TAG = "AppCheckInit"

@Volatile
private var appCheckConfigured = false

@Volatile
private var lastFirebaseInitNote: String = ""

/**
 * Human-readable Firebase initialization health status for Settings & AI diagnostics.
 */
fun getFirebaseInitStatus(context: Context): Pair<Boolean, String> {
    val ok = ensureFirebaseInitialized(context)
    return if (ok) {
        val projectId = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull().orEmpty()
        true to if (projectId.isNotBlank()) "Ready • $projectId" else "Ready • Firebase AI Logic"
    } else {
        false to lastFirebaseInitNote.ifBlank { "Not configured on this APK (fallback ready)" }
    }
}

/**
 * Guarantees that the default [FirebaseApp] is initialized in this process before any
 * `Firebase.ai` / `FirebaseAppCheck` call — safely guarding against missing config or
 * stripped resources so the app never crashes or blocks AI fallback providers.
 */
fun ensureFirebaseInitialized(context: Context): Boolean {
    val appCtx = context.applicationContext ?: context
    return try {
        if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
            lastFirebaseInitNote = "FirebaseApp active"
            return true
        }
        val initialized = FirebaseApp.initializeApp(appCtx)
        if (initialized != null) {
            lastFirebaseInitNote = "Initialized via google-services.json"
            Log.d(TAG, "FirebaseApp initialized via default resources.")
            return true
        }

        // Defensive fallback: read Firebase string resources explicitly preserved by res/raw/keep.xml
        fun readRes(name: String): String? {
            val id = appCtx.resources.getIdentifier(name, "string", appCtx.packageName)
            return if (id != 0) appCtx.getString(id).takeIf { it.isNotBlank() } else null
        }

        val appId = readRes("google_app_id")
        val apiKey = readRes("google_api_key")
        val projectId = readRes("project_id")
        if (appId != null && apiKey != null) {
            val builder = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
            if (projectId != null) builder.setProjectId(projectId)
            readRes("gcm_defaultSenderId")?.let { builder.setGcmSenderId(it) }
            readRes("google_storage_bucket")?.let { builder.setStorageBucket(it) }
            FirebaseApp.initializeApp(appCtx, builder.build())
            lastFirebaseInitNote = "Initialized via preserved resources ($projectId)"
            Log.d(TAG, "FirebaseApp initialized via fallback FirebaseOptions (project=$projectId).")
            true
        } else {
            lastFirebaseInitNote = "Firebase config missing in APK (google_app_id=${appId != null}, google_api_key=${apiKey != null})"
            Log.w(TAG, lastFirebaseInitNote)
            false
        }
    } catch (e: Exception) {
        lastFirebaseInitNote = "Firebase init error: ${e.localizedMessage ?: e.javaClass.simpleName}"
        Log.e(TAG, "Failed to ensure FirebaseApp initialization", e)
        false
    }
}

/**
 * Configures Firebase App Check before any Firebase AI Logic operation or Compose UI setup.
 * Delegates to build-variant source sets (`debug` vs `release`) so production bundles never
 * contain debug App Check providers.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appCtx = context.applicationContext ?: context
        if (!ensureFirebaseInitialized(appCtx)) {
            Log.w(TAG, "Skipping App Check setup because FirebaseApp could not be initialized.")
            return
        }
        if (appCheckConfigured && !BuildConfig.DEBUG) return

        if (installVariantAppCheckProvider(appCtx, intent)) {
            appCheckConfigured = true
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

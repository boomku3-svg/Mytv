package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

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
 * Must be invoked inside MainActivity.onCreate() with the launch intent.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val appCtx = context.applicationContext ?: context
        if (!ensureFirebaseInitialized(appCtx)) {
            Log.w(TAG, "Skipping App Check setup because FirebaseApp could not be initialized.")
            return
        }
        if (appCheckConfigured && !BuildConfig.DEBUG) return

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = appCtx.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() is required before DebugAppCheckProviderFactory reads the token.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheckConfigured = true
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = appCtx.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                appCtx.packageName
            )
            if (resId != 0) {
                val siteKey = appCtx.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckConfigured = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.w(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.w(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

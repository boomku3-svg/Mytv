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

/**
 * Guarantees that the default [FirebaseApp] is initialized in this process before any
 * `Firebase.ai` / `FirebaseAppCheck` call — even on stripped release builds or TV processes
 * where ContentProvider auto-init may have been skipped.
 */
fun ensureFirebaseInitialized(context: Context): Boolean {
    val appCtx = context.applicationContext ?: context
    return try {
        if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
            return true
        }
        val initialized = FirebaseApp.initializeApp(appCtx)
        if (initialized != null) {
            Log.d(TAG, "FirebaseApp initialized via default resources.")
            return true
        }

        // Defensive fallback: manually read Firebase string resources (generated from google-services.json)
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
            Log.d(TAG, "FirebaseApp initialized via fallback FirebaseOptions (project=$projectId).")
            true
        } else {
            Log.e(TAG, "Firebase string resources missing (google_app_id=$appId, project_id=$projectId).")
            false
        }
    } catch (e: Exception) {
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
            Log.e(TAG, "Skipping App Check setup because FirebaseApp could not be initialized.")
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
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

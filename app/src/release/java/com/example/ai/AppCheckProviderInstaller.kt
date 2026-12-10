package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckVariant"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Release-variant App Check provider installer.
 * Uses only production RecaptchaAppCheckProviderFactory with zero debug SDK references.
 */
internal fun installVariantAppCheckProvider(appCtx: Context, intent: Intent?): Boolean {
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
            Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for release build.")
            return true
        }
    }
    Log.w(TAG, "recaptcha_site_key not configured; App Check skipped cleanly.")
    return false
}

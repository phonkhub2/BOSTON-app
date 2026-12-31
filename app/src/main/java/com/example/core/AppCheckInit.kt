package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val META_PREFS = "boston_app_check_meta"
private const val KEY_DEBUG_TOKEN_FROM_INTENT = "debug_token_from_intent"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val PENDING_RECAPTCHA_PLACEHOLDER = "recaptcha-site-key-pending-publish"

@Volatile
var appCheckProviderStatus: String = "uninitialized"
    private set

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val debugPrefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        val metaPrefs = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                // Must use synchronous commit() so secret is persisted before provider initializes
                debugPrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                metaPrefs.edit()
                    .putBoolean(KEY_DEBUG_TOKEN_FROM_INTENT, true)
                    .commit()
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckProviderStatus = "debug_intent"
                Log.d(TAG, "App Check debug secret configured and DebugAppCheckProviderFactory installed.")
                return
            }

            // Preserve debug provider on subsequent emulator launches that previously received an Intent token
            val hasHarnessDebugToken = metaPrefs.getBoolean(KEY_DEBUG_TOKEN_FROM_INTENT, false) &&
                !debugPrefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()
            if (hasHarnessDebugToken) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckProviderStatus = "debug_persisted"
                Log.d(TAG, "DebugAppCheckProviderFactory installed with persisted harness token.")
                return
            }

            // Standalone debug APKs (e.g., GitHub Actions) run without an emulator Intent extra.
            // Use reCAPTCHA Enterprise when configured so Firebase AI Logic attestations succeed
            // on real devices without manually registering per-device debug UUIDs.
            if (installRecaptchaProviderIfAvailable(context)) {
                return
            }

            Log.w(TAG, "No debug token or reCAPTCHA site key found; installing DebugAppCheckProviderFactory.")
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheckProviderStatus = "debug_fallback_no_key"
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            installRecaptchaProviderIfAvailable(context)
        }
    } catch (e: Exception) {
        appCheckProviderStatus = "init_error:${e.javaClass.simpleName}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

private fun installRecaptchaProviderIfAvailable(context: Context): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) {
        appCheckProviderStatus = "recaptcha_res_missing"
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId).trim()
    if (siteKey.isEmpty() || siteKey == PENDING_RECAPTCHA_PLACEHOLDER) {
        appCheckProviderStatus = "recaptcha_key_pending"
        Log.e(TAG, "recaptcha_site_key resource string is blank or pending publish.")
        return false
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    appCheckProviderStatus = "recaptcha_enterprise"
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}

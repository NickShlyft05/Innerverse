package com.innerverse.app.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.innerverse.app.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

/**
 * Configures Firebase App Check before any Firebase SDK or ViewModel call.
 *
 * - Debug builds: reads optional `FIREBASE_APPCHECK_DEBUG_TOKEN` launch extra, persists it
 *   synchronously with `.commit()` into the exact debug App Check preferences store, and installs
 *   `DebugAppCheckProviderFactory`.
 * - Release builds: safely resolves `R.string.recaptcha_site_key` and installs
 *   `RecaptchaAppCheckProviderFactory`.
 * - Gracefully no-ops if `app/google-services.json` is absent in a local checkout so local-only
 *   mode stays 100% functional.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    val appContext = context.applicationContext
    val app = try {
        FirebaseApp.getInstance()
    } catch (_: IllegalStateException) {
        runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
    }

    if (app == null) {
        Log.w(TAG, "FirebaseApp could not be initialized (google-services.json may be absent); skipping App Check setup.")
        return
    }

    val appCheck = FirebaseAppCheck.getInstance(app)
    if (BuildConfig.DEBUG) {
        val debugToken = intent?.getStringExtra("FIREBASE_APPCHECK_DEBUG_TOKEN")
        if (!debugToken.isNullOrBlank()) {
            val persistenceKey = app.persistenceKey
            appContext
                .getSharedPreferences(
                    "com.google.firebase.appcheck.debug.store.$persistenceKey",
                    Context.MODE_PRIVATE
                )
                .edit()
                .putString("com.google.firebase.appcheck.debug.DEBUG_SECRET", debugToken)
                .commit() // Synchronous write MUST complete before installing the factory
        }
        appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    } else {
        val resId = appContext.resources.getIdentifier(
            "recaptcha_site_key",
            "string",
            appContext.packageName
        )
        val siteKey = if (resId != 0) appContext.getString(resId) else ""
        if (siteKey.isNotBlank()) {
            appCheck.installAppCheckProviderFactory(
                RecaptchaAppCheckProviderFactory.getInstance(siteKey)
            )
        } else {
            Log.w(TAG, "recaptcha_site_key string resource is missing; skipping release App Check factory.")
        }
    }
}

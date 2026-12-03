package com.example.firebase

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import com.example.BuildConfig
import com.example.R
import com.example.crash.StudioCrashlytics
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

data class AppCheckDiagnosticStatus(
    val isDebugBuild: Boolean,
    val providerMode: String,
    val debugTokenUuid: String?,
    val tokenValid: Boolean,
    val statusMessage: String,
    val packageName: String
)

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit(commit = true) {
                    putString(DEBUG_SECRET_KEY, debugToken)
                }
                Log.d(TAG, "App Check debug secret configured from launch intent.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra; using local debug token store.")
            }

            val appCheck = FirebaseAppCheck.getInstance()
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheck.setTokenAutoRefreshEnabled(true)
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKeyResId = context.resources.getIdentifier(
                "recaptcha_site_key",
                "string",
                context.packageName
            )
            val siteKey = if (siteKeyResId != 0) context.getString(siteKeyResId) else ""
            if (siteKey.isNotBlank()) {
                val appCheck = FirebaseAppCheck.getInstance()
                appCheck.installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                appCheck.setTokenAutoRefreshEnabled(true)
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key resource string is blank or missing.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        StudioCrashlytics.recordNonFatal("AppCheckInit", e)
    }
}

fun readLocalDebugToken(context: Context): String? {
    if (!BuildConfig.DEBUG) return null
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "Could not read local App Check debug secret", e)
        null
    }
}

suspend fun probeAppCheckStatus(context: Context, forceRefresh: Boolean = false): AppCheckDiagnosticStatus {
    val providerMode = if (BuildConfig.DEBUG) "Debug Provider (Sideload / Dev APK)" else "reCAPTCHA Enterprise"
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val tokenResult = FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh).await()
        val debugUuid = readLocalDebugToken(context)
        val hasToken = tokenResult.token.isNotBlank()
        AppCheckDiagnosticStatus(
            isDebugBuild = BuildConfig.DEBUG,
            providerMode = providerMode,
            debugTokenUuid = debugUuid,
            tokenValid = hasToken,
            statusMessage = if (hasToken) {
                "Attestation token active."
            } else {
                "App Check returned an empty token."
            },
            packageName = context.packageName
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        StudioCrashlytics.recordNonFatal("AppCheckProbe", e)
        val debugUuid = readLocalDebugToken(context)
        AppCheckDiagnosticStatus(
            isDebugBuild = BuildConfig.DEBUG,
            providerMode = providerMode,
            debugTokenUuid = debugUuid,
            tokenValid = false,
            statusMessage = e.localizedMessage ?: "App Check token exchange failed.",
            packageName = context.packageName
        )
    }
}

fun isLikelyAppCheckError(message: String?): Boolean {
    val lower = message.orEmpty().lowercase()
    return lower.contains("app check") ||
        lower.contains("appcheck") ||
        lower.contains("token is invalid") ||
        lower.contains("attestation") ||
        (lower.contains("403") && lower.contains("firebase"))
}

package com.example.crash

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.CustomKeysAndValues
import com.google.firebase.crashlytics.FirebaseCrashlytics
import kotlinx.coroutines.CancellationException

/**
 * Privacy-safe Firebase Crashlytics wrapper for runtime stability monitoring.
 * Records non-fatal errors, session state keys, and screen/tool breadcrumbs without PII.
 */
object StudioCrashlytics {
    private const val TAG = "StudioCrashlytics"

    @Volatile
    private var crashlytics: FirebaseCrashlytics? = null

    fun init(context: Context) {
        if (crashlytics != null) return
        synchronized(this) {
            if (crashlytics == null) {
                try {
                    val appContext = context.applicationContext
                    if (FirebaseApp.getApps(appContext).isEmpty()) {
                        FirebaseApp.initializeApp(appContext)
                    }
                    val instance = FirebaseCrashlytics.getInstance()
                    instance.isCrashlyticsCollectionEnabled = true
                    instance.setCustomKeys(
                        CustomKeysAndValues.Builder()
                            .putString("build_type", if (BuildConfig.DEBUG) "debug" else "release")
                            .putString("version_name", BuildConfig.VERSION_NAME)
                            .putInt("version_code", BuildConfig.VERSION_CODE)
                            .build()
                    )
                    crashlytics = instance
                } catch (t: Throwable) {
                    Log.w(TAG, "FirebaseCrashlytics initialization skipped", t)
                }
            }
        }
    }

    fun setSessionState(signedIn: Boolean, appLanguage: String? = null) {
        val instance = crashlytics ?: return
        try {
            val builder = CustomKeysAndValues.Builder()
                .putBoolean("signed_in", signedIn)
            if (!appLanguage.isNullOrBlank()) {
                builder.putString("app_language", appLanguage.take(16))
            }
            instance.setCustomKeys(builder.build())
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to update session state keys", t)
        }
    }

    fun setActiveScreen(screenName: String, activeTool: String? = null) {
        val instance = crashlytics ?: return
        try {
            val cleanScreen = screenName.take(48)
            val cleanTool = activeTool?.take(48).orEmpty().ifBlank { "none" }
            instance.setCustomKeys(
                CustomKeysAndValues.Builder()
                    .putString("active_screen", cleanScreen)
                    .putString("active_tool", cleanTool)
                    .build()
            )
            instance.log("screen=$cleanScreen tool=$cleanTool")
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to update active screen keys", t)
        }
    }

    fun logBreadcrumb(message: String) {
        val instance = crashlytics ?: return
        try {
            instance.log(message.take(200))
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to log breadcrumb", t)
        }
    }

    fun recordNonFatal(
        tag: String,
        throwable: Throwable,
        metadata: Map<String, String> = emptyMap()
    ) {
        if (throwable is CancellationException) return
        val instance = crashlytics ?: return
        try {
            val builder = CustomKeysAndValues.Builder()
                .putString("last_error_source", tag.take(48))
            metadata.entries.take(8).forEach { (key, value) ->
                if (key.isNotBlank()) {
                    builder.putString(key.take(40), value.take(80))
                }
            }
            instance.setCustomKeys(builder.build())
            instance.log("non_fatal[$tag]: ${throwable::class.java.simpleName}")
            instance.recordException(throwable)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to record non-fatal exception", t)
        }
    }
}

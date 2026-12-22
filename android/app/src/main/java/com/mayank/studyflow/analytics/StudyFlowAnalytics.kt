package com.mayank.studyflow.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Clean Firebase Analytics wrapper targeting project `studyflowmk` (G-RRLBPW4NXY).
 * Automatically activates native FirebaseAnalytics once `app/google-services.json` is present
 * and safely no-ops otherwise so CI builds pass with zero errors before Firebase config is added.
 */
object StudyFlowAnalytics {
    @Volatile
    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                analytics = FirebaseAnalytics.getInstance(context)
            }
        } catch (_: Throwable) {
            analytics = null
        }
    }

    fun logEvent(name: String, params: Map<String, Any> = emptyMap()) {
        val fa = analytics ?: return
        try {
            val bundle = Bundle().apply {
                params.forEach { (k, v) ->
                    when (v) {
                        is String -> putString(k, v)
                        is Int -> putLong(k, v.toLong())
                        is Long -> putLong(k, v)
                        is Double -> putDouble(k, v)
                        is Float -> putDouble(k, v.toDouble())
                        is Boolean -> putLong(k, if (v) 1L else 0L)
                    }
                }
            }
            fa.logEvent(name, bundle)
        } catch (_: Throwable) {
        }
    }

    fun logSessionCompleted(mode: String, minutes: Int) {
        logEvent(
            "study_session_completed",
            mapOf(
                "mode" to mode,
                "minutes" to minutes
            )
        )
    }
}

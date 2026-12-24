package com.mayank.studyflow

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Policy-safe Google Play In-App Review helper for StudyFlow.
 * - Triggers ONLY at genuine happy moments (Session Complete dismissed when
 *   completedSessionsCount >= 3 OR currentStreakDays >= 3, and no timer running).
 * - Enforces a polite 30-day cooldown and max 3 automatic prompts lifetime.
 * - Silently no-ops on sideloaded APKs, emulators, or offline devices.
 */
class InAppReviewManager(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    @Volatile
    private var isPromptInFlight = false

    fun shouldRequestReview(
        completedSessionsCount: Int,
        currentStreakDays: Int,
        isTimerRunning: Boolean
    ): Boolean {
        if (isTimerRunning || isPromptInFlight) return false
        val hasHappyMilestone =
            completedSessionsCount >= MIN_COMPLETED_SESSIONS ||
                currentStreakDays >= MIN_STREAK_DAYS
        if (!hasHappyMilestone) return false

        val promptCount = try {
            prefs.getInt(KEY_REVIEW_PROMPT_COUNT, 0)
        } catch (_: Throwable) {
            return false
        }
        if (promptCount >= MAX_PROMPTS_LIFETIME) return false

        val lastPromptMs = try {
            prefs.getLong(KEY_LAST_REVIEW_PROMPT_EPOCH_MS, 0L)
        } catch (_: Throwable) {
            return false
        }
        val nowMs = System.currentTimeMillis()
        if (lastPromptMs > 0L && nowMs >= lastPromptMs && (nowMs - lastPromptMs) < REVIEW_COOLDOWN_MS) {
            return false
        }
        return true
    }

    /**
     * Attempts to launch the official Play Store In-App Review sheet when eligible.
     * Returns true when a review flow request was initiated so the caller can skip
     * showing an interstitial ad on that same Session Complete dismissal.
     */
    fun maybeRequestReview(
        activity: Activity,
        completedSessionsCount: Int,
        currentStreakDays: Int,
        isTimerRunning: Boolean
    ): Boolean {
        if (!shouldRequestReview(completedSessionsCount, currentStreakDays, isTimerRunning)) {
            return false
        }
        if (activity.isFinishing || activity.isDestroyed) return false

        return try {
            isPromptInFlight = true
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                try {
                    if (task.isSuccessful && !activity.isFinishing && !activity.isDestroyed) {
                        val reviewInfo = task.result
                        recordPromptShown()
                        val flow = manager.launchReviewFlow(activity, reviewInfo)
                        flow.addOnCompleteListener {
                            isPromptInFlight = false
                        }
                    } else {
                        isPromptInFlight = false
                    }
                } catch (_: Throwable) {
                    isPromptInFlight = false
                }
            }
            true
        } catch (_: Throwable) {
            isPromptInFlight = false
            false
        }
    }

    private fun recordPromptShown() {
        try {
            val prevCount = prefs.getInt(KEY_REVIEW_PROMPT_COUNT, 0)
            prefs.edit()
                .putLong(KEY_LAST_REVIEW_PROMPT_EPOCH_MS, System.currentTimeMillis())
                .putInt(KEY_REVIEW_PROMPT_COUNT, prevCount + 1)
                .apply()
        } catch (_: Throwable) {
        }
    }

    companion object {
        private const val PREFS_NAME = "studyflow_review_prefs"
        private const val KEY_LAST_REVIEW_PROMPT_EPOCH_MS = "lastReviewPromptEpochMs"
        private const val KEY_REVIEW_PROMPT_COUNT = "reviewPromptCount"

        const val MIN_COMPLETED_SESSIONS = 3
        const val MIN_STREAK_DAYS = 3
        const val MAX_PROMPTS_LIFETIME = 3
        const val REVIEW_COOLDOWN_MS = 30L * 24L * 60L * 60L * 1_000L

        private const val PLAY_STORE_PACKAGE = "com.mayank.studyflow"
        private const val MARKET_URI = "market://details?id=$PLAY_STORE_PACKAGE"
        private const val PLAY_WEB_URI = "https://play.google.com/store/apps/details?id=$PLAY_STORE_PACKAGE"

        /**
         * Opens the Play Store listing for manual "Rate StudyFlow", falling back to the
         * HTTPS Play Store page if the Play Store app is unavailable.
         */
        fun openPlayStoreListing(context: Context): Boolean {
            val marketOpened = runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(MARKET_URI)).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.isSuccess
            if (marketOpened) return true

            return runCatching {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_WEB_URI)).apply {
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }.isSuccess
        }
    }
}

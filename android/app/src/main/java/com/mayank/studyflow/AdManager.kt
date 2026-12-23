package com.mayank.studyflow

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

/**
 * Policy-safe AdMob manager for StudyFlow:
 * - Preloads Interstitial, Rewarded, and Rewarded Interstitial ads right after MobileAds.initialize().
 * - Automatically reloads after dismissal or failure using safe exponential retry backoff.
 * - Gracefully no-ops any ad format whose unit ID is empty or invalid (zero hardcoded test IDs).
 * - Enforces strict anti-irritation caps for interstitials:
 *     - 90s cold-launch grace period
 *     - 3-minute (180s) minimum cooldown between interstitials
 *     - Max 6 interstitials per session
 *     - Never shown while timer is running or in Fullscreen Focus
 *     - Only shown when already preloaded (never freezes UI waiting)
 * - Grants XP / Streak Freeze strictly inside official OnUserEarnedRewardListener callbacks.
 */
class AdManager(private val activity: Activity) {

    private val handler = Handler(Looper.getMainLooper())
    private val launchElapsedMs = SystemClock.elapsedRealtime()

    private var initialized = false
    private var isDestroyed = false

    // Cached ads
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    // In-flight load flags
    private var loadingInterstitial = false
    private var loadingRewarded = false
    private var loadingRewardedInterstitial = false

    // Exponential backoff counters
    private var interstitialRetryStep = 0
    private var rewardedRetryStep = 0
    private var rewardedInterstitialRetryStep = 0

    // Interstitial frequency caps
    private var lastInterstitialShownElapsedMs = 0L
    private var interstitialsShownThisSession = 0
    private var tabSwitchCounter = 0
    private var isShowingFullScreenAd = false

    fun initialize(onReady: () -> Unit = {}) {
        if (initialized || isDestroyed) {
            if (initialized && !isDestroyed) onReady()
            return
        }
        initialized = true

        try {
            MobileAds.initialize(activity) {
                if (isDestroyed) return@initialize
                try {
                    activity.runOnUiThread {
                        if (isDestroyed) return@runOnUiThread
                        preloadInterstitial()
                        preloadRewarded()
                        preloadRewardedInterstitial()
                        onReady()
                    }
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
            initialized = false
        }
    }

    private fun isValidAdUnitId(raw: String): Boolean {
        val id = raw.trim()
        return id.isNotBlank() &&
            id.startsWith("ca-app-pub-") &&
            id.contains("/") &&
            !id.contains("YOUR_REAL_") &&
            id != "YOUR_REAL_BANNER_AD_UNIT_ID"
    }

    private fun retryDelayMs(step: Int): Long {
        val seconds = (5 shl step.coerceIn(0, 4)).coerceAtMost(60)
        return seconds * 1_000L
    }

    // region Preloading with exponential backoff

    private fun preloadInterstitial() {
        val unitId = try { BuildConfig.INTERSTITIAL_AD_UNIT_ID.trim() } catch (_: Throwable) { return }
        if (!isValidAdUnitId(unitId) || loadingInterstitial || interstitialAd != null || isDestroyed) return
        loadingInterstitial = true

        try {
            InterstitialAd.load(
                activity,
                unitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        loadingInterstitial = false
                        interstitialRetryStep = 0
                        if (isDestroyed) return
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingInterstitial = false
                        interstitialAd = null
                        if (isDestroyed) return
                        val delay = retryDelayMs(interstitialRetryStep++)
                        handler.postDelayed({ preloadInterstitial() }, delay)
                    }
                }
            )
        } catch (_: Throwable) {
            loadingInterstitial = false
            interstitialAd = null
        }
    }

    private fun preloadRewarded() {
        val unitId = try { BuildConfig.REWARDED_AD_UNIT_ID.trim() } catch (_: Throwable) { return }
        if (!isValidAdUnitId(unitId) || loadingRewarded || rewardedAd != null || isDestroyed) return
        loadingRewarded = true

        try {
            RewardedAd.load(
                activity,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        loadingRewarded = false
                        rewardedRetryStep = 0
                        if (isDestroyed) return
                        rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingRewarded = false
                        rewardedAd = null
                        if (isDestroyed) return
                        val delay = retryDelayMs(rewardedRetryStep++)
                        handler.postDelayed({ preloadRewarded() }, delay)
                    }
                }
            )
        } catch (_: Throwable) {
            loadingRewarded = false
            rewardedAd = null
        }
    }

    private fun preloadRewardedInterstitial() {
        val unitId = try { BuildConfig.REWARDED_INTERSTITIAL_AD_UNIT_ID.trim() } catch (_: Throwable) { return }
        if (!isValidAdUnitId(unitId) || loadingRewardedInterstitial || rewardedInterstitialAd != null || isDestroyed) return
        loadingRewardedInterstitial = true

        try {
            RewardedInterstitialAd.load(
                activity,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        loadingRewardedInterstitial = false
                        rewardedInterstitialRetryStep = 0
                        if (isDestroyed) return
                        rewardedInterstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingRewardedInterstitial = false
                        rewardedInterstitialAd = null
                        if (isDestroyed) return
                        val delay = retryDelayMs(rewardedInterstitialRetryStep++)
                        handler.postDelayed({ preloadRewardedInterstitial() }, delay)
                    }
                }
            )
        } catch (_: Throwable) {
            loadingRewardedInterstitial = false
            rewardedInterstitialAd = null
        }
    }

    // endregion

    // region Interstitials (strictly gated natural break points)

    /**
     * Tracks intentional bottom-dock tab switches; shows an interstitial only on every 5th switch
     * if all anti-irritation caps and preloaded state pass.
     */
    fun onTabSwitched(isTimerRunning: Boolean, isFullscreen: Boolean): Boolean {
        if (isTimerRunning || isFullscreen) return false
        tabSwitchCounter++
        if (tabSwitchCounter % TAB_SWITCH_INTERVAL != 0) return false
        return maybeShowBreakInterstitial(isTimerRunning = false, isFullscreen = false)
    }

    /**
     * Shows a preloaded interstitial at natural break points (session complete dismissal,
     * after saving a Report Card PNG, or every 5th tab switch).
     * Never blocks waiting for a load.
     */
    fun maybeShowBreakInterstitial(isTimerRunning: Boolean, isFullscreen: Boolean): Boolean {
        if (isDestroyed || isShowingFullScreenAd || isTimerRunning || isFullscreen) return false
        val ad = interstitialAd ?: run {
            preloadInterstitial()
            return false
        }
        val nowMs = SystemClock.elapsedRealtime()
        if (nowMs - launchElapsedMs < LAUNCH_GRACE_MS) return false
        if (interstitialsShownThisSession >= MAX_INTERSTITIALS_PER_SESSION) return false
        if (lastInterstitialShownElapsedMs > 0L &&
            nowMs - lastInterstitialShownElapsedMs < INTERSTITIAL_COOLDOWN_MS
        ) {
            return false
        }

        interstitialAd = null
        isShowingFullScreenAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                lastInterstitialShownElapsedMs = SystemClock.elapsedRealtime()
                interstitialsShownThisSession++
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                preloadInterstitial()
            }
        }
        return try {
            ad.show(activity)
            true
        } catch (_: Throwable) {
            isShowingFullScreenAd = false
            false
        }
    }

    // endregion

    // region Opt-in Rewarded & Rewarded Interstitial ads

    /**
     * Shows a Rewarded ad (falling back to Rewarded Interstitial if preloaded) for XP Shop / Streak Freeze.
     * Fires [onEarned] strictly inside OnUserEarnedRewardListener.
     */
    fun showRewardedAd(
        onEarned: () -> Unit,
        onNotReady: () -> Unit,
        onNotCompleted: () -> Unit
    ) {
        if (isDestroyed || isShowingFullScreenAd) {
            onNotReady()
            return
        }
        val rAd = rewardedAd
        if (rAd != null) {
            showCachedRewarded(rAd, onEarned, onNotCompleted)
            return
        }
        val riAd = rewardedInterstitialAd
        if (riAd != null) {
            showCachedRewardedInterstitial(riAd, onEarned, onNotCompleted)
            return
        }
        preloadRewarded()
        preloadRewardedInterstitial()
        onNotReady()
    }

    /**
     * Prefers Rewarded Interstitial for "Claim 2× Session XP", falling back to Rewarded if preloaded.
     * Fires [onEarned] strictly inside OnUserEarnedRewardListener.
     */
    fun showDoubleSessionXpAd(
        onEarned: () -> Unit,
        onNotReady: () -> Unit,
        onNotCompleted: () -> Unit
    ) {
        if (isDestroyed || isShowingFullScreenAd) {
            onNotReady()
            return
        }
        val riAd = rewardedInterstitialAd
        if (riAd != null) {
            showCachedRewardedInterstitial(riAd, onEarned, onNotCompleted)
            return
        }
        val rAd = rewardedAd
        if (rAd != null) {
            showCachedRewarded(rAd, onEarned, onNotCompleted)
            return
        }
        preloadRewardedInterstitial()
        preloadRewarded()
        onNotReady()
    }

    private fun showCachedRewarded(
        ad: RewardedAd,
        onEarned: () -> Unit,
        onNotCompleted: () -> Unit
    ) {
        var earned = false
        rewardedAd = null
        isShowingFullScreenAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                preloadRewarded()
                if (!earned) onNotCompleted()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                preloadRewarded()
                onNotCompleted()
            }
        }
        try {
            ad.show(activity) {
                earned = true
                onEarned()
            }
        } catch (_: Throwable) {
            isShowingFullScreenAd = false
            onNotCompleted()
        }
    }

    private fun showCachedRewardedInterstitial(
        ad: RewardedInterstitialAd,
        onEarned: () -> Unit,
        onNotCompleted: () -> Unit
    ) {
        var earned = false
        rewardedInterstitialAd = null
        isShowingFullScreenAd = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                preloadRewardedInterstitial()
                if (!earned) onNotCompleted()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                preloadRewardedInterstitial()
                onNotCompleted()
            }
        }
        try {
            ad.show(activity) {
                earned = true
                onEarned()
            }
        } catch (_: Throwable) {
            isShowingFullScreenAd = false
            onNotCompleted()
        }
    }

    // endregion

    fun onDestroy() {
        isDestroyed = true
        handler.removeCallbacksAndMessages(null)
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
    }

    companion object {
        const val LAUNCH_GRACE_MS = 90_000L
        const val INTERSTITIAL_COOLDOWN_MS = 180_000L
        const val MAX_INTERSTITIALS_PER_SESSION = 6
        const val TAB_SWITCH_INTERVAL = 5

        const val REWARD_XP_AMOUNT = 50
        const val MAX_XP_ADS_PER_DAY = 5
    }
}

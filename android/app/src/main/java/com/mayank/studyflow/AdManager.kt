package com.mayank.studyflow

import android.app.Activity
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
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
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Policy-safe AdMob manager for StudyFlow:
 * - Preloads Interstitial, Rewarded, and Rewarded Interstitial ads right after MobileAds.initialize().
 * - Automatically reloads after dismissal or failure using safe exponential retry backoff.
 * - Gracefully no-ops any ad format whose unit ID is empty or invalid (zero hardcoded test IDs).
 * - Enforces balanced anti-irritation caps for interstitials:
 *     - 45s cold-launch grace period
 *     - 2-minute (120s) minimum cooldown between interstitials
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

    // Cached ads + load timestamps (AdMob rewarded ads expire after ~60m)
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var interstitialLoadedAtMs = 0L
    private var rewardedLoadedAtMs = 0L
    private var rewardedInterstitialLoadedAtMs = 0L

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
    private var showingAdStartedElapsedMs = 0L

    private fun isAdFresh(loadedAtMs: Long): Boolean {
        if (loadedAtMs <= 0L) return false
        return (SystemClock.elapsedRealtime() - loadedAtMs) < AD_EXPIRY_MS
    }

    private fun checkStuckFullScreenFlag() {
        if (isShowingFullScreenAd &&
            showingAdStartedElapsedMs > 0L &&
            (SystemClock.elapsedRealtime() - showingAdStartedElapsedMs) > MAX_FULLSCREEN_AD_LOCK_MS
        ) {
            isShowingFullScreenAd = false
            showingAdStartedElapsedMs = 0L
        }
    }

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
        } catch (t: Throwable) {
            if (BuildConfig.DEBUG) Log.w(TAG, "MobileAds.initialize failed: ${t.message}")
            initialized = false
        }
    }

    /**
     * Safely nudges preloading on resume if initialization already succeeded and an ad is missing.
     */
    fun ensurePreloaded() {
        if (!initialized || isDestroyed) return
        if (interstitialAd != null && !isAdFresh(interstitialLoadedAtMs)) {
            interstitialAd = null
            interstitialLoadedAtMs = 0L
        }
        if (interstitialAd == null && !loadingInterstitial) {
            interstitialRetryStep = 0
            preloadInterstitial()
        }
        if (rewardedAd != null && !isAdFresh(rewardedLoadedAtMs)) {
            rewardedAd = null
            rewardedLoadedAtMs = 0L
        }
        if (rewardedAd == null && !loadingRewarded) {
            rewardedRetryStep = 0
            preloadRewarded()
        }
        if (rewardedInterstitialAd != null && !isAdFresh(rewardedInterstitialLoadedAtMs)) {
            rewardedInterstitialAd = null
            rewardedInterstitialLoadedAtMs = 0L
        }
        if (rewardedInterstitialAd == null && !loadingRewardedInterstitial) {
            rewardedInterstitialRetryStep = 0
            preloadRewardedInterstitial()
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
        if (!isValidAdUnitId(unitId)) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Interstitial skipped: invalid/empty unit ID")
            return
        }
        if (loadingInterstitial || interstitialAd != null || isDestroyed) return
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
                        interstitialLoadedAtMs = SystemClock.elapsedRealtime()
                        if (BuildConfig.DEBUG) Log.d(TAG, "Interstitial loaded successfully")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingInterstitial = false
                        interstitialAd = null
                        interstitialLoadedAtMs = 0L
                        if (BuildConfig.DEBUG) {
                            Log.w(TAG, "Interstitial failed to load (code=${error.code}): ${error.message}")
                        }
                        if (isDestroyed) return
                        val delay = retryDelayMs(interstitialRetryStep++)
                        handler.postDelayed({ preloadInterstitial() }, delay)
                    }
                }
            )
        } catch (t: Throwable) {
            loadingInterstitial = false
            interstitialAd = null
            interstitialLoadedAtMs = 0L
            if (BuildConfig.DEBUG) Log.w(TAG, "Interstitial load threw: ${t.message}")
            if (!isDestroyed) {
                val delay = retryDelayMs(interstitialRetryStep++)
                handler.postDelayed({ preloadInterstitial() }, delay)
            }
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
                        rewardedLoadedAtMs = SystemClock.elapsedRealtime()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingRewarded = false
                        rewardedAd = null
                        rewardedLoadedAtMs = 0L
                        if (isDestroyed) return
                        val delay = retryDelayMs(rewardedRetryStep++)
                        handler.postDelayed({ preloadRewarded() }, delay)
                    }
                }
            )
        } catch (t: Throwable) {
            loadingRewarded = false
            rewardedAd = null
            rewardedLoadedAtMs = 0L
            if (BuildConfig.DEBUG) Log.w(TAG, "Rewarded load threw: ${t.message}")
            if (!isDestroyed) {
                val delay = retryDelayMs(rewardedRetryStep++)
                handler.postDelayed({ preloadRewarded() }, delay)
            }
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
                        rewardedInterstitialLoadedAtMs = SystemClock.elapsedRealtime()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingRewardedInterstitial = false
                        rewardedInterstitialAd = null
                        rewardedInterstitialLoadedAtMs = 0L
                        if (isDestroyed) return
                        val delay = retryDelayMs(rewardedInterstitialRetryStep++)
                        handler.postDelayed({ preloadRewardedInterstitial() }, delay)
                    }
                }
            )
        } catch (t: Throwable) {
            loadingRewardedInterstitial = false
            rewardedInterstitialAd = null
            rewardedInterstitialLoadedAtMs = 0L
            if (BuildConfig.DEBUG) Log.w(TAG, "Rewarded interstitial load threw: ${t.message}")
            if (!isDestroyed) {
                val delay = retryDelayMs(rewardedInterstitialRetryStep++)
                handler.postDelayed({ preloadRewardedInterstitial() }, delay)
            }
        }
    }

    // endregion

    // region Interstitials (strictly gated natural break points)

    /**
     * Tracks intentional bottom-dock tab switches; shows an interstitial once at least
     * [TAB_SWITCH_INTERVAL] switches occur and all anti-irritation caps and preload state pass.
     * Resets the counter only after an interstitial is actually shown so cooldown/grace periods
     * do not silently skip the trigger forever.
     */
    fun onTabSwitched(
        isTimerRunning: Boolean,
        isFullscreen: Boolean,
        @Suppress("UNUSED_PARAMETER") completedSessionsCount: Int = 0
    ): Boolean {
        if (isTimerRunning || isFullscreen) return false
        tabSwitchCounter++
        if (tabSwitchCounter < TAB_SWITCH_INTERVAL) return false
        val shown = maybeShowBreakInterstitial(
            isTimerRunning = false,
            isFullscreen = false,
            completedSessionsCount = completedSessionsCount
        )
        if (shown) {
            tabSwitchCounter = 0
        }
        return shown
    }

    /**
     * Shows a preloaded interstitial at natural break points (session complete dismissal,
     * after saving a Report Card PNG, or every 4th tab switch).
     * Never blocks waiting for a load.
     */
    fun maybeShowBreakInterstitial(
        isTimerRunning: Boolean,
        isFullscreen: Boolean,
        @Suppress("UNUSED_PARAMETER") completedSessionsCount: Int = 0
    ): Boolean {
        checkStuckFullScreenFlag()
        if (isDestroyed || isShowingFullScreenAd || isTimerRunning || isFullscreen) return false
        if (interstitialAd != null && !isAdFresh(interstitialLoadedAtMs)) {
            interstitialAd = null
            interstitialLoadedAtMs = 0L
        }
        val ad = interstitialAd ?: run {
            if (BuildConfig.DEBUG) Log.d(TAG, "Interstitial not ready yet; triggering preload")
            preloadInterstitial()
            return false
        }
        val nowMs = SystemClock.elapsedRealtime()
        val launchGraceMs = if (BuildConfig.DEBUG) DEBUG_LAUNCH_GRACE_MS else LAUNCH_GRACE_MS
        if (nowMs - launchElapsedMs < launchGraceMs) {
            if (BuildConfig.DEBUG) Log.d(TAG, "Interstitial gated by launch grace")
            return false
        }
        if (interstitialsShownThisSession >= MAX_INTERSTITIALS_PER_SESSION) {
            if (BuildConfig.DEBUG) Log.d(TAG, "Interstitial gated by session cap")
            return false
        }
        if (lastInterstitialShownElapsedMs > 0L &&
            nowMs - lastInterstitialShownElapsedMs < INTERSTITIAL_COOLDOWN_MS
        ) {
            if (BuildConfig.DEBUG) Log.d(TAG, "Interstitial gated by cooldown")
            return false
        }

        interstitialAd = null
        interstitialLoadedAtMs = 0L
        isShowingFullScreenAd = true
        showingAdStartedElapsedMs = nowMs
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                lastInterstitialShownElapsedMs = SystemClock.elapsedRealtime()
                interstitialsShownThisSession++
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                showingAdStartedElapsedMs = 0L
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Interstitial failed to show (code=${adError.code}): ${adError.message}")
                }
                isShowingFullScreenAd = false
                showingAdStartedElapsedMs = 0L
                preloadInterstitial()
            }
        }
        return try {
            ad.show(activity)
            true
        } catch (t: Throwable) {
            if (BuildConfig.DEBUG) Log.w(TAG, "Interstitial show threw: ${t.message}")
            isShowingFullScreenAd = false
            showingAdStartedElapsedMs = 0L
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
        checkStuckFullScreenFlag()
        if (isDestroyed || isShowingFullScreenAd) {
            handler.post { onNotReady() }
            return
        }
        if (rewardedAd != null && !isAdFresh(rewardedLoadedAtMs)) {
            rewardedAd = null
            rewardedLoadedAtMs = 0L
        }
        if (rewardedInterstitialAd != null && !isAdFresh(rewardedInterstitialLoadedAtMs)) {
            rewardedInterstitialAd = null
            rewardedInterstitialLoadedAtMs = 0L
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
        handler.post { onNotReady() }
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
        checkStuckFullScreenFlag()
        if (isDestroyed || isShowingFullScreenAd) {
            handler.post { onNotReady() }
            return
        }
        if (rewardedInterstitialAd != null && !isAdFresh(rewardedInterstitialLoadedAtMs)) {
            rewardedInterstitialAd = null
            rewardedInterstitialLoadedAtMs = 0L
        }
        if (rewardedAd != null && !isAdFresh(rewardedLoadedAtMs)) {
            rewardedAd = null
            rewardedLoadedAtMs = 0L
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
        handler.post { onNotReady() }
    }

    private fun showCachedRewarded(
        ad: RewardedAd,
        onEarned: () -> Unit,
        onNotCompleted: () -> Unit
    ) {
        val pendingRewardEarned = AtomicBoolean(false)
        val rewardDelivered = AtomicBoolean(false)
        val dismissed = AtomicBoolean(false)
        val notCompletedPosted = AtomicBoolean(false)
        var pendingNotCompleted: Runnable? = null

        fun deliverEarned() {
            if (!rewardDelivered.compareAndSet(false, true)) return
            pendingNotCompleted?.let { handler.removeCallbacks(it) }
            pendingNotCompleted = null
            if (!isDestroyed) {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    onEarned()
                } else {
                    runCatching { activity.runOnUiThread { if (!isDestroyed) onEarned() } }
                        .onFailure { handler.post { if (!isDestroyed) onEarned() } }
                }
            }
        }

        fun scheduleNotCompletedIfUnrewarded(immediate: Boolean) {
            if (pendingRewardEarned.get() || rewardDelivered.get() || !notCompletedPosted.compareAndSet(false, true)) return
            if (immediate) {
                handler.post {
                    if (!pendingRewardEarned.get() && !rewardDelivered.get() && !isDestroyed) {
                        onNotCompleted()
                    }
                }
                return
            }
            val runnable = Runnable {
                pendingNotCompleted = null
                if (!pendingRewardEarned.get() && !rewardDelivered.get() && !isDestroyed) {
                    onNotCompleted()
                }
            }
            pendingNotCompleted = runnable
            handler.postDelayed(runnable, REWARD_DISMISS_GRACE_MS)
        }

        rewardedAd = null
        rewardedLoadedAtMs = 0L
        isShowingFullScreenAd = true
        showingAdStartedElapsedMs = SystemClock.elapsedRealtime()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                showingAdStartedElapsedMs = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                showingAdStartedElapsedMs = 0L
                dismissed.set(true)
                preloadRewarded()
                if (pendingRewardEarned.compareAndSet(true, false)) {
                    deliverEarned()
                } else {
                    scheduleNotCompletedIfUnrewarded(immediate = false)
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                showingAdStartedElapsedMs = 0L
                preloadRewarded()
                scheduleNotCompletedIfUnrewarded(immediate = true)
            }
        }
        try {
            ad.show(activity) {
                pendingRewardEarned.set(true)
                deliverEarned()
            }
        } catch (_: Throwable) {
            isShowingFullScreenAd = false
            showingAdStartedElapsedMs = 0L
            preloadRewarded()
            scheduleNotCompletedIfUnrewarded(immediate = true)
        }
    }

    private fun showCachedRewardedInterstitial(
        ad: RewardedInterstitialAd,
        onEarned: () -> Unit,
        onNotCompleted: () -> Unit
    ) {
        val pendingRewardEarned = AtomicBoolean(false)
        val rewardDelivered = AtomicBoolean(false)
        val dismissed = AtomicBoolean(false)
        val notCompletedPosted = AtomicBoolean(false)
        var pendingNotCompleted: Runnable? = null

        fun deliverEarned() {
            if (!rewardDelivered.compareAndSet(false, true)) return
            pendingNotCompleted?.let { handler.removeCallbacks(it) }
            pendingNotCompleted = null
            if (!isDestroyed) {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    onEarned()
                } else {
                    runCatching { activity.runOnUiThread { if (!isDestroyed) onEarned() } }
                        .onFailure { handler.post { if (!isDestroyed) onEarned() } }
                }
            }
        }

        fun scheduleNotCompletedIfUnrewarded(immediate: Boolean) {
            if (pendingRewardEarned.get() || rewardDelivered.get() || !notCompletedPosted.compareAndSet(false, true)) return
            if (immediate) {
                handler.post {
                    if (!pendingRewardEarned.get() && !rewardDelivered.get() && !isDestroyed) {
                        onNotCompleted()
                    }
                }
                return
            }
            val runnable = Runnable {
                pendingNotCompleted = null
                if (!pendingRewardEarned.get() && !rewardDelivered.get() && !isDestroyed) {
                    onNotCompleted()
                }
            }
            pendingNotCompleted = runnable
            handler.postDelayed(runnable, REWARD_DISMISS_GRACE_MS)
        }

        rewardedInterstitialAd = null
        rewardedInterstitialLoadedAtMs = 0L
        isShowingFullScreenAd = true
        showingAdStartedElapsedMs = SystemClock.elapsedRealtime()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                showingAdStartedElapsedMs = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                showingAdStartedElapsedMs = 0L
                dismissed.set(true)
                preloadRewardedInterstitial()
                if (pendingRewardEarned.compareAndSet(true, false)) {
                    deliverEarned()
                } else {
                    scheduleNotCompletedIfUnrewarded(immediate = false)
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                showingAdStartedElapsedMs = 0L
                preloadRewardedInterstitial()
                scheduleNotCompletedIfUnrewarded(immediate = true)
            }
        }
        try {
            ad.show(activity) {
                pendingRewardEarned.set(true)
                deliverEarned()
            }
        } catch (_: Throwable) {
            isShowingFullScreenAd = false
            showingAdStartedElapsedMs = 0L
            preloadRewardedInterstitial()
            scheduleNotCompletedIfUnrewarded(immediate = true)
        }
    }

    // endregion

    fun onDestroy() {
        isDestroyed = true
        isShowingFullScreenAd = false
        showingAdStartedElapsedMs = 0L
        handler.removeCallbacksAndMessages(null)
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
    }

    companion object {
        private const val TAG = "StudyFlowAdManager"
        const val LAUNCH_GRACE_MS = 45_000L
        private const val DEBUG_LAUNCH_GRACE_MS = 10_000L
        const val INTERSTITIAL_COOLDOWN_MS = 120_000L
        const val MAX_INTERSTITIALS_PER_SESSION = 6
        const val TAB_SWITCH_INTERVAL = 4

        const val REWARD_XP_AMOUNT = 30
        const val MAX_XP_ADS_PER_WINDOW = 3
        const val XP_AD_WINDOW_MS = 24L * 60L * 60L * 1_000L
        // Alias retained for callers
        const val MAX_XP_ADS_PER_DAY = MAX_XP_ADS_PER_WINDOW

        private const val REWARD_DISMISS_GRACE_MS = 2_500L
        private const val AD_EXPIRY_MS = 50L * 60L * 1_000L
        private const val MAX_FULLSCREEN_AD_LOCK_MS = 2L * 60L * 1_000L
    }
}

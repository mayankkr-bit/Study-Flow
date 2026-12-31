package com.mayank.studyflow

import android.app.Activity
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlin.math.roundToInt

/**
 * Manages AdMob SDK initialization, rewarded ads (for XP Shop),
 * and adaptive banner lifecycle inside Jetpack Compose.
 */
class AdMobController(private val activity: Activity) {

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false
    private var isDestroyed = false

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
                        preloadRewardedAd()
                        onReady()
                    }
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
            initialized = false
        }
    }

    private fun preloadRewardedAd() {
        val unitId = try { BuildConfig.REWARDED_AD_UNIT_ID.trim() } catch (_: Throwable) { return }
        if (unitId.isBlank() || !unitId.startsWith("ca-app-pub-") || isLoadingRewarded || rewardedAd != null || isDestroyed) return
        isLoadingRewarded = true

        try {
            RewardedAd.load(
                activity,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoadingRewarded = false
                        if (isDestroyed) return
                        rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingRewarded = false
                        rewardedAd = null
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingRewarded = false
            rewardedAd = null
        }
    }

    fun showRewardedAd(
        rewardKey: String,
        onEarned: (String) -> Unit,
        onFailed: (String) -> Unit
    ) {
        val currentAd = rewardedAd
        if (currentAd == null) {
            preloadRewardedAd()
            onFailed("Ad is still loading. Please try again in a moment.")
            return
        }

        var pendingRewardEarned = false
        var rewardDelivered = false
        var dismissed = false
        rewardedAd = null
        currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                dismissed = true
                preloadRewardedAd()
                if (pendingRewardEarned && !rewardDelivered) {
                    pendingRewardEarned = false
                    rewardDelivered = true
                    onEarned(rewardKey)
                } else if (!rewardDelivered) {
                    onFailed("Watch the full ad to unlock this item.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadRewardedAd()
                onFailed("Could not display ad right now. Please try again.")
            }
        }

        try {
            currentAd.show(activity) {
                pendingRewardEarned = true
                if (!rewardDelivered) {
                    pendingRewardEarned = false
                    rewardDelivered = true
                    onEarned(rewardKey)
                }
            }
        } catch (_: Throwable) {
            onFailed("Could not display ad right now. Please try again.")
        }
    }

    fun onDestroy() {
        isDestroyed = true
        rewardedAd = null
    }
}

/**
 * Anchored adaptive AdMob banner rendered strictly BELOW the floating 6-tab dock.
 * Collapses cleanly when no ad unit ID is configured, while loading, or when the keyboard opens.
 */
@Composable
fun AdMobAdaptiveBanner(
    adsInitialized: Boolean,
    modifier: Modifier = Modifier
) {
    val unitId = remember {
        try { BuildConfig.BANNER_AD_UNIT_ID.trim() } catch (_: Throwable) { "" }
    }
    val isValidUnitId = remember(unitId) {
        unitId.isNotBlank() &&
            unitId.startsWith("ca-app-pub-") &&
            unitId.contains("/") &&
            !unitId.contains("YOUR_REAL_") &&
            unitId != "YOUR_REAL_BANNER_AD_UNIT_ID"
    }
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)
    val isImeVisible = imeBottomPx > 0

    if (!adsInitialized || !isValidUnitId || isImeVisible) {
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var adLoaded by remember(unitId) { mutableStateOf(false) }
    val retryHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    var retryStep by remember(unitId) { mutableStateOf(0) }
    var destroyed by remember(unitId) { mutableStateOf(false) }

    val adView = remember(unitId) {
        try {
            val metrics = context.resources.displayMetrics
            val widthDp = (metrics.widthPixels / metrics.density).roundToInt().coerceAtLeast(320)
            val adaptiveSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
            AdView(context).apply {
                adUnitId = unitId
                setAdSize(adaptiveSize)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        retryStep = 0
                        adLoaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                        if (BuildConfig.DEBUG) {
                            android.util.Log.w(
                                "AdMobAdaptiveBanner",
                                "Banner failed to load (code=${error.code}): ${error.message}"
                            )
                        }
                        if (!destroyed && retryStep < 4) {
                            val delayMs = (10_000L shl retryStep).coerceAtMost(60_000L)
                            retryStep++
                            retryHandler.removeCallbacksAndMessages(null)
                            retryHandler.postDelayed({
                                if (!destroyed) {
                                    runCatching { loadAd(AdRequest.Builder().build()) }
                                }
                            }, delayMs)
                        }
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        } catch (_: Throwable) {
            null
        }
    } ?: return

    DisposableEffect(adView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            try {
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        adView.resume()
                        if (!adLoaded && !destroyed) {
                            retryStep = 0
                            adView.loadAd(AdRequest.Builder().build())
                        }
                    }
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    else -> Unit
                }
            } catch (_: Throwable) {
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            destroyed = true
            retryHandler.removeCallbacksAndMessages(null)
            try {
                lifecycleOwner.lifecycle.removeObserver(observer)
            } catch (_: Throwable) {
            }
            try {
                adView.destroy()
            } catch (_: Throwable) {
            }
        }
    }

    AndroidView(
        modifier = if (adLoaded) {
            modifier
                .fillMaxWidth()
                .wrapContentHeight()
        } else {
            modifier
                .fillMaxWidth()
                .height(1.dp)
        },
        factory = { ctx ->
            FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    if (adLoaded) ViewGroup.LayoutParams.WRAP_CONTENT else 1
                )
                addView(
                    adView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER_HORIZONTAL
                    )
                )
            }
        },
        update = { container ->
            val targetHeight = if (adLoaded) ViewGroup.LayoutParams.WRAP_CONTENT else 1
            val lp = container.layoutParams
            if (lp != null && lp.height != targetHeight) {
                lp.height = targetHeight
                container.layoutParams = lp
            }
        }
    )
}

package com.mayank.studyflow

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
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

class AdMobController(
    private val activity: Activity,
    private val bannerContainer: FrameLayout
) {
    private var initialized = false
    private var bannerAdView: AdView? = null
    private var bannerLoaded = false
    private var isImeVisible = false

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false
    private var isDestroyed = false

    fun initialize() {
        if (initialized || isDestroyed) return
        initialized = true
        bannerContainer.visibility = View.GONE

        MobileAds.initialize(activity) {
            if (isDestroyed) return@initialize
            activity.runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                loadAdaptiveBanner()
                preloadRewardedAd()
            }
        }
    }

    fun setImeVisible(visible: Boolean) {
        isImeVisible = visible
        updateBannerVisibility()
    }

    private fun updateBannerVisibility() {
        val shouldShow = bannerLoaded && !isImeVisible && BuildConfig.BANNER_AD_UNIT_ID.isNotBlank()
        bannerContainer.visibility = if (shouldShow) View.VISIBLE else View.GONE
    }

    private fun loadAdaptiveBanner() {
        val unitId = BuildConfig.BANNER_AD_UNIT_ID.trim()
        if (unitId.isBlank()) {
            bannerContainer.visibility = View.GONE
            return
        }

        val metrics = activity.resources.displayMetrics
        val widthDp = (metrics.widthPixels / metrics.density).roundToInt().coerceAtLeast(320)
        val adSize = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp)

        val adView = AdView(activity).apply {
            adUnitId = unitId
            setAdSize(adSize)
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    if (isDestroyed) return
                    bannerLoaded = true
                    updateBannerVisibility()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    if (isDestroyed) return
                    bannerLoaded = false
                    updateBannerVisibility()
                }
            }
        }

        bannerAdView?.destroy()
        bannerAdView = adView
        bannerContainer.removeAllViews()
        bannerContainer.addView(
            adView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL
            )
        )
        adView.loadAd(AdRequest.Builder().build())
    }

    private fun preloadRewardedAd() {
        val unitId = BuildConfig.REWARDED_AD_UNIT_ID.trim()
        if (unitId.isBlank() || isLoadingRewarded || rewardedAd != null || isDestroyed) return
        isLoadingRewarded = true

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

        var earned = false
        rewardedAd = null
        currentAd.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewardedAd()
                if (!earned) {
                    onFailed("Watch the full ad to unlock this item.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadRewardedAd()
                onFailed("Could not display ad right now. Please try again.")
            }
        }

        currentAd.show(activity) {
            earned = true
            onEarned(rewardKey)
        }
    }

    fun onResume() {
        bannerAdView?.resume()
    }

    fun onPause() {
        bannerAdView?.pause()
    }

    fun onDestroy() {
        isDestroyed = true
        rewardedAd = null
        bannerAdView?.destroy()
        bannerAdView = null
        bannerContainer.removeAllViews()
    }
}

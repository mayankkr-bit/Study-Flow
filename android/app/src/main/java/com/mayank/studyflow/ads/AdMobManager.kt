package com.mayank.studyflow.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.mayank.studyflow.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean

object AdMobManager {
    private val initialized = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var rewardedAd: RewardedAd? = null
    private var loadingRewarded = false
    private var retryCount = 0

    fun initialize(context: Context) {
        if (!initialized.compareAndSet(false, true)) return
        try {
            if (BuildConfig.USE_TEST_ADS) {
                MobileAds.setRequestConfiguration(
                    RequestConfiguration.Builder()
                        .setTestDeviceIds(listOf(AdRequest.DEVICE_ID_EMULATOR))
                        .build()
                )
            }
            Thread {
                try {
                    MobileAds.initialize(context.applicationContext) {
                        mainHandler.post { preloadRewarded(context.applicationContext) }
                    }
                } catch (_: Throwable) {
                }
            }.start()
        } catch (_: Throwable) {
        }
    }

    fun preloadRewarded(context: Context) {
        if (loadingRewarded || rewardedAd != null) return
        val unitId = BuildConfig.REWARDED_AD_UNIT_ID
        if (unitId.isBlank()) return
        loadingRewarded = true
        try {
            RewardedAd.load(
                context,
                unitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        loadingRewarded = false
                        retryCount = 0
                        rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadingRewarded = false
                        rewardedAd = null
                        if (retryCount < 3) {
                            val delay = when (retryCount) {
                                0 -> 5_000L
                                1 -> 15_000L
                                else -> 45_000L
                            }
                            retryCount++
                            mainHandler.postDelayed({ preloadRewarded(context) }, delay)
                        }
                    }
                }
            )
        } catch (_: Throwable) {
            loadingRewarded = false
        }
    }

    fun showRewarded(
        activity: Activity,
        onEarned: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            retryCount = 0
            preloadRewarded(activity.applicationContext)
            onUnavailable()
            return
        }
        var earned = false
        rewardedAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                if (earned) onEarned()
                preloadRewarded(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                onUnavailable()
                preloadRewarded(activity.applicationContext)
            }
        }
        try {
            ad.show(activity) { earned = true }
        } catch (_: Throwable) {
            onUnavailable()
            preloadRewarded(activity.applicationContext)
        }
    }
}

@Composable
fun AdMobBannerBar(
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF0B0E17)
) {
    val unitId = BuildConfig.BANNER_AD_UNIT_ID
    if (unitId.isBlank()) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                AdView(ctx).apply {
                    adUnitId = unitId
                    val dm = ctx.resources.displayMetrics
                    val widthDp = (dm.widthPixels / dm.density).toInt().coerceAtLeast(320)
                    setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
                    loadAd(AdRequest.Builder().build())
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

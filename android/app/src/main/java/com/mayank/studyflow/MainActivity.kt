package com.mayank.studyflow

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var contentContainer: LinearLayout
    private lateinit var bannerContainer: FrameLayout
    private lateinit var bannerDivider: View
    private lateinit var splashOverlay: FrameLayout

    private var bannerAdView: AdView? = null
    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false
    private var isBannerLoaded = false
    private var bannerAllowed = true
    private var splashDismissed = false
    private val adsInitialized = AtomicBoolean(false)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val localEntryUrl = "https://appassets.androidplatform.net/assets/www/index.html"

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // No UI disruption if denied; in-app StudyFlow banners still work.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Seamless dark system bars matching the StudyFlow splash & Aurora Peaks theme
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(ContextCompat.getColor(this, R.color.sf_banner_bg))
        )

        setContentView(R.layout.activity_main)

        contentContainer = findViewById(R.id.content_container)
        webView = findViewById(R.id.studyflow_webview)
        bannerContainer = findViewById(R.id.ad_banner_container)
        bannerDivider = findViewById(R.id.banner_divider)
        splashOverlay = findViewById(R.id.splash_overlay)

        // Smooth exit animation on Android 12+ system splash directly into our matched overlay
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            splashViewProvider.view.animate()
                .alpha(0f)
                .setDuration(220L)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction { splashViewProvider.remove() }
                .start()
        }

        // Apply system bar + IME insets cleanly so the dock and banner never collide with gestures/keyboard
        ViewCompat.setOnApplyWindowInsetsListener(contentContainer) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            insets
        }

        configureWebView()
        setupBackNavigation()

        // Load bundled offline StudyFlow immediately (zero network wait, zero white flash)
        webView.loadUrl(localEntryUrl)

        // Guarantee splash overlay fades out smoothly even on very slow devices
        mainHandler.postDelayed({ dismissSplashOverlay() }, 1800L)

        // Initialize Google Mobile Ads off the critical first-frame render path
        mainHandler.postDelayed({ initializeAdMob() }, 350L)

        // Request POST_NOTIFICATIONS on Android 13+ after initial frame
        mainHandler.postDelayed({ requestNotificationPermissionIfNeeded() }, 1600L)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        // Hardware acceleration & zero flicker background
        webView.setBackgroundColor(ContextCompat.getColor(this, R.color.sf_app_bg))
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        webView.overScrollMode = View.OVER_SCROLL_NEVER
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            textZoom = 100
            javaScriptCanOpenWindowsAutomatically = false
        }

        val bridge = StudyFlowJsBridge(
            activity = this,
            onShowRewardedAd = { rewardKey -> showRewardedAd(rewardKey) },
            isRewardedReady = { rewardedAd != null },
            onBannerVisibilityRequest = { visible ->
                bannerAllowed = visible
                updateBannerVisibility()
            }
        )
        webView.addJavascriptInterface(bridge, "AndroidBridge")
        webView.addJavascriptInterface(bridge, "StudyFlowNative")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                return assetLoader.shouldInterceptRequest(request.url)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val url = request.url
                if (url.host == "appassets.androidplatform.net") {
                    return false
                }
                return if (url.scheme == "https" || url.scheme == "http" || url.scheme == "mailto") {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, url))
                    } catch (_: Exception) {
                        // Ignore missing browser/handler safely
                    }
                    true
                } else {
                    true
                }
            }

            override fun onPageCommitVisible(view: WebView, url: String?) {
                super.onPageCommitVisible(view, url)
                injectNativeEnvFlag()
                mainHandler.postDelayed({ dismissSplashOverlay() }, 180L)
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                injectNativeEnvFlag()
                notifyBannerHeightCss()
                dismissSplashOverlay()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                return super.onConsoleMessage(consoleMessage)
            }
        }
    }

    private fun injectNativeEnvFlag() {
        webView.evaluateJavascript(
            "document.documentElement.classList.add('sf-android-webview');" +
                "document.documentElement.style.setProperty('--sf-banner-h','0px');" +
                "window.__sfIsAndroidApp=true;",
            null
        )
    }

    private fun dismissSplashOverlay() {
        if (splashDismissed) return
        splashDismissed = true
        splashOverlay.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        splashOverlay.animate()
            .alpha(0f)
            .scaleX(1.04f)
            .scaleY(1.04f)
            .setDuration(380L)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                splashOverlay.visibility = View.GONE
                splashOverlay.setLayerType(View.LAYER_TYPE_NONE, null)
            }
            .start()
    }

    private fun initializeAdMob() {
        if (!adsInitialized.compareAndSet(false, true)) return

        if (BuildConfig.USE_TEST_ADS) {
            val testConfig = RequestConfiguration.Builder()
                .setTestDeviceIds(listOf(AdRequest.DEVICE_ID_EMULATOR))
                .build()
            MobileAds.setRequestConfiguration(testConfig)
        }

        Thread {
            MobileAds.initialize(this) {
                mainHandler.post {
                    loadAdaptiveBottomBanner()
                    preloadRewardedAd()
                }
            }
        }.start()
    }

    private fun loadAdaptiveBottomBanner() {
        val unitId = BuildConfig.BANNER_AD_UNIT_ID
        if (unitId.isBlank()) {
            isBannerLoaded = false
            updateBannerVisibility()
            return
        }

        try {
            bannerAdView?.destroy()
            val adView = AdView(this).apply {
                adUnitId = unitId
                setAdSize(computeAdaptiveBannerSize())
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isBannerLoaded = true
                        updateBannerVisibility()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isBannerLoaded = false
                        updateBannerVisibility()
                    }
                }
            }
            bannerContainer.removeAllViews()
            bannerContainer.addView(adView)
            bannerAdView = adView
            adView.loadAd(AdRequest.Builder().build())
        } catch (_: Exception) {
            isBannerLoaded = false
            updateBannerVisibility()
        }
    }

    private fun computeAdaptiveBannerSize(): AdSize {
        val widthPx = bannerContainer.width.takeIf { it > 0 } ?: run {
            val dm: DisplayMetrics = resources.displayMetrics
            dm.widthPixels
        }
        val density = resources.displayMetrics.density
        val adWidthDp = (widthPx / density).toInt().coerceAtLeast(320)
        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this, adWidthDp)
    }

    private fun updateBannerVisibility() {
        val show = bannerAllowed && isBannerLoaded
        bannerContainer.visibility = if (show) View.VISIBLE else View.GONE
        bannerDivider.visibility = if (show) View.VISIBLE else View.GONE
        notifyBannerHeightCss()
    }

    private fun notifyBannerHeightCss() {
        // Because bannerContainer sits structurally BELOW WebView in LinearLayout,
        // the bottom navigation dock already clears the banner with zero overlap.
        webView.evaluateJavascript(
            "document.documentElement.style.setProperty('--sf-banner-h','0px');",
            null
        )
    }

    private fun preloadRewardedAd() {
        if (isLoadingRewarded || rewardedAd != null) return
        val unitId = BuildConfig.REWARDED_AD_UNIT_ID
        if (unitId.isBlank()) return

        isLoadingRewarded = true
        RewardedAd.load(
            this,
            unitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoadingRewarded = false
                    rewardedAd = ad
                    dispatchRewardedEvent("loaded", "")
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    isLoadingRewarded = false
                    rewardedAd = null
                    dispatchRewardedEvent("load_failed", "")
                }
            }
        )
    }

    private fun showRewardedAd(rewardKey: String) {
        val ad = rewardedAd
        if (ad == null) {
            preloadRewardedAd()
            dispatchRewardedEvent("not_ready", rewardKey)
            return
        }

        var earned = false
        rewardedAd = null

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                dispatchRewardedEvent("shown", rewardKey)
            }

            override fun onAdDismissedFullScreenContent() {
                if (earned) {
                    dispatchRewardedEvent("earned", rewardKey)
                } else {
                    dispatchRewardedEvent("dismissed", rewardKey)
                }
                preloadRewardedAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: com.google.android.gms.ads.AdError) {
                dispatchRewardedEvent("failed", rewardKey)
                preloadRewardedAd()
            }
        }

        ad.show(this) {
            earned = true
        }
    }

    private fun dispatchRewardedEvent(status: String, rewardKey: String) {
        val quotedKey = JSONObject.quote(rewardKey)
        val quotedStatus = JSONObject.quote(status)
        webView.evaluateJavascript(
            "window.__sfOnRewardedAd && window.__sfOnRewardedAd($quotedStatus, $quotedKey);",
            null
        )
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // First let open modals/overlays inside StudyFlow close gracefully if present
                webView.evaluateJavascript(
                    "(function(){if(window.__sfHandleBack&&window.__sfHandleBack())return true;return false;})()"
                ) { handled ->
                    if (handled == "true") return@evaluateJavascript
                    if (webView.canGoBack()) {
                        webView.goBack()
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        bannerAdView?.resume()
    }

    override fun onPause() {
        bannerAdView?.pause()
        webView.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        bannerAdView?.destroy()
        bannerAdView = null
        mainHandler.removeCallbacksAndMessages(null)
        webView.destroy()
        super.onDestroy()
    }
}

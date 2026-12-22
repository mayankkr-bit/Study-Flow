package com.mayank.studyflow

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONObject

class MainActivity : ComponentActivity() {

    private lateinit var webView: WebView
    private lateinit var bannerContainer: FrameLayout
    private lateinit var adMobController: AdMobController
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var isPageReady = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notifyJs("window.__sfOnNotifPermission && window.__sfOnNotifPermission($granted);")
        }

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = filePathCallback
            filePathCallback = null
            if (callback == null) return@registerForActivityResult
            val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
            callback.onReceiveValue(uris)
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val appBg = Color.parseColor(APP_BG_HEX)
        val bannerBg = Color.parseColor(BANNER_BG_HEX)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(appBg),
            navigationBarStyle = SystemBarStyle.dark(appBg)
        )
        window.decorView.setBackgroundColor(appBg)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        // Smooth fade-out splash screen with subtle zoom (zero white flash)
        splashScreen.setOnExitAnimationListener { splashViewProvider ->
            val icon = splashViewProvider.iconView
            val root = splashViewProvider.view
            val fadeOut = ObjectAnimator.ofFloat(root, View.ALPHA, 1f, 0f)
            val scaleX = ObjectAnimator.ofFloat(icon, View.SCALE_X, 1f, 1.08f)
            val scaleY = ObjectAnimator.ofFloat(icon, View.SCALE_Y, 1f, 1.08f)
            AnimatorSet().apply {
                duration = 280L
                interpolator = DecelerateInterpolator()
                playTogether(fadeOut, scaleX, scaleY)
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        splashViewProvider.remove()
                    }
                })
                start()
            }
        }

        // Strict vertical stack: WebView fills remaining space, AdMob banner sits BELOW WebView
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(appBg)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            setBackgroundColor(appBg)
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            overScrollMode = View.OVER_SCROLL_NEVER
            isVerticalScrollBarEnabled = false
            isHorizontalScrollBarEnabled = false
            isFocusable = true
            isFocusableInTouchMode = true
        }

        bannerContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundColor(bannerBg)
            visibility = View.GONE
        }

        rootLayout.addView(webView)
        rootLayout.addView(bannerContainer)
        setContentView(rootLayout)

        adMobController = AdMobController(this, bannerContainer)

        // Apply system bar & IME insets cleanly so header, dock, and banner never overlap
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { view, windowInsets ->
            val systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val cutout = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout())
            val ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            val imeVisible = ime.bottom > systemBars.bottom
            adMobController.setImeVisible(imeVisible)

            view.setPadding(
                maxOf(systemBars.left, cutout.left),
                maxOf(systemBars.top, cutout.top),
                maxOf(systemBars.right, cutout.right),
                maxOf(systemBars.bottom, ime.bottom)
            )
            windowInsets
        }

        configureWebView()
        setupBackNavigation()

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
            isPageReady = true
            webView.post { webView.evaluateJavascript(NATIVE_BRIDGE_SHIM_JS, null) }
        } else {
            webView.loadUrl(ASSET_ENTRY_URL)
        }

        // Defer AdMob SDK init slightly so the first frame paints immediately
        rootLayout.post { adMobController.initialize() }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            @Suppress("DEPRECATION")
            databaseEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = true
            allowContentAccess = true
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false
            loadsImagesAutomatically = true
            useWideViewPort = true
            loadWithOverviewMode = true
            textZoom = 100
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            cacheMode = WebSettings.LOAD_DEFAULT
            setSupportMultipleWindows(false)
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
        }

        webView.addJavascriptInterface(
            AndroidRewardBridge { rewardKey ->
                adMobController.showRewardedAd(
                    rewardKey = rewardKey,
                    onEarned = { key ->
                        val quoted = JSONObject.quote(key)
                        notifyJs("window.__sfOnRewardEarned && window.__sfOnRewardEarned($quoted);")
                    },
                    onFailed = { message ->
                        val quoted = JSONObject.quote(message)
                        notifyJs("window.__sfOnRewardFailed && window.__sfOnRewardFailed($quoted);")
                    }
                )
            },
            "AndroidRewardBridge"
        )
        webView.addJavascriptInterface(AndroidShareBridge(this), "AndroidShareBridge")
        webView.addJavascriptInterface(AndroidBackupBridge(this), "AndroidBackupBridge")
        webView.addJavascriptInterface(
            AndroidNotifyBridge(this) { requestNativeNotificationPermission() },
            "AndroidNotifyBridge"
        )

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?,
                callback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                filePathCallback?.onReceiveValue(null)
                filePathCallback = callback
                return try {
                    val intent = fileChooserParams?.createIntent()
                        ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "application/json"
                        }
                    fileChooserLauncher.launch(intent)
                    true
                } catch (_: Exception) {
                    filePathCallback = null
                    false
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val raw = uri.toString()
                if (raw.startsWith("file:///android_asset/") || raw == "about:blank") {
                    return false
                }
                val scheme = uri.scheme?.lowercase().orEmpty()
                if (scheme == "http" || scheme == "https" || scheme == "mailto" || scheme == "tel") {
                    openExternalUri(uri)
                    return true
                }
                return true
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url?.startsWith("file:///android_asset/") == true) {
                    isPageReady = true
                    view?.evaluateJavascript(NATIVE_BRIDGE_SHIM_JS, null)
                }
            }
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!isPageReady) {
                    if (webView.canGoBack()) {
                        webView.goBack()
                        return
                    }
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    return
                }
                webView.evaluateJavascript(
                    "(function(){try{return window.__sfHandleBack ? !!window.__sfHandleBack() : false;}catch(e){return false;}})()"
                ) { result ->
                    if (result != "true") {
                        if (webView.canGoBack()) {
                            webView.goBack()
                        } else {
                            isEnabled = false
                            onBackPressedDispatcher.onBackPressed()
                        }
                    }
                }
            }
        })
    }

    private fun requestNativeNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (NotificationHelper.hasNotificationPermission(this)) {
                notifyJs("window.__sfOnNotifPermission && window.__sfOnNotifPermission(true);")
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            val enabled = NotificationHelper.hasNotificationPermission(this)
            notifyJs("window.__sfOnNotifPermission && window.__sfOnNotifPermission($enabled);")
        }
    }

    private fun openExternalUri(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    private fun notifyJs(script: String) {
        if (!::webView.isInitialized) return
        webView.post { webView.evaluateJavascript(script, null) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::webView.isInitialized) {
            webView.saveState(outState)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::webView.isInitialized) {
            webView.onResume()
            webView.resumeTimers()
        }
        if (::adMobController.isInitialized) {
            adMobController.onResume()
        }
    }

    override fun onPause() {
        if (::adMobController.isInitialized) {
            adMobController.onPause()
        }
        if (::webView.isInitialized) {
            webView.onPause()
        }
        super.onPause()
    }

    override fun onDestroy() {
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        if (::adMobController.isInitialized) {
            adMobController.onDestroy()
        }
        if (::webView.isInitialized) {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
        }
        super.onDestroy()
    }

    companion object {
        private const val ASSET_ENTRY_URL = "file:///android_asset/index.html"
        private const val APP_BG_HEX = "#060912"
        private const val BANNER_BG_HEX = "#0B0E17"

        // Minimal non-visual bridge shim connecting existing StudyFlow HTML hooks to native Android APIs
        private const val NATIVE_BRIDGE_SHIM_JS = """
(function() {
  if (window.__sfBridgeInstalled) return;
  window.__sfBridgeInstalled = true;

  // 1) Rewarded ad callbacks
  window.__sfOnRewardEarned = function(rewardKey) {
    try {
      if (typeof state !== 'undefined' && state) {
        if (!state.unlockedRewards || typeof state.unlockedRewards !== 'object') state.unlockedRewards = {};
        if (rewardKey) state.unlockedRewards[rewardKey] = true;
      }
      var btn = document.getElementById('reward-watch-btn');
      if (btn) { btn.disabled = false; btn.textContent = 'Watch Ad (3s)'; }
      var modal = document.getElementById('reward-modal');
      if (modal) { modal.classList.add('hidden'); modal.classList.remove('flex'); }
      var cb = null;
      try {
        if (typeof pendingRewardAction !== 'undefined' && pendingRewardAction) {
          if (pendingRewardAction.rewardKey && typeof state !== 'undefined' && state && state.unlockedRewards) {
            state.unlockedRewards[pendingRewardAction.rewardKey] = true;
          }
          cb = pendingRewardAction.onSuccess;
          pendingRewardAction = null;
        }
      } catch (e) {}
      if (typeof saveState === 'function') saveState(true);
      if (typeof cb === 'function') cb();
      if (typeof shopRefresh === 'function') shopRefresh();
    } catch (e) {}
  };

  window.__sfOnRewardFailed = function(msg) {
    try {
      var btn = document.getElementById('reward-watch-btn');
      if (btn) { btn.disabled = false; btn.textContent = 'Watch Ad (3s)'; }
      if (typeof xpToast === 'function') xpToast(msg || 'Ad not available right now. Please try again.');
    } catch (e) {}
  };

  // 2) Native Android Notification API bridge (so Enable Alerts / Test Alert / Reminders work natively)
  if (window.AndroidNotifyBridge) {
    var pendingPermResolvers = [];
    window.__sfOnNotifPermission = function(granted) {
      var res = granted ? 'granted' : 'denied';
      while (pendingPermResolvers.length) {
        try { pendingPermResolvers.shift()(res); } catch (e) {}
      }
      try { if (typeof updateNotifUI === 'function') updateNotifUI(); } catch (e) {}
    };

    function NativeNotification(title, opts) {
      try {
        window.AndroidNotifyBridge.showNotification(
          String(title || 'StudyFlow'),
          String((opts && opts.body) || ''),
          String((opts && opts.tag) || '')
        );
      } catch (e) {}
      this.close = function() {};
    }
    Object.defineProperty(NativeNotification, 'permission', {
      configurable: true,
      get: function() {
        try { return window.AndroidNotifyBridge.getPermissionStatus() || 'default'; } catch (e) { return 'default'; }
      }
    });
    NativeNotification.requestPermission = function(cb) {
      return new Promise(function(resolve) {
        pendingPermResolvers.push(function(res) {
          if (typeof cb === 'function') try { cb(res); } catch (e) {}
          resolve(res);
        });
        try { window.AndroidNotifyBridge.requestPermission(); } catch (e) { window.__sfOnNotifPermission(false); }
      });
    };
    window.Notification = NativeNotification;

    // Sync reminders whenever studyflow_step6_v1 changes in localStorage
    var lastRemJson = '';
    function syncRemindersNow() {
      try {
        var raw = localStorage.getItem('studyflow_step6_v1');
        if (!raw) return;
        var parsed = JSON.parse(raw);
        var arr = Array.isArray(parsed && parsed.reminders) ? parsed.reminders : [];
        var s = JSON.stringify(arr);
        if (s !== lastRemJson) {
          lastRemJson = s;
          window.AndroidNotifyBridge.syncReminders(s);
        }
      } catch (e) {}
    }
    var origSetItem = Storage.prototype.setItem;
    Storage.prototype.setItem = function(key, value) {
      origSetItem.apply(this, arguments);
      if (this === window.localStorage && key === 'studyflow_step6_v1') {
        syncRemindersNow();
      }
    };
    syncRemindersNow();
  }

  // 3) Intercept <a download href="blob:..."> exports (JSON backup & PNG fallback)
  var origAnchorClick = HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click = function() {
    var href = this.getAttribute('href') || this.href || '';
    var dl = this.getAttribute('download') || this.download || '';
    if (href.indexOf('blob:') === 0 && dl) {
      if (/\.json$/i.test(dl) && window.AndroidBackupBridge) {
        fetch(href).then(function(r) { return r.text(); }).then(function(txt) {
          window.AndroidBackupBridge.exportJson(txt, dl);
        }).catch(function() {});
        return;
      }
      if (/\.png$/i.test(dl) && window.AndroidShareBridge) {
        fetch(href).then(function(r) { return r.blob(); }).then(function(blob) {
          var fr = new FileReader();
          fr.onload = function() { window.AndroidShareBridge.saveImage(String(fr.result || ''), dl); };
          fr.readAsDataURL(blob);
        }).catch(function() {});
        return;
      }
    }
    return origAnchorClick.apply(this, arguments);
  };

  // 4) Native Clipboard fallback when navigator.clipboard.writeText fails under file:///
  if (window.AndroidBackupBridge && navigator.clipboard && navigator.clipboard.writeText) {
    var origWriteText = navigator.clipboard.writeText.bind(navigator.clipboard);
    navigator.clipboard.writeText = function(text) {
      return origWriteText(text).catch(function() {
        window.AndroidBackupBridge.copyText(String(text || ''));
      });
    };
  }

  // 5) Back-button overlay/modal/tab handler
  function isVisible(el) {
    if (!el) return false;
    if (el.classList.contains('hidden')) return false;
    var cs = window.getComputedStyle(el);
    return cs.display !== 'none' && cs.visibility !== 'hidden' && parseFloat(cs.opacity || '1') > 0.01;
  }

  function closeEl(el) {
    if (!el) return false;
    var closer = el.querySelector('#reward-cancel-btn, #rp-close, #task-picker-close-btn, #sfd-later, [data-close], [aria-label="Close"]');
    if (closer) { closer.click(); return true; }
    el.classList.remove('on', 'open', 'is-open', 'flex');
    el.classList.add('hidden');
    el.setAttribute('aria-hidden', 'true');
    return true;
  }

  window.__sfHandleBack = function() {
    var modalIds = [
      'sf-img-sheet',
      'sf-fs-sound-modal',
      'sf-select-modal',
      'px-color-modal',
      'shop-sheet',
      'fs-confirm-modal',
      'reward-modal',
      'rp-modal',
      'task-picker-modal',
      'sf-done'
    ];
    for (var i = 0; i < modalIds.length; i++) {
      var el = document.getElementById(modalIds[i]);
      if (isVisible(el)) {
        if (modalIds[i] === 'sf-img-sheet') {
          el.remove();
          return true;
        }
        return closeEl(el);
      }
    }

    var fs = document.getElementById('focus-fullscreen-overlay');
    if (fs && !fs.classList.contains('hidden') && isVisible(fs)) {
      var endBtn = document.getElementById('fs-end-btn');
      if (endBtn) { endBtn.click(); return true; }
      if (typeof closeFocusOverlay === 'function') { closeFocusOverlay(); return true; }
      return closeEl(fs);
    }

    if (typeof state !== 'undefined' && state && state.activeTab && state.activeTab !== 'timer' && typeof switchTab === 'function') {
      switchTab('timer');
      return true;
    }

    return false;
  };
})();
"""
    }
}

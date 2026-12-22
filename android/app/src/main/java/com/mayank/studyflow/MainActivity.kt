package com.mayank.studyflow

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mayank.studyflow.data.StudyFlowStateStore
import com.mayank.studyflow.ui.StudyFlowAppRoot

/**
 * Pure Kotlin + Jetpack Compose MainActivity for StudyFlow (NO WebView).
 * Preserves existing com.mayank.studyflow identity, AdMob App/Rewarded IDs,
 * Notification/Reminder alarms, and PKCS12 Play Store signing configuration.
 */
class MainActivity : ComponentActivity() {

    private lateinit var stateStore: StudyFlowStateStore
    private lateinit var adMobController: AdMobController
    private var adsReady by mutableStateOf(false)

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            stateStore.setAlertsEnabled(granted)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Immediate native system splash hand-off into our Compose video/animated SplashScreen
        val systemSplash = installSplashScreen()
        systemSplash.setKeepOnScreenCondition { false }

        super.onCreate(savedInstanceState)

        stateStore = StudyFlowStateStore(applicationContext)
        stateStore.syncNotificationPermission(NotificationHelper.hasNotificationPermission(this))
        adMobController = AdMobController(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val uiState by stateStore.uiState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            // Keep system status/navigation bar icons legible across Dark & Light mode
            DisposableEffect(uiState.isDarkTheme) {
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !uiState.isDarkTheme
                    isAppearanceLightNavigationBars = !uiState.isDarkTheme
                }
                onDispose {}
            }

            StudyFlowAppRoot(
                state = uiState,
                showSplash = showSplash,
                onSplashFinished = { showSplash = false },
                onSelectTab = { tab -> stateStore.selectTab(tab) },
                onToggleAlerts = { handleToggleAlerts() },
                onToggleTheme = { stateStore.toggleTheme() },
                onToggleBuddyCollapsed = { stateStore.toggleBuddyCollapsed() },
                onSetBuddyBubbleOpen = { open -> stateStore.setBuddyBubbleOpen(open) },
                onBuddyOffsetChange = { offsetDp, persistNow ->
                    stateStore.setBuddyVerticalOffset(offsetDp, persistNow)
                },
                bannerContent = {
                    AdMobAdaptiveBanner(adsInitialized = adsReady)
                }
            )
        }

        // Defer AdMob init slightly so first Compose frame renders immediately
        window.decorView.post {
            adMobController.initialize {
                adsReady = true
            }
        }
    }

    private fun handleToggleAlerts() {
        val currentEnabled = stateStore.uiState.value.alertsEnabled
        if (currentEnabled) {
            stateStore.setAlertsEnabled(false)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (NotificationHelper.hasNotificationPermission(this)) {
                stateStore.setAlertsEnabled(true)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            val allowed = NotificationHelper.hasNotificationPermission(this)
            stateStore.setAlertsEnabled(allowed)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::stateStore.isInitialized) {
            stateStore.refreshReminderCount()
            stateStore.syncNotificationPermission(NotificationHelper.hasNotificationPermission(this))
        }
    }

    override fun onDestroy() {
        if (::adMobController.isInitialized) {
            adMobController.onDestroy()
        }
        super.onDestroy()
    }
}

package com.mayank.studyflow

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.mayank.studyflow.data.BlockerStore
import com.mayank.studyflow.data.ShortsBlockMode

/**
 * Lightweight, battery-efficient Accessibility Blocker Service for StudyFlow.
 * - Strictly detects user-selected distracting apps (during Focus or after Daily Limit)
 *   and short-video feeds (YouTube Shorts, Instagram Reels, Facebook Reels, Snapchat Spotlight).
 * - NEVER reads, collects, logs, or transmits personal text, passwords, or screen content.
 */
class StudyFlowBlockerService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastContentCheckMs = 0L
    private var lastQuotaContentCheckMs = 0L
    private var lastBlockTriggerMs = 0L
    private var lastShortsBackMs = 0L
    private var lastUsageRefreshMs = 0L
    private var cachedUsageMinutes: Map<String, Int> = emptyMap()
    private var currentForegroundPkg: String? = null
    private var quotaExpiryRunnable: Runnable? = null
    private var scheduledExpiryPkg: String? = null
    private var scheduledExpiryAtMs: Long = 0L
    private var foregroundRecheckRunnable: Runnable? = null
    private var foregroundRecheckPkg: String? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        if (pkg.isBlank()) return

        val now = System.currentTimeMillis()
        val isWindowStateChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED

        if (isWindowStateChange) {
            // Returning home or to StudyFlow cancels foreground quota/limit timers so we never interrupt outside the app
            if (pkg == packageName || pkg.contains("launcher", ignoreCase = true)) {
                currentForegroundPkg = pkg
                cancelQuotaExpiryCheck()
                cancelForegroundRecheck()
                return
            }
        }
        if (shouldIgnorePackage(pkg)) return
        if (isWindowStateChange) {
            currentForegroundPkg = pkg
        }

        val settings = BlockerStore.load(this)
        val (focusRunning, remainingMin) = BlockerStore.getFocusTimerStatus(this)
        val scheduleActive = BlockerStore.isAnyScheduleActiveNow(settings)
        val blockingActiveNow = focusRunning || scheduleActive
        val hasDailyLimits = settings.dailyLimitsMinutes.values.any { it > 0 }
        val shortsAlwaysActive = settings.anyShortsEnabled && settings.shortsBlockMode == ShortsBlockMode.ALWAYS
        if (!blockingActiveNow && !hasDailyLimits && !shortsAlwaysActive) return

        val isStrictActive = BlockerStore.isStrictFocusActive(this) || settings.strictLockLimits

        // Respect temporary 2-minute break ONLY when Strict Mode is off, and re-check once the break ends
        if (!isStrictActive && BlockerStore.isTempBreakActive(this, pkg)) {
            if (settings.dailyLimitsMinutes[pkg] ?: 0 > 0) {
                scheduleForegroundRecheck(pkg, STATIC_RECHECK_INTERVAL_MS)
            }
            return
        }

        // 1. Check full-app Focus Block List (while Focus/Count-Up timer OR an Auto-Block Schedule is active)
        if (isWindowStateChange) {
            if (blockingActiveNow && settings.blockedPackages.contains(pkg)) {
                cancelQuotaExpiryCheck()
                triggerAppBlock(
                    pkg = pkg,
                    reason = BlockInterventionActivity.REASON_FOCUS_SESSION,
                    remainingMinutes = remainingMin,
                    dailyLimitMinutes = 0,
                    isStrictMode = isStrictActive,
                    nowMs = now
                )
                return
            }

            // 2. Check Daily App Timer Limits (shows quota picker when quota remains, stays undisturbed for chosen session)
            val limitMins = settings.dailyLimitsMinutes[pkg]
            if (limitMins != null && limitMins > 0) {
                handleDailyLimitCheck(
                    pkg = pkg,
                    limitMins = limitMins,
                    remainingFocusMinutes = remainingMin,
                    isStrictMode = isStrictActive,
                    nowMs = now
                )
                return
            } else if (scheduledExpiryPkg != null && scheduledExpiryPkg != pkg) {
                cancelQuotaExpiryCheck()
                cancelForegroundRecheck()
            }
        } else if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            // Lightweight safety net while staying inside a daily-limited app (throttled to every 10s)
            val limitMins = settings.dailyLimitsMinutes[pkg]
            if (limitMins != null && limitMins > 0 && now - lastQuotaContentCheckMs >= QUOTA_CONTENT_CHECK_THROTTLE_MS) {
                lastQuotaContentCheckMs = now
                currentForegroundPkg = pkg
                val quotaSession = BlockerStore.getQuotaSession(this, pkg)
                if (quotaSession == null || quotaSession.untilMs <= now) {
                    handleDailyLimitCheck(
                        pkg = pkg,
                        limitMins = limitMins,
                        remainingFocusMinutes = remainingMin,
                        isStrictMode = isStrictActive,
                        nowMs = now
                    )
                    return
                } else {
                    scheduleQuotaExpiryCheck(pkg, quotaSession.untilMs)
                }
            }
        }

        // 3. Check Reels / Shorts / Spotlight blocker (respects ALWAYS vs FOCUS_ONLY + schedules)
        val shortsAllowedNow = settings.shortsBlockMode == ShortsBlockMode.ALWAYS || blockingActiveNow
        if (!shortsAllowedNow || !settings.anyShortsEnabled) return
        if (!isShortVideoHostPackage(pkg, settings)) return

        if (now - lastContentCheckMs < CONTENT_CHECK_THROTTLE_MS) return
        lastContentCheckMs = now
        if (now - lastShortsBackMs < SHORTS_BACK_COOLDOWN_MS) return

        val root = try {
            rootInActiveWindow
        } catch (_: Throwable) {
            null
        } ?: return

        try {
            val matchedFeedLabel = detectShortVideoFeed(pkg, root, settings)
            if (matchedFeedLabel != null) {
                lastShortsBackMs = now
                BlockerStore.recordBlockEvent(this)
                runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
                mainHandler.post {
                    runCatching {
                        Toast.makeText(
                            applicationContext,
                            "$matchedFeedLabel blocked by StudyFlow",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            safeRecycleNode(root)
        }
    }

    private fun handleDailyLimitCheck(
        pkg: String,
        limitMins: Int,
        remainingFocusMinutes: Int,
        isStrictMode: Boolean,
        nowMs: Long
    ) {
        val quotaSession = BlockerStore.getQuotaSession(this, pkg)
        if (quotaSession != null && quotaSession.untilMs > nowMs) {
            // User already picked a session duration from their remaining quota: do not disturb until it ends
            cancelForegroundRecheck()
            scheduleQuotaExpiryCheck(pkg, quotaSession.untilMs)
            return
        }

        val justExpired = quotaSession != null && quotaSession.untilMs <= nowMs
        if (justExpired) {
            cancelQuotaExpiryCheck()
            BlockerStore.clearQuotaSession(this, pkg)
        }

        // Refresh usage map immediately when a session ends or cache is older than 10s
        if (justExpired || lastUsageRefreshMs == 0L || nowMs - lastUsageRefreshMs > USAGE_REFRESH_TTL_MS) {
            lastUsageRefreshMs = nowMs
            cachedUsageMinutes = BlockerStore.getTodayUsageMinutesMap(this)
        }

        val usedMins = cachedUsageMinutes[pkg] ?: 0
        val remainingQuotaMins = (limitMins - usedMins).coerceAtLeast(0)
        val exhaustedBySessionChoice = justExpired &&
            quotaSession != null &&
            quotaSession.allocatedMins >= quotaSession.remainingAtStartMins
        val isExhausted = usedMins >= limitMins || remainingQuotaMins <= 0 || exhaustedBySessionChoice

        val appLabel = BlockerStore.getAppLabel(this, pkg)
        if (isExhausted) {
            if (justExpired) {
                NotificationHelper.showNotification(
                    context = this,
                    title = "Daily limit reached",
                    body = "You've used your ${limitMins}m limit for $appLabel today.",
                    tag = "quota_limit_$pkg"
                )
            }
            triggerAppBlock(
                pkg = pkg,
                reason = BlockInterventionActivity.REASON_DAILY_LIMIT,
                remainingMinutes = remainingFocusMinutes,
                dailyLimitMinutes = limitMins,
                isStrictMode = isStrictMode,
                nowMs = nowMs,
                usedMinutesToday = maxOf(usedMins, if (exhaustedBySessionChoice) limitMins else 0),
                quotaRemainingMinutes = 0,
                quotaJustExpired = justExpired
            )
        } else {
            if (justExpired && quotaSession != null) {
                NotificationHelper.showNotification(
                    context = this,
                    title = "Session time is up",
                    body = "Your ${quotaSession.allocatedMins}m session on $appLabel ended. ${remainingQuotaMins}m left today.",
                    tag = "quota_end_$pkg"
                )
            }
            triggerAppBlock(
                pkg = pkg,
                reason = BlockInterventionActivity.REASON_QUOTA_PROMPT,
                remainingMinutes = remainingFocusMinutes,
                dailyLimitMinutes = limitMins,
                isStrictMode = isStrictMode,
                nowMs = nowMs,
                usedMinutesToday = usedMins,
                quotaRemainingMinutes = remainingQuotaMins,
                quotaJustExpired = justExpired,
                countAsBlockEvent = false
            )
            // Keep re-checking if the user stays inside the limited app without granting a quota session
            scheduleForegroundRecheck(pkg, STATIC_RECHECK_INTERVAL_MS)
        }
    }

    private fun scheduleQuotaExpiryCheck(pkg: String, untilMs: Long) {
        if (scheduledExpiryPkg == pkg && scheduledExpiryAtMs == untilMs && quotaExpiryRunnable != null) {
            return
        }
        cancelQuotaExpiryCheck()
        val delayMs = (untilMs - System.currentTimeMillis()).coerceAtLeast(250L)
        val runnable = Runnable {
            quotaExpiryRunnable = null
            scheduledExpiryPkg = null
            scheduledExpiryAtMs = 0L
            val activeRoot = try { rootInActiveWindow } catch (_: Throwable) { null }
            val activePkg = try {
                activeRoot?.packageName?.toString()?.takeIf { it.isNotBlank() }
            } finally {
                safeRecycleNode(activeRoot)
            } ?: currentForegroundPkg
            if (activePkg != pkg) return@Runnable
            val settings = BlockerStore.load(this@StudyFlowBlockerService)
            val limitMins = settings.dailyLimitsMinutes[pkg] ?: return@Runnable
            if (limitMins <= 0) return@Runnable
            val (_, remFocusMin) = BlockerStore.getFocusTimerStatus(this@StudyFlowBlockerService)
            val isStrict = BlockerStore.isStrictFocusActive(this@StudyFlowBlockerService) || settings.strictLockLimits
            handleDailyLimitCheck(
                pkg = pkg,
                limitMins = limitMins,
                remainingFocusMinutes = remFocusMin,
                isStrictMode = isStrict,
                nowMs = System.currentTimeMillis()
            )
        }
        scheduledExpiryPkg = pkg
        scheduledExpiryAtMs = untilMs
        quotaExpiryRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun scheduleForegroundRecheck(pkg: String, delayMs: Long) {
        if (foregroundRecheckPkg == pkg && foregroundRecheckRunnable != null) return
        cancelForegroundRecheck()
        val runnable = Runnable {
            foregroundRecheckRunnable = null
            foregroundRecheckPkg = null
            val activeRoot = try { rootInActiveWindow } catch (_: Throwable) { null }
            val activePkg = try {
                activeRoot?.packageName?.toString()?.takeIf { it.isNotBlank() }
            } finally {
                safeRecycleNode(activeRoot)
            } ?: currentForegroundPkg
            if (activePkg != pkg) return@Runnable
            val settings = BlockerStore.load(this@StudyFlowBlockerService)
            val limitMins = settings.dailyLimitsMinutes[pkg] ?: return@Runnable
            if (limitMins <= 0) return@Runnable
            val isStrict = BlockerStore.isStrictFocusActive(this@StudyFlowBlockerService) || settings.strictLockLimits
            if (!isStrict && BlockerStore.isTempBreakActive(this@StudyFlowBlockerService, pkg)) {
                scheduleForegroundRecheck(pkg, STATIC_RECHECK_INTERVAL_MS)
                return@Runnable
            }
            val (_, remFocusMin) = BlockerStore.getFocusTimerStatus(this@StudyFlowBlockerService)
            handleDailyLimitCheck(
                pkg = pkg,
                limitMins = limitMins,
                remainingFocusMinutes = remFocusMin,
                isStrictMode = isStrict,
                nowMs = System.currentTimeMillis()
            )
        }
        foregroundRecheckPkg = pkg
        foregroundRecheckRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelForegroundRecheck() {
        foregroundRecheckRunnable?.let { mainHandler.removeCallbacks(it) }
        foregroundRecheckRunnable = null
        foregroundRecheckPkg = null
    }

    private fun cancelQuotaExpiryCheck() {
        quotaExpiryRunnable?.let { mainHandler.removeCallbacks(it) }
        quotaExpiryRunnable = null
        scheduledExpiryPkg = null
        scheduledExpiryAtMs = 0L
    }

    override fun onInterrupt() {
        cancelQuotaExpiryCheck()
        cancelForegroundRecheck()
    }

    override fun onDestroy() {
        cancelQuotaExpiryCheck()
        cancelForegroundRecheck()
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun safeRecycleNode(node: AccessibilityNodeInfo?) {
        if (node == null) return
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            runCatching { node.recycle() }
        }
    }

    private fun shouldIgnorePackage(pkg: String): Boolean {
        return pkg == packageName ||
            pkg == "com.android.systemui" ||
            pkg == "com.android.settings" ||
            pkg == "com.google.android.packageinstaller" ||
            pkg == "com.android.packageinstaller" ||
            pkg.contains("launcher", ignoreCase = true)
    }

    private fun isShortVideoHostPackage(
        pkg: String,
        settings: com.mayank.studyflow.data.BlockerSettings
    ): Boolean {
        return (settings.blockYouTubeShorts && pkg == PKG_YOUTUBE) ||
            (settings.blockInstagramReels && pkg == PKG_INSTAGRAM) ||
            (settings.blockFacebookReels && (pkg == PKG_FACEBOOK || pkg == PKG_FACEBOOK_LITE)) ||
            (settings.blockSnapchatSpotlight && pkg == PKG_SNAPCHAT)
    }

    /**
     * Shallow, capped DFS checking only known Shorts/Reels/Spotlight view IDs and selected labels.
     * Hard-capped at 80 nodes & depth 14 for ultra-low CPU and battery footprint.
     */
    private fun detectShortVideoFeed(
        pkg: String,
        root: AccessibilityNodeInfo,
        settings: com.mayank.studyflow.data.BlockerSettings
    ): String? {
        val targetViewIds: List<String>
        val feedLabel: String
        when {
            pkg == PKG_YOUTUBE && settings.blockYouTubeShorts -> {
                targetViewIds = YOUTUBE_SHORTS_IDS
                feedLabel = "Shorts"
            }
            pkg == PKG_INSTAGRAM && settings.blockInstagramReels -> {
                targetViewIds = INSTAGRAM_REELS_IDS
                feedLabel = "Reels"
            }
            (pkg == PKG_FACEBOOK || pkg == PKG_FACEBOOK_LITE) && settings.blockFacebookReels -> {
                targetViewIds = FACEBOOK_REELS_IDS
                feedLabel = "Reels"
            }
            pkg == PKG_SNAPCHAT && settings.blockSnapchatSpotlight -> {
                targetViewIds = SNAPCHAT_SPOTLIGHT_IDS
                feedLabel = "Spotlight"
            }
            else -> return null
        }

        // Fast path: Android native findAccessibilityNodeInfosByViewId
        for (id in targetViewIds) {
            val hits = try {
                root.findAccessibilityNodeInfosByViewId(id)
            } catch (_: Throwable) {
                null
            }
            if (!hits.isNullOrEmpty()) {
                hits.forEach { hit -> safeRecycleNode(hit) }
                return feedLabel
            }
        }

        // Lightweight fallback: capped shallow scan for known feed container ID substrings
        var visited = 0
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        val ownedToRecycle = mutableListOf<AccessibilityNodeInfo>()
        stack.add(root to 0)
        try {
            while (stack.isNotEmpty() && visited < MAX_SCAN_NODES) {
                val (node, depth) = stack.removeLast()
                visited++
                val viewId = try {
                    node.viewIdResourceName?.lowercase().orEmpty()
                } catch (_: Throwable) {
                    ""
                }
                if (viewId.isNotEmpty() && targetViewIds.any { viewId.contains(it.substringAfter(":id/")) }) {
                    return feedLabel
                }
                if (depth < MAX_SCAN_DEPTH) {
                    val count = try {
                        node.childCount.coerceIn(0, 64)
                    } catch (_: Throwable) {
                        0
                    }
                    for (i in 0 until count) {
                        val child = try { node.getChild(i) } catch (_: Throwable) { null }
                        if (child != null && child !== root) {
                            ownedToRecycle.add(child)
                            stack.add(child to (depth + 1))
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            // Gracefully survive rapid OEM window teardown during traversal
        } finally {
            ownedToRecycle.forEach { child -> safeRecycleNode(child) }
        }
        return null
    }

    private fun triggerAppBlock(
        pkg: String,
        reason: String,
        remainingMinutes: Int,
        dailyLimitMinutes: Int,
        isStrictMode: Boolean,
        nowMs: Long,
        usedMinutesToday: Int = 0,
        quotaRemainingMinutes: Int = 0,
        quotaJustExpired: Boolean = false,
        countAsBlockEvent: Boolean = true
    ) {
        if (nowMs - lastBlockTriggerMs < BLOCK_TRIGGER_COOLDOWN_MS) return
        lastBlockTriggerMs = nowMs
        if (countAsBlockEvent) {
            BlockerStore.recordBlockEvent(this)
        }
        performGlobalAction(GLOBAL_ACTION_HOME)
        val appLabel = BlockerStore.getAppLabel(this, pkg)
        val (_, remSeconds) = BlockerStore.getFocusTimerRemainingSeconds(this)
        val currentSettings = BlockerStore.load(this)
        val earnedBank = BlockerStore.getEarnedMinutesBank(this)
        val blockIntent = Intent(this, BlockInterventionActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(BlockInterventionActivity.EXTRA_APP_LABEL, appLabel)
            putExtra(BlockInterventionActivity.EXTRA_BLOCKED_PACKAGE, pkg)
            putExtra(BlockInterventionActivity.EXTRA_BLOCK_REASON, reason)
            putExtra(BlockInterventionActivity.EXTRA_REMAINING_MINUTES, remainingMinutes)
            putExtra(BlockInterventionActivity.EXTRA_SECONDS_REMAINING, remSeconds)
            putExtra(BlockInterventionActivity.EXTRA_DAILY_LIMIT_MINUTES, dailyLimitMinutes)
            putExtra(BlockInterventionActivity.EXTRA_IS_STRICT_MODE, isStrictMode)
            putExtra(BlockInterventionActivity.EXTRA_CALM_FRICTION, currentSettings.calmFrictionEnabled)
            putExtra(BlockInterventionActivity.EXTRA_EARN_ECONOMY_ENABLED, currentSettings.earnScreenTimeEnabled)
            putExtra(BlockInterventionActivity.EXTRA_EARNED_MINUTES, earnedBank)
            putExtra(BlockInterventionActivity.EXTRA_USED_MINUTES_TODAY, usedMinutesToday)
            putExtra(BlockInterventionActivity.EXTRA_QUOTA_REMAINING_MINUTES, quotaRemainingMinutes)
            putExtra(BlockInterventionActivity.EXTRA_QUOTA_JUST_EXPIRED, quotaJustExpired)
        }
        mainHandler.postDelayed({
            runCatching { startActivity(blockIntent) }
        }, 140L)
    }

    companion object {
        private const val CONTENT_CHECK_THROTTLE_MS = 450L
        private const val QUOTA_CONTENT_CHECK_THROTTLE_MS = 10_000L
        private const val STATIC_RECHECK_INTERVAL_MS = 15_000L
        private const val USAGE_REFRESH_TTL_MS = 10_000L
        private const val SHORTS_BACK_COOLDOWN_MS = 1_600L
        private const val BLOCK_TRIGGER_COOLDOWN_MS = 1_200L
        private const val MAX_SCAN_NODES = 80
        private const val MAX_SCAN_DEPTH = 14

        private const val PKG_YOUTUBE = "com.google.android.youtube"
        private const val PKG_INSTAGRAM = "com.instagram.android"
        private const val PKG_FACEBOOK = "com.facebook.katana"
        private const val PKG_FACEBOOK_LITE = "com.facebook.lite"
        private const val PKG_SNAPCHAT = "com.snapchat.android"

        private val YOUTUBE_SHORTS_IDS = listOf(
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_player",
            "com.google.android.youtube:id/reel_player_page_container"
        )
        private val INSTAGRAM_REELS_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_viewer",
            "com.instagram.android:id/clips_video_container"
        )
        private val FACEBOOK_REELS_IDS = listOf(
            "com.facebook.katana:id/fb_reels_container",
            "com.facebook.katana:id/reels_viewer"
        )
        private val SNAPCHAT_SPOTLIGHT_IDS = listOf(
            "com.snapchat.android:id/spotlight_player",
            "com.snapchat.android:id/spotlight_root"
        )
    }
}

package com.mayank.studyflow.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Universal tactile haptic feedback helper honoring the user's Haptics toggle.
 * Uses crisp View.performHapticFeedback constants with a subtle 10–16ms VibrationEffect fallback
 * so interactions feel responsive across Android 7–16 devices.
 */
@Immutable
class HapticsHelper(
    private val view: View?,
    private val context: Context?,
    val enabled: Boolean,
    private val onClickSound: (() -> Unit)? = null
) {
    private var lastFeedbackMs: Long = 0L

    private fun passThrottle(): Boolean {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastFeedbackMs < 40L) return false
        lastFeedbackMs = now
        return true
    }

    /** Subtle 10ms tick for discrete taps on tabs, chips, and toggles (40ms throttle). */
    fun tick() {
        if (!passThrottle()) return
        onClickSound?.invoke()
        if (!enabled) return
        val performed = try {
            view?.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    HapticFeedbackConstants.TEXT_HANDLE_MOVE
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                },
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            ) ?: false
        } catch (_: Throwable) {
            false
        }
        if (!performed) vibrateOneShot(10L, 90)
    }

    /** Crisp 12ms button press feedback for CTAs, checkboxes, and slider steps (40ms throttle). */
    fun tap() {
        if (!passThrottle()) return
        onClickSound?.invoke()
        if (!enabled) return
        val performed = try {
            view?.performHapticFeedback(
                HapticFeedbackConstants.VIRTUAL_KEY,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            ) ?: false
        } catch (_: Throwable) {
            false
        }
        if (!performed) vibrateOneShot(12L, 120)
    }

    /** Confident 16ms confirmation for Start/Pause/End timer and XP/Badge rewards. */
    fun confirm() {
        onClickSound?.invoke()
        if (!enabled) return
        val performed = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view?.performHapticFeedback(
                    HapticFeedbackConstants.CONFIRM,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                ) ?: false
            } else {
                view?.performHapticFeedback(
                    HapticFeedbackConstants.LONG_PRESS,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
                ) ?: false
            }
        } catch (_: Throwable) {
            false
        }
        if (!performed) vibrateOneShot(16L, 160)
    }

    /** Subtle double-tick reward burst for XP claims, badge unlocks, and level-ups. */
    fun reward() {
        if (!enabled) return
        try {
            val vib = getVibrator()
            if (vib != null && vib.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 14L, 48L, 16L),
                            intArrayOf(0, 140, 0, 200),
                            -1
                        )
                    )
                    return
                }
            }
        } catch (_: Throwable) {
        }
        confirm()
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        try {
            val vib = getVibrator() ?: return
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Throwable) {
        }
    }

    private fun getVibrator(): Vibrator? = try {
        val ctx = context ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    companion object {
        val NoOp = HapticsHelper(view = null, context = null, enabled = false)
    }
}

val LocalHapticsHelper = staticCompositionLocalOf { HapticsHelper.NoOp }

@Composable
fun rememberHapticsHelper(
    enabled: Boolean,
    onClickSound: (() -> Unit)? = null
): HapticsHelper {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context, enabled, onClickSound) {
        HapticsHelper(view = view, context = context, enabled = enabled, onClickSound = onClickSound)
    }
}

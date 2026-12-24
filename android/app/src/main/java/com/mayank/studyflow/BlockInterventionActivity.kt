package com.mayank.studyflow

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.ui.components.BuddyMood
import com.mayank.studyflow.ui.components.BuddyRobotAvatar
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.StudyFlowTheme

/**
 * Clean full-screen Study Buddy intervention screen launched whenever a user opens a
 * Focus-blocked app or exceeds an app's configured Daily Timer Limit.
 */
class BlockInterventionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appLabel = intent?.getStringExtra(EXTRA_APP_LABEL).orEmpty().ifBlank { "This app" }
        val reason = intent?.getStringExtra(EXTRA_BLOCK_REASON).orEmpty()
        val remainingMinutes = intent?.getIntExtra(EXTRA_REMAINING_MINUTES, 0) ?: 0
        val dailyLimitMinutes = intent?.getIntExtra(EXTRA_DAILY_LIMIT_MINUTES, 0) ?: 0
        val isDailyLimit = reason == REASON_DAILY_LIMIT

        setContent {
            StudyFlowTheme(
                isDarkTheme = false,
                paletteId = "pearl_white_crimson",
                accentId = "crimson_rose_coral"
            ) {
                val colors = StudyFlowTheme.colors
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFFFFFF), Color(0xFFFFF5F7), Color(0xFFF8FAFC))
                            )
                        )
                        .padding(WindowInsets.safeDrawing.asPaddingValues())
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        elevated = true,
                        contentPadding = PaddingValues(26.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BuddyRobotAvatar(
                                skinId = "classic",
                                modifier = Modifier.size(104.dp),
                                level = 3,
                                mood = BuddyMood.FOCUSED
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (isDailyLimit) "Daily Limit Reached" else "Stay locked in!",
                                color = colors.textPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = if (isDailyLimit) {
                                    "$appLabel has reached your ${dailyLimitMinutes}m daily budget for today."
                                } else if (remainingMinutes > 0) {
                                    "$appLabel is blocked · ${remainingMinutes}m remaining in your focus sprint."
                                } else {
                                    "$appLabel is blocked while your focus sprint is active."
                                },
                                color = colors.textSecondary,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            GradientPillButton(
                                onClick = {
                                    val openIntent = Intent(this@BlockInterventionActivity, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                    runCatching { startActivity(openIntent) }
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Return to StudyFlow",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            TextButton(
                                onClick = {
                                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                        addCategory(Intent.CATEGORY_HOME)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    runCatching { startActivity(homeIntent) }
                                    finish()
                                }
                            ) {
                                Text(
                                    text = "Go Home",
                                    color = colors.textSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_APP_LABEL = "extra_block_app_label"
        const val EXTRA_BLOCK_REASON = "extra_block_reason"
        const val EXTRA_REMAINING_MINUTES = "extra_block_remaining_minutes"
        const val EXTRA_DAILY_LIMIT_MINUTES = "extra_block_daily_limit_minutes"

        const val REASON_FOCUS_SESSION = "focus_session"
        const val REASON_DAILY_LIMIT = "daily_limit"
    }
}

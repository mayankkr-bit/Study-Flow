package com.mayank.studyflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors

private data class GuideStep(val emoji: String, val title: String, val body: String)

private val GUIDE_STEPS = listOf(
    GuideStep(
        "⏱️",
        "Draggable Focus Dial",
        "Drag the slim ring handle to dial Focus (1–180m) or Break (1–60m). Switch to Timer Mode for count-up sessions (10m+ counts)."
    ),
    GuideStep(
        "🎧",
        "6 Ambient Sounds & 5 Chimes",
        "Tap Sound & Chime in Focus or Fullscreen mode for offline Rain, White Noise, Forest, Fireplace, and Café plus crisp end chimes that play even when locked."
    ),
    GuideStep(
        "🤖",
        "Smart Floating Study Buddy",
        "Drag your Study Buddy anywhere! Tap it for Study Next tasks, Balance Tips, Exam Alerts, and cheer chimes while its ring tracks your daily goal."
    )
)

@Composable
fun StudyBuddyGuideModal(onDismiss: () -> Unit) {
    val colors = LocalStudyFlowColors.current
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = GUIDE_STEPS[stepIndex]

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
                .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(step.emoji, fontSize = 40.sp)
            Spacer(Modifier.height(10.dp))
            Text(step.title, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(step.body, color = colors.textMuted, fontSize = 14.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GUIDE_STEPS.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .size(if (i == stepIndex) 9.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (i == stepIndex) colors.accent else colors.border)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Skip", color = colors.textMuted)
                }
                Button(
                    onClick = {
                        if (stepIndex < GUIDE_STEPS.lastIndex) stepIndex++ else onDismiss()
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text(
                        if (stepIndex < GUIDE_STEPS.lastIndex) "Next" else "Let's Focus!",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

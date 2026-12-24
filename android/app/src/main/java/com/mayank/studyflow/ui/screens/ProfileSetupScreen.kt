package com.mayank.studyflow.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.ui.components.StudyFlowLogo
import com.mayank.studyflow.ui.components.StudyFlowWordmark
import com.mayank.studyflow.ui.theme.AuroraBackdrop
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.util.Locale
import kotlinx.coroutines.delay

private enum class UsernameCheckState {
    IDLE,
    INVALID,
    CHECKING,
    AVAILABLE,
    TAKEN,
    ERROR
}

private val USERNAME_PATTERN = Regex("^[a-z0-9_]{3,18}$")

/**
 * Dedicated full-page editorial profile setup shown automatically right after Google or Email
 * sign-in whenever the user has not completed their profile yet.
 * Replaces the previous floating username popup over the home screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(
    visible: Boolean,
    initialDisplayName: String,
    initialUsername: String,
    initialGender: String,
    initialStudyTrack: String,
    initialDailyGoalHours: Int,
    wallpaperId: String,
    onCheckUsernameAvailability: suspend (String) -> Result<Boolean>,
    onCompleteSetup: (
        displayName: String,
        username: String,
        gender: String,
        studyTrack: String,
        dailyGoalHours: Int,
        onDone: (String?) -> Unit
    ) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(200, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize()
    ) {
        val colors = StudyFlowTheme.colors
        val strings = LocalAppStrings.current
        val haptics = LocalHapticsHelper.current

        var displayName by remember(visible, initialDisplayName) {
            mutableStateOf(initialDisplayName.trim().take(40))
        }
        var username by remember(visible, initialUsername) {
            mutableStateOf(initialUsername.trim().removePrefix("@").lowercase(Locale.ROOT))
        }
        var gender by remember(visible, initialGender) {
            mutableStateOf(initialGender.ifBlank { "prefer_not_to_say" })
        }
        var studyTrack by remember(visible, initialStudyTrack) {
            mutableStateOf(initialStudyTrack.ifBlank { "JEE" })
        }
        var dailyGoalHours by remember(visible, initialDailyGoalHours) {
            mutableIntStateOf(initialDailyGoalHours.coerceIn(1, 6))
        }

        var usernameState by remember { mutableStateOf(UsernameCheckState.IDLE) }
        var saving by remember { mutableStateOf(false) }
        var submitError by remember { mutableStateOf<String?>(null) }

        val cleanUsername = username.trim().removePrefix("@").lowercase(Locale.ROOT)

        // Real-time live availability check against Firestore usernames/{username} (debounced 400ms)
        LaunchedEffect(cleanUsername, visible) {
            if (!visible) return@LaunchedEffect
            if (cleanUsername.isEmpty()) {
                usernameState = UsernameCheckState.IDLE
                return@LaunchedEffect
            }
            if (!USERNAME_PATTERN.matches(cleanUsername)) {
                usernameState = UsernameCheckState.INVALID
                return@LaunchedEffect
            }
            usernameState = UsernameCheckState.CHECKING
            delay(400L)
            val result = onCheckUsernameAvailability(cleanUsername)
            usernameState = result.fold(
                onSuccess = { free ->
                    if (free) UsernameCheckState.AVAILABLE else UsernameCheckState.TAKEN
                },
                onFailure = { UsernameCheckState.ERROR }
            )
        }

        val nameValid = displayName.trim().length >= 2
        val canSubmit = nameValid && usernameState == UsernameCheckState.AVAILABLE && !saving

        val genderOptions = listOf(
            "male" to strings.profileGenderMale,
            "female" to strings.profileGenderFemale,
            "prefer_not_to_say" to strings.profileGenderPreferNot
        )
        val trackOptions = listOf("JEE", "NEET", "Boards", "College", "Self Study")
        val goalOptions = listOf(
            1 to "1h",
            2 to "2h",
            3 to "3h",
            4 to "4h+"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgPrimary)
        ) {
            AuroraBackdrop(
                modifier = Modifier.fillMaxSize(),
                wallpaperId = wallpaperId
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudyFlowLogo(size = 42.dp)
                    StudyFlowWordmark(
                        fontSize = 23.sp,
                        studyColor = colors.textPrimary,
                        flowColor = colors.accentStart
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = strings.profileSetupTitle,
                    color = colors.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.profileSetupSubtitle,
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 360.dp)
                )

                Spacer(modifier = Modifier.height(22.dp))

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    shape = RoundedCornerShape(26.dp),
                    elevated = true
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // 1. Display Name
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.profileDisplayNameLabel,
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = {
                                    displayName = it.take(40)
                                    submitError = null
                                },
                                placeholder = {
                                    Text(
                                        text = strings.profileDisplayNameHint,
                                        color = colors.textSecondary.copy(alpha = 0.7f),
                                        fontSize = 13.sp
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.accentStart,
                                    unfocusedBorderColor = colors.cardBorder,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    cursorColor = colors.accentStart,
                                    focusedContainerColor = colors.pillBg.copy(alpha = 0.55f),
                                    unfocusedContainerColor = colors.pillBg.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // 2. Unique @username with live Firestore availability status
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AlternateEmail,
                                        contentDescription = null,
                                        tint = colors.accentStart,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.profileUsernameLabel,
                                        color = colors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "3–18 chars",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            OutlinedTextField(
                                value = username,
                                onValueChange = { raw ->
                                    val filtered = raw
                                        .removePrefix("@")
                                        .lowercase(Locale.ROOT)
                                        .filter { it.isLetterOrDigit() || it == '_' }
                                        .take(18)
                                    username = filtered
                                    submitError = null
                                },
                                prefix = {
                                    Text(
                                        text = "@",
                                        color = colors.accentStart,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = "your_handle",
                                        color = colors.textSecondary.copy(alpha = 0.7f),
                                        fontSize = 13.sp
                                    )
                                },
                                trailingIcon = {
                                    when (usernameState) {
                                        UsernameCheckState.CHECKING -> CircularProgressIndicator(
                                            color = colors.accentStart,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        UsernameCheckState.AVAILABLE -> Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = strings.profileUsernameAvailable,
                                            tint = colors.success,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        UsernameCheckState.TAKEN, UsernameCheckState.INVALID, UsernameCheckState.ERROR -> Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = strings.profileUsernameTaken,
                                            tint = Color(0xFFE11D48),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        UsernameCheckState.IDLE -> Unit
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Ascii,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = when (usernameState) {
                                        UsernameCheckState.AVAILABLE -> colors.success
                                        UsernameCheckState.TAKEN, UsernameCheckState.INVALID -> Color(0xFFE11D48)
                                        else -> colors.accentStart
                                    },
                                    unfocusedBorderColor = when (usernameState) {
                                        UsernameCheckState.AVAILABLE -> colors.success.copy(alpha = 0.7f)
                                        UsernameCheckState.TAKEN, UsernameCheckState.INVALID -> Color(0xFFE11D48).copy(alpha = 0.7f)
                                        else -> colors.cardBorder
                                    },
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary,
                                    cursorColor = colors.accentStart,
                                    focusedContainerColor = colors.pillBg.copy(alpha = 0.55f),
                                    unfocusedContainerColor = colors.pillBg.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            val (statusText, statusColor) = when (usernameState) {
                                UsernameCheckState.IDLE -> strings.profileUsernameHint to colors.textSecondary
                                UsernameCheckState.INVALID -> strings.profileUsernameInvalid to Color(0xFFE11D48)
                                UsernameCheckState.CHECKING -> strings.profileUsernameChecking to colors.textSecondary
                                UsernameCheckState.AVAILABLE -> strings.profileUsernameAvailable to colors.success
                                UsernameCheckState.TAKEN -> strings.profileUsernameTaken to Color(0xFFE11D48)
                                UsernameCheckState.ERROR -> strings.profileUsernameCheckError to Color(0xFFE11D48)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (usernameState == UsernameCheckState.AVAILABLE) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(colors.success)
                                    )
                                } else if (usernameState == UsernameCheckState.TAKEN || usernameState == UsernameCheckState.INVALID) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE11D48))
                                    )
                                }
                                Text(
                                    text = statusText,
                                    color = statusColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (usernameState == UsernameCheckState.AVAILABLE || usernameState == UsernameCheckState.TAKEN) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    }
                                )
                            }
                        }

                        // 3. Gender selector pills
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.profileGenderLabel,
                                color = colors.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                genderOptions.forEach { (key, label) ->
                                    val selected = gender == key
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) colors.accentStart.copy(alpha = 0.16f) else colors.pillBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) colors.accentStart else colors.cardBorder
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                haptics.tick()
                                                gender = key
                                            }
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) colors.accentStart else colors.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Target Exam / Focus Track chips
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.profileTrackLabel,
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                trackOptions.forEach { track ->
                                    val selected = studyTrack.equals(track, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) colors.accentStart else colors.pillBg,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) colors.accentStart else colors.cardBorder
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptics.tick()
                                                studyTrack = track
                                            }
                                    ) {
                                        Text(
                                            text = track,
                                            color = if (selected) Color.White else colors.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 5. Daily Study Goal
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.profileDailyGoalLabel,
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                goalOptions.forEach { (hours, label) ->
                                    val selected = dailyGoalHours == hours
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) {
                                                    Brush.horizontalGradient(
                                                        listOf(colors.accentStart, colors.accentEnd)
                                                    )
                                                } else {
                                                    Brush.horizontalGradient(
                                                        listOf(colors.pillBg, colors.pillBg)
                                                    )
                                                }
                                            )
                                            .clickable {
                                                haptics.tick()
                                                dailyGoalHours = hours
                                            }
                                            .padding(vertical = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (!submitError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFE11D48).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFFE11D48).copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = submitError.orEmpty(),
                                    color = Color(0xFFE11D48),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        GradientPillButton(
                            onClick = {
                                if (!canSubmit) return@GradientPillButton
                                haptics.confirm()
                                saving = true
                                submitError = null
                                onCompleteSetup(
                                    displayName.trim(),
                                    cleanUsername,
                                    gender,
                                    studyTrack,
                                    dailyGoalHours
                                ) { err ->
                                    saving = false
                                    submitError = err
                                }
                            },
                            enabled = canSubmit,
                            verticalPadding = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (saving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.profileSavingBtn,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.profileCompleteBtn,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

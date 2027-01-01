package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme

/**
 * Full-screen editorial Red & White Welcome & Authentication screen shown once after the
 * 3-second splash screen (and replayable from More).
 * Supports real Google Sign-In, full Email Sign-In / Create Account / Forgot Password,
 * and a subtle "Continue as Guest" link at the bottom.
 */
@Composable
fun OnboardingGuideOverlay(
    visible: Boolean,
    isSigningIn: Boolean = false,
    authErrorMessage: String? = null,
    onContinueGoogle: (dailyHours: Int, focusTags: List<String>) -> Unit = { _, _ -> },
    onEmailSignIn: (email: String, password: String) -> Unit = { _, _ -> },
    onEmailSignUp: (name: String, email: String, password: String) -> Unit = { _, _, _ -> },
    onEmailForgotPassword: (email: String) -> Unit = {},
    onCompleteGuest: (dailyHours: Int, focusTags: List<String>) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(320, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { it / 18 },
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            ),
        exit = fadeOut(tween(240, easing = FastOutSlowInEasing)) +
            slideOutVertically(targetOffsetY = { -it / 24 }, animationSpec = tween(220))
    ) {
        val strings = LocalAppStrings.current
        val haptics = LocalHapticsHelper.current

        // Editorial Crimson & Pearl White full-screen palette (always crisp & legible)
        val ink = Color(0xFF0F172A)
        val slate = Color(0xFF475569)
        val crimson = Color(0xFFE11D48)
        val rose = Color(0xFFF43F5E)
        val coral = Color(0xFFFB7185)
        val blushBorder = Color(0xFFFFE4E6)

        var showEmailForm by remember { mutableStateOf(false) }
        var isCreateAccount by remember { mutableStateOf(false) }
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var showPassword by remember { mutableStateOf(false) }
        var localValidationError by remember { mutableStateOf<String?>(null) }

        val displayedError = localValidationError ?: authErrorMessage

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF5F7), Color(0xFFF8FAFC))
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x26F43F5E), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.08f),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.85f, size.height * 0.08f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x1EFB7185), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.88f),
                            radius = size.width * 0.70f
                        ),
                        radius = size.width * 0.70f,
                        center = Offset(size.width * 0.12f, size.height * 0.88f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(22.dp))

                // Glossy brand mark header
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, blushBorder),
                    shadowElevation = 10.dp,
                    modifier = Modifier.size(88.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        StudyFlowLogo(size = 64.dp)
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                StudyFlowWordmark(
                    fontSize = 30.sp,
                    studyColor = ink,
                    flowColor = crimson
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = strings.welcomeHeadline,
                    color = ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.welcomeSubtitle,
                    color = slate,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp)
                )

                Spacer(modifier = Modifier.height(22.dp))

                AnimatedContent(
                    targetState = showEmailForm,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically { it / 10 }) togetherWith
                            (fadeOut(tween(160)) + slideOutVertically { -it / 12 })
                    },
                    label = "welcomeAuthMode"
                ) { emailMode ->
                    if (!emailMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WelcomeHighlightRow(
                                icon = Icons.Rounded.Timer,
                                title = strings.welcomeFeat1Title,
                                subtitle = strings.welcomeFeat1Sub,
                                accent = crimson,
                                ink = ink,
                                slate = slate,
                                border = blushBorder
                            )
                            WelcomeHighlightRow(
                                icon = Icons.Rounded.AutoAwesome,
                                title = strings.welcomeFeat2Title,
                                subtitle = strings.welcomeFeat2Sub,
                                accent = rose,
                                ink = ink,
                                slate = slate,
                                border = blushBorder
                            )
                            WelcomeHighlightRow(
                                icon = Icons.Rounded.CloudDone,
                                title = strings.welcomeFeat3Title,
                                subtitle = strings.welcomeFeat3Sub,
                                accent = coral,
                                ink = ink,
                                slate = slate,
                                border = blushBorder
                            )
                        }
                    } else {
                        // Email Sign In / Create Account / Forgot Password Card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 380.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = Color(0xF5FFFFFF),
                            border = BorderStroke(1.2.dp, blushBorder),
                            shadowElevation = 6.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Segmented toggle: Sign In / Create Account
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFF1F5F9))
                                        .padding(4.dp)
                                ) {
                                    listOf(false to strings.authSignInTab, true to strings.authCreateTab).forEach { (isCreate, label) ->
                                        val selected = isCreateAccount == isCreate
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(50))
                                                .background(if (selected) Color.White else Color.Transparent)
                                                .clickable {
                                                    haptics.tick()
                                                    isCreateAccount = isCreate
                                                    localValidationError = null
                                                }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (selected) crimson else slate,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                val fieldColors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = crimson,
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedTextColor = ink,
                                    unfocusedTextColor = ink,
                                    focusedLabelColor = crimson,
                                    unfocusedLabelColor = slate,
                                    cursorColor = crimson,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color(0xFFF8FAFC)
                                )

                                if (isCreateAccount) {
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = {
                                            name = it
                                            localValidationError = null
                                        },
                                        label = { Text(strings.authNameLabel) },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = crimson) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                OutlinedTextField(
                                    value = email,
                                    onValueChange = {
                                        email = it
                                        localValidationError = null
                                    },
                                    label = { Text(strings.authEmailLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = crimson) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        localValidationError = null
                                    },
                                    label = { Text(strings.authPasswordLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = crimson) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = slate,
                                            modifier = Modifier.clickable {
                                                haptics.tick()
                                                showPassword = !showPassword
                                            }
                                        )
                                    },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (!displayedError.isNullOrBlank()) {
                                    Text(
                                        text = displayedError,
                                        color = crimson,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                if (!isCreateAccount) {
                                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                        Text(
                                            text = strings.authForgotPassword,
                                            color = crimson,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    haptics.tick()
                                                    onEmailForgotPassword(email.trim())
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                GradientPillButton(
                                    onClick = {
                                        haptics.confirm()
                                        val cleanEmail = email.trim()
                                        when {
                                            isCreateAccount && name.trim().isEmpty() ->
                                                localValidationError = "Please enter your name."
                                            cleanEmail.isEmpty() || !cleanEmail.contains("@") ->
                                                localValidationError = "Please enter a valid email address."
                                            password.length < 6 ->
                                                localValidationError = "Password must be at least 6 characters."
                                            isCreateAccount -> {
                                                localValidationError = null
                                                onEmailSignUp(name.trim(), cleanEmail, password)
                                            }
                                            else -> {
                                                localValidationError = null
                                                onEmailSignIn(cleanEmail, password)
                                            }
                                        }
                                    },
                                    enabled = !isSigningIn,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = if (isCreateAccount) strings.authCreateTab else strings.authSignInTab,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = strings.authBackOptions,
                                        color = slate,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.tick()
                                                showEmailForm = false
                                                localValidationError = null
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))
                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!showEmailForm) {
                        if (!displayedError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = crimson.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, crimson.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = displayedError,
                                    color = crimson,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Vibrant Continue with Google CTA
                        GradientPillButton(
                            onClick = {
                                haptics.confirm()
                                onContinueGoogle(2, emptyList())
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.moreSigningIn,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = strings.moreContinueGoogle,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Crisp Frosted Continue with Email button
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !isSigningIn) {
                                    haptics.tap()
                                    showEmailForm = true
                                },
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.2.dp, blushBorder),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 13.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = crimson,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.authContinueEmail,
                                    color = ink,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Subtle Continue as Guest link at the bottom
                    Text(
                        text = strings.guideContinueGuest,
                        color = slate,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !isSigningIn) {
                                haptics.tap()
                                onCompleteGuest(2, emptyList())
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    ink: Color,
    slate: Color,
    border: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xECFFFFFF),
        border = BorderStroke(1.dp, border),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = ink,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = slate,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

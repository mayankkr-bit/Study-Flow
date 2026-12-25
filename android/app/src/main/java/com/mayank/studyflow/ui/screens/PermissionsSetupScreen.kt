package com.mayank.studyflow.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ToggleOn
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mayank.studyflow.PermissionsHelper
import com.mayank.studyflow.StudyFlowPermissionStatus
import com.mayank.studyflow.ui.components.StudyFlowLogo
import com.mayank.studyflow.ui.theme.AuroraBackdrop
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme

/**
 * Full-page optional Permissions Hub shown once after onboarding/profile/tour
 * (always skippable with "Skip for Now") and accessible anytime from More -> Settings/Blocker.
 */
@Composable
fun PermissionsSetupScreen(
    visible: Boolean,
    wallpaperId: String,
    isFromSettings: Boolean = false,
    onDoneOrSkip: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
            slideInVertically(initialOffsetY = { it / 10 }),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
            slideOutVertically(targetOffsetY = { it / 12 })
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val colors = StudyFlowTheme.colors
        val strings = LocalAppStrings.current
        val haptics = LocalHapticsHelper.current

        var status by remember { mutableStateOf(PermissionsHelper.snapshot(context)) }
        var batteryUnrestricted by remember {
            mutableStateOf(PermissionsHelper.isIgnoringBatteryOptimizations(context))
        }
        var expandedCardId by remember { mutableStateOf<String?>(null) }
        var showAccessibilityDisclosure by remember { mutableStateOf(false) }

        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    status = PermissionsHelper.snapshot(context)
                    batteryUnrestricted = PermissionsHelper.isIgnoringBatteryOptimizations(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val insets = WindowInsets.safeDrawing.asPaddingValues()

        Box(modifier = Modifier.fillMaxSize()) {
            AuroraBackdrop(wallpaperId = wallpaperId)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(insets)
            ) {
                // Header row with Logo + prominent top-right "Skip for Now" / Close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StudyFlowLogo(size = 34.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${status.enabledCount}/4 ${strings.permEnabledPill}",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (isFromSettings) {
                        Surface(
                            shape = CircleShape,
                            color = colors.cardSurfaceElevated,
                            modifier = Modifier
                                .size(38.dp)
                                .border(1.dp, colors.cardBorder, CircleShape)
                                .clickable {
                                    haptics.tap()
                                    onDoneOrSkip()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.commonDone,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        TextButton(
                            onClick = {
                                haptics.tap()
                                onDoneOrSkip()
                            }
                        ) {
                            Text(
                                text = strings.permSkipForNow,
                                color = colors.accentStart,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.permHubTitle,
                        color = colors.textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 31.sp
                    )
                    Text(
                        text = strings.permHubSubtitle,
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // 1. Notifications
                    PermissionGuideCard(
                        id = "notifications",
                        icon = Icons.Rounded.NotificationsActive,
                        accentColor = Color(0xFFE11D48),
                        title = strings.permNotifTitle,
                        reason = strings.permNotifReason,
                        enabled = status.notifications,
                        expanded = expandedCardId == "notifications",
                        steps = listOf(
                            GuideStep(Icons.Rounded.OpenInNew, strings.permNotifStep1),
                            GuideStep(Icons.Rounded.ToggleOn, strings.permNotifStep2),
                            GuideStep(Icons.Rounded.VerifiedUser, strings.permNotifStep3)
                        ),
                        onToggleGuide = {
                            haptics.tap()
                            expandedCardId = if (expandedCardId == "notifications") null else "notifications"
                        },
                        onActionClick = {
                            haptics.tap()
                            PermissionsHelper.openNotificationSettings(context)
                        }
                    )

                    // 2. App Usage Access
                    PermissionGuideCard(
                        id = "usage",
                        icon = Icons.Rounded.BarChart,
                        accentColor = Color(0xFF0EA5E9),
                        title = strings.permUsageTitle,
                        reason = strings.permUsageReason,
                        enabled = status.usageAccess,
                        expanded = expandedCardId == "usage",
                        steps = listOf(
                            GuideStep(Icons.Rounded.OpenInNew, strings.permUsageStep1),
                            GuideStep(Icons.Rounded.TouchApp, strings.permUsageStep2),
                            GuideStep(Icons.Rounded.ToggleOn, strings.permUsageStep3)
                        ),
                        onToggleGuide = {
                            haptics.tap()
                            expandedCardId = if (expandedCardId == "usage") null else "usage"
                        },
                        onActionClick = {
                            haptics.tap()
                            PermissionsHelper.openUsageAccessSettings(context)
                        }
                    )

                    // 3. Display Over Other Apps
                    PermissionGuideCard(
                        id = "overlay",
                        icon = Icons.Rounded.Layers,
                        accentColor = Color(0xFF8B5CF6),
                        title = strings.permOverlayTitle,
                        reason = strings.permOverlayReason,
                        enabled = status.overlay,
                        expanded = expandedCardId == "overlay",
                        steps = listOf(
                            GuideStep(Icons.Rounded.OpenInNew, strings.permOverlayStep1),
                            GuideStep(Icons.Rounded.TouchApp, strings.permOverlayStep2),
                            GuideStep(Icons.Rounded.ToggleOn, strings.permOverlayStep3)
                        ),
                        onToggleGuide = {
                            haptics.tap()
                            expandedCardId = if (expandedCardId == "overlay") null else "overlay"
                        },
                        onActionClick = {
                            haptics.tap()
                            PermissionsHelper.openOverlaySettings(context)
                        }
                    )

                    // 4. Focus Blocker Service (Accessibility — MANDATORY Prominent Disclosure first!)
                    PermissionGuideCard(
                        id = "accessibility",
                        icon = Icons.Rounded.AccessibilityNew,
                        accentColor = Color(0xFF10B981),
                        title = strings.permA11yTitle,
                        reason = strings.permA11yReason,
                        enabled = status.accessibility,
                        expanded = expandedCardId == "accessibility",
                        steps = listOf(
                            GuideStep(Icons.Rounded.Shield, strings.permA11yStep1),
                            GuideStep(Icons.Rounded.TouchApp, strings.permA11yStep2),
                            GuideStep(Icons.Rounded.ToggleOn, strings.permA11yStep3)
                        ),
                        onToggleGuide = {
                            haptics.tap()
                            expandedCardId = if (expandedCardId == "accessibility") null else "accessibility"
                        },
                        onActionClick = {
                            haptics.tap()
                            showAccessibilityDisclosure = true
                        }
                    )

                    // 5. Battery Optimization Check (Vivo / Xiaomi / Samsung background reliability)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        (if (batteryUnrestricted) Color(0xFF10B981) else Color(0xFFF59E0B)).copy(alpha = 0.16f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (batteryUnrestricted) Icons.Rounded.VerifiedUser else Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = if (batteryUnrestricted) Color(0xFF10B981) else Color(0xFFF59E0B),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Keep Timer & Blocker Alive",
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (batteryUnrestricted) {
                                        "Unrestricted — timers & blocker stay alive on Vivo, Xiaomi, Realme & Samsung."
                                    } else {
                                        "Allow unrestricted background use so Vivo, Xiaomi, Realme, or Samsung never kills your timer or Focus Blocker."
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            if (!batteryUnrestricted) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFF59E0B),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.tap()
                                            PermissionsHelper.openBatteryOptimizationSettings(context)
                                        }
                                ) {
                                    Text(
                                        text = "Allow",
                                        color = Color(0xFF0F172A),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Reassurance footer note
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.permPrivacyNote,
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Bottom CTA pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    GradientPillButton(
                        onClick = {
                            haptics.tap()
                            onDoneOrSkip()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isFromSettings || status.enabledCount > 0) {
                                strings.commonDone
                            } else {
                                strings.permContinueBtn
                            },
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (showAccessibilityDisclosure) {
                AccessibilityDisclosureDialog(
                    onAgreeAndOpen = {
                        showAccessibilityDisclosure = false
                        PermissionsHelper.openAccessibilitySettings(context)
                    },
                    onDismiss = {
                        showAccessibilityDisclosure = false
                    }
                )
            }
        }
    }
}

private data class GuideStep(
    val icon: ImageVector,
    val text: String
)

@Composable
private fun PermissionGuideCard(
    id: String,
    icon: ImageVector,
    accentColor: Color,
    title: String,
    reason: String,
    enabled: Boolean,
    expanded: Boolean,
    steps: List<GuideStep>,
    onToggleGuide: () -> Unit,
    onActionClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val successColor = Color(0xFF10B981)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    (if (enabled) successColor else accentColor).copy(alpha = 0.22f),
                                    (if (enabled) successColor else accentColor).copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            (if (enabled) successColor else accentColor).copy(alpha = 0.35f),
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) successColor else accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    // Live status pill (Enabled green check / Optional)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (enabled) {
                            successColor.copy(alpha = 0.14f)
                        } else {
                            colors.cardSurfaceElevated
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (enabled) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = successColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = if (enabled) strings.permEnabledPill else strings.permOptionalPill,
                                color = if (enabled) successColor else colors.textSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = reason,
                color = colors.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Expandable 3-step illustrated visual guide
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (colors.isDark) Color.White.copy(alpha = 0.06f)
                            else accentColor.copy(alpha = 0.06f)
                        )
                        .border(
                            1.dp,
                            if (colors.isDark) Color.White.copy(alpha = 0.10f)
                            else accentColor.copy(alpha = 0.18f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.cardSurfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(9.dp))
                            Text(
                                text = step.text,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Action row: How to Enable toggle + Open Settings / Enable button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onToggleGuide() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.permHowToEnable,
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (enabled) colors.cardSurfaceElevated else accentColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onActionClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (enabled) strings.permManageBtn else if (id == "accessibility") strings.permEnableBtn else strings.permOpenSettingsBtn,
                            color = if (enabled) colors.textPrimary else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = if (enabled) colors.textPrimary else Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Mandatory Google Play Prominent Disclosure full-screen dialog shown BEFORE opening
 * Android Accessibility Settings. Never collects personal text, passwords, or screen content.
 */
@Composable
fun AccessibilityDisclosureDialog(
    onAgreeAndOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (colors.isDark) Color(0xF5070B14) else Color(0xF7FFF5F7)
                )
                .padding(WindowInsets.safeDrawing.asPaddingValues())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = strings.a11yDisclosureTitle,
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bullet 1: Strict purpose
                    DisclosurePointRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        text = strings.a11yDisclosureBody1
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    // Bullet 2: Zero personal data collection
                    DisclosurePointRow(
                        icon = Icons.Rounded.Lock,
                        text = strings.a11yDisclosureBody2
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    GradientPillButton(
                        onClick = {
                            haptics.tap()
                            onAgreeAndOpen()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.a11yDisclosureAgreeBtn,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TextButton(
                        onClick = {
                            haptics.tap()
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.a11yDisclosureNotNowBtn,
                            color = colors.textSecondary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DisclosurePointRow(
    icon: ImageVector,
    text: String
) {
    val colors = StudyFlowTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (colors.isDark) Color.White.copy(alpha = 0.06f)
                else Color(0xFFF8FAFC)
            )
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF10B981),
            modifier = Modifier
                .size(18.dp)
                .padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = colors.textPrimary,
            fontSize = 13.sp,
            lineHeight = 18.5.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Polite contextual prompt shown ONLY when a user tries to toggle on Floating Study Buddy
 * after previously skipping Display Over Other Apps permission.
 */
@Composable
fun OverlayPermissionPromptDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8B5CF6).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = Color(0xFF8B5CF6),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.permOverlayTitle,
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.permOverlayReason,
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                GradientPillButton(
                    onClick = {
                        haptics.tap()
                        onOpenSettings()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.permOpenSettingsBtn,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                TextButton(onClick = {
                    haptics.tap()
                    onDismiss()
                }) {
                    Text(
                        text = strings.a11yDisclosureNotNowBtn,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

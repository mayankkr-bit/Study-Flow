package com.mayank.studyflow.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AmbientCompanionsEngine
import com.mayank.studyflow.data.CuratedFocusRoomSpec
import com.mayank.studyflow.data.CuratedFocusRooms
import com.mayank.studyflow.data.PublicRoomDirectoryItem
import com.mayank.studyflow.data.RoomAdminUpdate
import com.mayank.studyflow.data.RoomCreateConfig
import com.mayank.studyflow.data.RoomDirectoryFilter
import com.mayank.studyflow.data.RoomReactionEvent
import com.mayank.studyflow.data.RoomReactionType
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudyRoom
import com.mayank.studyflow.data.StudyRoomMember
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Custom crisp SVG/VectorDrawable icons for Silent 1-tap Reactions (zero Unicode emojis).
 */
private val ClapReactionIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SilentClap",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = androidx.compose.ui.graphics.SolidColor(Color.White)
        ) {
            // Left palm silhouette
            moveTo(9.2f, 20.5f)
            curveTo(6.1f, 20.5f, 4f, 18.2f, 4f, 14.9f)
            lineTo(4f, 11.4f)
            curveTo(4f, 10.6f, 4.7f, 10f, 5.5f, 10f)
            curveTo(6.3f, 10f, 7f, 10.6f, 7f, 11.4f)
            lineTo(7f, 8.2f)
            curveTo(7f, 7.4f, 7.7f, 6.8f, 8.5f, 6.8f)
            curveTo(9.3f, 6.8f, 10f, 7.4f, 10f, 8.2f)
            lineTo(10f, 6.5f)
            curveTo(10f, 5.7f, 10.7f, 5f, 11.5f, 5f)
            curveTo(12.3f, 5f, 13f, 5.7f, 13f, 6.5f)
            lineTo(13f, 11.5f)
            lineTo(14.8f, 10.1f)
            curveTo(15.5f, 9.5f, 16.5f, 9.7f, 17f, 10.4f)
            curveTo(17.5f, 11.1f, 17.3f, 12.1f, 16.6f, 12.6f)
            lineTo(13.2f, 18.5f)
            curveTo(12.3f, 19.8f, 10.8f, 20.5f, 9.2f, 20.5f)
            close()
            // Motion accent rays above clap
            moveTo(15.5f, 4f); lineTo(16.8f, 2f); lineTo(18f, 2.8f); lineTo(16.7f, 4.8f); close()
            moveTo(18.5f, 6.2f); lineTo(20.6f, 5.1f); lineTo(21.2f, 6.4f); lineTo(19.1f, 7.5f); close()
            moveTo(12.5f, 2f); lineTo(13.8f, 2f); lineTo(13.8f, 4f); lineTo(12.5f, 4f); close()
        }
    }.build()
}

private val WaveReactionIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SilentWave",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            fill = androidx.compose.ui.graphics.SolidColor(Color.White)
        ) {
            moveTo(18.5f, 12.5f)
            curveTo(18.5f, 16.6f, 15.2f, 20f, 11.1f, 20f)
            curveTo(7.4f, 20f, 4.3f, 17.2f, 4f, 13.6f)
            lineTo(3.5f, 8.8f)
            curveTo(3.4f, 7.9f, 4f, 7.2f, 4.9f, 7.1f)
            curveTo(5.7f, 7f, 6.5f, 7.6f, 6.6f, 8.5f)
            lineTo(6.9f, 11f)
            lineTo(6.9f, 5.5f)
            curveTo(6.9f, 4.7f, 7.6f, 4f, 8.4f, 4f)
            curveTo(9.2f, 4f, 9.9f, 4.7f, 9.9f, 5.5f)
            lineTo(9.9f, 10f)
            lineTo(10.5f, 4.5f)
            curveTo(10.6f, 3.7f, 11.3f, 3.1f, 12.1f, 3.2f)
            curveTo(12.9f, 3.3f, 13.5f, 4f, 13.4f, 4.8f)
            lineTo(12.9f, 10.2f)
            lineTo(14.6f, 5.7f)
            curveTo(14.9f, 4.9f, 15.8f, 4.6f, 16.5f, 4.9f)
            curveTo(17.3f, 5.2f, 17.6f, 6.1f, 17.3f, 6.8f)
            lineTo(15.5f, 11.4f)
            lineTo(17.8f, 9.6f)
            curveTo(18.4f, 9.1f, 19.3f, 9.2f, 19.8f, 9.8f)
            curveTo(20.3f, 10.4f, 20.1f, 11.3f, 19.4f, 11.8f)
            lineTo(18.5f, 12.5f)
            close()
        }
    }.build()
}

private fun reactionIcon(type: RoomReactionType): ImageVector = when (type) {
    RoomReactionType.SPARK -> Icons.Rounded.AutoAwesome
    RoomReactionType.CLAP -> ClapReactionIcon
    RoomReactionType.WAVE -> WaveReactionIcon
}

private fun reactionColor(type: RoomReactionType, accent: Color): Color = when (type) {
    RoomReactionType.SPARK -> accent
    RoomReactionType.CLAP -> Color(0xFF10B981)
    RoomReactionType.WAVE -> Color(0xFF38BDF8)
}

/**
 * Silent-first Liquid Glass Study Rooms sheet powered by Firestore (`rooms/{roomId}`):
 * - Zero text chat or messaging
 * - Pinned Global Focus Hall + Public Room Directory with search & quick filter chips
 * - Customizable capacities (Public 50..1,000, Private 2..100) + Admin controls
 * - 3 silent 1-tap SVG quick-reactions (Spark, Clap, Wave) with floating animation
 * - Deterministic Ambient Focus Companions identical across every device at every UTC second
 */
@Composable
fun CompeteRoomsSheet(
    visible: Boolean,
    initialTab: Int = 0,
    state: StudyFlowUiState,
    onRefreshLeaderboard: () -> Unit,
    onClaimUsername: (String, String, (String?) -> Unit) -> Unit,
    onCreateRoom: (String, (String?) -> Unit) -> Unit,
    onCreateRoomConfig: (RoomCreateConfig, (String?) -> Unit) -> Unit = { cfg, cb -> onCreateRoom(cfg.name, cb) },
    onJoinRoom: (String, (String?) -> Unit) -> Unit,
    onRefreshRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onNudgeMember: (String, (String?) -> Unit) -> Unit,
    publicRoomCounts: Map<String, Pair<Int, Int>> = emptyMap(),
    publicRoomDirectory: List<PublicRoomDirectoryItem> = emptyList(),
    onRefreshPublicRooms: () -> Unit = {},
    onJoinPublicRoom: (CuratedFocusRoomSpec, (String?) -> Unit) -> Unit = { _, _ -> },
    onUpdateRoomAdmin: (String, RoomAdminUpdate, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onRemoveRoomMember: (String, String, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onSendRoomReaction: (String, RoomReactionType, (String?) -> Unit) -> Unit = { _, _, cb -> cb(null) },
    onGoogleSignIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    var activeTab by remember(visible, initialTab) { mutableIntStateOf(initialTab) }

    // Live UTC clock tick (1s) while sheet is open so deterministic companions stay synced smoothly.
    var utcNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(visible) {
        if (visible) {
            utcNowMs = System.currentTimeMillis()
            if (state.cloudAccount.isSignedIn) {
                onRefreshLeaderboard()
                onRefreshPublicRooms()
                if (state.studyRoom != null) {
                    onRefreshRoom()
                }
            }
            while (true) {
                delay(1_000L)
                utcNowMs = System.currentTimeMillis()
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .heightIn(max = 660.dp)
                    .padding(horizontal = 14.dp, vertical = 18.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (activeTab == 0) Icons.Rounded.EmojiEvents else Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(21.dp)
                                )
                                Text(
                                    text = if (activeTab == 1) "Silent Study Rooms" else strings.socialSheetTitle,
                                    color = colors.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (activeTab == 1) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.pillBg,
                                        border = BorderStroke(1.dp, colors.cardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.VolumeOff,
                                                contentDescription = "Silent room",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "No chat",
                                                color = colors.textSecondary,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(colors.pillBg)
                                        .clickable(onClick = onDismiss),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.commonClose,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3 Sub-Tabs: Leaderboard | Rooms | @Username
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.pillBg)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val tabItems = listOf(
                                0 to strings.socialTabLeaderboard,
                                1 to "Rooms",
                                2 to strings.socialTabProfile
                            )
                            tabItems.forEach { (idx, label) ->
                                val selected = activeTab == idx
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .clickable {
                                            haptics.tick()
                                            activeTab = idx
                                        },
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (selected) colors.cardSurfaceElevated else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f)) else null
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) colors.accentStart else colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!state.cloudAccount.isSignedIn) {
                                // Still show deterministic Global Focus Hall preview when signed out
                                if (activeTab == 1) {
                                    val globalCompanions = AmbientCompanionsEngine.companionCountsForRoom(
                                        roomId = CuratedFocusRooms.GLOBAL_HALL_CODE,
                                        utcNowMs = utcNowMs,
                                        isGlobalHall = true,
                                        enabled = true,
                                        maxCapacity = CuratedFocusRooms.GLOBAL_HALL.defaultCapacity
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.accentStart.copy(alpha = 0.10f),
                                        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = CuratedFocusRooms.GLOBAL_HALL.name,
                                                    color = colors.textPrimary,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = "${globalCompanions.second} companions focusing · ${CuratedFocusRooms.GLOBAL_HALL.defaultCapacity} seats",
                                                    color = colors.accentStart,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            LiveStudyingDot()
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.pillBg,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Group,
                                            contentDescription = null,
                                            tint = colors.accentStart,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Text(
                                            text = strings.socialSignInTitle,
                                            color = colors.textPrimary,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = strings.socialSignInBody,
                                            color = colors.textSecondary,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        GradientPillButton(
                                            onClick = {
                                                haptics.confirm()
                                                onGoogleSignIn()
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = strings.moreContinueGoogle,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            } else {
                                when (activeTab) {
                                    0 -> LeaderboardSection(
                                        room = state.studyRoom,
                                        myUid = state.cloudAccount.uid.orEmpty(),
                                        utcNowMs = utcNowMs,
                                        onRefresh = onRefreshRoom,
                                        onSwitchToRooms = { activeTab = 1 }
                                    )
                                    1 -> StudyCircleSection(
                                        room = state.studyRoom,
                                        myUid = state.cloudAccount.uid.orEmpty(),
                                        utcNowMs = utcNowMs,
                                        publicRoomCounts = publicRoomCounts,
                                        publicRoomDirectory = publicRoomDirectory,
                                        onJoinPublicRoom = onJoinPublicRoom,
                                        onRefreshPublicRooms = onRefreshPublicRooms,
                                        onCreateRoomConfig = onCreateRoomConfig,
                                        onJoinRoom = onJoinRoom,
                                        onRefreshRoom = onRefreshRoom,
                                        onLeaveRoom = onLeaveRoom,
                                        onNudgeMember = onNudgeMember,
                                        onUpdateRoomAdmin = onUpdateRoomAdmin,
                                        onRemoveRoomMember = onRemoveRoomMember,
                                        onSendRoomReaction = onSendRoomReaction
                                    )
                                    2 -> UsernameProfileSection(
                                        currentUsername = state.personalization.username,
                                        currentExamTag = state.personalization.examTag,
                                        onClaim = onClaimUsername
                                    )
                                }
                            }
                        }
                    }

                    // GPU-composited Floating Silent SVG Reaction overlay
                    if (activeTab == 1 && state.studyRoom?.lastReaction != null) {
                        FloatingSilentReactionOverlay(
                            reaction = state.studyRoom.lastReaction,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingSilentReactionOverlay(
    reaction: RoomReactionEvent,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    var visibleEventId by remember { mutableStateOf<String?>(null) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(reaction.id) {
        val ageMs = System.currentTimeMillis() - reaction.createdAtMs
        if (reaction.id.isBlank() || ageMs > 12_000L) return@LaunchedEffect
        visibleEventId = reaction.id
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1_550, easing = FastOutSlowInEasing)
        )
        visibleEventId = null
    }

    if (visibleEventId != reaction.id) return
    val p = progress.value
    val alpha = when {
        p < 0.16f -> (p / 0.16f)
        p > 0.72f -> (1f - (p - 0.72f) / 0.28f).coerceIn(0f, 1f)
        else -> 1f
    }
    val scale = when {
        p < 0.2f -> 0.65f + (p / 0.2f) * 0.45f
        else -> 1.1f - (p - 0.2f) * 0.18f
    }
    val tint = reactionColor(reaction.type, colors.accentStart)

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = tint.copy(alpha = 0.20f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
            modifier = Modifier
                .padding(bottom = 84.dp)
                .graphicsLayer {
                    translationY = -p * 260f
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = reactionIcon(reaction.type),
                    contentDescription = reaction.type.label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "${reaction.senderLabel.ifBlank { "Member" }} · ${reaction.type.label}",
                    color = colors.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LiveStudyingDot(color: Color = Color(0xFF10B981)) {
    val scale = if (LocalAnimationsActive.current) {
        val pulse = rememberInfiniteTransition(label = "liveDot")
        pulse.animateFloat(
            initialValue = 0.82f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
            label = "liveDotScale"
        ).value
    } else {
        1f
    }
    Box(
        modifier = Modifier
            .size(8.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun MemberSvgAvatarBadge(
    member: StudyRoomMember,
    sizeDp: Int = 36
) {
    val tint = Color(AmbientCompanionsEngine.avatarColorHex(member.avatarHueIndex))
    val initials = remember(member.displayName, member.username) {
        AmbientCompanionsEngine.initialsFor(member.displayName.ifBlank { member.username })
    }
    val progress = member.timerProgressFraction.coerceIn(0f, 1f)
    val trackColor = tint.copy(alpha = 0.22f)

    Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 2.4.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawCircle(
                color = tint.copy(alpha = 0.14f),
                radius = (size.minDimension - stroke) / 2f
            )
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            if (member.isStudying || progress > 0f) {
                val sweep = if (progress > 0f) (progress * 360f) else 270f
                drawArc(
                    color = if (member.isStudying) tint else tint.copy(alpha = 0.55f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = initials,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CompanionSvgBadge() {
    val colors = StudyFlowTheme.colors
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = colors.accentStart.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, colors.accentStart.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = "Ambient companion",
                tint = colors.accentStart,
                modifier = Modifier.size(9.dp)
            )
            Text(
                text = "Companion",
                color = colors.accentStart,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun LeaderboardSection(
    room: StudyRoom?,
    myUid: String,
    utcNowMs: Long,
    onRefresh: () -> Unit,
    onSwitchToRooms: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    var showToday by remember { mutableStateOf(true) }

    if (room == null) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.pillBg,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "Room Leaderboard",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Join the Global Focus Hall or create your own room to compare Today and This Week study totals.",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center
                )
                GradientPillButton(
                    onClick = {
                        haptics.tap()
                        onSwitchToRooms()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Browse Study Rooms",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    val mergedMembers = remember(room.members, room.roomId, room.companionsEnabled, utcNowMs / 60_000L) {
        AmbientCompanionsEngine.mergeMembersWithCompanions(room.members, room, utcNowMs)
    }
    val filtered = remember(mergedMembers, showToday) {
        if (showToday) mergedMembers.sortedByDescending { it.todayMinutes }
        else mergedMembers.sortedByDescending { it.weekMinutes }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardSurfaceElevated,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.name,
                    color = colors.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val splitCounts = AmbientCompanionsEngine.splitCounts(mergedMembers)
                val countLabel = if (splitCounts.companionTotal > 0) {
                    "${splitCounts.realFocusing} users · ${splitCounts.companionFocusing} companions focusing"
                } else {
                    "${splitCounts.realFocusing} / ${room.maxCapacity} focusing"
                }
                Text(
                    text = "${room.subjectTag} · $countLabel",
                    color = colors.accentStart,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.pillBg)
                    .clickable {
                        haptics.tick()
                        onRefresh()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChipPill(
            label = strings.socialFilterToday,
            selected = showToday,
            onClick = { showToday = true }
        )
        FilterChipPill(
            label = strings.socialFilterWeek,
            selected = !showToday,
            onClick = { showToday = false }
        )
    }

    val myRankIndex = filtered.indexOfFirst { it.uid == myUid }
    if (myRankIndex >= 0) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.accentStart.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.socialYourRankFmt.format(myRankIndex + 1),
                    color = colors.accentStart,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                val mine = filtered[myRankIndex]
                val mins = if (showToday) mine.todayMinutes else mine.weekMinutes
                Text(
                    text = formatHrsMins(mins),
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    filtered.forEachIndexed { idx, entry ->
        val isMe = entry.uid == myUid
        val rank = idx + 1
        val medalColor = when (rank) {
            1 -> Color(0xFFF59E0B)
            2 -> Color(0xFF94A3B8)
            3 -> Color(0xFFD97706)
            else -> colors.textSecondary
        }
        val mins = if (showToday) entry.todayMinutes else entry.weekMinutes
        Surface(
            shape = RoundedCornerShape(15.dp),
            color = if (isMe) colors.accentStart.copy(alpha = 0.10f) else colors.pillBg,
            border = BorderStroke(
                1.dp,
                when {
                    isMe -> colors.accentStart.copy(alpha = 0.48f)
                    rank <= 3 -> medalColor.copy(alpha = 0.42f)
                    else -> colors.cardBorder
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(medalColor.copy(alpha = if (rank <= 3) 0.18f else 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$rank",
                        color = medalColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                MemberSvgAvatarBadge(member = entry, sizeDp = 32)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (entry.isCompanion) entry.displayName else if (entry.username.isNotBlank()) "@${entry.username}" else entry.displayName,
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (entry.isStudying) {
                            LiveStudyingDot()
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entry.isCompanion) {
                            CompanionSvgBadge()
                            if (entry.rankTitle.isNotBlank()) {
                                Text(
                                    text = entry.rankTitle,
                                    color = colors.accentStart,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (entry.streakDays > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFFB923C),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "${entry.streakDays}d",
                                    color = colors.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                Text(
                    text = formatHrsMins(mins),
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun StudyCircleSection(
    room: StudyRoom?,
    myUid: String,
    utcNowMs: Long,
    publicRoomCounts: Map<String, Pair<Int, Int>>,
    publicRoomDirectory: List<PublicRoomDirectoryItem>,
    onJoinPublicRoom: (CuratedFocusRoomSpec, (String?) -> Unit) -> Unit,
    onRefreshPublicRooms: () -> Unit,
    onCreateRoomConfig: (RoomCreateConfig, (String?) -> Unit) -> Unit,
    onJoinRoom: (String, (String?) -> Unit) -> Unit,
    onRefreshRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onNudgeMember: (String, (String?) -> Unit) -> Unit,
    onUpdateRoomAdmin: (String, RoomAdminUpdate, (String?) -> Unit) -> Unit,
    onRemoveRoomMember: (String, String, (String?) -> Unit) -> Unit,
    onSendRoomReaction: (String, RoomReactionType, (String?) -> Unit) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val context = LocalContext.current

    var statusError by remember { mutableStateOf<String?>(null) }
    var statusSuccess by remember { mutableStateOf<String?>(null) }
    var joiningKey by remember { mutableStateOf<String?>(null) }

    if (room == null) {
        var searchQuery by remember { mutableStateOf("") }
        var activeFilter by remember { mutableStateOf(RoomDirectoryFilter.ALL) }
        var showCreatePanel by remember { mutableStateOf(false) }

        // Build unified directory (Global Focus Hall pinned at top even offline).
        val baseDirectory = remember(publicRoomDirectory, publicRoomCounts) {
            if (publicRoomDirectory.isNotEmpty()) {
                publicRoomDirectory
            } else {
                CuratedFocusRooms.ALL.map { spec ->
                    val counts = publicRoomCounts[spec.code] ?: (0 to 0)
                    PublicRoomDirectoryItem(
                        roomId = spec.code,
                        code = spec.code,
                        name = spec.name,
                        description = spec.subtitle,
                        subjectTag = spec.tag,
                        maxCapacity = spec.defaultCapacity,
                        realMemberCount = counts.first,
                        realFocusingCount = counts.second,
                        companionsEnabled = true,
                        isPinnedGlobal = spec.isPinnedGlobal,
                        isCustom = false
                    )
                }
            }
        }

        // Compute deterministic real vs companion focusing counts per room card (counted separately).
        val directoryWithLiveCounts = remember(baseDirectory, utcNowMs / 30_000L) {
            baseDirectory.map { item ->
                val (_, compFocusing) = AmbientCompanionsEngine.companionCountsForRoom(
                    roomId = item.roomId,
                    utcNowMs = utcNowMs,
                    isGlobalHall = item.isPinnedGlobal,
                    enabled = item.companionsEnabled,
                    maxCapacity = item.maxCapacity,
                    roomTag = item.subjectTag,
                    roomName = item.name
                )
                item to compFocusing
            }
        }

        val filteredDirectory = remember(directoryWithLiveCounts, searchQuery, activeFilter) {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            val byFilter = directoryWithLiveCounts.filter { (item, _) ->
                val matchesSearch = q.isEmpty() ||
                    item.name.lowercase(Locale.ROOT).contains(q) ||
                    item.subjectTag.lowercase(Locale.ROOT).contains(q) ||
                    item.code.lowercase(Locale.ROOT).contains(q) ||
                    item.description.lowercase(Locale.ROOT).contains(q)
                val matchesChip = when (activeFilter) {
                    RoomDirectoryFilter.ALL -> true
                    RoomDirectoryFilter.EXAM_PREP -> item.subjectTag.equals("JEE", true) ||
                        item.subjectTag.equals("NEET", true) ||
                        item.subjectTag.equals("Boards", true)
                    RoomDirectoryFilter.LATE_NIGHT -> item.name.contains("Night", true) ||
                        item.name.contains("Owl", true) ||
                        item.description.contains("after-hours", true)
                    RoomDirectoryFilter.SILENT -> item.subjectTag.equals("Silent Focus", true) ||
                        item.name.contains("Silent", true)
                    RoomDirectoryFilter.MOST_ACTIVE -> true
                }
                matchesSearch && matchesChip
            }
            if (activeFilter == RoomDirectoryFilter.MOST_ACTIVE) {
                byFilter.sortedByDescending { it.second }
            } else {
                byFilter.sortedWith(
                    compareByDescending<Pair<PublicRoomDirectoryItem, Int>> { it.first.isPinnedGlobal }
                        .thenByDescending { it.second }
                        .thenBy { it.first.name.lowercase(Locale.ROOT) }
                )
            }
        }

        // Top Search Bar (searches name, subject tag, or 4-letter room code)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it.take(36); statusError = null },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search rooms",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                },
                placeholder = {
                    Text(
                        text = "Search name, tag, or 4-letter code",
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (showCreatePanel) colors.accentStart else colors.pillBg,
                border = BorderStroke(1.dp, if (showCreatePanel) colors.accentStart else colors.cardBorder),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        haptics.tick()
                        showCreatePanel = !showCreatePanel
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (showCreatePanel) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = "Create Room",
                        tint = if (showCreatePanel) Color.White else colors.accentStart,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Inline feedback banner right below search bar so join errors are immediately visible
        if (!statusError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFE11D48).copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusError.orEmpty(),
                    color = Color(0xFFFB7185),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        } else if (!statusSuccess.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF10B981).copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusSuccess.orEmpty(),
                    color = Color(0xFF10B981),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }

        // Quick 1-tap Join button when user enters a 4..12 character room code (supports legacy 6-char codes)
        val trimmedCode = searchQuery.trim().uppercase(Locale.ROOT)
        if (trimmedCode.length in 4..12 && trimmedCode.all { it.isLetterOrDigit() }) {
            val isJoiningCode = joiningKey == "CODE_$trimmedCode"
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.accentStart.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.40f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = joiningKey == null) {
                        haptics.confirm()
                        statusError = null
                        statusSuccess = null
                        joiningKey = "CODE_$trimmedCode"
                        onJoinRoom(trimmedCode) { err ->
                            joiningKey = null
                            statusError = err
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Join room by code: $trimmedCode",
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isJoiningCode) {
                        CircularProgressIndicator(
                            color = colors.accentStart,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = strings.socialJoinBtn,
                            color = colors.accentStart,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Collapsible Create Room Panel (Public 50..1000 / Private 2..100 + Companions toggle)
        AnimatedVisibility(
            visible = showCreatePanel,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            CreateRoomPanel(
                onCreate = { cfg ->
                    if (joiningKey != null) return@CreateRoomPanel
                    statusError = null
                    statusSuccess = null
                    joiningKey = "CREATE"
                    onCreateRoomConfig(cfg) { err ->
                        joiningKey = null
                        if (err != null) statusError = err else showCreatePanel = false
                    }
                }
            )
        }

        // Quick Filter Chips: All | Exam Prep | Late Night | Silent | Most Active
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(
                items = RoomDirectoryFilter.entries,
                key = { it.name }
            ) { filter ->
                FilterChipPill(
                    label = filter.label,
                    selected = activeFilter == filter,
                    onClick = {
                        haptics.tick()
                        activeFilter = filter
                    }
                )
            }
        }

        // Directory Header + Refresh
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
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Public Focus Halls (${filteredDirectory.size})",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.pillBg)
                    .clickable {
                        haptics.tick()
                        onRefreshPublicRooms()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Public Room Cards (Pinned Global Focus Hall always at top)
        if (filteredDirectory.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.pillBg,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No matching public rooms. Tap + above to create one, or enter a 4-letter private room code.",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filteredDirectory.forEach { (item, compFocusing) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (item.isPinnedGlobal) {
                        colors.accentStart.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
                    } else {
                        colors.cardSurfaceElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        if (item.isPinnedGlobal) colors.accentStart.copy(alpha = 0.45f) else colors.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = joiningKey == null) {
                            haptics.confirm()
                            statusError = null
                            statusSuccess = null
                            joiningKey = item.roomId
                            if (!item.isCustom) {
                                val spec = CuratedFocusRooms.specForCode(item.code) ?: CuratedFocusRoomSpec(
                                    code = item.code,
                                    name = item.name,
                                    subtitle = item.description,
                                    tag = item.subjectTag,
                                    defaultCapacity = item.maxCapacity,
                                    isPinnedGlobal = item.isPinnedGlobal
                                )
                                onJoinPublicRoom(spec) { err ->
                                    joiningKey = null
                                    statusError = err
                                }
                            } else {
                                onJoinRoom(item.code) { err ->
                                    joiningKey = null
                                    statusError = err
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (item.isPinnedGlobal) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Pinned",
                                        tint = colors.accentStart,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = item.name,
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = colors.accentStart.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.subjectTag,
                                        color = colors.accentStart,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.accentStart,
                                modifier = Modifier.padding(start = 6.dp)
                            ) {
                                if (joiningKey == item.roomId) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                } else {
                                    Text(
                                        text = strings.socialJoinBtn,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiveStudyingDot()
                            Text(
                                text = if (compFocusing > 0) {
                                    "${item.realFocusingCount} users · $compFocusing companions · ${item.maxCapacity} max"
                                } else {
                                    "${item.realFocusingCount} / ${item.maxCapacity} focusing"
                                },
                                color = Color(0xFF10B981),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "· Code ${item.code}",
                                color = colors.textSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    } else {
        // Active Silent Room View
        val isAdmin = room.hostUid == myUid && myUid.isNotBlank()
        var adminPanelOpen by remember(room.roomId) { mutableStateOf(false) }
        var reactionCooldownUntilMs by remember { mutableLongStateOf(0L) }
        val isCooldownActive = utcNowMs < reactionCooldownUntilMs

        val mergedMembers = remember(room.members, room.roomId, room.companionsEnabled, utcNowMs / 5_000L) {
            AmbientCompanionsEngine.mergeMembersWithCompanions(room.members, room, utcNowMs)
        }
        val roomCounts = AmbientCompanionsEngine.splitCounts(mergedMembers)

        // Room Header Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.accentStart.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.40f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (room.isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = room.name,
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LiveStudyingDot()
                            Text(
                                text = if (roomCounts.companionTotal > 0) {
                                    "${roomCounts.realTotal}/${room.maxCapacity} users · ${roomCounts.companionTotal} companions"
                                } else {
                                    "${roomCounts.realFocusing} / ${room.maxCapacity} focusing"
                                },
                                color = Color(0xFF10B981),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = colors.cardSurfaceElevated
                            ) {
                                Text(
                                    text = "${room.subjectTag} · ${room.code}",
                                    color = colors.textPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (isAdmin) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (adminPanelOpen) colors.accentStart else colors.cardSurfaceElevated)
                                    .clickable {
                                        haptics.tick()
                                        adminPanelOpen = !adminPanelOpen
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Admin Settings",
                                    tint = if (adminPanelOpen) Color.White else colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.cardSurfaceElevated)
                                .clickable {
                                    haptics.tick()
                                    onRefreshRoom()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(colors.accentStart)
                                .clickable {
                                    haptics.tick()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Study silently with me in \"${room.name}\" on StudyFlow! Join code: ${room.code}\nhttps://play.google.com/store/apps/details?id=com.mayank.studyflow"
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, strings.socialShareCodeBtn))
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.socialShareCodeBtn,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // 3 Silent 1-Tap SVG Quick-Reactions (Spark, Clap, Wave) — zero text chat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoomReactionType.entries.forEach { reaction ->
                        val rTint = reactionColor(reaction, colors.accentStart)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isCooldownActive) colors.cardSurfaceElevated.copy(alpha = 0.5f) else rTint.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, if (isCooldownActive) colors.cardBorder else rTint.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .clickable(enabled = !isCooldownActive) {
                                    haptics.tick()
                                    statusError = null
                                    reactionCooldownUntilMs = System.currentTimeMillis() + 3_000L
                                    onSendRoomReaction(room.roomId, reaction) { err ->
                                        if (err != null) statusError = err
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = reactionIcon(reaction),
                                    contentDescription = reaction.label,
                                    tint = if (isCooldownActive) colors.textSecondary else rTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = reaction.label,
                                    color = if (isCooldownActive) colors.textSecondary else colors.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Admin Settings Menu (creator/admin only)
        AnimatedVisibility(
            visible = isAdmin && adminPanelOpen,
            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            RoomAdminSettingsCard(
                room = room,
                onSave = { update ->
                    statusError = null
                    statusSuccess = null
                    onUpdateRoomAdmin(room.roomId, update) { err ->
                        if (err != null) statusError = err
                        else statusSuccess = if (update.regenerateCode) "New 4-letter code generated." else "Room settings saved."
                    }
                }
            )
        }

        // Members List (Real users + Deterministic Ambient Companions sorted by today's study time)
        mergedMembers.forEach { member ->
            val isMe = member.uid == myUid
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isMe) colors.accentStart.copy(alpha = 0.08f) else colors.pillBg,
                border = BorderStroke(
                    1.dp,
                    if (isMe) colors.accentStart.copy(alpha = 0.42f) else colors.cardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MemberSvgAvatarBadge(member = member, sizeDp = 36)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = if (member.isCompanion) {
                                        member.displayName
                                    } else if (member.username.isNotBlank()) {
                                        "@${member.username}"
                                    } else {
                                        member.displayName
                                    },
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (member.isStudying) {
                                    LiveStudyingDot()
                                }
                                if (member.isCompanion) {
                                    CompanionSvgBadge()
                                }
                            }
                            val statusText = when {
                                member.isCompanion && member.companionStatusLabel.isNotBlank() -> member.companionStatusLabel
                                member.isStudying -> strings.focusRoomFocusingLabel
                                else -> strings.focusRoomIdleLabel
                            }
                            val statusTint = when {
                                statusText.startsWith("Focusing") -> Color(0xFF10B981)
                                statusText == "Goal Met" -> Color(0xFFF59E0B)
                                else -> colors.textSecondary
                            }
                            val rankSuffix = if (member.isCompanion && member.rankTitle.isNotBlank()) {
                                " · ${member.rankTitle}"
                            } else {
                                ""
                            }
                            Text(
                                text = "$statusText$rankSuffix · ${formatHrsMins(member.todayMinutes)} today · ${member.streakDays}d",
                                color = statusTint,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isMe && !member.isCompanion) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (isAdmin) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE11D48).copy(alpha = 0.14f))
                                            .clickable {
                                                haptics.tick()
                                                onRemoveRoomMember(room.roomId, member.uid) { err ->
                                                    if (err != null) statusError = err
                                                    else statusSuccess = "Removed inactive member."
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonRemove,
                                            contentDescription = "Remove member",
                                            tint = Color(0xFFFB7185),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                val cooldownActive = (System.currentTimeMillis() - member.lastNudgedAtMs) < 30L * 60L * 1000L
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (cooldownActive) colors.cardBorder else colors.accentStart.copy(alpha = 0.16f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (cooldownActive) Color.Transparent else colors.accentStart.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(enabled = !cooldownActive) {
                                            haptics.tick()
                                            onNudgeMember(member.uid) { err -> statusError = err }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (cooldownActive) Icons.Rounded.NotificationsActive else Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = if (cooldownActive) colors.textSecondary else colors.accentStart,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (cooldownActive) strings.focusSparkSentBtn else strings.focusSparkBtn,
                                            color = if (cooldownActive) colors.textSecondary else colors.accentStart,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Slim live progress bar for companions currently in a focus/break block
                    if (member.isCompanion && member.timerProgressFraction > 0f) {
                        val barTint = Color(AmbientCompanionsEngine.avatarColorHex(member.avatarHueIndex))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.cardBorder.copy(alpha = 0.6f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(member.timerProgressFraction.coerceIn(0.04f, 1f))
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (member.isStudying) barTint else barTint.copy(alpha = 0.45f))
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFFE11D48).copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .clickable {
                    haptics.tick()
                    onLeaveRoom()
                }
        ) {
            Text(
                text = strings.socialLeaveRoomBtn,
                color = Color(0xFFFB7185),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
            )
        }
        if (!statusSuccess.isNullOrBlank()) {
            Text(
                text = statusSuccess.orEmpty(),
                color = Color(0xFF10B981),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        if (!statusError.isNullOrBlank()) {
            Text(
                text = statusError.orEmpty(),
                color = Color(0xFFFB7185),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun CreateRoomPanel(
    onCreate: (RoomCreateConfig) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val haptics = LocalHapticsHelper.current

    var name by remember { mutableStateOf("") }
    var subjectTag by remember { mutableStateOf(CuratedFocusRooms.SUBJECT_TAGS.last()) }
    var isPublic by remember { mutableStateOf(true) }
    var publicCap by remember { mutableFloatStateOf(250f) }
    var privateCap by remember { mutableFloatStateOf(20f) }
    var companionsEnabled by remember { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Create Silent Study Room",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )

            // Public / Private Segmented Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.cardSurfaceElevated)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(true to "Public", false to "Private").forEach { (pub, label) ->
                    val sel = isPublic == pub
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (sel) colors.accentStart else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable {
                                haptics.tick()
                                isPublic = pub
                                companionsEnabled = pub
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(
                                imageVector = if (pub) Icons.Rounded.Public else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (sel) Color.White else colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = label,
                                color = if (sel) Color.White else colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(36) },
                singleLine = true,
                placeholder = { Text(if (isPublic) "e.g. Evening JEE Sprint" else "e.g. Friends Focus Desk", fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Subject tag chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CuratedFocusRooms.SUBJECT_TAGS.forEach { tag ->
                    FilterChipPill(
                        label = tag,
                        selected = subjectTag == tag,
                        onClick = { subjectTag = tag }
                    )
                }
            }

            // Max Capacity Slider (Public: 50..1,000, Private: 2..100)
            val displayCap = if (isPublic) publicCap.roundToInt() else privateCap.roundToInt()
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Max Capacity",
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$displayCap members",
                        color = colors.accentStart,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isPublic) {
                    Slider(
                        value = publicCap,
                        onValueChange = { publicCap = ((it / 25f).roundToInt() * 25f).coerceIn(50f, 1000f) },
                        valueRange = 50f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentStart,
                            activeTrackColor = colors.accentStart
                        )
                    )
                } else {
                    Slider(
                        value = privateCap,
                        onValueChange = { privateCap = it.roundToInt().toFloat().coerceIn(2f, 100f) },
                        valueRange = 2f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accentStart,
                            activeTrackColor = colors.accentStart
                        )
                    )
                }
            }

            // Ambient Focus Companions toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ambient Focus Companions",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Adds clearly badged synced companions with zero spam.",
                        color = colors.textSecondary,
                        fontSize = 10.sp
                    )
                }
                Switch(
                    checked = companionsEnabled,
                    onCheckedChange = { companionsEnabled = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = colors.accentStart
                    )
                )
            }

            GradientPillButton(
                onClick = {
                    haptics.confirm()
                    onCreate(
                        RoomCreateConfig(
                            name = name.trim().ifBlank { if (isPublic) "Silent Focus Hall" else "Private Focus Room" },
                            subjectTag = subjectTag,
                            isPublic = isPublic,
                            maxCapacity = displayCap,
                            companionsEnabled = companionsEnabled
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isPublic) "Create Public Room" else "Create Private Room",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RoomAdminSettingsCard(
    room: StudyRoom,
    onSave: (RoomAdminUpdate) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val haptics = LocalHapticsHelper.current

    var nameInput by remember(room.roomId, room.name) { mutableStateOf(room.name) }
    var tagInput by remember(room.roomId, room.subjectTag) { mutableStateOf(room.subjectTag) }
    var isPublic by remember(room.roomId, room.isPublic) { mutableStateOf(room.isPublic) }
    var capValue by remember(room.roomId, room.maxCapacity) { mutableFloatStateOf(room.maxCapacity.toFloat()) }
    var companionsEnabled by remember(room.roomId, room.companionsEnabled) { mutableStateOf(room.companionsEnabled) }

    val minCap = if (isPublic) 50f else 2f
    val maxCap = if (isPublic) 1000f else 100f
    val clampedCap = capValue.coerceIn(minCap, maxCap)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.cardSurfaceElevated,
        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Room Admin Controls",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(36) },
                singleLine = true,
                label = { Text("Room name", fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CuratedFocusRooms.SUBJECT_TAGS.forEach { tag ->
                    FilterChipPill(
                        label = tag,
                        selected = tagInput == tag,
                        onClick = { tagInput = tag }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isPublic) "Public Directory Listing" else "Private (Code Only)",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = isPublic,
                    onCheckedChange = {
                        isPublic = it
                        capValue = if (it) clampedCap.coerceIn(50f, 1000f) else clampedCap.coerceIn(2f, 100f)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accentStart)
                )
            }
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Max Capacity",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${clampedCap.roundToInt()} members",
                        color = colors.accentStart,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = clampedCap,
                    onValueChange = { capValue = it },
                    valueRange = minCap..maxCap,
                    colors = SliderDefaults.colors(thumbColor = colors.accentStart, activeTrackColor = colors.accentStart)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ambient Companions",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = companionsEnabled,
                    onCheckedChange = { companionsEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.accentStart)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tick()
                            onSave(RoomAdminUpdate(regenerateCode = true))
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "New Code",
                            color = colors.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                GradientPillButton(
                    onClick = {
                        haptics.confirm()
                        onSave(
                            RoomAdminUpdate(
                                name = nameInput,
                                subjectTag = tagInput,
                                isPublic = isPublic,
                                maxCapacity = clampedCap.roundToInt(),
                                companionsEnabled = companionsEnabled
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Save",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun UsernameProfileSection(
    currentUsername: String,
    currentExamTag: String,
    onClaim: (String, String, (String?) -> Unit) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current

    var usernameInput by remember(currentUsername) { mutableStateOf(currentUsername) }
    var examTagInput by remember(currentExamTag) { mutableStateOf(currentExamTag) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val quickExams = listOf("JEE", "NEET", "BOARDS", "SAT", "UPSC", "CODING")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AlternateEmail,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.socialUsernameTitle,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = strings.socialUsernameRule,
                color = colors.textSecondary,
                fontSize = 11.5.sp
            )
            OutlinedTextField(
                value = usernameInput,
                onValueChange = {
                    usernameInput = it.lowercase(Locale.ROOT).filter { ch ->
                        ch.isLowerCase() || ch.isDigit() || ch == '_'
                    }.take(18)
                    feedbackMsg = null
                },
                singleLine = true,
                prefix = { Text("@", color = colors.accentStart, fontWeight = FontWeight.Bold) },
                placeholder = { Text("study_hero", fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = strings.socialExamTagLabel,
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickExams.forEach { tag ->
                    FilterChipPill(
                        label = tag,
                        selected = examTagInput.equals(tag, ignoreCase = true),
                        onClick = { examTagInput = tag }
                    )
                }
            }

            OutlinedTextField(
                value = examTagInput,
                onValueChange = { examTagInput = it.uppercase(Locale.ROOT).take(24) },
                singleLine = true,
                placeholder = { Text("JEE / NEET / BOARDS", fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentStart,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (!feedbackMsg.isNullOrBlank()) {
                Text(
                    text = feedbackMsg.orEmpty(),
                    color = if (isError) Color(0xFFFB7185) else colors.success,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            GradientPillButton(
                onClick = {
                    haptics.confirm()
                    onClaim(usernameInput, examTagInput) { err ->
                        isError = err != null
                        feedbackMsg = err ?: strings.socialUsernameSaved
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.socialSaveUsernameBtn,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.accentStart.copy(alpha = 0.16f) else colors.pillBg,
        border = BorderStroke(
            1.dp,
            if (selected) colors.accentStart else colors.cardBorder
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) colors.accentStart else colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

private fun formatHrsMins(totalMins: Int): String {
    val safe = totalMins.coerceAtLeast(0)
    if (safe < 60) return "${safe}m"
    val h = safe / 60
    val m = safe % 60
    return if (m == 0) "${h}h" else "${h}h ${m}m"
}

package com.mayank.studyflow.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.CuratedFocusRoomSpec
import com.mayank.studyflow.data.CuratedFocusRooms
import com.mayank.studyflow.data.LeaderboardEntry
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudyRoom
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.util.Locale

/**
 * Sleek Liquid Glass "Compete / Rooms" sheet powered by Firestore (offline-safe):
 * - Global / Exam-Tag Leaderboard (Today & This Week, top 3 podium, live studying dot)
 * - Private 6-digit Study Circle (max 8 members, Create / Join, Nudge!, Share Code)
 * - Unique lowercase @username & Exam Tag editor
 */
@Composable
fun CompeteRoomsSheet(
    visible: Boolean,
    initialTab: Int = 0,
    state: StudyFlowUiState,
    onRefreshLeaderboard: () -> Unit,
    onClaimUsername: (String, String, (String?) -> Unit) -> Unit,
    onCreateRoom: (String, (String?) -> Unit) -> Unit,
    onJoinRoom: (String, (String?) -> Unit) -> Unit,
    onRefreshRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onNudgeMember: (String, (String?) -> Unit) -> Unit,
    publicRoomCounts: Map<String, Pair<Int, Int>> = emptyMap(),
    onRefreshPublicRooms: () -> Unit = {},
    onJoinPublicRoom: (CuratedFocusRoomSpec, (String?) -> Unit) -> Unit = { _, _ -> },
    onGoogleSignIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    var activeTab by remember(visible, initialTab) { mutableIntStateOf(initialTab) }

    LaunchedEffect(visible) {
        if (visible && state.cloudAccount.isSignedIn) {
            onRefreshLeaderboard()
            onRefreshPublicRooms()
            if (state.studyRoom != null) {
                onRefreshRoom()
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
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 390.dp)
                    .heightIn(max = 620.dp)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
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
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = strings.socialSheetTitle,
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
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

                    Spacer(modifier = Modifier.height(10.dp))

                    // 3 Sub-Tabs: Leaderboard | Circle | @Username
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
                            1 to strings.socialTabCircle,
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
                                    onRefresh = onRefreshRoom,
                                    onSwitchToRooms = { activeTab = 1 }
                                )
                                1 -> StudyCircleSection(
                                    room = state.studyRoom,
                                    myUid = state.cloudAccount.uid.orEmpty(),
                                    publicRoomCounts = publicRoomCounts,
                                    onJoinPublicRoom = onJoinPublicRoom,
                                    onRefreshPublicRooms = onRefreshPublicRooms,
                                    onCreateRoom = onCreateRoom,
                                    onJoinRoom = onJoinRoom,
                                    onRefreshRoom = onRefreshRoom,
                                    onLeaveRoom = onLeaveRoom,
                                    onNudgeMember = onNudgeMember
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
            }
        }
    }
}

@Composable
private fun LiveStudyingDot() {
    val scale = if (LocalAnimationsActive.current) {
        val pulse = rememberInfiniteTransition(label = "liveDot")
        pulse.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.2f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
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
            .background(Color(0xFF10B981))
    )
}

@Composable
private fun LeaderboardSection(
    room: StudyRoom?,
    myUid: String,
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
                    text = "Per-Room Leaderboard",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Join or create a Study Room to compete live with your room members for Today and This Week rankings.",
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

    val filtered = remember(room.members, showToday) {
        if (showToday) room.members.sortedByDescending { it.todayMinutes }
        else room.members.sortedByDescending { it.weekMinutes }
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
                val focusingNow = room.members.count { it.isStudying }
                Text(
                    text = "Room ${room.code} · $focusingNow studying · ${room.members.size} members",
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

    if (filtered.isEmpty()) {
        Text(
            text = strings.socialLeaderboardEmpty,
            color = colors.textSecondary,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp)
        )
    } else {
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
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(medalColor.copy(alpha = if (rank <= 3) 0.18f else 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$rank",
                            color = medalColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (entry.username.isNotBlank()) "@${entry.username}" else entry.displayName,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (entry.isStudying) {
                                LiveStudyingDot()
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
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
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyCircleSection(
    room: StudyRoom?,
    myUid: String,
    publicRoomCounts: Map<String, Pair<Int, Int>>,
    onJoinPublicRoom: (CuratedFocusRoomSpec, (String?) -> Unit) -> Unit,
    onRefreshPublicRooms: () -> Unit,
    onCreateRoom: (String, (String?) -> Unit) -> Unit,
    onJoinRoom: (String, (String?) -> Unit) -> Unit,
    onRefreshRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onNudgeMember: (String, (String?) -> Unit) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val context = LocalContext.current

    var roomNameInput by remember { mutableStateOf("") }
    var joinCodeInput by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf<String?>(null) }

    if (room == null) {
        // Curated Public Focus Rooms (live multiplayer, zero extra permissions)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.pillBg,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.focusRoomsPublicTitle,
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurfaceElevated)
                            .clickable {
                                haptics.tick()
                                onRefreshPublicRooms()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.commonDone,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                CuratedFocusRooms.ALL.forEach { spec ->
                    val counts = publicRoomCounts[spec.code] ?: (0 to 0)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.cardSurfaceElevated,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.confirm()
                                statusError = null
                                onJoinPublicRoom(spec) { err -> statusError = err }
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
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = spec.name,
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = colors.accentStart.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = spec.tag,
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
                                    color = colors.accentStart.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.38f))
                                ) {
                                    Text(
                                        text = strings.socialJoinBtn,
                                        color = colors.accentStart,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (counts.second > 0) {
                                    LiveStudyingDot()
                                }
                                Text(
                                    text = if (counts.first > 0) {
                                        "${counts.second} studying live · ${counts.first} in room"
                                    } else {
                                        spec.subtitle
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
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
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.socialCreateRoomTitle,
                    color = colors.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = roomNameInput,
                    onValueChange = { roomNameInput = it.take(36); statusError = null },
                    singleLine = true,
                    placeholder = { Text(strings.socialRoomNameHint, fontSize = 12.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentStart,
                        unfocusedBorderColor = colors.cardBorder,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                GradientPillButton(
                    onClick = {
                        haptics.confirm()
                        onCreateRoom(roomNameInput) { err -> statusError = err }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.socialCreateRoomBtn,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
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
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.socialJoinRoomTitle,
                    color = colors.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = {
                            joinCodeInput = it.uppercase(Locale.ROOT).take(6)
                            statusError = null
                        },
                        singleLine = true,
                        placeholder = { Text("ABC123", fontSize = 12.sp) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentStart,
                            unfocusedBorderColor = colors.cardBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.accentStart,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.confirm()
                                onJoinRoom(joinCodeInput) { err -> statusError = err }
                            }
                    ) {
                        Text(
                            text = strings.socialJoinBtn,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    } else {
        // Active Study Circle card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.accentStart.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.38f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.name,
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val focusingNow = room.members.count { it.isStudying }
                        Text(
                            text = if (room.isPublic) {
                                String.format(Locale.US, strings.focusRoomCountsFmt, focusingNow, room.members.size)
                            } else {
                                "${strings.socialRoomCodeLabel}: ${room.code} · $focusingNow/${room.members.size}"
                            },
                            color = colors.accentStart,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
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
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.accentStart)
                                .clickable {
                                    haptics.tick()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join my StudyFlow Study Circle \"${room.name}\"! Code: ${room.code}"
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
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Members list with live dot & Nudge! button
        room.members.forEach { member ->
            val isMe = member.uid == myUid
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = colors.pillBg,
                border = BorderStroke(1.dp, if (isMe) colors.accentStart.copy(alpha = 0.4f) else colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (member.username.isNotBlank()) "@${member.username}" else member.displayName,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (member.isStudying) {
                                LiveStudyingDot()
                            }
                        }
                        val minsLabel = if (member.todayMinutes > 0) {
                            "${formatHrsMins(member.todayMinutes)} ${strings.screenTimeTodayShort}"
                        } else {
                            formatHrsMins(member.weekMinutes)
                        }
                        val statusLabel = if (member.isStudying) strings.focusRoomFocusingLabel else strings.focusRoomIdleLabel
                        Text(
                            text = "$statusLabel · $minsLabel · ${member.streakDays}d",
                            color = if (member.isStudying) Color(0xFF10B981) else colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isMe) {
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
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (cooldownActive) Icons.Rounded.NotificationsActive else Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = if (cooldownActive) colors.textSecondary else colors.accentStart,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (cooldownActive) strings.focusSparkSentBtn else strings.focusSparkBtn,
                                    color = if (cooldownActive) colors.textSecondary else colors.accentStart,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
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

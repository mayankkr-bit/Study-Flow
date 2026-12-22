package com.mayank.studyflow.ui.components

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

/**
 * Full-screen edge-to-edge launch splash screen.
 * Plays bundled `res/raw/splash_video.mp4` via Media3 ExoPlayer when present (cropped to fill, no black bars),
 * with a bottom-right "Skip" pill and 4s max timeout. When no video file exists yet, shows a sleek animated
 * dark StudyFlow logo fallback (#070B14) with glowing progress ring that fades out smoothly after 1.6s.
 */
@Composable
fun SplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val videoResId = remember(context) {
        context.resources.getIdentifier("splash_video", "raw", context.packageName)
    }

    var finishTriggered by remember { mutableStateOf(false) }
    val triggerFinish = remember(onFinished) {
        {
            if (!finishTriggered) {
                finishTriggered = true
                onFinished()
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14))
        ) {
            if (videoResId != 0) {
                VideoSplashPlayer(
                    videoResId = videoResId,
                    onComplete = triggerFinish
                )
            } else {
                AnimatedLogoSplashFallback(
                    onComplete = triggerFinish
                )
            }

            // Clean "Skip" pill in the bottom-right corner
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 24.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        triggerFinish()
                    },
                shape = RoundedCornerShape(50),
                color = Color(0x990B1020),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Text(
                    text = "Skip",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoSplashPlayer(
    videoResId: Int,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var fallbackToLogo by remember { mutableStateOf(false) }

    if (fallbackToLogo) {
        AnimatedLogoSplashFallback(onComplete = onComplete)
        return
    }

    val exoPlayer = remember(videoResId) {
        ExoPlayer.Builder(context).build().apply {
            val uri = Uri.parse("android.resource://${context.packageName}/$videoResId")
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_OFF
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    onComplete()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                fallbackToLogo = true
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Safety cap: auto-advance after 4 seconds max
    LaunchedEffect(Unit) {
        delay(4_000L)
        onComplete()
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                setShutterBackgroundColor(android.graphics.Color.parseColor("#070B14"))
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                player = exoPlayer
            }
        },
        update = { view ->
            if (view.player !== exoPlayer) {
                view.player = exoPlayer
            }
        }
    )
}

@Composable
private fun AnimatedLogoSplashFallback(
    onComplete: () -> Unit
) {
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        logoScale.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        ringProgress.animateTo(1f, tween(durationMillis = 1_550, easing = LinearEasing))
        delay(50L)
        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1B1020),
                        Color(0xFF0A0F1D),
                        Color(0xFF070B14)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                alpha = logoAlpha.value
                scaleX = logoScale.value
                scaleY = logoScale.value
            }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(164.dp)
            ) {
                // Thin glowing progress ring around the logo
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 2.6.dp.toPx()
                    val glowWidth = 7.dp.toPx()
                    val inset = glowWidth
                    val arcSize = size.minDimension - inset * 2f
                    val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                    val sz = androidx.compose.ui.geometry.Size(arcSize, arcSize)

                    // Subtle base track
                    drawArc(
                        color = Color.White.copy(alpha = 0.09f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = sz,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val sweep = ringProgress.value * 360f
                    // Soft crimson outer halo
                    drawArc(
                        color = Color(0xFFF43F5E).copy(alpha = 0.28f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = sz,
                        style = Stroke(width = glowWidth, cap = StrokeCap.Round)
                    )
                    // Crisp gradient progress stroke
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFF43F5E),
                                Color(0xFFDE082C),
                                Color(0xFFFF7A90),
                                Color(0xFFF43F5E)
                            )
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = sz,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                StudyFlowLogo(size = 104.dp)
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append("Study")
                        }
                        withStyle(SpanStyle(color = Color(0xFFF43F5E), fontWeight = FontWeight.ExtraBold)) {
                            append("Flow")
                        }
                    },
                    fontSize = 32.sp,
                    letterSpacing = (-0.6).sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Focus deeper. Build momentum.",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
 * auto-advancing cleanly with a 4s max timeout. When no video file exists yet, shows a sleek animated
 * dark StudyFlow logo fallback (#070B14) with glowing progress ring that fades out smoothly after 1.6s.
 */
@Composable
fun SplashScreen(
    visible: Boolean,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val videoResId = remember(context) {
        try {
            context.resources.getIdentifier("splash_video", "raw", context.packageName)
        } catch (_: Throwable) {
            0
        }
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
        exit = fadeOut(animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)) +
            androidx.compose.animation.scaleOut(
                targetScale = 1.06f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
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
        try {
            ExoPlayer.Builder(context).build().apply {
                val uri = Uri.parse("android.resource://${context.packageName}/$videoResId")
                setMediaItem(MediaItem.fromUri(uri))
                repeatMode = Player.REPEAT_MODE_OFF
                playWhenReady = true
                prepare()
            }
        } catch (_: Throwable) {
            null
        }
    }

    if (exoPlayer == null) {
        AnimatedLogoSplashFallback(onComplete = onComplete)
        return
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
        try {
            exoPlayer.addListener(listener)
        } catch (_: Throwable) {
            fallbackToLogo = true
        }

        val observer = LifecycleEventObserver { _, event ->
            try {
                when (event) {
                    Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                    Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                    else -> Unit
                }
            } catch (_: Throwable) {
            }
        }
        try {
            lifecycleOwner.lifecycle.addObserver(observer)
        } catch (_: Throwable) {
        }

        onDispose {
            try {
                lifecycleOwner.lifecycle.removeObserver(observer)
            } catch (_: Throwable) {
            }
            try {
                exoPlayer.removeListener(listener)
            } catch (_: Throwable) {
            }
            try {
                exoPlayer.release()
            } catch (_: Throwable) {
            }
        }
    }

    // Auto-advance after 3 seconds (no skip button)
    LaunchedEffect(Unit) {
        delay(3_000L)
        onComplete()
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            try {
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
            } catch (_: Throwable) {
                fallbackToLogo = true
                FrameLayout(ctx).apply {
                    setBackgroundColor(android.graphics.Color.parseColor("#070B14"))
                }
            }
        },
        update = { view ->
            try {
                if (view is PlayerView && view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            } catch (_: Throwable) {
                fallbackToLogo = true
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
        ringProgress.animateTo(1f, tween(durationMillis = 2_900, easing = LinearEasing))
        delay(100L)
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
                StudyFlowWordmark(
                    fontSize = 32.sp,
                    studyColor = Color.White,
                    flowColor = Color(0xFFF43F5E)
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

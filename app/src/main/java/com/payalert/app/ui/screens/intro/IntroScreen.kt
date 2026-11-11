package com.payalert.app.ui.screens.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.ui.components.PayAlertLogoIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DiscordBlue = Color(0xFF5865F2)
private val OceanBlue = Color(0xFF1E6BFB)
private val SkyCyan = Color(0xFF38BDF8)
private val SoftBlue = Color(0xFFDBEAFE)
private val SlateInk = Color(0xFF0F172A)
private val MutedSlate = Color(0xFF64748B)

/**
 * Clean, aesthetic splash / intro screen:
 * - Centerpiece is calm and crisp: a borderless circular logo with "PayAlert" directly below it
 *   and ZERO animation behind the logo.
 * - Ambient fluid wave & floating pill/progress animations live strictly in the top & bottom bands
 *   of the screen to draw visual interest without cluttering the brand mark.
 */
@Composable
fun IntroScreen(
    onIntroFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.88f) }
    val nameAlpha = remember { Animatable(0f) }
    val nameOffsetY = remember { Animatable(14f) }
    val progress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "intro_ambient")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val floatDrift by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_drift"
    )
    val dotPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
        }
        launch {
            delay(160)
            launch {
                nameAlpha.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
            }
            launch {
                nameOffsetY.animateTo(0f, animationSpec = tween(550, easing = FastOutSlowInEasing))
            }
        }
        launch {
            progress.animateTo(1f, animationSpec = tween(2200, easing = FastOutSlowInEasing))
        }
        delay(2450)
        onIntroFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF3F7FF),
                        Color(0xFFFFFFFF),
                        Color(0xFFF6F9FF)
                    )
                )
            )
    ) {
        // 1. TOP EDGE ANIMATED WAVE & FLOATING AMBIENT PILLS (strictly above center logo)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .align(Alignment.TopCenter)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Back soft sky wave
                val backPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.62f)
                    val step = w / 28f
                    var x = w
                    while (x >= 0f) {
                        val t = (x / w) * 2.2f * PI.toFloat()
                        val y = h * 0.62f + sin(t + wavePhase) * (h * 0.11f)
                        lineTo(x, y)
                        x -= step
                    }
                    close()
                }
                drawPath(
                    path = backPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            OceanBlue.copy(alpha = 0.08f),
                            SkyCyan.copy(alpha = 0.12f),
                            DiscordBlue.copy(alpha = 0.08f)
                        )
                    )
                )

                // Front gentle ribbon wave
                val frontPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.44f)
                    val step = w / 28f
                    var x = w
                    while (x >= 0f) {
                        val t = (x / w) * 2.6f * PI.toFloat()
                        val y = h * 0.44f + cos(t - wavePhase) * (h * 0.09f)
                        lineTo(x, y)
                        x -= step
                    }
                    close()
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            OceanBlue.copy(alpha = 0.13f),
                            SkyCyan.copy(alpha = 0.09f)
                        )
                    )
                )

                // Drifting pastel orb accents near top corners
                drawCircle(
                    color = SkyCyan.copy(alpha = 0.16f),
                    radius = 22.dp.toPx(),
                    center = Offset(w * 0.15f + floatDrift * 14f, h * 0.48f)
                )
                drawCircle(
                    color = DiscordBlue.copy(alpha = 0.12f),
                    radius = 14.dp.toPx(),
                    center = Offset(w * 0.84f - floatDrift * 16f, h * 0.36f + floatDrift * 6f)
                )
            }

            // Clean minimal status pill floating gently in top header area
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 20.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (floatDrift * 3f).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.85f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(OceanBlue)
                    )
                    Text(
                        text = "SMART GROUP UPI",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OceanBlue,
                        letterSpacing = 1.4.sp
                    )
                }
            }
        }

        // 2. CENTER BRAND LOCKUP — Calm & crisp: circular borderless logo + name below it
        // (Zero border around the logo and zero animation behind it)
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 14.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .size(112.dp)
                    .alpha(logoAlpha.value)
                    .scale(logoScale.value)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    PayAlertLogoIcon(
                        modifier = Modifier.size(62.dp),
                        tint = DiscordBlue,
                        contentDescription = "PayAlert Logo"
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier
                    .alpha(nameAlpha.value)
                    .offset(y = nameOffsetY.value.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = SlateInk)) {
                            append("Pay")
                        }
                        withStyle(SpanStyle(color = OceanBlue)) {
                            append("Alert")
                        }
                    },
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Simple requests. Instant group settlements.",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MutedSlate,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 3. BOTTOM EDGE ANIMATED WAVES, FEATURE CHIPS & PROGRESS INDICATOR
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .align(Alignment.BottomCenter)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Rising smooth ocean wave hugging the bottom edge
                val bottomBackWave = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.60f)
                    val step = w / 28f
                    var x = 0f
                    while (x <= w) {
                        val t = (x / w) * 2.1f * PI.toFloat()
                        val y = h * 0.60f + sin(t - wavePhase) * (h * 0.08f)
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = bottomBackWave,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            OceanBlue.copy(alpha = 0.09f),
                            SkyCyan.copy(alpha = 0.13f),
                            DiscordBlue.copy(alpha = 0.09f)
                        )
                    )
                )

                val bottomFrontWave = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.74f)
                    val step = w / 28f
                    var x = 0f
                    while (x <= w) {
                        val t = (x / w) * 2.5f * PI.toFloat()
                        val y = h * 0.74f + cos(t + wavePhase) * (h * 0.07f)
                        lineTo(x, y)
                        x += step
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = bottomFrontWave,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            SkyCyan.copy(alpha = 0.10f),
                            OceanBlue.copy(alpha = 0.14f)
                        )
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 36.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated rhythmic equalizer dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(0f, 1.3f, 2.6f, 3.9f).forEachIndexed { idx, offset ->
                        val bounce = (sin(dotPhase + offset) * 0.5f + 0.5f)
                        val widthDp = 8.dp + (12.dp * bounce)
                        val dotColor = when (idx % 3) {
                            0 -> OceanBlue
                            1 -> SkyCyan
                            else -> DiscordBlue
                        }
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(widthDp)
                                .clip(CircleShape)
                                .background(dotColor.copy(alpha = 0.45f + 0.55f * bounce))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Smooth progress bar track
                Box(
                    modifier = Modifier
                        .width(164.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(SoftBlue)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value.coerceIn(0.06f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(OceanBlue, SkyCyan, DiscordBlue)
                                )
                            )
                    )
                }
            }
        }
    }
}

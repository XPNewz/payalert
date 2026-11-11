package com.payalert.app.ui.screens.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payalert.app.ui.components.PayAlertLogoIcon
import com.payalert.app.ui.theme.DiscordBlue
import com.payalert.app.ui.theme.EmeraldAccent
import com.payalert.app.ui.theme.OceanBlue
import com.payalert.app.ui.theme.OceanBlueBorder
import com.payalert.app.ui.theme.OceanBlueLight
import com.payalert.app.ui.theme.TextMuted
import com.payalert.app.ui.theme.TextPrimary
import com.payalert.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IntroScreen(
    onIntroFinished: () -> Unit
) {
    val scaleAnim = remember { Animatable(0.55f) }
    val alphaAnim = remember { Animatable(0f) }
    val textAlphaAnim = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(22f) }

    // Continuous chime sonar wave & orbital ring motion
    val ambientTransition = rememberInfiniteTransition(label = "introAmbient")
    val orbitAngle by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val rippleProgress by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rippleProgress"
    )
    val dotPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dotPhase"
    )

    LaunchedEffect(Unit) {
        // Choreographed spring + slide entrance
        launch {
            alphaAnim.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        delay(280)
        launch {
            textAlphaAnim.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            textOffsetY.animateTo(0f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }

        delay(1850)
        onIntroFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFF1F6FF),
                        Color(0xFFFFFFFF)
                    )
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                onIntroFinished()
            },
        contentAlignment = Alignment.Center
    ) {
        // Dynamic Radar / Alert Chime Ripples behind the emblem
        Canvas(
            modifier = Modifier
                .size(320.dp)
                .alpha(alphaAnim.value)
        ) {
            val center = this.center
            val baseRadius = 56.dp.toPx()
            val maxRadius = size.minDimension * 0.48f

            // Ring 1
            val r1 = baseRadius + (maxRadius - baseRadius) * rippleProgress
            val a1 = (1f - rippleProgress) * 0.28f
            drawCircle(
                color = DiscordBlue.copy(alpha = a1),
                radius = r1,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // Ring 2 staggered 50% behind Ring 1
            val p2 = (rippleProgress + 0.5f) % 1f
            val r2 = baseRadius + (maxRadius - baseRadius) * p2
            val a2 = (1f - p2) * 0.22f
            drawCircle(
                color = OceanBlue.copy(alpha = a2),
                radius = r2,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Rotating specular orbital arc around the logo still
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        DiscordBlue.copy(alpha = 0.55f),
                        OceanBlue.copy(alpha = 0.75f),
                        Color.Transparent
                    )
                ),
                startAngle = orbitAngle,
                sweepAngle = 120f,
                useCenter = false,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                topLeft = androidx.compose.ui.geometry.Offset(
                    center.x - 66.dp.toPx(),
                    center.y - 66.dp.toPx()
                ),
                size = androidx.compose.ui.geometry.Size(132.dp.toPx(), 132.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(32.dp)
        ) {
            // Redesigned Frosted Emblem Showcase Still preserving original Discord Blue (#5865F2) logo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(scaleAnim.value)
                    .alpha(alphaAnim.value)
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color.White,
                    shadowElevation = 18.dp,
                    border = BorderStroke(1.5.dp, OceanBlueBorder),
                    modifier = Modifier.size(108.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFFFFFF),
                                        Color(0xFFF4F7FF)
                                    )
                                )
                            )
                    ) {
                        PayAlertLogoIcon(
                            tint = DiscordBlue,
                            modifier = Modifier.size(62.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Sliding & Fading Brand Name Lockup ("Pay" + "Alert")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = textOffsetY.value.dp)
                    .alpha(textAlphaAnim.value)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Pay",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.SansSerif,
                        color = TextPrimary,
                        letterSpacing = (-0.8).sp
                    )
                    Text(
                        text = "Alert",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.SansSerif,
                        color = DiscordBlue,
                        letterSpacing = (-0.8).sp
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Instant Group UPI Payment Alerts",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    letterSpacing = 0.2.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Clean Ocean Light Trust Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(OceanBlueLight)
                        .border(1.dp, OceanBlueBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Real-Time • Fast • Secure",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OceanBlue
                    )
                }
            }
        }

        // Bottom Dynamic Animated Dots + Tap Hint
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 42.dp)
                .alpha(textAlphaAnim.value)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 3) {
                    val dist = kotlin.math.abs(dotPhase - i)
                    val active = (1f - dist.coerceIn(0f, 1f))
                    Box(
                        modifier = Modifier
                            .size((7 + active * 3).dp)
                            .clip(CircleShape)
                            .background(DiscordBlue.copy(alpha = 0.25f + active * 0.75f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tap anywhere to continue",
                fontSize = 11.sp,
                color = TextMuted,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

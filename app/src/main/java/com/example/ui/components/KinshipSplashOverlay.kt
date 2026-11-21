package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.HearthWarmBronze
import com.example.ui.theme.HearthWarmGold
import kotlinx.coroutines.delay

@Composable
fun KinshipSplashOverlay(
    visible: Boolean,
    onFinish: () -> Unit
) {
    var contentEntered by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (visible) {
            contentEntered = true
            delay(1050)
            onFinish()
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (contentEntered) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "splashLogoScale"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (contentEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 420, delayMillis = 100),
        label = "splashTextAlpha"
    )
    val hintAlpha by animateFloatAsState(
        targetValue = if (contentEntered) 0.72f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = 320),
        label = "splashHintAlpha"
    )
    val dividerScale by animateFloatAsState(
        targetValue = if (contentEntered) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = 160, easing = FastOutSlowInEasing),
        label = "splashDividerScale"
    )

    val glowTransition = rememberInfiniteTransition(label = "splashGlow")
    val glowScale by glowTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashGlowScale"
    )
    val orbitAngle by glowTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splashOrbitAngle"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(140)),
        exit = fadeOut(animationSpec = tween(320)) + scaleOut(targetScale = 1.05f, animationSpec = tween(320))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF19120A),
                            Color(0xFF24180D),
                            Color(0xFF120C07)
                        )
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinish
                )
                .testTag("kinship_splash_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Subtle warm radial hearth glow behind emblem
            Box(
                modifier = Modifier
                    .size(290.dp)
                    .scale(glowScale)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HearthWarmGold.copy(alpha = 0.30f),
                                HearthWarmBronze.copy(alpha = 0.10f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.scale(logoScale)
                ) {
                    // Orbiting golden hearth halo ring
                    Canvas(
                        modifier = Modifier
                            .size(164.dp)
                            .rotate(orbitAngle)
                    ) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    HearthWarmGold.copy(alpha = 0.7f),
                                    Color.Transparent,
                                    HearthWarmBronze.copy(alpha = 0.5f),
                                    Color.Transparent
                                )
                            ),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(32.dp))
                            .border(1.5.dp, HearthWarmGold.copy(alpha = 0.42f), RoundedCornerShape(32.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_kinship_app_icon_1795237824649),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(132.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.app_title),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 5.sp,
                    color = Color.White,
                    modifier = Modifier.alpha(textAlpha)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Golden hairline accent
                Box(
                    modifier = Modifier
                        .width((108f * dividerScale).dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, HearthWarmGold, Color.Transparent)
                            ),
                            RoundedCornerShape(2.dp)
                        )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.5.sp,
                    color = HearthWarmGold,
                    modifier = Modifier.alpha(textAlpha)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Signature 3-dot family pulse emblem matching the app icon & TV banner
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.alpha(textAlpha)
                ) {
                    listOf(Color(0xFF10B981), Color(0xFF38BDF8), Color(0xFFF87171)).forEach { dotColor ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(dotColor, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                Text(
                    text = stringResource(R.string.splash_tap_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFD6C7BC),
                    modifier = Modifier.alpha(hintAlpha)
                )
            }
        }
    }
}

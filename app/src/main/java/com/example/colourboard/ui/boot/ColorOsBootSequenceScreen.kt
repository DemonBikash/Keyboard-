package com.example.colourboard.ui.boot

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BootCanvasWhite
import com.example.ui.theme.BootInkBlack
import com.example.ui.theme.BootSubtleSlate
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismViolet
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private data class NetworkNode(
    val angleDeg: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val phaseOffset: Float
)

/**
 * 4-step ColorOS 17 inspired boot & setup sequence:
 * Step 0: "Hello" (upper-left, rounded Fredoka, smooth fade + scale)
 * Step 1: "ColourBoard" (smooth transition in same upper-left slot)
 * Step 2: "ColourBoard" + vibrant blue-to-pink gradient tagline "A better experience for keyboard"
 * Step 3: Animated radial dots-and-lines constellation + "Update successful" + "Get started"
 */
@Composable
fun ColorOsBootSequenceScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var step by remember { mutableIntStateOf(0) }

    LaunchedEffect(step) {
        when (step) {
            0 -> {
                delay(1500)
                step = 1
            }
            1 -> {
                delay(1550)
                step = 2
            }
            2 -> {
                delay(2350)
                step = 3
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "boot_ambient")
    val gradientShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradient_shift"
    )

    val canvasInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BootCanvasWhite)
            .clickable(
                interactionSource = canvasInteraction,
                indication = null
            ) {
                if (step < 3) step += 1
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Subtle ColorOS prism atmosphere glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topRightCenter = Offset(size.width * (0.85f - 0.1f * gradientShift), size.height * 0.14f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PrismCyan.copy(alpha = if (step >= 2) 0.11f else 0.05f),
                        Color.Transparent
                    ),
                    center = topRightCenter,
                    radius = size.width * 0.72f
                ),
                center = topRightCenter,
                radius = size.width * 0.72f
            )
            val bottomLeftCenter = Offset(size.width * (0.18f + 0.12f * gradientShift), size.height * 0.88f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PrismPink.copy(alpha = if (step >= 2) 0.10f else 0.04f),
                        Color.Transparent
                    ),
                    center = bottomLeftCenter,
                    radius = size.width * 0.65f
                ),
                center = bottomLeftCenter,
                radius = size.width * 0.65f
            )
        }

        // Top-right skip button on steps 0..2
        if (step < 3) {
            TextButton(
                onClick = { step = 3 },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("boot_skip_button")
            ) {
                Text(
                    text = stringResource(R.string.boot_skip),
                    color = BootSubtleSlate,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            }
        }

        // Main 4-step content choreography
        AnimatedContent(
            targetState = step == 3,
            transitionSpec = {
                (fadeIn(tween(520)) + scaleIn(initialScale = 0.96f, animationSpec = tween(520)))
                    .togetherWith(fadeOut(tween(340)))
            },
            modifier = Modifier.fillMaxSize(),
            label = "boot_stage_switch"
        ) { isFinalStage ->
            if (!isFinalStage) {
                // Steps 1, 2, 3: Upper-left ColorOS 17 rounded typography choreography
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                ) {
                    Spacer(modifier = Modifier.height(112.dp))

                    AnimatedContent(
                        targetState = step == 0,
                        transitionSpec = {
                            (fadeIn(tween(480, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(480)) { it / 3 } +
                                scaleIn(initialScale = 0.92f, animationSpec = tween(480)))
                                .togetherWith(
                                    fadeOut(tween(300)) + slideOutVertically(tween(300)) { -it / 4 }
                                )
                        },
                        label = "hello_to_brand"
                    ) { showHello ->
                        Text(
                            text = if (showHello) {
                                stringResource(R.string.boot_step_hello)
                            } else {
                                stringResource(R.string.boot_step_brand)
                            },
                            style = TextStyle(
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (showHello) 46.sp else 42.sp,
                                lineHeight = 52.sp,
                                color = BootInkBlack,
                                letterSpacing = (-0.5).sp
                            ),
                            modifier = Modifier.testTag(if (showHello) "boot_hello_text" else "boot_brand_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Step 3: Vibrant ColorOS blue -> violet -> pink gradient tagline
                    AnimatedVisibility(
                        visible = step == 2,
                        enter = fadeIn(tween(560)) +
                            slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)) { 36 } +
                            scaleIn(initialScale = 0.95f, animationSpec = tween(500)),
                        exit = fadeOut(tween(240))
                    ) {
                        val taglineBrush = Brush.linearGradient(
                            colors = listOf(
                                PrismCyan,
                                PrismBlue,
                                PrismViolet,
                                PrismPink
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(720f + 180f * gradientShift, 120f)
                        )
                        Text(
                            text = stringResource(R.string.boot_step_tagline),
                            style = TextStyle(
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 28.sp,
                                lineHeight = 36.sp,
                                brush = taglineBrush
                            ),
                            modifier = Modifier.testTag("boot_tagline_text")
                        )
                    }
                }
            } else {
                // Step 4: Animated radial dots & lines motif + "Update successful" + "Get started"
                BootReadyStepView(
                    onGetStarted = onGetStarted,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Subtle step progress pill dots at the bottom (steps 0..2)
        if (step < 3) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
            ) {
                repeat(4) { index ->
                    val active = index == step
                    val pillWidth by animateDpAsState(
                        targetValue = if (active) 26.dp else 6.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                        label = "boot_dot_width_$index"
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(pillWidth)
                            .clip(CircleShape)
                            .background(
                                if (active) BootInkBlack else BootSubtleSlate.copy(alpha = 0.25f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun BootReadyStepView(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val expandProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        expandProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessLow
            )
        )
    }
    LaunchedEffect(Unit) {
        delay(220)
        textAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }

    val breatheTransition = rememberInfiniteTransition(label = "constellation_breathe")
    val breathePhase by breatheTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breathe_phase"
    )

    // Faithfully captures the organic 11-node radiating spoke network from Reference Screenshot 2
    val nodes = remember {
        listOf(
            NetworkNode(angleDeg = -148f, distanceFactor = 0.86f, radiusDp = 3.2f, phaseOffset = 0.0f),
            NetworkNode(angleDeg = -142f, distanceFactor = 0.74f, radiusDp = 4.2f, phaseOffset = 0.8f),
            NetworkNode(angleDeg = -135f, distanceFactor = 0.48f, radiusDp = 6.2f, phaseOffset = 1.4f),
            NetworkNode(angleDeg = -56f, distanceFactor = 0.78f, radiusDp = 3.6f, phaseOffset = 2.1f),
            NetworkNode(angleDeg = -14f, distanceFactor = 0.76f, radiusDp = 5.4f, phaseOffset = 2.7f),
            NetworkNode(angleDeg = -5f, distanceFactor = 0.98f, radiusDp = 5.0f, phaseOffset = 3.4f),
            NetworkNode(angleDeg = 18f, distanceFactor = 1.00f, radiusDp = 5.6f, phaseOffset = 4.0f),
            NetworkNode(angleDeg = 42f, distanceFactor = 0.42f, radiusDp = 4.6f, phaseOffset = 4.8f),
            NetworkNode(angleDeg = 76f, distanceFactor = 0.72f, radiusDp = 3.8f, phaseOffset = 5.3f),
            NetworkNode(angleDeg = 112f, distanceFactor = 0.48f, radiusDp = 6.8f, phaseOffset = 5.9f),
            NetworkNode(angleDeg = 160f, distanceFactor = 0.80f, radiusDp = 4.0f, phaseOffset = 1.1f)
        )
    }

    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.weight(0.9f))

        // Animated Dots & Lines Constellation Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .testTag("boot_constellation_canvas")
        ) {
            val center = Offset(size.width * 0.48f, size.height * 0.48f)
            val maxRadius = minOf(size.width * 0.44f, size.height * 0.46f)
            val p = expandProgress.value.coerceIn(0f, 1.15f)

            // Draw radiating fine hairline spokes
            nodes.forEach { node ->
                val rad = Math.toRadians(node.angleDeg.toDouble())
                val drift = sin(breathePhase + node.phaseOffset) * 4.dp.toPx()
                val dist = maxRadius * node.distanceFactor * p + drift
                val target = Offset(
                    x = center.x + (cos(rad) * dist).toFloat(),
                    y = center.y + (sin(rad) * dist).toFloat()
                )
                drawLine(
                    color = Color(0xFF8A95A8).copy(alpha = (0.58f * p).coerceIn(0f, 0.7f)),
                    start = center,
                    end = target,
                    strokeWidth = 1.35.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center hub node
            drawCircle(
                color = BootInkBlack,
                radius = 4.8.dp.toPx() * p.coerceAtMost(1f),
                center = center
            )

            // Outer ink nodes with subtle prism halo on pulse
            nodes.forEachIndexed { idx, node ->
                val rad = Math.toRadians(node.angleDeg.toDouble())
                val drift = sin(breathePhase + node.phaseOffset) * 4.dp.toPx()
                val dist = maxRadius * node.distanceFactor * p + drift
                val pos = Offset(
                    x = center.x + (cos(rad) * dist).toFloat(),
                    y = center.y + (sin(rad) * dist).toFloat()
                )
                val dotRadius = node.radiusDp.dp.toPx() * p.coerceAtMost(1.05f)
                if (idx % 3 == 0) {
                    drawCircle(
                        color = if (idx % 2 == 0) PrismCyan.copy(alpha = 0.16f) else PrismPink.copy(alpha = 0.16f),
                        radius = dotRadius * 1.9f,
                        center = pos
                    )
                }
                drawCircle(
                    color = BootInkBlack,
                    radius = dotRadius,
                    center = pos
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Ready status title ("Update successful")
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.alpha(textAlpha.value)
        ) {
            Text(
                text = stringResource(R.string.boot_step_ready),
                style = TextStyle(
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 31.sp,
                    color = BootInkBlack,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.testTag("boot_ready_title")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ColourBoard is ready to customize & type",
                style = TextStyle(
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = BootSubtleSlate,
                    textAlign = TextAlign.Center
                )
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        // Prominent "Get started" button
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            modifier = Modifier
                .alpha(textAlpha.value)
                .padding(bottom = 36.dp)
        ) {
            Button(
                onClick = onGetStarted,
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BootInkBlack,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 36.dp, vertical = 16.dp),
                modifier = Modifier
                    .height(54.dp)
                    .testTag("boot_get_started_button")
            ) {
                Text(
                    text = stringResource(R.string.boot_step_get_started),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
            }
        }
    }
}

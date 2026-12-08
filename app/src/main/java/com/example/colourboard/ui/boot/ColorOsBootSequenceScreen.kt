package com.example.colourboard.ui.boot

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.MintCanvasBg
import com.example.ui.theme.MintDotInactive
import com.example.ui.theme.MintHairline
import com.example.ui.theme.MintInkPrimary
import com.example.ui.theme.MintInkSecondary
import com.example.ui.theme.MintSurfaceWhite
import com.example.ui.theme.PineTeal
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismMint
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismViolet
import kotlinx.coroutines.delay

/**
 * Screen 1 — Minimalist Splash & Welcome Sequence matching the daylight mint-white mockup:
 * - Soft mint-alabaster canvas (#F7FAF9)
 * - Centered rounded white emblem tile with colorful rainbow-wave keyboard artwork & 3 color dots
 * - Crisp "ColourBoard" title + "A little colour in every conversation."
 * - 3 serene dot indicators in pine teal + soft sage, followed by a clean "Get started" pill CTA
 */
@Composable
fun ColorOsBootSequenceScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeDot by remember { mutableIntStateOf(0) }
    var showReadyButton by remember { mutableIntStateOf(0) }
    val emblemScale = remember { Animatable(0.88f) }
    val contentAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        emblemScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessLow)
        )
    }
    LaunchedEffect(Unit) {
        contentAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(Unit) {
        delay(650)
        activeDot = 1
        delay(650)
        activeDot = 2
        delay(450)
        showReadyButton = 1
    }

    val canvasInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MintCanvasBg)
            .clickable(
                interactionSource = canvasInteraction,
                indication = null
            ) {
                if (showReadyButton == 0) {
                    activeDot = 2
                    showReadyButton = 1
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (showReadyButton == 0) {
            TextButton(
                onClick = onGetStarted,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("boot_skip_button")
            ) {
                Text(
                    text = stringResource(R.string.boot_skip),
                    color = MintInkSecondary,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .alpha(contentAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(1f))

            // Iconic Rounded White App Emblem Tile matching Screen 1 of the mockup
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline.copy(alpha = 0.85f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(96.dp)
                    .scale(emblemScale.value)
                    .testTag("boot_emblem_tile")
            ) {
                ColourBoardPrismEmblemCanvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "ColourBoard",
                color = MintInkPrimary,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                letterSpacing = (-0.5).sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("boot_brand_text")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "A little colour in every conversation.",
                color = MintInkSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("boot_tagline_text")
            )

            Spacer(modifier = Modifier.height(28.dp))

            // 3 Minimal Dot Indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val dotColor by animateColorAsState(
                        targetValue = if (index == activeDot) PineTeal else MintDotInactive,
                        animationSpec = tween(260),
                        label = "splash_dot_$index"
                    )
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            AnimatedVisibility(
                visible = showReadyButton == 1,
                enter = fadeIn(tween(320)) + slideInVertically(tween(320)) { it / 3 },
                exit = fadeOut(tween(180))
            ) {
                Button(
                    onClick = onGetStarted,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PineTeal,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 34.dp)
                        .height(50.dp)
                        .testTag("boot_get_started_button")
                ) {
                    Text(
                        text = stringResource(R.string.boot_step_get_started),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp
                    )
                }
            }

            if (showReadyButton == 0) {
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }
}

/**
 * Custom vector artwork recreating the rounded rainbow-wave keyboard emblem + 3 color dots
 * from Screen 1 of the ColourBoard design mockup.
 */
@Composable
fun ColourBoardPrismEmblemCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Three delicate colored accent dots along the top center
        val dotY = h * 0.14f
        val dotRadius = w * 0.032f
        drawCircle(color = PrismPink, radius = dotRadius, center = Offset(w * 0.38f, dotY))
        drawCircle(color = PrismViolet, radius = dotRadius, center = Offset(w * 0.50f, dotY))
        drawCircle(color = PrismCyan, radius = dotRadius, center = Offset(w * 0.62f, dotY))

        // Inner soft rounded keycap frame
        val frameTop = h * 0.27f
        val frameLeft = w * 0.14f
        val frameW = w * 0.72f
        val frameH = h * 0.58f
        val radius = CornerRadius(w * 0.16f, w * 0.16f)

        drawRoundRect(
            color = Color(0xFFF6F9F8),
            topLeft = Offset(frameLeft, frameTop),
            size = Size(frameW, frameH),
            cornerRadius = radius
        )
        drawRoundRect(
            color = Color(0xFFDCE6E3),
            topLeft = Offset(frameLeft, frameTop),
            size = Size(frameW, frameH),
            cornerRadius = radius,
            style = Stroke(width = w * 0.025f)
        )

        // Flowing multicolored prism ribbons inside the keycap
        val ribbon1 = Path().apply {
            moveTo(frameLeft + frameW * 0.06f, frameTop + frameH * 0.62f)
            cubicTo(
                frameLeft + frameW * 0.34f, frameTop + frameH * 0.90f,
                frameLeft + frameW * 0.62f, frameTop + frameH * 0.22f,
                frameLeft + frameW * 0.94f, frameTop + frameH * 0.42f
            )
        }
        drawPath(
            path = ribbon1,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF47C572), PrismCyan, PrismBlue, PrismViolet),
                start = Offset(frameLeft, frameTop + frameH),
                end = Offset(frameLeft + frameW, frameTop)
            ),
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        )

        val ribbon2 = Path().apply {
            moveTo(frameLeft + frameW * 0.06f, frameTop + frameH * 0.74f)
            cubicTo(
                frameLeft + frameW * 0.38f, frameTop + frameH * 0.98f,
                frameLeft + frameW * 0.68f, frameTop + frameH * 0.44f,
                frameLeft + frameW * 0.94f, frameTop + frameH * 0.56f
            )
        }
        drawPath(
            path = ribbon2,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF2B632), Color(0xFF39C68D), PrismMint, PrismCyan),
                start = Offset(frameLeft, frameTop + frameH),
                end = Offset(frameLeft + frameW, frameTop + frameH * 0.4f)
            ),
            style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
        )
    }
}

package com.example.colourboard.ui.boot

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colourboard.root.RootCheckResult
import com.example.ui.theme.BootCanvasWhite
import com.example.ui.theme.BootInkBlack
import com.example.ui.theme.BootSubtleSlate
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismMint
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismViolet

/**
 * First Opening Page shown before/during initial setup:
 * "Are you using Root or No Root?"
 * Supports Magisk / KernelSU / APatch su grant flow with graceful non-root fallback.
 */
@Composable
fun RootModeChoiceScreen(
    isCheckingRoot: Boolean,
    lastRootResult: RootCheckResult?,
    onChooseRoot: () -> Unit,
    onChooseNoRoot: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "root_choice_glow")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BootCanvasWhite)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Subtle ColorOS 17 ambient prism atmosphere
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topCenter = Offset(size.width * (0.82f - 0.1f * drift), size.height * 0.12f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PrismCyan.copy(alpha = 0.12f), Color.Transparent),
                    center = topCenter,
                    radius = size.width * 0.72f
                ),
                center = topCenter,
                radius = size.width * 0.72f
            )
            val botCenter = Offset(size.width * (0.16f + 0.12f * drift), size.height * 0.88f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(PrismPink.copy(alpha = 0.11f), Color.Transparent),
                    center = botCenter,
                    radius = size.width * 0.68f
                ),
                center = botCenter,
                radius = size.width * 0.68f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Brand Pill
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, PrismCyan.copy(alpha = 0.35f)),
                shadowElevation = 2.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(PrismCyan, PrismViolet, PrismPink)))
                    )
                    Text(
                        text = "ColourBoard Setup",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = BootInkBlack
                    )
                }
            }

            // Headline: "Are you using Root or No Root?"
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Are you using Root or No Root?",
                    style = TextStyle(
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        color = BootInkBlack
                    ),
                    modifier = Modifier.testTag("root_choice_headline")
                )
                Text(
                    text = "Choose how ColourBoard should configure optional system tools. You can switch modes anytime in Studio Settings.",
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        color = BootSubtleSlate
                    )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Option 1: Use Root Card (Magisk / KernelSU / APatch)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(listOf(PrismCyan, PrismViolet, PrismPink))
                ),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(PrismCyan, PrismViolet)))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Use Root mode",
                                tint = Color.White,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Root",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = BootInkBlack
                            )
                            Text(
                                text = "Magisk · KernelSU · APatch",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = PrismViolet
                            )
                        }
                    }

                    Text(
                        text = "Unlocks one-tap screencap Screen OCR (tap to copy, long-press to paste) and root-assisted instant IME switching via su.",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = BootSubtleSlate
                    )

                    Button(
                        onClick = onChooseRoot,
                        enabled = !isCheckingRoot,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BootInkBlack,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("root_choice_use_root_button")
                    ) {
                        if (isCheckingRoot) {
                            CircularProgressIndicator(
                                color = PrismCyan,
                                strokeWidth = 2.4.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Checking su access…",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            )
                        } else {
                            Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Use Root (Request su)",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp
                            )
                        }
                    }

                    // Clear status feedback if Root check succeeded, failed, or was denied
                    AnimatedVisibility(
                        visible = lastRootResult != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut()
                    ) {
                        lastRootResult?.let { result ->
                            val isOk = result.granted
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isOk) PrismMint.copy(alpha = 0.14f) else PrismPink.copy(alpha = 0.10f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isOk) PrismMint.copy(alpha = 0.6f) else PrismPink.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("root_choice_status_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (isOk) PrismMint else PrismPink,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = result.message,
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = BootInkBlack
                                        )
                                    }

                                    if (!isOk) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = onChooseRoot,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .testTag("root_choice_retry_button")
                                            ) {
                                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Retry", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Button(
                                                onClick = onChooseNoRoot,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = PrismBlue,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .height(44.dp)
                                                    .testTag("root_choice_fallback_button")
                                            ) {
                                                Text("Continue No Root", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Option 2: No Root (Start Using) Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFD5DFEF)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(PrismCyan.copy(alpha = 0.16f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = "No Root mode",
                                tint = PrismBlue,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No Root (Start Using)",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = BootInkBlack
                            )
                            Text(
                                text = "Works on every Android 14 / 15 / 16+ device",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = BootSubtleSlate
                            )
                        }
                    }

                    Text(
                        text = "Skip root completely and use ColourBoard right away with ColorOS 17 Glass, custom sounds, 1h/5h smart suggestions, Quick Math, unlimited clipboard, and zero-root Photo OCR.",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = BootSubtleSlate
                    )

                    OutlinedButton(
                        onClick = onChooseNoRoot,
                        enabled = !isCheckingRoot,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, PrismBlue.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("root_choice_no_root_button")
                    ) {
                        Text(
                            text = "No Root (Start Using)",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = PrismBlue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

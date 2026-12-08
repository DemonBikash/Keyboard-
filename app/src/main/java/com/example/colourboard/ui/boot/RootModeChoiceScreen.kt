package com.example.colourboard.ui.boot

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colourboard.root.RootCheckResult
import com.example.ui.theme.MintCanvasBg
import com.example.ui.theme.MintChipBg
import com.example.ui.theme.MintHairline
import com.example.ui.theme.MintInkPrimary
import com.example.ui.theme.MintInkSecondary
import com.example.ui.theme.MintSoftTile
import com.example.ui.theme.MintStatusAlert
import com.example.ui.theme.MintSurfaceWhite
import com.example.ui.theme.PineTeal
import com.example.ui.theme.PineTealLight
import com.example.ui.theme.PlusJakartaFontFamily

/**
 * First Opening Setup Page styled in the minimalist mint-white & pine-teal aesthetic:
 * "Are you using Root or No Root?"
 * Supports Magisk / KernelSU / APatch su grant flow with zero-friction No Root setup.
 */
@Composable
fun RootModeChoiceScreen(
    isCheckingRoot: Boolean,
    lastRootResult: RootCheckResult?,
    onChooseRoot: () -> Unit,
    onChooseNoRoot: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MintCanvasBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Header matching Home screen
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(PineTeal)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = "ColourBoard logo",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = "ColourBoard",
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MintInkPrimary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Crisp Editorial Headline
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Are you using Root or No Root?",
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    lineHeight = 34.sp,
                    letterSpacing = (-0.5).sp,
                    color = MintInkPrimary,
                    modifier = Modifier.testTag("root_choice_headline")
                )
                Text(
                    text = "Choose how ColourBoard should set up optional system controls. You can switch anytime in Superuser tools.",
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = MintInkSecondary
                )
            }

            // Option 1: No Root (Recommended for any Android device)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No Root (Start Using)",
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = MintInkPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PineTealLight
                        ) {
                            Text(
                                text = "Works on any Android",
                                color = PineTeal,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Start right away with themes, custom per-key sounds, swipe typing, Quick Math, unlimited clipboard, 1h/5h smart suggestions, and zero-permission Photo OCR.",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = MintInkSecondary
                    )

                    Button(
                        onClick = onChooseNoRoot,
                        enabled = !isCheckingRoot,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PineTeal,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("root_choice_no_root_button")
                    ) {
                        Text(
                            text = "Continue without root",
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            // Option 2: Use Root (Magisk / KernelSU / APatch)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = "Superuser tools",
                            tint = PineTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Root (Superuser)",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = MintInkPrimary
                            )
                            Text(
                                text = "Magisk · KernelSU · APatch",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = MintInkSecondary
                            )
                        }
                    }

                    Text(
                        text = "Unlocks one-tap su screencap Screen OCR (tap to copy, hold to select blocks) and root-assisted instant keyboard switching.",
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = MintInkSecondary
                    )

                    OutlinedButton(
                        onClick = onChooseRoot,
                        enabled = !isCheckingRoot,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.2.dp, PineTeal),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("root_choice_use_root_button")
                    ) {
                        if (isCheckingRoot) {
                            CircularProgressIndicator(
                                color = PineTeal,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Requesting su access…",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                color = PineTeal
                            )
                        } else {
                            Text(
                                text = "Use Root (Request su)",
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = PineTeal
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = lastRootResult != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut()
                    ) {
                        lastRootResult?.let { result ->
                            val isOk = result.granted
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isOk) PineTealLight else MintSoftTile,
                                border = BorderStroke(
                                    1.dp,
                                    if (isOk) PineTeal.copy(alpha = 0.4f) else MintHairline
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
                                            tint = if (isOk) PineTeal else MintStatusAlert,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = result.message,
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = MintInkPrimary
                                        )
                                    }

                                    if (!isOk) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = onChooseRoot,
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(1.dp, MintHairline),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(42.dp)
                                                    .testTag("root_choice_retry_button")
                                            ) {
                                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = MintInkPrimary, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text("Retry", color = MintInkPrimary, fontSize = 13.sp)
                                            }
                                            Button(
                                                onClick = onChooseNoRoot,
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = PineTeal,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .weight(1.2f)
                                                    .height(42.dp)
                                                    .testTag("root_choice_fallback_button")
                                            ) {
                                                Text("Continue No Root", fontSize = 13.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Subtle privacy note matching mockup footer tone
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MintChipBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Your typing, custom sounds, and clipboard stay private on your device.",
                    color = MintInkSecondary,
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 12.5.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}

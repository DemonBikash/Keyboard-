package com.example.colourboard.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.colourboard.data.ColourBoardSettings
import com.example.ui.theme.MintChipBg
import com.example.ui.theme.MintDotInactive
import com.example.ui.theme.MintHairline
import com.example.ui.theme.MintInkPrimary
import com.example.ui.theme.MintInkSecondary
import com.example.ui.theme.MintSoftTile
import com.example.ui.theme.MintSurfaceWhite
import com.example.ui.theme.PineTeal
import com.example.ui.theme.PineTealLight
import com.example.ui.theme.PlusJakartaFontFamily

/**
 * Screen 3 — "Superuser tools" (Bottom Navigation Tab #2: Superuser / Root Settings)
 * Styled faithfully after the minimalist daylight mint-white & pine-teal mockup:
 * - Crisp white "Advanced access" notice banner
 * - "Root access" status header with live "Connected" / "Not connected" pill
 * - Grouped hairline-divided white settings card (Root su bridge, System-wide keyboard, Root Screen OCR)
 * - Soft-mist info callout card with "Open Root / No Root startup choice" link
 */
@Composable
fun RootSettingsTab(
    settings: ColourBoardSettings,
    imeIsDefault: Boolean,
    isCheckingRoot: Boolean,
    isRunningOcr: Boolean,
    onToggleRoot: (Boolean) -> Unit,
    onVerifyRoot: () -> Unit,
    onShowInputPicker: () -> Unit,
    onReopenRootChoice: () -> Unit,
    onRootAutoSwitchIme: () -> Unit,
    onRootScreenOcrInstant: () -> Unit,
    onRootScreenOcrOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rootActive = settings.rootFeaturesEnabled && settings.rootGranted

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Advanced Access Info Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = "Advanced access",
                        tint = MintInkPrimary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Advanced access",
                            color = MintInkPrimary,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "These options require root access and can affect system behavior.",
                            color = MintInkSecondary,
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }

        // 2. "Root access" Header Row with Status Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Root access",
                        color = MintInkPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    Surface(
                        onClick = onVerifyRoot,
                        enabled = !isCheckingRoot,
                        shape = RoundedCornerShape(50),
                        color = if (rootActive) PineTealLight else MintChipBg,
                        modifier = Modifier.testTag("root_status_badge")
                    ) {
                        Text(
                            text = when {
                                isCheckingRoot -> "Checking su…"
                                rootActive -> "Connected · ${settings.rootProviderLabel} · Verify"
                                else -> "Not connected · Tap to check"
                            },
                            color = if (rootActive) PineTeal else MintInkSecondary,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Text(
                    text = if (rootActive) {
                        "Root permission active via ${settings.rootProviderLabel}. Tap badge to re-verify su."
                    } else {
                        "Connect a rooted device (KernelSU-Next, KernelSU, Magisk, APatch) to unlock controls."
                    },
                    color = MintInkSecondary,
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 13.sp
                )
            }
        }

        // 3. Grouped White Root Controls Card with Hairline Dividers
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 1: Opt-In Root (su) Bridge Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isCheckingRoot) { onToggleRoot(!rootActive) }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Root (su) bridge",
                                color = MintInkPrimary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Enable Magisk, KernelSU, or APatch integration",
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 12.5.sp
                            )
                        }
                        if (isCheckingRoot) {
                            CircularProgressIndicator(
                                color = PineTeal,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Switch(
                                checked = rootActive,
                                onCheckedChange = onToggleRoot,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PineTeal,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MintDotInactive,
                                    uncheckedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("studio_root_opt_in_switch")
                            )
                        }
                    }

                    HorizontalDivider(color = MintHairline, thickness = 1.dp)

                    // Row 2: System-wide keyboard (su ime enable + set)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = rootActive) {
                                if (imeIsDefault) onShowInputPicker() else onRootAutoSwitchIme()
                            }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "System-wide keyboard",
                                color = if (rootActive) MintInkPrimary else MintInkPrimary.copy(alpha = 0.65f),
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (imeIsDefault) {
                                    "ColourBoard is active · Tap to switch keyboard"
                                } else {
                                    "Enable and switch default IME instantly via su"
                                },
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 12.5.sp
                            )
                        }
                        Switch(
                            checked = rootActive && imeIsDefault,
                            onCheckedChange = { wantEnable ->
                                if (!rootActive) return@Switch
                                if (wantEnable) onRootAutoSwitchIme() else onShowInputPicker()
                            },
                            enabled = rootActive,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PineTeal,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = MintDotInactive,
                                disabledUncheckedTrackColor = MintChipBg,
                                disabledUncheckedThumbColor = Color.White,
                                uncheckedBorderColor = Color.Transparent,
                                disabledUncheckedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.testTag("setup_root_auto_ime_button")
                        )
                    }

                    HorizontalDivider(color = MintHairline, thickness = 1.dp)

                    // Row 3: Root Screen Capture OCR (screencap)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Screen OCR overlay",
                                color = if (rootActive) MintInkPrimary else MintInkPrimary.copy(alpha = 0.65f),
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Capture any screen with su screencap and extract text blocks on-device",
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 12.5.sp
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onRootScreenOcrInstant,
                                enabled = rootActive && !isRunningOcr,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PineTeal,
                                    contentColor = Color.White,
                                    disabledContainerColor = MintChipBg,
                                    disabledContentColor = MintInkSecondary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("studio_root_ocr_test_btn")
                            ) {
                                Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isRunningOcr) "Scanning…" else "Quick Copy",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = onRootScreenOcrOverlay,
                                enabled = rootActive && !isRunningOcr,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (rootActive) PineTeal else MintHairline),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("studio_root_ocr_overlay_btn")
                            ) {
                                Icon(
                                    Icons.Filled.SelectAll,
                                    contentDescription = null,
                                    tint = if (rootActive) PineTeal else MintInkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Select Blocks",
                                    color = if (rootActive) PineTeal else MintInkSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Soft-Mist Root Info Card (matching bottom callout in Screen 3)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSoftTile,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "About root access",
                        color = MintInkPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp
                    )
                    Text(
                        text = "Root tools are completely optional and never required. Without root, ColourBoard uses Android's zero-permission Photo Picker OCR and standard keyboard setup.",
                        color = MintInkSecondary,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Open Root / No Root startup choice",
                        color = PineTeal,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onReopenRootChoice)
                            .padding(vertical = 4.dp)
                            .testTag("studio_reopen_root_choice_btn")
                    )
                }
            }
        }
    }
}

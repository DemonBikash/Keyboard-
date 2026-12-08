package com.example.colourboard.ui.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.colourboard.data.ColourBoardSettings
import com.example.colourboard.engine.AnalysisStatus
import com.example.ui.theme.MintChipBg
import com.example.ui.theme.MintDotInactive
import com.example.ui.theme.MintHairline
import com.example.ui.theme.MintInkPrimary
import com.example.ui.theme.MintInkSecondary
import com.example.ui.theme.MintKeyBorder
import com.example.ui.theme.MintSoftTile
import com.example.ui.theme.MintSurfaceWhite
import com.example.ui.theme.PineTeal
import com.example.ui.theme.PineTealLight
import com.example.ui.theme.PlusJakartaFontFamily

/**
 * Screen 2 — Minimalist Daylight Mint-White & Pine Teal Home Dashboard:
 * 1. "Make every tap yours" hero heading + subtitle
 * 2. Interactive circular-key Mini Keyboard Preview card with live suggestion ribbon
 * 3. Full-width Pine Teal pill CTA "Try your keyboard" (toggles live Playground + full ColourBoard deck)
 * 4. "Default keyboard" card with live Switch + "Working" / "Not Working" status pill
 * 5. "Your setup" two-column cards (Languages & Theme -> opens Theme & Sound Studio)
 * 6. "Make it yours" soft-mist action card (Everyday preferences & Superuser tools)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudioHomeTab(
    imeStatus: ImeActivationStatus,
    analysisStatus: AnalysisStatus,
    settings: ColourBoardSettings,
    isRunningOcr: Boolean,
    clipboardCount: Int,
    playground: InteractivePlaygroundController,
    showInAppDeck: Boolean,
    onToggleInAppDeck: (Boolean) -> Unit,
    onMiniKeyTap: () -> Unit,
    onOpenInputSettings: () -> Unit,
    onShowInputPicker: () -> Unit,
    onRootScreenOcr: (openOverlay: Boolean) -> Unit,
    onPhotoOcr: (openOverlay: Boolean) -> Unit,
    onCopySample: () -> Unit,
    onTriggerScreenshotChip: () -> Unit,
    onOpenThemesStudio: () -> Unit,
    onNavigateTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textFieldValue by playground.textField.collectAsStateWithLifecycle()
    val isWorking = imeStatus.isSelectedAsDefault
    var miniTyped by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (showInAppDeck) 16.dp else 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Hero Heading
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Make every tap yours",
                    color = MintInkPrimary,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Your keyboard is ready when you are.",
                    color = MintInkSecondary,
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 14.sp
                )
            }
        }

        // 2. Crisp Circular-Key Mini Keyboard Preview Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_mini_keyboard_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Suggestion ribbon pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MintSoftTile,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .clickable { miniTyped = "" }
                    ) {
                        Text(
                            text = if (miniTyped.isBlank()) "hey · sounds good · ☕" else "$miniTyped · sounds good · ✨",
                            color = MintInkSecondary,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    // Row 1: q w e r t y u i o p
                    MiniKeyRow(
                        keys = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                        onTap = { ch ->
                            onMiniKeyTap()
                            miniTyped = (miniTyped + ch).takeLast(14)
                        }
                    )
                    // Row 2: a s d f g h j k l
                    MiniKeyRow(
                        keys = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                        horizontalPadding = 12.dp,
                        onTap = { ch ->
                            onMiniKeyTap()
                            miniTyped = (miniTyped + ch).takeLast(14)
                        }
                    )
                    // Row 3: z x c v b n m
                    MiniKeyRow(
                        keys = listOf("z", "x", "c", "v", "b", "n", "m"),
                        horizontalPadding = 28.dp,
                        onTap = { ch ->
                            onMiniKeyTap()
                            miniTyped = (miniTyped + ch).takeLast(14)
                        }
                    )

                    // Minimal rounded space bar pill
                    Surface(
                        onClick = {
                            onMiniKeyTap()
                            miniTyped = if (miniTyped.isNotBlank()) "$miniTyped " else ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MintSoftTile,
                        border = BorderStroke(1.dp, MintKeyBorder),
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .height(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "space",
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // 3. Full-width Pine Teal CTA Pill Button ("Try your keyboard")
        item {
            Button(
                onClick = { onToggleInAppDeck(!showInAppDeck) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PineTeal,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_try_keyboard_button")
            ) {
                Text(
                    text = if (showInAppDeck) "Close keyboard playground" else "Try your keyboard",
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }

        // Expandable Live Typing Playground (appears cleanly when user taps "Try your keyboard")
        item {
            AnimatedVisibility(
                visible = showInAppDeck,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(140)) + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MintSurfaceWhite,
                    border = BorderStroke(1.dp, MintHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Live Typing Playground",
                            color = MintInkPrimary,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        OutlinedTextField(
                            value = textFieldValue,
                            onValueChange = { playground.onExternalTextChange(it) },
                            placeholder = {
                                Text(
                                    text = "Swipe letters, type 25+75=, or test backspace swipe…",
                                    color = MintInkSecondary,
                                    fontSize = 13.sp
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PineTeal,
                                unfocusedBorderColor = MintHairline,
                                focusedContainerColor = MintSoftTile.copy(alpha = 0.45f),
                                unfocusedContainerColor = MintSoftTile.copy(alpha = 0.45f),
                                focusedTextColor = MintInkPrimary,
                                unfocusedTextColor = MintInkPrimary
                            ),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_playground_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (settings.rootFeaturesEnabled && settings.rootGranted) {
                                Surface(
                                    shape = CircleShape,
                                    color = PineTealLight,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .combinedClickable(
                                            enabled = !isRunningOcr,
                                            onClick = { onRootScreenOcr(false) },
                                            onLongClick = { onRootScreenOcr(true) }
                                        )
                                        .testTag("playground_root_ocr_btn")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = PineTeal, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = if (isRunningOcr) "Scanning…" else "Root OCR",
                                            color = PineTeal,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = MintSoftTile,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(enabled = !isRunningOcr) { onPhotoOcr(true) }
                                    .testTag("playground_photo_ocr_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Filled.DocumentScanner, contentDescription = null, tint = PineTeal, modifier = Modifier.size(15.dp))
                                    Text("Photo OCR", color = MintInkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                            Surface(
                                onClick = onCopySample,
                                shape = CircleShape,
                                color = MintSoftTile,
                                modifier = Modifier.testTag("playground_copy_sample_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = PineTeal, modifier = Modifier.size(15.dp))
                                    Text("Test Copy ($clipboardCount)", color = MintInkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                            Surface(
                                onClick = onTriggerScreenshotChip,
                                shape = CircleShape,
                                color = MintSoftTile,
                                modifier = Modifier.testTag("playground_screenshot_chip_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(Icons.Filled.Image, contentDescription = null, tint = PineTeal, modifier = Modifier.size(15.dp))
                                    Text("Screenshot Chip", color = MintInkPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. "Default keyboard" Card with Switch & Live "Working" / "Not Working" Pill
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (imeStatus.isEnabledInSystem) onShowInputPicker() else onOpenInputSettings()
                    }
                    .testTag("home_set_default_app_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Default keyboard",
                                color = MintInkPrimary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.5.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Use ColourBoard as your default keyboard",
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 13.sp
                            )
                        }
                        Switch(
                            checked = isWorking,
                            onCheckedChange = {
                                if (imeStatus.isEnabledInSystem) onShowInputPicker() else onOpenInputSettings()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PineTeal,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = MintDotInactive,
                                uncheckedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.testTag("home_default_keyboard_switch")
                        )
                    }

                    // Live Working / Not Working status pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isWorking) PineTealLight else MintChipBg,
                            modifier = Modifier.testTag("home_working_status_badge")
                        ) {
                            Text(
                                text = if (isWorking) "Working" else "Not Working",
                                color = if (isWorking) PineTeal else MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                            )
                        }
                        if (!isWorking && imeStatus.isEnabledInSystem) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = PineTealLight
                            ) {
                                Text(
                                    text = "Enabled · Tap to select",
                                    color = PineTeal,
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isWorking) {
                            "ColourBoard is active across your Android apps."
                        } else {
                            "To activate it on Android, enable ColourBoard in Settings → System → Keyboard, then choose it as default."
                        },
                        color = MintInkSecondary,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // 5. "Your setup" Two-Column Cards (Languages + Theme)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Your setup",
                    color = MintInkPrimary,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 2.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SetupMiniCard(
                        icon = Icons.Outlined.Language,
                        title = "Languages",
                        subtitle = "English (US) · ${analysisStatus.wordsAnalyzed} words",
                        onClick = { onNavigateTab(2) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_setup_languages_card")
                    )
                    SetupMiniCard(
                        icon = Icons.Outlined.Palette,
                        title = "Theme",
                        subtitle = "${settings.themeMode.label} · Sound & glow",
                        onClick = onOpenThemesStudio,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_setup_theme_card")
                    )
                }
            }
        }

        // 6. "Make it yours" Soft-Mist Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSoftTile,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Make it yours",
                        color = MintInkPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )

                    MakeItYoursRow(
                        icon = Icons.Outlined.Tune,
                        title = "Everyday preferences",
                        subtitle = "Safe controls for anyone",
                        onClick = { onNavigateTab(2) },
                        tag = "home_everyday_prefs_row"
                    )

                    HorizontalDivider(color = MintHairline.copy(alpha = 0.8f), thickness = 1.dp)

                    MakeItYoursRow(
                        icon = Icons.Filled.Build,
                        title = "Superuser tools",
                        subtitle = if (settings.rootFeaturesEnabled && settings.rootGranted) {
                            "Connected · ${settings.rootProviderLabel}"
                        } else {
                            "Advanced root-only controls"
                        },
                        onClick = { onNavigateTab(1) },
                        tag = "home_superuser_tools_row"
                    )
                }
            }
        }

        // 7. Subtle Footer Caption
        item {
            Text(
                text = "System color adapts to your Android appearance.",
                color = MintInkSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun MiniKeyRow(
    keys: List<String>,
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
    onTap: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        keys.forEach { key ->
            Surface(
                onClick = { onTap(key) },
                shape = CircleShape,
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintKeyBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(31.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = key,
                        color = MintInkPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupMiniCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MintSurfaceWhite,
        border = BorderStroke(1.dp, MintHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MintInkPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    color = MintInkPrimary,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = subtitle,
                color = MintInkSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MakeItYoursRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MintInkPrimary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MintInkPrimary,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp
            )
            Text(
                text = subtitle,
                color = MintInkSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontSize = 12.5.sp
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MintInkSecondary,
            modifier = Modifier.size(19.dp)
        )
    }
}

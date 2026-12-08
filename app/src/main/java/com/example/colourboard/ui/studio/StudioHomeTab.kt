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
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.North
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.colourboard.data.ColourBoardSettings
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.data.KeyboardThemeMode
import com.example.colourboard.engine.AnalysisStatus
import com.example.colourboard.ime.KeyboardThemePalette
import com.example.colourboard.ime.rememberKeyboardThemePalette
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
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismViolet

/**
 * Screen 2 — Minimalist Daylight Mint-White & Pine Teal Home Dashboard:
 * 1. "Make every tap yours" hero heading + subtitle
 * 2. Live colorful ColourBoard keyboard preview reflecting your real active Dynamic Color / theme
 *    with uniform key proportions, Shift/Backspace/Enter pills, and quick color theme switcher
 * 3. Full-width Pine Teal pill CTA "Try your keyboard" (opens live Playground + full ColourBoard deck)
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
    onMiniKeyFeedback: (KeyCategory) -> Unit,
    onSelectTheme: (KeyboardThemeMode) -> Unit,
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
    var miniUpper by remember { mutableStateOf(false) }
    var miniSymbols by remember { mutableStateOf(false) }

    // Live keyboard palette (with Material You Dynamic Color!) matching the real active IME
    val liveKbPalette = rememberKeyboardThemePalette(
        mode = settings.themeMode,
        dynamicColorEnabled = settings.dynamicColorEnabled
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 4.dp,
            bottom = if (showInAppDeck) 16.dp else 118.dp
        ),
        verticalArrangement = Arrangement.spacedBy(15.dp)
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

        // 2. Live Colorful Keyboard Preview Card (mirrors the real active ColourBoard IME)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiveHomeKeyboardPreviewCard(
                    palette = liveKbPalette,
                    typedText = miniTyped,
                    isUpper = miniUpper,
                    isSymbols = miniSymbols,
                    onTapChar = { ch ->
                        onMiniKeyFeedback(KeyCategory.SMALL_KEYS)
                        val out = if (!miniSymbols && miniUpper) ch.uppercase() else ch
                        miniTyped = (miniTyped + out).takeLast(18)
                        if (!miniSymbols) miniUpper = false
                    },
                    onShiftTap = {
                        onMiniKeyFeedback(KeyCategory.LARGE_KEYS)
                        if (!miniSymbols) miniUpper = !miniUpper
                    },
                    onToggleSymbols = {
                        onMiniKeyFeedback(KeyCategory.LARGE_KEYS)
                        miniSymbols = !miniSymbols
                        if (miniSymbols) miniUpper = false
                    },
                    onBackspaceTap = {
                        onMiniKeyFeedback(KeyCategory.BACKSPACE)
                        if (miniTyped.isNotEmpty()) miniTyped = miniTyped.dropLast(1)
                    },
                    onSpaceTap = {
                        onMiniKeyFeedback(KeyCategory.SPACEBAR)
                        miniTyped = if (miniTyped.isNotBlank()) "$miniTyped " else ""
                    },
                    onEnterTap = {
                        onMiniKeyFeedback(KeyCategory.LARGE_KEYS)
                        miniTyped = ""
                    },
                    onClearSuggestion = { miniTyped = "" }
                )

                // Quick Theme & Dynamic Color Swatch Selector directly under the preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KeyboardThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        val swatchBrush = when (mode) {
                            KeyboardThemeMode.DYNAMIC -> Brush.linearGradient(listOf(liveKbPalette.enterStart, liveKbPalette.enterEnd))
                            KeyboardThemeMode.MINT_TEAL -> Brush.linearGradient(listOf(PineTeal, Color(0xFF39B79F)))
                            KeyboardThemeMode.PRISM_COLOR -> Brush.linearGradient(listOf(PrismCyan, PrismViolet, PrismPink))
                            KeyboardThemeMode.GLASS -> Brush.linearGradient(listOf(Color(0xFF1A2D50), PrismViolet))
                            KeyboardThemeMode.LIGHT -> Brush.linearGradient(listOf(Color(0xFFE5EFFC), PrismBlue))
                            KeyboardThemeMode.DARK -> Brush.linearGradient(listOf(Color(0xFF1A2338), Color(0xFF0B101D)))
                        }
                        Surface(
                            onClick = { onSelectTheme(mode) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) PineTealLight else MintSurfaceWhite,
                            border = BorderStroke(
                                width = if (selected) 1.4.dp else 1.dp,
                                color = if (selected) PineTeal else MintHairline
                            ),
                            modifier = Modifier.testTag("home_theme_chip_${mode.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(swatchBrush)
                                        .border(0.6.dp, Color.Black.copy(alpha = 0.12f), CircleShape)
                                )
                                Text(
                                    text = mode.label,
                                    color = if (selected) PineTeal else MintInkPrimary,
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 11.5.sp
                                )
                            }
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

        // Expandable Live Typing Playground (appears when user taps "Try your keyboard")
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
                        subtitle = "${settings.themeMode.label} · Gboard sound",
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
                text = "Dynamic color adapts to your Android wallpaper.",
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

/**
 * Crisp, properly proportioned, colorful mini keyboard preview that faithfully renders
 * the user's real active ColourBoard theme + Dynamic Color palette with Shift, Backspace,
 * ?123, Spacebar, and Gradient Enter keys.
 */
@Composable
private fun LiveHomeKeyboardPreviewCard(
    palette: KeyboardThemePalette,
    typedText: String,
    isUpper: Boolean,
    isSymbols: Boolean,
    onTapChar: (String) -> Unit,
    onShiftTap: () -> Unit,
    onToggleSymbols: () -> Unit,
    onBackspaceTap: () -> Unit,
    onSpaceTap: () -> Unit,
    onEnterTap: () -> Unit,
    onClearSuggestion: () -> Unit
) {
    val keyGap = 4.dp
    val keyH = 31.dp
    val pillShape = RoundedCornerShape(50)
    val row1 = if (isSymbols) {
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    } else {
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    }
    val row2 = if (isSymbols) {
        listOf("@", "#", "$", "_", "&", "-", "+", "(", ")")
    } else {
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    }
    val row3 = if (isSymbols) {
        listOf("*", "\"", "'", ":", ";", "!", "?")
    } else {
        listOf("z", "x", "c", "v", "b", "n", "m")
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, palette.keyBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.verticalGradient(listOf(palette.deckTop, palette.deckBottom)))
            .testTag("home_mini_keyboard_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Signature Full-Pill Suggestion Ribbon matching the live bubble keyboard
            Surface(
                onClick = onClearSuggestion,
                shape = pillShape,
                color = palette.suggestionBg,
                border = BorderStroke(0.8.dp, palette.keyBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chips = if (typedText.isBlank()) {
                        listOf("hey", "sounds good", "☕")
                    } else {
                        listOf(typedText, "sounds good", "☕")
                    }
                    chips.forEachIndexed { idx, chip ->
                        if (idx > 0) {
                            Text(
                                text = "  ·  ",
                                color = palette.subText.copy(alpha = 0.6f),
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = chip,
                            color = if (idx == 0 && typedText.isNotBlank()) palette.accentChipText else palette.subText,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = if (idx == 0 && typedText.isNotBlank()) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Row 1: q - p (or 1 - 0 in symbols mode)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                row1.forEach { key ->
                    val label = if (!isSymbols && isUpper) key.uppercase() else key
                    PreviewKeyCap(
                        label = label,
                        palette = palette,
                        shape = pillShape,
                        height = keyH,
                        onClick = { onTapChar(key) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 2: a - l (or symbols row 2 with balanced indent)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(keyGap)
            ) {
                row2.forEach { key ->
                    val label = if (!isSymbols && isUpper) key.uppercase() else key
                    PreviewKeyCap(
                        label = label,
                        palette = palette,
                        shape = pillShape,
                        height = keyH,
                        onClick = { onTapChar(key) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 3: Shift pill + z - m (or symbols row 3) + Backspace pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = if (isSymbols) onToggleSymbols else onShiftTap,
                    shape = pillShape,
                    color = if (!isSymbols && isUpper) palette.accentChipBg else palette.functionKeyBg,
                    border = BorderStroke(0.9.dp, palette.keyBorder),
                    modifier = Modifier
                        .weight(1.42f)
                        .height(keyH)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isSymbols) {
                            Text(
                                text = "ABC",
                                color = palette.keyText,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.5.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.North,
                                contentDescription = "Shift",
                                tint = if (isUpper) palette.accentChipText else palette.keyText,
                                modifier = Modifier.size(14.5.dp)
                            )
                        }
                    }
                }

                row3.forEach { key ->
                    val label = if (!isSymbols && isUpper) key.uppercase() else key
                    PreviewKeyCap(
                        label = label,
                        palette = palette,
                        shape = pillShape,
                        height = keyH,
                        onClick = { onTapChar(key) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    onClick = onBackspaceTap,
                    shape = pillShape,
                    color = palette.functionKeyBg,
                    border = BorderStroke(0.9.dp, palette.keyBorder),
                    modifier = Modifier
                        .weight(1.42f)
                        .height(keyH)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                            contentDescription = "Backspace",
                            tint = palette.keyText,
                            modifier = Modifier.size(14.5.dp)
                        )
                    }
                }
            }

            // Row 4: ?123 / ABC pill + , + soft-tinted space pill + . + Gradient Enter pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleSymbols,
                    shape = pillShape,
                    color = if (isSymbols) palette.accentChipBg else palette.functionKeyBg,
                    border = BorderStroke(0.9.dp, palette.keyBorder),
                    modifier = Modifier
                        .weight(1.45f)
                        .height(keyH)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isSymbols) "ABC" else "?123",
                            color = if (isSymbols) palette.accentChipText else palette.keyText,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp
                        )
                    }
                }

                PreviewKeyCap(
                    label = ",",
                    palette = palette,
                    shape = pillShape,
                    height = keyH,
                    isFunction = true,
                    onClick = { onTapChar(",") },
                    modifier = Modifier.weight(0.85f)
                )

                Surface(
                    onClick = onSpaceTap,
                    shape = pillShape,
                    color = palette.suggestionBg,
                    border = BorderStroke(0.9.dp, palette.keyBorder),
                    modifier = Modifier
                        .weight(4.1f)
                        .height(keyH)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "space",
                            color = palette.subText,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp
                        )
                    }
                }

                PreviewKeyCap(
                    label = ".",
                    palette = palette,
                    shape = pillShape,
                    height = keyH,
                    isFunction = true,
                    onClick = { onTapChar(".") },
                    modifier = Modifier.weight(0.85f)
                )

                Surface(
                    onClick = onEnterTap,
                    shape = pillShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .weight(1.45f)
                        .height(keyH)
                        .clip(pillShape)
                        .background(Brush.linearGradient(listOf(palette.enterStart, palette.enterEnd)))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "Enter",
                            tint = palette.enterText,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewKeyCap(
    label: String,
    palette: KeyboardThemePalette,
    shape: RoundedCornerShape,
    height: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFunction: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = if (isFunction) palette.functionKeyBg else palette.keyBg,
        border = BorderStroke(0.9.dp, palette.keyBorder),
        modifier = modifier.height(height)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = palette.keyText,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            )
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

package com.example.colourboard.ime

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.North
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import com.example.colourboard.data.AutoClearTimer
import com.example.colourboard.data.ClipboardEntry
import com.example.colourboard.data.ColourBoardSettings
import com.example.colourboard.data.KeyboardThemeMode
import com.example.colourboard.engine.SwipeTypingEngine
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PineTeal
import com.example.ui.theme.PineTealDark
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismMint
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismViolet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

data class KeyboardThemePalette(
    val deckTop: Color,
    val deckBottom: Color,
    val keyBg: Color,
    val keyBorder: Color,
    val functionKeyBg: Color,
    val keyText: Color,
    val subText: Color,
    val suggestionBg: Color,
    val accentChipBg: Color,
    val accentChipText: Color,
    val livePillBg: Color,
    val livePillText: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val enterStart: Color = PrismCyan,
    val enterEnd: Color = PrismPink,
    val enterText: Color = Color.White
)

@Composable
fun rememberKeyboardThemePalette(
    mode: KeyboardThemeMode,
    dynamicColorEnabled: Boolean = true
): KeyboardThemePalette {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()

    // Real Android 12+ Material You Dynamic Color synced to device wallpaper
    if (mode == KeyboardThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val scheme = remember(context, systemDark) {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        return remember(scheme, systemDark) {
            if (systemDark) {
                KeyboardThemePalette(
                    deckTop = scheme.surfaceContainerLowest,
                    deckBottom = scheme.surfaceContainerLow,
                    keyBg = scheme.surfaceContainerHigh,
                    keyBorder = scheme.outlineVariant.copy(alpha = 0.55f),
                    functionKeyBg = scheme.secondaryContainer.copy(alpha = 0.72f),
                    keyText = scheme.onSurface,
                    subText = scheme.onSurfaceVariant,
                    suggestionBg = scheme.surfaceContainer,
                    accentChipBg = scheme.primaryContainer,
                    accentChipText = scheme.onPrimaryContainer,
                    livePillBg = scheme.inverseSurface,
                    livePillText = scheme.inverseOnSurface,
                    glowPrimary = scheme.primary,
                    glowSecondary = scheme.tertiary,
                    enterStart = scheme.primary,
                    enterEnd = scheme.tertiary,
                    enterText = scheme.onPrimary
                )
            } else {
                KeyboardThemePalette(
                    deckTop = scheme.surfaceContainerLowest,
                    deckBottom = scheme.surfaceContainerLow,
                    keyBg = Color.White,
                    keyBorder = scheme.outlineVariant.copy(alpha = 0.72f),
                    functionKeyBg = scheme.secondaryContainer.copy(alpha = 0.55f),
                    keyText = scheme.onSurface,
                    subText = scheme.onSurfaceVariant,
                    suggestionBg = scheme.surfaceContainerHigh.copy(alpha = 0.78f),
                    accentChipBg = scheme.primaryContainer,
                    accentChipText = scheme.onPrimaryContainer,
                    livePillBg = scheme.inverseSurface,
                    livePillText = scheme.inverseOnSurface,
                    glowPrimary = scheme.primary,
                    glowSecondary = scheme.tertiary,
                    enterStart = scheme.primary,
                    enterEnd = scheme.tertiary,
                    enterText = scheme.onPrimary
                )
            }
        }
    }

    val base = remember(mode, systemDark) { paletteForTheme(mode, systemDark) }
    if (dynamicColorEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && mode != KeyboardThemeMode.MINT_TEAL && mode != KeyboardThemeMode.PRISM_COLOR) {
        val scheme = remember(context, systemDark) {
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        return remember(base, scheme) {
            base.copy(
                accentChipBg = scheme.primaryContainer,
                accentChipText = scheme.onPrimaryContainer,
                glowPrimary = scheme.primary,
                glowSecondary = scheme.tertiary,
                enterStart = scheme.primary,
                enterEnd = scheme.tertiary,
                enterText = scheme.onPrimary
            )
        }
    }
    return base
}

fun paletteForTheme(mode: KeyboardThemeMode, systemDark: Boolean = false): KeyboardThemePalette = when (mode) {
    KeyboardThemeMode.DYNAMIC -> if (systemDark) {
        KeyboardThemePalette(
            deckTop = Color(0xFF101918),
            deckBottom = Color(0xFF0C1413),
            keyBg = Color(0xFF1A2826),
            keyBorder = Color(0x408CE0D1),
            functionKeyBg = Color(0xFF203834),
            keyText = Color(0xFFEAF7F5),
            subText = Color(0xFF9AC0B8),
            suggestionBg = Color(0xFF172523),
            accentChipBg = Color(0xFF1E4E46),
            accentChipText = Color(0xFFBDF5EA),
            livePillBg = Color(0xFF236E63),
            livePillText = Color.White,
            glowPrimary = PrismMint,
            glowSecondary = PrismCyan,
            enterStart = PineTeal,
            enterEnd = Color(0xFF2CA58D),
            enterText = Color.White
        )
    } else {
        KeyboardThemePalette(
            deckTop = Color(0xFFFFFFFF),
            deckBottom = Color(0xFFF6FAF9),
            keyBg = Color(0xFFFFFFFF),
            keyBorder = Color(0xFFD5E2DF),
            functionKeyBg = Color(0xFFEBF3F1),
            keyText = Color(0xFF122321),
            subText = Color(0xFF566B67),
            suggestionBg = Color(0xFFEDF4F2),
            accentChipBg = Color(0xFFD5EFE8),
            accentChipText = PineTealDark,
            livePillBg = PineTeal,
            livePillText = Color.White,
            glowPrimary = PineTeal,
            glowSecondary = Color(0xFF2FA38F),
            enterStart = PineTeal,
            enterEnd = Color(0xFF2D8C7E),
            enterText = Color.White
        )
    }
    KeyboardThemeMode.MINT_TEAL -> KeyboardThemePalette(
        deckTop = Color(0xFFFFFFFF),
        deckBottom = Color(0xFFF4FAF8),
        keyBg = Color(0xFFFFFFFF),
        keyBorder = Color(0xFFD3E3DF),
        functionKeyBg = Color(0xFFEAF3F1),
        keyText = Color(0xFF122321),
        subText = Color(0xFF4F6B66),
        suggestionBg = Color(0xFFEDF5F3),
        accentChipBg = Color(0xFFD2EFE7),
        accentChipText = PineTealDark,
        livePillBg = PineTeal,
        livePillText = Color.White,
        glowPrimary = PineTeal,
        glowSecondary = Color(0xFF2FA38F),
        enterStart = PineTeal,
        enterEnd = Color(0xFF2B8E7F),
        enterText = Color.White
    )
    KeyboardThemeMode.PRISM_COLOR -> KeyboardThemePalette(
        deckTop = Color(0xFFFCFBFF),
        deckBottom = Color(0xFFF6F1FC),
        keyBg = Color(0xFFFFFFFF),
        keyBorder = Color(0xFFDCD6F5),
        functionKeyBg = Color(0xFFEEEAFE),
        keyText = Color(0xFF1A1633),
        subText = Color(0xFF61598A),
        suggestionBg = Color(0xFFF1EDFE),
        accentChipBg = Color(0xFFE1DAFF),
        accentChipText = Color(0xFF3A258C),
        livePillBg = Color(0xFF251D4A),
        livePillText = Color.White,
        glowPrimary = PrismViolet,
        glowSecondary = PrismPink,
        enterStart = PrismCyan,
        enterEnd = PrismPink,
        enterText = Color.White
    )
    KeyboardThemeMode.LIGHT -> KeyboardThemePalette(
        deckTop = Color(0xFFFFFFFF),
        deckBottom = Color(0xFFF2F6FD),
        keyBg = Color(0xFFFFFFFF),
        keyBorder = Color(0xFFD5E1F4),
        functionKeyBg = Color(0xFFE8F0FC),
        keyText = Color(0xFF101624),
        subText = Color(0xFF56688A),
        suggestionBg = Color(0xFFECF2FC),
        accentChipBg = Color(0xFFD5E8FF),
        accentChipText = Color(0xFF0A3A70),
        livePillBg = Color(0xFF111827),
        livePillText = Color(0xFFFFFFFF),
        glowPrimary = PrismBlue,
        glowSecondary = PrismCyan,
        enterStart = PrismBlue,
        enterEnd = PrismViolet,
        enterText = Color.White
    )
    KeyboardThemeMode.DARK -> KeyboardThemePalette(
        deckTop = Color(0xFF101624),
        deckBottom = Color(0xFF0A0F1A),
        keyBg = Color(0xFF1B2438),
        keyBorder = Color(0x3D64B5F6),
        functionKeyBg = Color(0xFF22304C),
        keyText = Color(0xFFF3F6FF),
        subText = Color(0xFF8EA1C4),
        suggestionBg = Color(0xFF172033),
        accentChipBg = Color(0xFF1B3A63),
        accentChipText = Color(0xFFBBE4FF),
        livePillBg = Color(0xFF1D2842),
        livePillText = Color(0xFFF8FAFF),
        glowPrimary = PrismCyan,
        glowSecondary = PrismPink,
        enterStart = PrismCyan,
        enterEnd = PrismViolet,
        enterText = Color.White
    )
    KeyboardThemeMode.GLASS -> KeyboardThemePalette(
        deckTop = Color(0xEB14233C),
        deckBottom = Color(0xF2231B44),
        keyBg = Color(0x36FFFFFF),
        keyBorder = Color(0x52FFFFFF),
        functionKeyBg = Color(0x4A4A6FA5),
        keyText = Color(0xFFFFFFFF),
        subText = Color(0xFFC7D4F0),
        suggestionBg = Color(0x2AFFFFFF),
        accentChipBg = Color(0x4D38B6FF),
        accentChipText = Color(0xFFFFFFFF),
        livePillBg = Color(0xEB0E172A),
        livePillText = Color(0xFFFFFFFF),
        glowPrimary = PrismCyan,
        glowSecondary = PrismPink,
        enterStart = PrismCyan,
        enterEnd = PrismPink,
        enterText = Color.White
    )
}

/**
 * Complete Gboard-ergonomic, Dynamic Color & ColorOS 17 styled ColourBoard Keyboard Root composable.
 * Features exact under-finger touch glow, continuous glide/swipe typing with glowing prism trail,
 * Gboard-style backspace word-selection swipe, OCR block selection overlay, and smooth animations.
 */
@Composable
fun ColourBoardKeyboardRoot(
    uiState: KeyboardUiState,
    settings: ColourBoardSettings,
    clipboardEntries: List<ClipboardEntry>,
    onSelectAutoClear: (AutoClearTimer) -> Unit,
    listener: KeyboardActionListener,
    applyNavBarInsets: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = rememberKeyboardThemePalette(
        mode = settings.themeMode,
        dynamicColorEnabled = settings.dynamicColorEnabled
    )
    val scope = rememberCoroutineScope()

    // Exact deck-relative coordinates for ambient touch glow pulse
    var deckWindowOrigin by remember { mutableStateOf(Offset.Zero) }
    var lastTouchOffset by remember { mutableStateOf(Offset.Unspecified) }
    val deckGlowAlpha = remember { Animatable(0f) }

    fun triggerDeckGlowAtWindowPos(windowTouchPos: Offset) {
        if (settings.touchGlowIntensity <= 0.02f) return
        lastTouchOffset = windowTouchPos - deckWindowOrigin
        scope.launch {
            deckGlowAlpha.snapTo(1f)
            deckGlowAlpha.animateTo(0f, tween(340))
        }
    }

    val deckShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val containerMod = modifier
        .fillMaxWidth()
        .onGloballyPositioned { coords ->
            deckWindowOrigin = coords.positionInWindow()
        }
        .clip(deckShape)
        .background(
            Brush.verticalGradient(
                colors = listOf(palette.deckTop, palette.deckBottom)
            )
        )
        .let { if (applyNavBarInsets) it.navigationBarsPadding() else it }

    Box(modifier = containerMod) {
        // Frosted glass sheen + Exact under-finger Touch Glow layer behind keys
        Canvas(modifier = Modifier.matchParentSize()) {
            if (settings.themeMode == KeyboardThemeMode.GLASS) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PrismCyan.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = size.width * 0.65f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(PrismPink.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.88f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.88f),
                    radius = size.width * 0.65f
                )
            }
            if (lastTouchOffset != Offset.Unspecified && deckGlowAlpha.value > 0.01f) {
                val strength = settings.touchGlowIntensity.coerceIn(0f, 1f)
                val radius = (74.dp.toPx() + 64.dp.toPx() * strength)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.glowPrimary.copy(alpha = 0.45f * strength * deckGlowAlpha.value),
                            palette.glowSecondary.copy(alpha = 0.20f * strength * deckGlowAlpha.value),
                            Color.Transparent
                        ),
                        center = lastTouchOffset,
                        radius = radius
                    ),
                    center = lastTouchOffset,
                    radius = radius
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        ) {
            // 1. Live Pill Status Bar
            LivePillStatusBar(
                message = uiState.livePillText,
                pillId = uiState.livePillId,
                palette = palette
            )

            // 2. Quick Toolbar (Undo, Redo, Edit Bar, Clipboard, Emoji, optional Root OCR, Mic)
            KeyboardToolbarRow(
                uiState = uiState,
                showRootOcr = settings.rootFeaturesEnabled && settings.rootGranted,
                palette = palette,
                listener = listener
            )

            // 3. Smart Suggestions (Samsung Blur+Squeeze) + Quick Math + Copy/Screenshot Chips
            SmartSuggestionAndChipStrip(
                uiState = uiState,
                palette = palette,
                listener = listener
            )

            Spacer(modifier = Modifier.height(3.dp))

            // 4. Main Animated Deck: QWERTY/Symbols vs Emoji vs Clipboard vs Edit Bar vs OCR Overlay
            AnimatedContent(
                targetState = uiState.activePanel,
                transitionSpec = {
                    (fadeIn(tween(190)) + expandVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)))
                        .togetherWith(fadeOut(tween(130)) + shrinkVertically(tween(160)))
                },
                label = "keyboard_panel_switch"
            ) { panel ->
                when (panel) {
                    ActiveKeyboardPanel.KEYS -> {
                        MainKeysDeck(
                            uiState = uiState,
                            settings = settings,
                            palette = palette,
                            listener = listener,
                            onGlowAtWindow = ::triggerDeckGlowAtWindowPos
                        )
                    }
                    ActiveKeyboardPanel.EMOJI -> {
                        EmojiPickerPanel(palette = palette, listener = listener)
                    }
                    ActiveKeyboardPanel.CLIPBOARD -> {
                        ClipboardHistoryPanel(
                            entries = clipboardEntries,
                            autoClearTimer = settings.clipboardAutoClear,
                            onSelectAutoClear = onSelectAutoClear,
                            palette = palette,
                            listener = listener
                        )
                    }
                    ActiveKeyboardPanel.EDIT_BAR -> {
                        EditSelectionPanel(
                            canUndo = uiState.canUndo,
                            canRedo = uiState.canRedo,
                            palette = palette,
                            listener = listener
                        )
                    }
                    ActiveKeyboardPanel.OCR_OVERLAY -> {
                        OcrSelectionOverlayPanel(
                            blocks = uiState.ocrBlocks,
                            fullText = uiState.ocrFullText,
                            palette = palette,
                            listener = listener
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyboardToolbarRow(
    uiState: KeyboardUiState,
    showRootOcr: Boolean,
    palette: KeyboardThemePalette,
    listener: KeyboardActionListener
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ToolbarIconBtn(
                icon = Icons.AutoMirrored.Filled.Undo,
                contentDesc = "Undo",
                active = false,
                enabled = uiState.canUndo,
                palette = palette,
                onClick = { listener.onUndoTap() },
                tag = "kb_toolbar_undo"
            )
            ToolbarIconBtn(
                icon = Icons.AutoMirrored.Filled.Redo,
                contentDesc = "Redo",
                active = false,
                enabled = uiState.canRedo,
                palette = palette,
                onClick = { listener.onRedoTap() },
                tag = "kb_toolbar_redo"
            )
            ToolbarIconBtn(
                icon = Icons.Filled.SelectAll,
                contentDesc = "Selection and Edit bar",
                active = uiState.activePanel == ActiveKeyboardPanel.EDIT_BAR,
                palette = palette,
                onClick = {
                    val next = if (uiState.activePanel == ActiveKeyboardPanel.EDIT_BAR) {
                        ActiveKeyboardPanel.KEYS
                    } else {
                        ActiveKeyboardPanel.EDIT_BAR
                    }
                    listener.onSwitchPanel(next)
                },
                tag = "kb_toolbar_edit"
            )
            ToolbarIconBtn(
                icon = Icons.Filled.ContentPaste,
                contentDesc = "Clipboard history",
                active = uiState.activePanel == ActiveKeyboardPanel.CLIPBOARD,
                palette = palette,
                onClick = {
                    val next = if (uiState.activePanel == ActiveKeyboardPanel.CLIPBOARD) {
                        ActiveKeyboardPanel.KEYS
                    } else {
                        ActiveKeyboardPanel.CLIPBOARD
                    }
                    listener.onSwitchPanel(next)
                },
                tag = "kb_toolbar_clipboard"
            )
            ToolbarIconBtn(
                icon = Icons.Filled.EmojiEmotions,
                contentDesc = "Emoji panel",
                active = uiState.activePanel == ActiveKeyboardPanel.EMOJI,
                palette = palette,
                onClick = {
                    val next = if (uiState.activePanel == ActiveKeyboardPanel.EMOJI) {
                        ActiveKeyboardPanel.KEYS
                    } else {
                        ActiveKeyboardPanel.EMOJI
                    }
                    listener.onSwitchPanel(next)
                },
                tag = "kb_toolbar_emoji"
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Opt-in Root Screen OCR Button:
            // Tap -> instant screencap + OCR copy; Long-press -> interactive OCR Block Selection Overlay
            if (showRootOcr) {
                val ocrActive = uiState.activePanel == ActiveKeyboardPanel.OCR_OVERLAY
                Surface(
                    shape = CircleShape,
                    color = if (ocrActive) PrismViolet.copy(alpha = 0.36f) else PrismViolet.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, PrismViolet.copy(alpha = if (ocrActive) 0.9f else 0.55f)),
                    modifier = Modifier
                        .height(30.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = { listener.onRootScreenOcrTap(autoPaste = false) },
                            onLongClick = { listener.onRootScreenOcrTap(autoPaste = true) }
                        )
                        .testTag("kb_toolbar_root_ocr")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DocumentScanner,
                            contentDescription = "Root Screen OCR: tap to copy, long-press to select blocks",
                            tint = PrismViolet,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "OCR",
                            color = palette.keyText,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Dedicated Mic Voice Input Button
            Surface(
                onClick = { listener.onMicTap() },
                shape = CircleShape,
                color = palette.glowPrimary.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, palette.glowPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .height(30.dp)
                    .testTag("kb_toolbar_mic")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice input",
                        tint = palette.glowPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Voice",
                        color = palette.keyText,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarIconBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    active: Boolean,
    palette: KeyboardThemePalette,
    onClick: () -> Unit,
    tag: String,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) palette.glowPrimary.copy(alpha = 0.16f) else Color.Transparent)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = when {
                !enabled -> palette.subText.copy(alpha = 0.35f)
                active -> palette.glowPrimary
                else -> palette.keyText.copy(alpha = 0.84f)
            },
            modifier = Modifier.size(18.5.dp)
        )
    }
}

@Composable
private fun MainKeysDeck(
    uiState: KeyboardUiState,
    settings: ColourBoardSettings,
    palette: KeyboardThemePalette,
    listener: KeyboardActionListener,
    onGlowAtWindow: (Offset) -> Unit
) {
    val rowSpacing = 7.dp
    val keySpacing = 4.5.dp
    val keyHeight = if (settings.showNumberRow && uiState.layer == KeyboardLayer.QWERTY) 43.dp else 47.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 7.dp),
        verticalArrangement = Arrangement.spacedBy(rowSpacing)
    ) {
        // Optional Number Row (1-0) on QWERTY
        AnimatedVisibility(
            visible = settings.showNumberRow && uiState.layer == KeyboardLayer.QWERTY,
            enter = fadeIn(tween(160)) + expandVertically(),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                KeyboardLayouts.numberRow.forEach { spec ->
                    GlowKeyCap(
                        label = spec.primary,
                        subHint = null,
                        height = 36.dp,
                        palette = palette,
                        glowIntensity = settings.touchGlowIntensity,
                        onTap = { listener.onCommitText(spec.primary) },
                        onQuickHold = null,
                        onTouchGlowWindow = onGlowAtWindow,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Rows 1-3: Unified QWERTY Glide/Swipe Deck vs Symbols Deck
        if (uiState.layer == KeyboardLayer.QWERTY) {
            QwertySwipeableThreeRows(
                uiState = uiState,
                settings = settings,
                palette = palette,
                keyHeight = keyHeight,
                rowSpacing = rowSpacing,
                keySpacing = keySpacing,
                listener = listener,
                onGlowAtWindow = onGlowAtWindow
            )
        } else {
            SymbolsThreeRows(
                uiState = uiState,
                settings = settings,
                palette = palette,
                keyHeight = keyHeight,
                rowSpacing = rowSpacing,
                keySpacing = keySpacing,
                listener = listener,
                onGlowAtWindow = onGlowAtWindow
            )
        }

        // Row 4: Gboard bottom row (?123 + , + Emoji + Sliding Spacebar + . + Enter)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val layerLabel = if (uiState.layer == KeyboardLayer.QWERTY) "?123" else "ABC"
            val targetLayer = if (uiState.layer == KeyboardLayer.QWERTY) KeyboardLayer.SYMBOLS_1 else KeyboardLayer.QWERTY
            GlowKeyCap(
                label = layerLabel,
                subHint = null,
                height = keyHeight,
                isFunction = true,
                palette = palette,
                glowIntensity = settings.touchGlowIntensity,
                onTap = { listener.onToggleSymbols(targetLayer) },
                onQuickHold = null,
                onTouchGlowWindow = onGlowAtWindow,
                modifier = Modifier
                    .weight(1.35f)
                    .testTag("kb_key_symbols")
            )

            GlowKeyCap(
                label = ",",
                subHint = null,
                height = keyHeight,
                isFunction = true,
                palette = palette,
                glowIntensity = settings.touchGlowIntensity,
                onTap = { listener.onCommitText(",") },
                onQuickHold = { listener.onCommitText(";", true) },
                onTouchGlowWindow = onGlowAtWindow,
                modifier = Modifier.weight(0.85f)
            )

            // Emoji quick pill key
            Surface(
                onClick = { listener.onSwitchPanel(ActiveKeyboardPanel.EMOJI) },
                shape = RoundedCornerShape(50),
                color = palette.functionKeyBg,
                border = BorderStroke(0.95.dp, palette.keyBorder),
                modifier = Modifier
                    .weight(0.95f)
                    .height(keyHeight)
                    .testTag("kb_key_emoji")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEmotions,
                        contentDescription = "Open emojis",
                        tint = palette.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Wide Sliding Spacebar for Cursor Move
            SlidingSpacebarKey(
                height = keyHeight,
                palette = palette,
                glowIntensity = settings.touchGlowIntensity,
                onSpaceTap = { listener.onSpaceTap() },
                onCursorDelta = { listener.onSpaceCursorMove(it) },
                onTouchGlowWindow = onGlowAtWindow,
                modifier = Modifier.weight(3.85f)
            )

            GlowKeyCap(
                label = ".",
                subHint = "?",
                height = keyHeight,
                isFunction = true,
                palette = palette,
                glowIntensity = settings.touchGlowIntensity,
                onTap = { listener.onCommitText(".") },
                onQuickHold = { listener.onCommitText("?", true) },
                onTouchGlowWindow = onGlowAtWindow,
                modifier = Modifier.weight(0.85f)
            )

            // Vibrant Theme-Matched Gradient Enter Pill
            EnterActionKey(
                height = keyHeight,
                palette = palette,
                glowIntensity = settings.touchGlowIntensity,
                onEnterTap = { listener.onEnterTap() },
                modifier = Modifier.weight(1.45f)
            )
        }
    }
}

/**
 * Unified 3-row QWERTY deck supporting:
 * 1. Crisp single-key taps + 340ms quick-hold symbols
 * 2. Continuous Gboard-style Glide / Swipe Typing with an animated glowing ColorOS prism trail
 *    and real-time decoded preview pill
 * 3. Exact under-finger radial Touch Glow coordinates
 * 4. Independent Shift & Backspace word-selection swipe gestures with zero conflict
 */
@Composable
private fun QwertySwipeableThreeRows(
    uiState: KeyboardUiState,
    settings: ColourBoardSettings,
    palette: KeyboardThemePalette,
    keyHeight: Dp,
    rowSpacing: Dp,
    keySpacing: Dp,
    listener: KeyboardActionListener,
    onGlowAtWindow: (Offset) -> Unit
) {
    val density = LocalDensity.current
    val swipeSlopPx = with(density) { 18.dp.toPx() }
    val minTrailStepPx = with(density) { 5.dp.toPx() }
    val scope = rememberCoroutineScope()

    val currentShift by rememberUpdatedState(uiState.shiftState)
    val currentListener by rememberUpdatedState(listener)
    val currentGlowCb by rememberUpdatedState(onGlowAtWindow)

    val isUpper = uiState.shiftState != ShiftState.OFF

    // Layout geometry of the 3-row container + each letter key in container-local coordinates
    var gridWindowOrigin by remember { mutableStateOf(Offset.Zero) }
    var gridSize by remember { mutableStateOf(IntSize.Zero) }
    val letterRects = remember { mutableStateMapOf<String, Rect>() }
    val allLetterSpecs = remember {
        (KeyboardLayouts.qwertyRow1 + KeyboardLayouts.qwertyRow2 + KeyboardLayouts.qwertyRow3Letters)
            .associateBy { it.primary }
    }

    // Active press / quick-hold / glide trail state
    var activeKeyPrimary by remember { mutableStateOf<String?>(null) }
    var holdingSymbolKey by remember { mutableStateOf<String?>(null) }
    var liveSwipePreview by remember { mutableStateOf<String?>(null) }
    val trailPoints = remember { mutableStateListOf<Offset>() }
    val trailAlpha = remember { Animatable(0f) }

    fun findLetterAt(localPos: Offset): String? {
        // Exact bounding-box hit first
        for ((key, rect) in letterRects) {
            if (rect.contains(localPos)) return key
        }
        // Fallback nearest within small margin (between adjacent letter keys)
        var bestKey: String? = null
        var bestDist = with(density) { 26.dp.toPx() }
        for ((key, rect) in letterRects) {
            val cx = localPos.x.coerceIn(rect.left, rect.right)
            val cy = localPos.y.coerceIn(rect.top, rect.bottom)
            val d = hypot(localPos.x - cx, localPos.y - cy)
            if (d < bestDist) {
                bestDist = d
                bestKey = key
            }
        }
        return bestKey
    }

    fun normalizePoints(raw: List<Offset>): List<Offset> {
        val w = gridSize.width.toFloat().coerceAtLeast(1f)
        val h = gridSize.height.toFloat().coerceAtLeast(1f)
        return raw.map { pt ->
            Offset((pt.x / w).coerceIn(0f, 1f), (pt.y / h).coerceIn(0f, 1f))
        }
    }

    fun applyShiftToWord(word: String, shift: ShiftState): String = when (shift) {
        ShiftState.OFF -> word
        ShiftState.ONCE -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        ShiftState.CAPS_LOCK -> word.uppercase()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                gridWindowOrigin = coords.positionInWindow()
                gridSize = coords.size
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    // requireUnconsumed = true ensures Shift & Backspace consume their own touches first!
                    val down = awaitFirstDown(requireUnconsumed = true)
                    val startKey = findLetterAt(down.position) ?: return@awaitEachGesture
                    val startSpec = allLetterSpecs[startKey] ?: return@awaitEachGesture

                    activeKeyPrimary = startKey
                    holdingSymbolKey = null
                    liveSwipePreview = null
                    currentGlowCb(gridWindowOrigin + down.position)

                    var isSwiping = false
                    var holdCommitted = false
                    var lastDecodeTimeMs = 0L
                    var lastTrailPoint = down.position

                    val holdJob = if (startSpec.quickHoldSymbol != null) {
                        scope.launch {
                            delay(340)
                            if (!isSwiping) {
                                holdingSymbolKey = startKey
                                holdCommitted = true
                            }
                        }
                    } else null

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        if (change.positionChanged()) {
                            val pos = change.position
                            val distFromDown = hypot(pos.x - down.position.x, pos.y - down.position.y)
                            val hoveredKey = findLetterAt(pos)

                            if (!isSwiping && (distFromDown > swipeSlopPx || (hoveredKey != null && hoveredKey != startKey))) {
                                isSwiping = true
                                holdJob?.cancel()
                                holdingSymbolKey = null
                                trailPoints.clear()
                                trailPoints.add(down.position)
                                trailPoints.add(pos)
                                lastTrailPoint = pos
                                scope.launch { trailAlpha.snapTo(1f) }
                            }

                            if (isSwiping) {
                                change.consume()
                                activeKeyPrimary = hoveredKey
                                if (hypot(pos.x - lastTrailPoint.x, pos.y - lastTrailPoint.y) >= minTrailStepPx) {
                                    trailPoints.add(pos)
                                    if (trailPoints.size > 64) {
                                        trailPoints.removeAt(0)
                                    }
                                    lastTrailPoint = pos
                                    currentGlowCb(gridWindowOrigin + pos)
                                }

                                val now = System.currentTimeMillis()
                                if (now - lastDecodeTimeMs >= 65L && trailPoints.size >= 4) {
                                    lastDecodeTimeMs = now
                                    val decoded = SwipeTypingEngine.decodeNormalizedPath(
                                        normalizedPoints = normalizePoints(trailPoints.toList()),
                                        limit = 1
                                    ).firstOrNull()
                                    liveSwipePreview = decoded?.let { applyShiftToWord(it, currentShift) }
                                }
                            }
                        }
                    }

                    holdJob?.cancel()
                    activeKeyPrimary = null
                    holdingSymbolKey = null

                    if (isSwiping) {
                        val snapshot = trailPoints.toList()
                        val candidates = SwipeTypingEngine.decodeNormalizedPath(
                            normalizedPoints = normalizePoints(snapshot),
                            limit = 3
                        ).map { applyShiftToWord(it, currentShift) }

                        if (candidates.isNotEmpty()) {
                            currentListener.onSwipeWordCommit(candidates.first(), candidates)
                        } else {
                            val fallbackLabel = if (currentShift != ShiftState.OFF) {
                                startSpec.primary.uppercase()
                            } else {
                                startSpec.primary
                            }
                            currentListener.onCommitText(fallbackLabel)
                        }
                        liveSwipePreview = null
                        scope.launch {
                            trailAlpha.animateTo(0f, tween(250))
                            trailPoints.clear()
                        }
                    } else if (holdCommitted && startSpec.quickHoldSymbol != null) {
                        currentListener.onCommitText(startSpec.quickHoldSymbol, isSymbolQuickHold = true)
                    } else {
                        val label = if (currentShift != ShiftState.OFF) {
                            startSpec.primary.uppercase()
                        } else {
                            startSpec.primary
                        }
                        currentListener.onCommitText(label)
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            // Row 1 (Q - P)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                KeyboardLayouts.qwertyRow1.forEach { spec ->
                    val label = if (isUpper) spec.primary.uppercase() else spec.primary
                    QwertyLetterKeyVisual(
                        primary = spec.primary,
                        displayLabel = label,
                        subHint = if (!settings.showNumberRow) spec.quickHoldSymbol else null,
                        height = keyHeight,
                        pressed = activeKeyPrimary == spec.primary,
                        holdingSymbol = holdingSymbolKey == spec.primary,
                        palette = palette,
                        glowIntensity = settings.touchGlowIntensity,
                        gridWindowOrigin = gridWindowOrigin,
                        onReportRect = { rect -> letterRects[spec.primary] = rect },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 2 (A - L, Gboard balanced side indent)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(keySpacing)
            ) {
                KeyboardLayouts.qwertyRow2.forEach { spec ->
                    val label = if (isUpper) spec.primary.uppercase() else spec.primary
                    QwertyLetterKeyVisual(
                        primary = spec.primary,
                        displayLabel = label,
                        subHint = spec.quickHoldSymbol,
                        height = keyHeight,
                        pressed = activeKeyPrimary == spec.primary,
                        holdingSymbol = holdingSymbolKey == spec.primary,
                        palette = palette,
                        glowIntensity = settings.touchGlowIntensity,
                        gridWindowOrigin = gridWindowOrigin,
                        onReportRect = { rect -> letterRects[spec.primary] = rect },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Row 3 (Shift + Z - M + Gesture Backspace)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(keySpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShiftFunctionKey(
                    shiftState = uiState.shiftState,
                    height = keyHeight,
                    palette = palette,
                    glowIntensity = settings.touchGlowIntensity,
                    onTap = { listener.onShiftTap() },
                    onDoubleTap = { listener.onShiftDoubleTap() },
                    modifier = Modifier.weight(1.45f)
                )

                KeyboardLayouts.qwertyRow3Letters.forEach { spec ->
                    val label = if (isUpper) spec.primary.uppercase() else spec.primary
                    QwertyLetterKeyVisual(
                        primary = spec.primary,
                        displayLabel = label,
                        subHint = spec.quickHoldSymbol,
                        height = keyHeight,
                        pressed = activeKeyPrimary == spec.primary,
                        holdingSymbol = holdingSymbolKey == spec.primary,
                        palette = palette,
                        glowIntensity = settings.touchGlowIntensity,
                        gridWindowOrigin = gridWindowOrigin,
                        onReportRect = { rect -> letterRects[spec.primary] = rect },
                        modifier = Modifier.weight(1f)
                    )
                }

                GestureBackspaceKey(
                    height = keyHeight,
                    palette = palette,
                    glowIntensity = settings.touchGlowIntensity,
                    onDeleteChar = { listener.onDeleteChar() },
                    onSwipeSelectWords = { count -> listener.onBackspaceSwipeSelectWords(count) },
                    onSwipeCommitDelete = { count -> listener.onBackspaceSwipeCommitDelete(count) },
                    onTouchGlowWindow = onGlowAtWindow,
                    modifier = Modifier.weight(1.45f)
                )
            }
        }

        // Glowing ColorOS Prism Glide/Swipe Trail Overlay
        if (trailPoints.size >= 2 && trailAlpha.value > 0.01f) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(5f)
            ) {
                val alpha = trailAlpha.value.coerceIn(0f, 1f)
                val count = trailPoints.size
                val maxWidthPx = (8.5.dp.toPx() + 3.dp.toPx() * settings.touchGlowIntensity)

                for (i in 1 until count) {
                    val fraction = i.toFloat() / (count - 1).coerceAtLeast(1)
                    val p0 = trailPoints[i - 1]
                    val p1 = trailPoints[i]
                    val segColor = when {
                        fraction < 0.45f -> PrismCyan
                        fraction < 0.78f -> PrismViolet
                        else -> PrismPink
                    }

                    // Soft outer neon halo
                    drawLine(
                        color = segColor.copy(alpha = 0.28f * fraction * alpha),
                        start = p0,
                        end = p1,
                        strokeWidth = maxWidthPx * 2.1f * (0.3f + 0.7f * fraction),
                        cap = StrokeCap.Round
                    )
                    // Main prism ribbon
                    drawLine(
                        color = segColor.copy(alpha = 0.85f * fraction * alpha),
                        start = p0,
                        end = p1,
                        strokeWidth = maxWidthPx * (0.25f + 0.75f * fraction),
                        cap = StrokeCap.Round
                    )
                    // Bright crisp white core
                    drawLine(
                        color = Color.White.copy(alpha = 0.72f * fraction * alpha),
                        start = p0,
                        end = p1,
                        strokeWidth = maxWidthPx * 0.34f * (0.25f + 0.75f * fraction),
                        cap = StrokeCap.Round
                    )
                }

                val tip = trailPoints.last()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.85f * alpha),
                            PrismCyan.copy(alpha = 0.45f * alpha),
                            Color.Transparent
                        ),
                        center = tip,
                        radius = 16.dp.toPx()
                    ),
                    center = tip,
                    radius = 16.dp.toPx()
                )
            }
        }

        // Floating frosted Swipe Preview Pill while gliding across keys
        AnimatedVisibility(
            visible = !liveSwipePreview.isNullOrBlank(),
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.84f, animationSpec = spring(dampingRatio = 0.68f)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.84f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-34).dp)
                .zIndex(10f)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.livePillBg,
                border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(PrismCyan, PrismViolet, PrismPink))),
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("kb_swipe_preview_pill")
            ) {
                Text(
                    text = liveSwipePreview.orEmpty(),
                    color = palette.livePillText,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun QwertyLetterKeyVisual(
    primary: String,
    displayLabel: String,
    subHint: String?,
    height: Dp,
    pressed: Boolean,
    holdingSymbol: Boolean,
    palette: KeyboardThemePalette,
    glowIntensity: Float,
    gridWindowOrigin: Offset,
    onReportRect: (Rect) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillShape = RoundedCornerShape(50)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessHigh),
        label = "qwerty_key_scale_$primary"
    )

    Box(
        modifier = modifier
            .height(height)
            .onGloballyPositioned { coords ->
                val localTopLeft = coords.positionInWindow() - gridWindowOrigin
                val sz = coords.size
                onReportRect(
                    Rect(
                        left = localTopLeft.x,
                        top = localTopLeft.y,
                        right = localTopLeft.x + sz.width,
                        bottom = localTopLeft.y + sz.height
                    )
                )
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape)
            .background(palette.keyBg),
        contentAlignment = Alignment.Center
    ) {
        val glowAlpha = if (pressed) (0.62f * glowIntensity).coerceIn(0f, 0.90f) else 0f
        Surface(
            shape = pillShape,
            color = if (pressed) palette.glowPrimary.copy(alpha = 0.18f * glowIntensity) else Color.Transparent,
            border = BorderStroke(
                width = if (pressed) 1.4.dp else 0.95.dp,
                color = if (pressed) palette.glowPrimary.copy(alpha = glowAlpha.coerceAtLeast(0.32f)) else palette.keyBorder
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!subHint.isNullOrEmpty()) {
                    Text(
                        text = subHint,
                        color = if (holdingSymbol) palette.glowPrimary else palette.subText.copy(alpha = 0.58f),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = if (holdingSymbol) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (holdingSymbol) 10.5.sp else 8.5.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 3.dp, end = 6.dp)
                    )
                }
                Text(
                    text = if (holdingSymbol && !subHint.isNullOrEmpty()) subHint else displayLabel,
                    color = if (holdingSymbol) palette.glowPrimary else palette.keyText,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun SymbolsThreeRows(
    uiState: KeyboardUiState,
    settings: ColourBoardSettings,
    palette: KeyboardThemePalette,
    keyHeight: Dp,
    rowSpacing: Dp,
    keySpacing: Dp,
    listener: KeyboardActionListener,
    onGlowAtWindow: (Offset) -> Unit
) {
    val row1 = if (uiState.layer == KeyboardLayer.SYMBOLS_1) KeyboardLayouts.symbols1Row1 else KeyboardLayouts.symbols2Row1
    val row2 = if (uiState.layer == KeyboardLayer.SYMBOLS_1) KeyboardLayouts.symbols1Row2 else KeyboardLayouts.symbols2Row2
    val row3 = if (uiState.layer == KeyboardLayer.SYMBOLS_1) KeyboardLayouts.symbols1Row3 else KeyboardLayouts.symbols2Row3

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(rowSpacing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            row1.forEach { spec ->
                GlowKeyCap(
                    label = spec.primary,
                    subHint = null,
                    height = keyHeight,
                    palette = palette,
                    glowIntensity = settings.touchGlowIntensity,
                    onTap = { listener.onCommitText(spec.primary) },
                    onQuickHold = null,
                    onTouchGlowWindow = onGlowAtWindow,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing)
        ) {
            row2.forEach { spec ->
                GlowKeyCap(
                    label = spec.primary,
                    subHint = null,
                    height = keyHeight,
                    palette = palette,
                    glowIntensity = settings.touchGlowIntensity,
                    onTap = { listener.onCommitText(spec.primary) },
                    onQuickHold = null,
                    onTouchGlowWindow = onGlowAtWindow,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(keySpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val toggleLabel = if (uiState.layer == KeyboardLayer.SYMBOLS_1) "=\\<" else "?123"
            val nextLayer = if (uiState.layer == KeyboardLayer.SYMBOLS_1) KeyboardLayer.SYMBOLS_2 else KeyboardLayer.SYMBOLS_1
            GlowKeyCap(
                label = toggleLabel,
                subHint = null,
                height = keyHeight,
                isFunction = true,
                palette = palette,
                glowIntensity = settings.touchGlowIntensity,
                onTap = { listener.onToggleSymbols(nextLayer) },
                onQuickHold = null,
                onTouchGlowWindow = onGlowAtWindow,
                modifier = Modifier.weight(1.45f)
            )

            row3.forEach { spec ->
                GlowKeyCap(
                    label = spec.primary,
                    subHint = null,
                    height = keyHeight,
                    palette = palette,
                    glowIntensity = settings.touchGlowIntensity,
                    onTap = { listener.onCommitText(spec.primary) },
                    onQuickHold = null,
                    onTouchGlowWindow = onGlowAtWindow,
                    modifier = Modifier.weight(1f)
                )
            }

            GestureBackspaceKey(
                height = keyHeight,
                palette = palette,
                glowIntensity = settings.touchGlowIntensity,
                onDeleteChar = { listener.onDeleteChar() },
                onSwipeSelectWords = { count -> listener.onBackspaceSwipeSelectWords(count) },
                onSwipeCommitDelete = { count -> listener.onBackspaceSwipeCommitDelete(count) },
                onTouchGlowWindow = onGlowAtWindow,
                modifier = Modifier.weight(1.45f)
            )
        }
    }
}

@Composable
private fun GlowKeyCap(
    label: String,
    subHint: String?,
    height: Dp,
    palette: KeyboardThemePalette,
    glowIntensity: Float,
    onTap: () -> Unit,
    onQuickHold: (() -> Unit)?,
    onTouchGlowWindow: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    isFunction: Boolean = false
) {
    var pressed by remember { mutableStateOf(false) }
    var holdingSymbol by remember { mutableStateOf(false) }
    var keyWindowOrigin by remember { mutableStateOf(Offset.Zero) }
    val pillShape = RoundedCornerShape(50)
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessHigh),
        label = "key_scale"
    )
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .height(height)
            .onGloballyPositioned { coords ->
                keyWindowOrigin = coords.positionInWindow()
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape)
            .background(if (isFunction) palette.functionKeyBg else palette.keyBg)
            .pointerInput(label, subHint, onTap, onQuickHold) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    holdingSymbol = false
                    onTouchGlowWindow(keyWindowOrigin + down.position)

                    var holdCommitted = false
                    val holdJob = if (onQuickHold != null) {
                        scope.launch {
                            delay(340)
                            holdingSymbol = true
                            holdCommitted = true
                        }
                    } else null

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            break
                        }
                    }
                    holdJob?.cancel()
                    pressed = false
                    if (holdCommitted && onQuickHold != null) {
                        holdingSymbol = false
                        onQuickHold()
                    } else {
                        holdingSymbol = false
                        onTap()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val glowAlpha = if (pressed) (0.58f * glowIntensity).coerceIn(0f, 0.88f) else 0f
        Surface(
            shape = pillShape,
            color = if (pressed) palette.glowPrimary.copy(alpha = 0.18f * glowIntensity) else Color.Transparent,
            border = BorderStroke(
                width = if (pressed) 1.35.dp else 0.95.dp,
                color = if (pressed) palette.glowPrimary.copy(alpha = glowAlpha.coerceAtLeast(0.28f)) else palette.keyBorder
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (!subHint.isNullOrEmpty()) {
                    Text(
                        text = subHint,
                        color = if (holdingSymbol) palette.glowPrimary else palette.subText.copy(alpha = 0.62f),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = if (holdingSymbol) FontWeight.Bold else FontWeight.Medium,
                        fontSize = if (holdingSymbol) 10.5.sp else 8.5.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 3.dp, end = 6.dp)
                    )
                }
                Text(
                    text = if (holdingSymbol && !subHint.isNullOrEmpty()) subHint else label,
                    color = if (holdingSymbol) palette.glowPrimary else palette.keyText,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = if (isFunction) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = if (isFunction) 12.5.sp else 17.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun ShiftFunctionKey(
    shiftState: ShiftState,
    height: Dp,
    palette: KeyboardThemePalette,
    glowIntensity: Float,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var lastTapMs by remember { mutableLongStateOf(0L) }
    val active = shiftState != ShiftState.OFF
    val bg = when (shiftState) {
        ShiftState.OFF -> palette.functionKeyBg
        ShiftState.ONCE -> palette.accentChipBg
        ShiftState.CAPS_LOCK -> palette.glowPrimary.copy(alpha = 0.28f)
    }

    Surface(
        onClick = {
            val now = System.currentTimeMillis()
            if (now - lastTapMs < 320L) {
                onDoubleTap()
                lastTapMs = 0L
            } else {
                onTap()
                lastTapMs = now
            }
        },
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(
            width = if (active) 1.3.dp else 0.95.dp,
            color = if (active) palette.glowPrimary.copy(alpha = 0.55f + 0.35f * glowIntensity) else palette.keyBorder
        ),
        modifier = modifier
            .height(height)
            .testTag("kb_key_shift")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = if (shiftState == ShiftState.CAPS_LOCK) Icons.Filled.KeyboardCapslock else Icons.Filled.North,
                contentDescription = when (shiftState) {
                    ShiftState.OFF -> "Shift off"
                    ShiftState.ONCE -> "Shift capitalized"
                    ShiftState.CAPS_LOCK -> "Caps Lock active"
                },
                tint = if (active) palette.glowPrimary else palette.keyText,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun SlidingSpacebarKey(
    height: Dp,
    palette: KeyboardThemePalette,
    glowIntensity: Float,
    onSpaceTap: () -> Unit,
    onCursorDelta: (Int) -> Unit,
    onTouchGlowWindow: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val stepPx = with(density) { 18.dp.toPx() }
    var isDragging by remember { mutableStateOf(false) }
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    var spaceWindowOrigin by remember { mutableStateOf(Offset.Zero) }

    val spaceShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .height(height)
            .onGloballyPositioned { coords ->
                spaceWindowOrigin = coords.positionInWindow()
            }
            .clip(spaceShape)
            .background(
                if (isDragging) palette.glowPrimary.copy(alpha = 0.20f) else palette.suggestionBg
            )
            .pointerInput(onSpaceTap, onCursorDelta) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    onTouchGlowWindow(spaceWindowOrigin + down.position)
                    var totalMoved = 0f
                    accumulatedDrag = 0f
                    isDragging = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        if (change.positionChanged()) {
                            val dx = change.position.x - change.previousPosition.x
                            totalMoved += kotlin.math.abs(dx)
                            if (totalMoved > stepPx * 0.6f) {
                                isDragging = true
                                accumulatedDrag += dx
                                while (accumulatedDrag >= stepPx) {
                                    accumulatedDrag -= stepPx
                                    onCursorDelta(1)
                                }
                                while (accumulatedDrag <= -stepPx) {
                                    accumulatedDrag += stepPx
                                    onCursorDelta(-1)
                                }
                                change.consume()
                            }
                        }
                    }
                    if (!isDragging) {
                        onSpaceTap()
                    }
                    isDragging = false
                }
            }
            .testTag("kb_key_spacebar"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = spaceShape,
            color = Color.Transparent,
            border = BorderStroke(
                width = if (isDragging) 1.4.dp else 0.95.dp,
                color = if (isDragging) palette.glowPrimary.copy(alpha = 0.5f + 0.45f * glowIntensity) else palette.keyBorder
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                if (isDragging) {
                    Text(
                        text = "◀  Slide Cursor  ▶",
                        color = palette.glowPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    )
                } else {
                    Text(
                        text = "space",
                        color = palette.subText.copy(alpha = 0.85f),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

/**
 * Gboard-style Gesture Backspace:
 * - Tap: delete 1 character
 * - Hold: smooth repeating character delete
 * - Swipe Left: highlights/selects whole words smoothly in real time (with floating pink badge),
 *   slide right to reduce/cancel, release to delete all highlighted words in one atomic step!
 */
@Composable
private fun GestureBackspaceKey(
    height: Dp,
    palette: KeyboardThemePalette,
    glowIntensity: Float,
    onDeleteChar: () -> Unit,
    onSwipeSelectWords: (Int) -> Unit,
    onSwipeCommitDelete: (Int) -> Unit,
    onTouchGlowWindow: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val activationPx = with(density) { 18.dp.toPx() }
    val wordStepPx = with(density) { 26.dp.toPx() }
    var isPressed by remember { mutableStateOf(false) }
    var isWordSelecting by remember { mutableStateOf(false) }
    var selectedWordsCount by remember { mutableIntStateOf(0) }
    var keyWindowOrigin by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()

    val currentDeleteChar by rememberUpdatedState(onDeleteChar)
    val currentSwipeSelect by rememberUpdatedState(onSwipeSelectWords)
    val currentSwipeCommit by rememberUpdatedState(onSwipeCommitDelete)
    val currentGlowCb by rememberUpdatedState(onTouchGlowWindow)

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessHigh),
        label = "backspace_scale"
    )

    Box(
        modifier = modifier
            .height(height)
            .onGloballyPositioned { coords ->
                keyWindowOrigin = coords.positionInWindow()
            },
        contentAlignment = Alignment.Center
    ) {
        // Floating animated word-selection badge above Backspace during left-swipe
        AnimatedVisibility(
            visible = isWordSelecting,
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.8f, animationSpec = spring(dampingRatio = 0.68f)),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.8f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-34).dp)
                .zIndex(10f)
        ) {
            Surface(
                shape = CircleShape,
                color = if (selectedWordsCount > 0) PrismPink else palette.livePillBg,
                shadowElevation = 6.dp,
                modifier = Modifier.testTag("kb_backspace_word_badge")
            ) {
                Text(
                    text = if (selectedWordsCount > 0) {
                        "−$selectedWordsCount ${if (selectedWordsCount == 1) "word" else "words"}"
                    } else {
                        "Cancel"
                    },
                    color = Color.White,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        val bsShape = RoundedCornerShape(50)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(bsShape)
                .background(
                    if (isWordSelecting) PrismPink.copy(alpha = 0.26f) else palette.functionKeyBg
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isPressed = true
                        isWordSelecting = false
                        selectedWordsCount = 0
                        currentGlowCb(keyWindowOrigin + down.position)

                        var netLeftPx = 0f
                        var didRepeatDelete = false

                        val repeatJob = scope.launch {
                            delay(420)
                            while (!isWordSelecting) {
                                didRepeatDelete = true
                                currentDeleteChar()
                                delay(72)
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            if (change.positionChanged()) {
                                val dx = change.position.x - change.previousPosition.x
                                netLeftPx = (netLeftPx - dx).coerceAtLeast(0f)

                                if (!isWordSelecting && netLeftPx >= activationPx) {
                                    isWordSelecting = true
                                    repeatJob.cancel()
                                }

                                if (isWordSelecting) {
                                    change.consume()
                                    val desiredCount = if (netLeftPx < activationPx * 0.45f) {
                                        0
                                    } else {
                                        (1 + ((netLeftPx - activationPx) / wordStepPx).toInt()).coerceIn(0, 14)
                                    }
                                    if (desiredCount != selectedWordsCount) {
                                        selectedWordsCount = desiredCount
                                        currentSwipeSelect(desiredCount)
                                    }
                                }
                            }
                        }

                        repeatJob.cancel()
                        if (isWordSelecting) {
                            currentSwipeCommit(selectedWordsCount)
                        } else if (!didRepeatDelete) {
                            currentDeleteChar()
                        }
                        isPressed = false
                        isWordSelecting = false
                        selectedWordsCount = 0
                    }
                }
                .testTag("kb_key_backspace"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = bsShape,
                color = Color.Transparent,
                border = BorderStroke(
                    width = if (isWordSelecting || isPressed) 1.35.dp else 0.95.dp,
                    color = when {
                        isWordSelecting -> PrismPink.copy(alpha = 0.88f)
                        isPressed -> palette.glowPrimary.copy(alpha = 0.45f + 0.4f * glowIntensity)
                        else -> palette.keyBorder
                    }
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace, swipe left to highlight and delete whole words",
                        tint = if (isWordSelecting) PrismPink else palette.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EnterActionKey(
    height: Dp,
    palette: KeyboardThemePalette,
    glowIntensity: Float,
    onEnterTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enterShape = RoundedCornerShape(50)
    Surface(
        onClick = onEnterTap,
        shape = enterShape,
        color = Color.Transparent,
        shadowElevation = (1 + (glowIntensity * 2.5f)).dp,
        modifier = modifier
            .height(height)
            .clip(enterShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.enterStart, palette.enterEnd)
                )
            )
            .testTag("kb_key_enter")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                contentDescription = "Enter",
                tint = palette.enterText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

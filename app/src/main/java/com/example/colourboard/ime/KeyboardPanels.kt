package com.example.colourboard.ime

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colourboard.data.AutoClearTimer
import com.example.colourboard.data.ClipboardEntry
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrismBlue
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismMint
import com.example.ui.theme.PrismPink
import com.example.ui.theme.PrismViolet
import kotlinx.coroutines.launch

/**
 * Sleek ColorOS 17 animated Live Pill status bar displayed at the top edge of the keyboard.
 */
@Composable
fun LivePillStatusBar(
    message: String?,
    pillId: Long,
    palette: KeyboardThemePalette,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = !message.isNullOrBlank(),
            enter = fadeIn(tween(180)) + expandHorizontally(expandFrom = Alignment.CenterHorizontally) +
                scaleIn(initialScale = 0.85f, animationSpec = spring(dampingRatio = 0.68f)),
            exit = fadeOut(tween(220)) + shrinkHorizontally(shrinkTowards = Alignment.CenterHorizontally) +
                scaleOut(targetScale = 0.85f)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.livePillBg,
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(listOf(PrismCyan, PrismViolet, PrismPink))
                ),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 2.dp)
                    .testTag("kb_live_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(PrismCyan, PrismPink)))
                    )
                    AnimatedContent(
                        targetState = pillId to (message ?: ""),
                        transitionSpec = { fadeIn(tween(140)).togetherWith(fadeOut(tween(100))) },
                        label = "live_pill_text"
                    ) { (_, text) ->
                        Text(
                            text = text,
                            color = palette.livePillText,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Samsung-style Blur & Squeeze Pop-In Suggestion Strip + Quick Math Chip +
 * Smart Copy Quick-Paste Chip + Screenshot Quick Action Chip.
 */
@Composable
fun SmartSuggestionAndChipStrip(
    uiState: KeyboardUiState,
    palette: KeyboardThemePalette,
    listener: KeyboardActionListener,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Priority 1: Quick Math Chip (e.g. "25+75 = 100")
        AnimatedVisibility(
            visible = uiState.quickMath != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.78f, animationSpec = spring(dampingRatio = 0.65f)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f)
        ) {
            uiState.quickMath?.let { math ->
                Surface(
                    onClick = { listener.onQuickMathTap(math) },
                    shape = RoundedCornerShape(14.dp),
                    color = PrismMint.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, PrismMint.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("kb_quick_math_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Calculate,
                            contentDescription = "Quick math result",
                            tint = PrismMint,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "= ${math.formattedResult}",
                            color = palette.keyText,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Priority 2: Screenshot Quick Action Chip
        AnimatedVisibility(
            visible = uiState.screenshotChip != null && uiState.quickMath == null,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.8f, animationSpec = spring(dampingRatio = 0.68f)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f)
        ) {
            uiState.screenshotChip?.let { shot ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PrismPink.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, PrismPink.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("kb_screenshot_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 9.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable { listener.onScreenshotChipAction(shot) }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Image,
                                contentDescription = "Screenshot quick action",
                                tint = PrismPink,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = shot.label,
                                color = palette.keyText,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { listener.onDismissScreenshotChip() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss screenshot chip",
                                tint = palette.subText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Priority 3: Smart Copy Quick-Paste Chip
        AnimatedVisibility(
            visible = uiState.quickPasteClip != null && uiState.quickMath == null && uiState.screenshotChip == null,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.8f, animationSpec = spring(dampingRatio = 0.68f)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f)
        ) {
            uiState.quickPasteClip?.let { clip ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PrismCyan.copy(alpha = 0.17f),
                    border = BorderStroke(1.dp, PrismCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("kb_quick_paste_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clickable { listener.onQuickPasteTap(clip) }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentPaste,
                                contentDescription = "Quick paste copied text",
                                tint = PrismCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = clip.text.replace('\n', ' '),
                                color = palette.keyText,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { listener.onDismissQuickPaste() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss quick paste",
                                tint = palette.subText,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Analysis-First Suggestion Bar Rule (1h or 5h before predictions unlock)
        if (uiState.quickPasteClip == null && uiState.screenshotChip == null) {
            if (!uiState.analysisStatus.isPredictionsUnlocked) {
                AnalysisModeStatusStrip(
                    status = uiState.analysisStatus,
                    palette = palette,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("kb_analysis_status_strip")
                )
            } else {
                // Airy Full-Pill Suggestion Ribbon matching the minimalist bubble keyboard
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.suggestionBg,
                    border = BorderStroke(0.85.dp, palette.keyBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        uiState.suggestions.forEachIndexed { index, word ->
                            if (index > 0) {
                                Text(
                                    text = "·",
                                    color = palette.subText.copy(alpha = 0.55f),
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            SamsungBlurSqueezeSuggestionChip(
                                word = word,
                                generationKey = "${uiState.suggestionGeneration}_${index}_$word",
                                isPrimary = index == 0 && uiState.currentWord.isNotEmpty(),
                                palette = palette,
                                onClick = { listener.onSuggestionTap(word) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kb_suggestion_$index")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisModeStatusStrip(
    status: com.example.colourboard.engine.AnalysisStatus,
    palette: KeyboardThemePalette,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = palette.suggestionBg,
        border = BorderStroke(
            width = 0.85.dp,
            color = palette.keyBorder
        ),
        modifier = modifier.height(36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(PrismCyan, PrismViolet)))
                    )
                    Text(
                        text = status.statusStripLabel(),
                        color = palette.keyText.copy(alpha = 0.88f),
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (status.wordsAnalyzed > 0) {
                    Text(
                        text = "${status.wordsAnalyzed}w",
                        color = PrismCyan,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
            // Sleek hairline progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(palette.keyBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(status.progressFraction.coerceIn(0.03f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(PrismCyan, PrismViolet, PrismPink)))
                )
            }
        }
    }
}

@Composable
private fun SamsungBlurSqueezeSuggestionChip(
    word: String,
    generationKey: String,
    isPrimary: Boolean,
    palette: KeyboardThemePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleXAnim = remember(generationKey) { Animatable(0.74f) }
    val scaleYAnim = remember(generationKey) { Animatable(0.84f) }
    val alphaAnim = remember(generationKey) { Animatable(0f) }
    val blurAnim = remember(generationKey) { Animatable(7f) }

    LaunchedEffect(generationKey) {
        launch {
            scaleXAnim.animateTo(
                1f,
                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            scaleYAnim.animateTo(
                1f,
                spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
            )
        }
        launch {
            alphaAnim.animateTo(1f, tween(170))
        }
        launch {
            blurAnim.animateTo(0f, tween(210))
        }
    }

    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurAnim.value > 0.25f) {
        Modifier.blur(blurAnim.value.dp)
    } else {
        Modifier
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (isPrimary) palette.accentChipBg else Color.Transparent,
        border = if (isPrimary) BorderStroke(0.9.dp, palette.glowPrimary.copy(alpha = 0.45f)) else null,
        modifier = modifier
            .height(28.dp)
            .graphicsLayer {
                scaleX = scaleXAnim.value
                scaleY = scaleYAnim.value
                alpha = alphaAnim.value
            }
            .then(blurMod)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = word,
                color = if (isPrimary) palette.accentChipText else palette.keyText,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dedicated Selection / Edit Bar Panel (Select All, Cut, Copy, Paste, Undo, Redo).
 */
@Composable
fun EditSelectionPanel(
    canUndo: Boolean,
    canRedo: Boolean,
    palette: KeyboardThemePalette,
    listener: KeyboardActionListener,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(228.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Text Selection & Edit Studio",
                color = palette.keyText,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Surface(
                onClick = { listener.onSwitchPanel(ActiveKeyboardPanel.KEYS) },
                shape = CircleShape,
                color = palette.functionKeyBg,
                modifier = Modifier.testTag("kb_edit_back_abc")
            ) {
                Text(
                    text = "ABC",
                    color = palette.keyText,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditActionTile(
                label = "Select All",
                icon = Icons.Filled.SelectAll,
                accent = PrismCyan,
                palette = palette,
                onClick = { listener.onSelectAll() },
                modifier = Modifier.weight(1f).testTag("kb_edit_select_all")
            )
            EditActionTile(
                label = "Cut",
                icon = Icons.Filled.ContentCut,
                accent = PrismPink,
                palette = palette,
                onClick = { listener.onCut() },
                modifier = Modifier.weight(1f).testTag("kb_edit_cut")
            )
            EditActionTile(
                label = "Copy",
                icon = Icons.Filled.ContentCopy,
                accent = PrismBlue,
                palette = palette,
                onClick = { listener.onCopy() },
                modifier = Modifier.weight(1f).testTag("kb_edit_copy")
            )
            EditActionTile(
                label = "Paste",
                icon = Icons.Filled.ContentPaste,
                accent = PrismMint,
                palette = palette,
                onClick = { listener.onPaste() },
                modifier = Modifier.weight(1f).testTag("kb_edit_paste")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EditActionTile(
                label = "Undo",
                icon = Icons.AutoMirrored.Filled.Undo,
                accent = PrismViolet,
                enabled = canUndo,
                palette = palette,
                onClick = { listener.onUndoTap() },
                modifier = Modifier.weight(1f).testTag("kb_edit_undo")
            )
            EditActionTile(
                label = "Redo",
                icon = Icons.AutoMirrored.Filled.Redo,
                accent = PrismViolet,
                enabled = canRedo,
                palette = palette,
                onClick = { listener.onRedoTap() },
                modifier = Modifier.weight(1f).testTag("kb_edit_redo")
            )
            EditActionTile(
                label = "← Cursor",
                icon = null,
                accent = PrismCyan,
                palette = palette,
                onClick = { listener.onSpaceCursorMove(-1) },
                modifier = Modifier.weight(1f).testTag("kb_edit_cursor_left")
            )
            EditActionTile(
                label = "Cursor →",
                icon = null,
                accent = PrismCyan,
                palette = palette,
                onClick = { listener.onSpaceCursorMove(1) },
                modifier = Modifier.weight(1f).testTag("kb_edit_cursor_right")
            )
        }
    }
}

@Composable
private fun EditActionTile(
    label: String,
    icon: ImageVector?,
    accent: Color,
    palette: KeyboardThemePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = palette.keyBg,
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.35f) else palette.keyBorder),
        modifier = modifier
            .height(68.dp)
            .alpha(if (enabled) 1f else 0.45f)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = label,
                color = palette.keyText,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                maxLines = 1
            )
        }
    }
}

private enum class ClipboardQuickFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    LINKS("Links"),
    NUMBERS("Numbers")
}

/**
 * Unlimited Clipboard History Panel with Search, Quick Filters (IME-safe), Pin/Unpin,
 * Clear Unpinned button, Delete, smooth item animations, and Auto-Clear Timer controls.
 */
@Composable
fun ClipboardHistoryPanel(
    entries: List<ClipboardEntry>,
    autoClearTimer: AutoClearTimer,
    onSelectAutoClear: (AutoClearTimer) -> Unit,
    palette: KeyboardThemePalette,
    listener: KeyboardActionListener,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ClipboardQuickFilter.ALL) }
    val unpinnedCount = remember(entries) { entries.count { !it.pinned } }

    val filtered = remember(entries, searchQuery, activeFilter) {
        entries.filter { entry ->
            val matchesQuery = searchQuery.isBlank() ||
                entry.text.contains(searchQuery.trim(), ignoreCase = true)
            val matchesFilter = when (activeFilter) {
                ClipboardQuickFilter.ALL -> true
                ClipboardQuickFilter.PINNED -> entry.pinned
                ClipboardQuickFilter.LINKS -> entry.text.contains("http", ignoreCase = true) ||
                    entry.text.contains("www.", ignoreCase = true) ||
                    entry.text.contains(".com", ignoreCase = true)
                ClipboardQuickFilter.NUMBERS -> entry.text.any { it.isDigit() }
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Search bar + Labeled Clear Unpinned + ABC return
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.keyBg,
                border = BorderStroke(1.dp, palette.keyBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search clipboard",
                        tint = palette.subText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search ${entries.size} clips…",
                                color = palette.subText,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = palette.keyText,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 12.5.sp
                            ),
                            cursorBrush = SolidColor(PrismCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("kb_clip_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = palette.subText,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            Surface(
                onClick = { listener.onClipboardClearUnpinned() },
                enabled = unpinnedCount > 0,
                shape = RoundedCornerShape(10.dp),
                color = if (unpinnedCount > 0) PrismPink.copy(alpha = 0.16f) else palette.functionKeyBg,
                border = BorderStroke(
                    1.dp,
                    if (unpinnedCount > 0) PrismPink.copy(alpha = 0.55f) else palette.keyBorder
                ),
                modifier = Modifier
                    .height(34.dp)
                    .alpha(if (unpinnedCount > 0) 1f else 0.5f)
                    .testTag("kb_clip_clear_unpinned")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear unpinned clipboard history",
                        tint = PrismPink,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Clear Unpinned",
                        color = if (unpinnedCount > 0) PrismPink else palette.subText,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = { listener.onSwitchPanel(ActiveKeyboardPanel.KEYS) },
                shape = RoundedCornerShape(10.dp),
                color = palette.functionKeyBg,
                modifier = Modifier
                    .height(34.dp)
                    .testTag("kb_clip_back_abc")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text(
                        text = "ABC",
                        color = palette.keyText,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Row 2: Quick filter chips (work seamlessly inside IME & Playground) + Auto-clear timer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            ClipboardQuickFilter.entries.forEach { filter ->
                val selected = filter == activeFilter
                Surface(
                    onClick = { activeFilter = filter },
                    shape = CircleShape,
                    color = if (selected) PrismViolet.copy(alpha = 0.24f) else palette.functionKeyBg,
                    border = if (selected) BorderStroke(1.dp, PrismViolet) else null,
                    modifier = Modifier.testTag("kb_clip_filter_${filter.name.lowercase()}")
                ) {
                    Text(
                        text = filter.label,
                        color = if (selected) PrismViolet else palette.subText,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = "Auto-clear timer",
                tint = PrismCyan,
                modifier = Modifier.size(14.dp)
            )
            AutoClearTimer.entries.forEach { timer ->
                val selected = timer == autoClearTimer
                Surface(
                    onClick = { onSelectAutoClear(timer) },
                    shape = CircleShape,
                    color = if (selected) PrismCyan.copy(alpha = 0.24f) else palette.functionKeyBg,
                    border = if (selected) BorderStroke(1.dp, PrismCyan) else null
                ) {
                    Text(
                        text = timer.label,
                        color = if (selected) PrismCyan else palette.subText,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Unlimited history list with smooth item animations
        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        entries.isEmpty() -> "Copied text appears here automatically.\nPin items to keep them safe from Clear Unpinned & auto-clear."
                        searchQuery.isNotBlank() -> "No clips match \"$searchQuery\""
                        else -> "No clips in ${activeFilter.label}"
                    },
                    color = palette.subText,
                    fontSize = 12.5.sp,
                    fontFamily = PlusJakartaFontFamily
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 4.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.keyBg,
                        border = BorderStroke(
                            1.dp,
                            if (entry.pinned) PrismViolet.copy(alpha = 0.65f) else palette.keyBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clickable { listener.onClipboardItemPaste(entry) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
                        ) {
                            Text(
                                text = entry.text,
                                color = palette.keyText,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { listener.onClipboardPinToggle(entry.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (entry.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = if (entry.pinned) "Unpin clip" else "Pin clip",
                                    tint = if (entry.pinned) PrismViolet else palette.subText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { listener.onClipboardDelete(entry.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete clip",
                                    tint = palette.subText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive OCR Block Selection Overlay Panel triggered via long-press on OCR.
 * Lets users inspect individual extracted text blocks/lines and copy or paste any block cleanly.
 */
@Composable
fun OcrSelectionOverlayPanel(
    blocks: List<String>,
    fullText: String,
    palette: KeyboardThemePalette,
    listener: KeyboardActionListener,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.DocumentScanner,
                contentDescription = "OCR text selection",
                tint = PrismViolet,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = "Screen OCR · Select text",
                color = palette.keyText,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (fullText.isNotBlank()) {
                Surface(
                    onClick = { listener.onOcrBlockCopy(fullText) },
                    shape = RoundedCornerShape(10.dp),
                    color = PrismCyan.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, PrismCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("kb_ocr_copy_all")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "Copy All",
                            color = PrismCyan,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
                Surface(
                    onClick = { listener.onOcrBlockPaste(fullText) },
                    shape = RoundedCornerShape(10.dp),
                    color = PrismViolet.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, PrismViolet.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("kb_ocr_paste_all")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "Paste All",
                            color = palette.keyText,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            Surface(
                onClick = { listener.onSwitchPanel(ActiveKeyboardPanel.KEYS) },
                shape = RoundedCornerShape(10.dp),
                color = palette.functionKeyBg,
                modifier = Modifier
                    .height(30.dp)
                    .testTag("kb_ocr_back_abc")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text(
                        text = "ABC",
                        color = palette.keyText,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        if (blocks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Scanning screen text blocks…",
                    color = palette.subText,
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 4.dp)
            ) {
                items(blocks.size, key = { idx -> "${idx}_${blocks[idx].hashCode()}" }) { idx ->
                    val block = blocks[idx]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.keyBg,
                        border = BorderStroke(1.dp, PrismViolet.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                            .clickable { listener.onOcrBlockPaste(block) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
                        ) {
                            Text(
                                text = block,
                                color = palette.keyText,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 13.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { listener.onOcrBlockCopy(block) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy text block",
                                    tint = PrismCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { listener.onOcrBlockPaste(block) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = "Paste text block",
                                    tint = PrismViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smooth animated Emoji Picker Panel integrated directly inside ColourBoard.
 */
@Composable
fun EmojiPickerPanel(
    palette: KeyboardThemePalette,
    listener: KeyboardActionListener,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val categories = KeyboardLayouts.emojiCategories

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(256.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        // Category Tabs + Backspace + ABC
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = { listener.onSwitchPanel(ActiveKeyboardPanel.KEYS) },
                shape = RoundedCornerShape(10.dp),
                color = palette.functionKeyBg,
                modifier = Modifier
                    .height(32.dp)
                    .testTag("kb_emoji_back_abc")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text(
                        text = "ABC",
                        color = palette.keyText,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            categories.forEachIndexed { idx, cat ->
                val isSelected = idx == selectedTab
                Surface(
                    onClick = { selectedTab = idx },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) PrismCyan.copy(alpha = 0.22f) else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, PrismCyan.copy(alpha = 0.6f)) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = cat.icon, fontSize = 16.sp)
                    }
                }
            }

            IconButton(
                onClick = { listener.onDeleteChar() },
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.functionKeyBg)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    tint = palette.keyText,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(categories[selectedTab].emojis) { emoji ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { listener.onEmojiTap(emoji) }
                ) {
                    Text(text = emoji, fontSize = 24.sp)
                }
            }
        }
    }
}

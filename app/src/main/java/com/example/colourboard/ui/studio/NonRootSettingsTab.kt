package com.example.colourboard.ui.studio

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colourboard.data.AnalysisWindow
import com.example.colourboard.data.AutoClearTimer
import com.example.colourboard.data.ClipboardEntry
import com.example.colourboard.data.ColourBoardSettings
import com.example.colourboard.engine.AnalysisStatus
import com.example.ui.theme.MintChipBg
import com.example.ui.theme.MintDotInactive
import com.example.ui.theme.MintHairline
import com.example.ui.theme.MintInkPrimary
import com.example.ui.theme.MintInkSecondary
import com.example.ui.theme.MintSoftTile
import com.example.ui.theme.MintSparkleGold
import com.example.ui.theme.MintSurfaceWhite
import com.example.ui.theme.PineTeal
import com.example.ui.theme.PineTealLight
import com.example.ui.theme.PlusJakartaFontFamily

/**
 * Screen 4 — "Settings" (Bottom Navigation LAST Tab: Non-Root Settings & Everyday Preferences)
 * Faithfully matches the minimalist daylight mint-white & pine-teal mockup:
 * - Subtitle + "Works on any Android" pill badge
 * - Grouped hairline-divided white settings card (Appearance, Typing, Clipboard & OCR, Privacy & Intro)
 * - "Suggestion ribbon" interactive 3-segment switcher (Words | Emoji | Clipboard) with live preview pill
 */
@Composable
fun NonRootSettingsTab(
    imeStatus: ImeActivationStatus,
    settings: ColourBoardSettings,
    analysisStatus: AnalysisStatus,
    isRunningOcr: Boolean,
    clipboardEntries: List<ClipboardEntry>,
    onOpenInputSettings: () -> Unit,
    onShowInputPicker: () -> Unit,
    onOpenThemesStudio: () -> Unit,
    onDynamicColorToggle: (Boolean) -> Unit,
    onApplyGboardSoundAll: () -> Unit,
    onNumberRowToggle: (Boolean) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onPhotoOcr: () -> Unit,
    onSelectAnalysisWindow: (AnalysisWindow) -> Unit,
    onResetAnalysis: () -> Unit,
    onAutoClearSelect: (AutoClearTimer) -> Unit,
    onClearUnpinnedClips: () -> Unit,
    onCopySample: () -> Unit,
    onReplayIntro: () -> Unit,
    onReopenRootChoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var ribbonTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Subtitle + "Works on any Android" Pill Badge
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Helpful keyboard options, no root access needed.",
                    color = MintInkSecondary,
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MintChipBg
                ) {
                    Text(
                        text = "Works on any Android",
                        color = MintInkPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // 2. Main Grouped Crisp White Settings Card (Appearance / Typing / Clipboard & Privacy)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Section: Appearance
                    SectionLabel("Appearance")

                    MintSwitchRow(
                        title = "Dynamic system color",
                        subtitle = "Match keyboard keys & accents to your Android wallpaper",
                        checked = settings.dynamicColorEnabled,
                        onCheckedChange = onDynamicColorToggle,
                        tag = "toggle_dynamic_color"
                    )

                    // Row: Theme & Sound Studio
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenThemesStudio)
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                            .testTag("settings_open_themes_studio_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Themes, Glow & Sound Studio",
                                color = MintInkPrimary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${settings.themeMode.label} · Customize colors & 5-category key sounds",
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 12.5.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Themes and Sound Studio",
                            tint = MintInkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Row: Dedicated Number Row
                    MintSwitchRow(
                        title = "Dedicated number row",
                        subtitle = "Show 1–0 quick digits directly above letters",
                        checked = settings.showNumberRow,
                        onCheckedChange = onNumberRowToggle,
                        tag = "toggle_number_row"
                    )

                    HorizontalDivider(color = MintHairline, thickness = 1.dp)

                    // Section: Typing
                    SectionLabel("Typing")

                    MintSwitchRow(
                        title = "Haptic key feedback",
                        subtitle = "Crisp tactile pulses as you tap and swipe",
                        checked = settings.masterHapticsEnabled,
                        onCheckedChange = onHapticToggle,
                        tag = "toggle_master_haptic"
                    )

                    MintSwitchRow(
                        title = "Sound on keypress",
                        subtitle = "Gboard matte keypress sound or custom audio as you type",
                        checked = settings.masterSoundEnabled,
                        onCheckedChange = onSoundToggle,
                        tag = "toggle_master_sound"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onApplyGboardSoundAll,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PineTeal.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("settings_apply_gboard_sound_btn")
                        ) {
                            Text("Use Gboard Sound", color = PineTeal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Analysis-First Prediction Gate (1h / 5h)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Analysis-First predictions",
                            color = MintInkPrimary,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (analysisStatus.isPredictionsUnlocked) {
                                "Unlocked · ${analysisStatus.wordsAnalyzed} words learned locally"
                            } else {
                                "Learning style (${settings.analysisWindow.shortLabel}) · ${analysisStatus.formatRemainingCompact()}"
                            },
                            color = MintInkSecondary,
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 12.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(MintChipBg)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(analysisStatus.progressFraction.coerceIn(0.04f, 1f))
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(PineTeal)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnalysisWindow.entries.forEach { window ->
                                FilterChip(
                                    selected = settings.analysisWindow == window,
                                    onClick = { onSelectAnalysisWindow(window) },
                                    label = { Text(window.label, fontSize = 12.sp, fontWeight = FontWeight.Medium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PineTeal,
                                        selectedLabelColor = Color.White,
                                        containerColor = MintSoftTile,
                                        labelColor = MintInkPrimary
                                    ),
                                    border = null,
                                    modifier = Modifier.testTag("analysis_window_${window.id}")
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = onResetAnalysis,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MintHairline),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("analysis_reset_button")
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = MintInkPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset", color = MintInkPrimary, fontSize = 12.sp)
                            }
                        }
                    }

                    HorizontalDivider(color = MintHairline, thickness = 1.dp)

                    // Section: Clipboard & OCR
                    SectionLabel("Clipboard & Privacy")

                    // Non-Root Photo OCR Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Non-root Photo OCR",
                                color = MintInkPrimary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Extract text blocks from screenshots with zero storage permissions",
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 12.5.sp
                            )
                        }
                        Button(
                            onClick = onPhotoOcr,
                            enabled = !isRunningOcr,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PineTeal,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("nonroot_photo_ocr_btn")
                        ) {
                            Icon(Icons.Filled.DocumentScanner, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (isRunningOcr) "…" else "Scan", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Clipboard Auto-Clear & Clear Unpinned
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Clipboard auto-clear (${clipboardEntries.size} saved)",
                                color = MintInkPrimary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            )
                            Text(
                                text = "Clear unpinned",
                                color = PineTeal,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onClearUnpinnedClips)
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                                    .testTag("nonroot_clear_unpinned_btn")
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AutoClearTimer.entries.forEach { timer ->
                                FilterChip(
                                    selected = settings.clipboardAutoClear == timer,
                                    onClick = { onAutoClearSelect(timer) },
                                    label = { Text(timer.label, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PineTeal,
                                        selectedLabelColor = Color.White,
                                        containerColor = MintSoftTile,
                                        labelColor = MintInkPrimary
                                    ),
                                    border = null
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MintHairline, thickness = 1.dp)

                    // Standard Android IME Setup + Intro Replay Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (imeStatus.isEnabledInSystem) onShowInputPicker() else onOpenInputSettings() },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MintHairline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("nonroot_switch_ime_btn")
                        ) {
                            Text(
                                text = if (imeStatus.isSelectedAsDefault) "Default Active" else "Set Default IME",
                                color = MintInkPrimary,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = onReplayIntro,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MintHairline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("studio_replay_intro_button")
                        ) {
                            Text("Replay Intro", color = MintInkPrimary, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. "Suggestion ribbon" Section matching Screen 4 bottom!
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Suggestion ribbon",
                    color = MintInkPrimary,
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )

                // Segmented 3-Tab Pill (Words | Emoji | Clipboard)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MintSoftTile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Words", "Emoji", "Clipboard").forEachIndexed { idx, label ->
                            val selected = ribbonTab == idx
                            Surface(
                                onClick = { ribbonTab = idx },
                                shape = RoundedCornerShape(50),
                                color = if (selected) MintSurfaceWhite else Color.Transparent,
                                shadowElevation = if (selected) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("suggestion_ribbon_tab_$idx")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        color = if (selected) MintInkPrimary else MintInkSecondary,
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Preview Pill Card right beneath segmented switcher
                Surface(
                    onClick = { if (ribbonTab == 2) onCopySample() },
                    shape = RoundedCornerShape(18.dp),
                    color = MintSurfaceWhite,
                    border = BorderStroke(1.dp, MintHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val previewText = when (ribbonTab) {
                            0 -> "hello · you · thanks"
                            1 -> "😊 · ✨ · 🔥 · 🎉 · 👍"
                            else -> clipboardEntries.firstOrNull()?.text
                                ?: "Tap to copy a sample clip into history"
                        }
                        Text(
                            text = previewText,
                            color = MintInkPrimary,
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Smart ribbon preview",
                            tint = MintSparkleGold,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your typing stays private on your device.",
                        color = MintInkSecondary,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Switch Mode",
                        color = PineTeal,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onReopenRootChoice)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        color = MintInkSecondary,
        fontFamily = PlusJakartaFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)
    )
}

@Composable
private fun MintSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = MintInkPrimary,
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                color = MintInkSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontSize = 12.5.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PineTeal,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = MintDotInactive,
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

package com.example.colourboard.ui.studio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colourboard.data.ColourBoardSettings
import com.example.colourboard.data.HapticPattern
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.data.KeyboardThemeMode
import com.example.colourboard.data.SoundPreset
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
import kotlin.math.roundToInt

/**
 * Full-Featured Themes, Glow, and 5-Category Sound & Haptic Studio
 * styled in the exact same crisp daylight mint-white & deep pine-teal aesthetic.
 */
@Composable
fun ThemesAndSoundTab(
    settings: ColourBoardSettings,
    onThemeSelect: (KeyboardThemeMode) -> Unit,
    onDynamicColorToggle: (Boolean) -> Unit,
    onApplyGboardSoundAll: () -> Unit,
    onGlowChange: (Float) -> Unit,
    onHapticStrengthChange: (Float) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onNumberRowToggle: (Boolean) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onSelectPreset: (KeyCategory, SoundPreset) -> Unit,
    onPickCustomAudio: (KeyCategory) -> Unit,
    onSelectHapticPattern: (KeyCategory, HapticPattern) -> Unit,
    onCategoryHapticStrength: (KeyCategory, Float) -> Unit,
    onPreviewCategory: (KeyCategory) -> Unit,
    onResetCategory: (KeyCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        // Minimalist Mint-Soft Segmented Pill Switcher (matches Suggestion ribbon style)
        Surface(
            shape = RoundedCornerShape(50),
            color = MintSoftTile,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SubTabPill(
                    label = "Themes & Feel",
                    icon = Icons.Filled.Palette,
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_subtab_themes")
                )
                SubTabPill(
                    label = "Sound Studio",
                    icon = Icons.Filled.GraphicEq,
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_subtab_sound")
                )
            }
        }

        AnimatedContent(
            targetState = subTab,
            transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(130))) },
            modifier = Modifier.weight(1f),
            label = "themes_sound_subtab"
        ) { active ->
            if (active == 0) {
                ThemesFeelList(
                    settings = settings,
                    onThemeSelect = onThemeSelect,
                    onDynamicColorToggle = onDynamicColorToggle,
                    onGlowChange = onGlowChange,
                    onHapticStrengthChange = onHapticStrengthChange,
                    onSoundVolumeChange = onSoundVolumeChange,
                    onNumberRowToggle = onNumberRowToggle,
                    onSoundToggle = onSoundToggle,
                    onHapticToggle = onHapticToggle
                )
            } else {
                SoundStudioList(
                    settings = settings,
                    onApplyGboardSoundAll = onApplyGboardSoundAll,
                    onSoundToggle = onSoundToggle,
                    onHapticToggle = onHapticToggle,
                    onSelectPreset = onSelectPreset,
                    onPickCustomAudio = onPickCustomAudio,
                    onSelectHapticPattern = onSelectHapticPattern,
                    onCategoryHapticStrength = onCategoryHapticStrength,
                    onPreviewCategory = onPreviewCategory,
                    onResetCategory = onResetCategory
                )
            }
        }
    }
}

@Composable
private fun SubTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MintSurfaceWhite else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier.height(38.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) PineTeal else MintInkSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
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

@Composable
private fun ThemesFeelList(
    settings: ColourBoardSettings,
    onThemeSelect: (KeyboardThemeMode) -> Unit,
    onDynamicColorToggle: (Boolean) -> Unit,
    onGlowChange: (Float) -> Unit,
    onHapticStrengthChange: (Float) -> Unit,
    onSoundVolumeChange: (Float) -> Unit,
    onNumberRowToggle: (Boolean) -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticToggle: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Keyboard Color & Theme",
                        color = MintInkPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp
                    )
                    KeyboardThemeMode.entries.chunked(3).forEach { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowModes.forEach { mode ->
                                val selected = settings.themeMode == mode
                                val isLightCard = mode == KeyboardThemeMode.LIGHT ||
                                    mode == KeyboardThemeMode.MINT_TEAL ||
                                    mode == KeyboardThemeMode.PRISM_COLOR
                                val previewBrush = when (mode) {
                                    KeyboardThemeMode.DYNAMIC -> Brush.linearGradient(listOf(PineTeal, Color(0xFF39B79F), Color(0xFF6BA6FF)))
                                    KeyboardThemeMode.MINT_TEAL -> Brush.linearGradient(listOf(Color(0xFFE7F5F1), Color(0xFFC1E4DC)))
                                    KeyboardThemeMode.PRISM_COLOR -> Brush.linearGradient(listOf(Color(0xFFE7E4FF), Color(0xFFF6E2F5)))
                                    KeyboardThemeMode.LIGHT -> Brush.linearGradient(listOf(Color(0xFFF6FAF9), Color(0xFFD6E4FA)))
                                    KeyboardThemeMode.DARK -> Brush.linearGradient(listOf(Color(0xFF151E2E), Color(0xFF0A0F19)))
                                    KeyboardThemeMode.GLASS -> Brush.linearGradient(listOf(Color(0xFF1A2D50), Color(0xFF352259), Color(0xFF4B2157)))
                                }
                                Surface(
                                    onClick = { onThemeSelect(mode) },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        width = if (selected) 2.2.dp else 1.dp,
                                        color = if (selected) PineTeal else MintHairline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(86.dp)
                                        .testTag("theme_option_${mode.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(previewBrush)
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.align(Alignment.TopStart)
                                        ) {
                                            repeat(3) { idx ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 13.dp, height = 9.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(
                                                            if (isLightCard) Color.White
                                                            else Color.White.copy(alpha = 0.24f + idx * 0.08f)
                                                        )
                                                )
                                            }
                                        }
                                        Text(
                                            text = mode.label,
                                            color = if (isLightCard) MintInkPrimary else Color.White,
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            modifier = Modifier.align(Alignment.BottomStart)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MintHairline, thickness = 1.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDynamicColorToggle(!settings.dynamicColorEnabled) }
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Dynamic Wallpaper Color",
                                color = MintInkPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            )
                            Text(
                                text = "Infuse keyboard accents & Enter key with Material You colors",
                                color = MintInkSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = settings.dynamicColorEnabled,
                            onCheckedChange = onDynamicColorToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PineTeal,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = MintDotInactive,
                                uncheckedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.testTag("themes_toggle_dynamic_color")
                        )
                    }
                }
            }
        }

        // Glow, Haptics, and Sound Volume Sliders
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MintSliderRow(
                        title = "Touch Glow Intensity",
                        valuePercent = (settings.touchGlowIntensity * 100).roundToInt(),
                        value = settings.touchGlowIntensity,
                        onValueChange = onGlowChange,
                        tag = "slider_touch_glow"
                    )
                    MintSliderRow(
                        title = "Master Haptic Strength",
                        valuePercent = (settings.masterHapticStrength * 100).roundToInt(),
                        value = settings.masterHapticStrength,
                        onValueChange = onHapticStrengthChange,
                        tag = "slider_haptic_strength"
                    )
                    MintSliderRow(
                        title = "Key Sound Volume",
                        valuePercent = (settings.soundVolume * 100).roundToInt(),
                        value = settings.soundVolume,
                        onValueChange = onSoundVolumeChange,
                        tag = "slider_sound_volume"
                    )
                }
            }
        }

        // Ergonomics Toggles
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    StudioToggleRow(
                        title = "Dedicated Number Row (1–0)",
                        subtitle = "Show quick digits directly above Q–P",
                        checked = settings.showNumberRow,
                        onCheckedChange = onNumberRowToggle,
                        tag = "themes_toggle_number_row"
                    )
                    HorizontalDivider(color = MintHairline, thickness = 1.dp)
                    StudioToggleRow(
                        title = "Master Key Tap Sounds",
                        subtitle = "Enable built-in & custom per-category key audio",
                        checked = settings.masterSoundEnabled,
                        onCheckedChange = onSoundToggle,
                        tag = "themes_toggle_master_sound"
                    )
                    HorizontalDivider(color = MintHairline, thickness = 1.dp)
                    StudioToggleRow(
                        title = "Master Haptic Vibration",
                        subtitle = "Enable tactile pulses across keys & gestures",
                        checked = settings.masterHapticsEnabled,
                        onCheckedChange = onHapticToggle,
                        tag = "themes_toggle_master_haptic"
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundStudioList(
    settings: ColourBoardSettings,
    onApplyGboardSoundAll: () -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticToggle: (Boolean) -> Unit,
    onSelectPreset: (KeyCategory, SoundPreset) -> Unit,
    onPickCustomAudio: (KeyCategory) -> Unit,
    onSelectHapticPattern: (KeyCategory, HapticPattern) -> Unit,
    onCategoryHapticStrength: (KeyCategory, Float) -> Unit,
    onPreviewCategory: (KeyCategory) -> Unit,
    onResetCategory: (KeyCategory) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MintSoftTile,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = PineTeal, modifier = Modifier.size(19.dp))
                            Text("Sound", color = MintInkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Switch(
                                checked = settings.masterSoundEnabled,
                                onCheckedChange = onSoundToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PineTeal,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MintDotInactive,
                                    uncheckedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("audio_master_sound_switch")
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Vibration, contentDescription = null, tint = PineTeal, modifier = Modifier.size(19.dp))
                            Text("Haptics", color = MintInkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Switch(
                                checked = settings.masterHapticsEnabled,
                                onCheckedChange = onHapticToggle,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = PineTeal,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MintDotInactive,
                                    uncheckedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("audio_master_haptic_switch")
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onApplyGboardSoundAll,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, PineTeal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .testTag("sound_studio_apply_gboard_all")
                    ) {
                        Text(
                            text = "Apply Gboard Sound to All Key Categories",
                            color = PineTeal,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        items(KeyCategory.entries, key = { it.id }) { category ->
            val cfg = settings.categoryConfigs[category] ?: return@items
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MintSurfaceWhite,
                border = BorderStroke(1.dp, MintHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category.title,
                                color = MintInkPrimary,
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp
                            )
                            Text(
                                text = category.subtitle,
                                color = MintInkSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 12.5.sp
                            )
                        }
                        IconButton(
                            onClick = { onPreviewCategory(category) },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(PineTealLight)
                                .testTag("preview_cat_${category.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Preview ${category.title}",
                                tint = PineTeal
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { onResetCategory(category) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("reset_cat_${category.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = "Reset ${category.title}",
                                tint = MintInkSecondary
                            )
                        }
                    }

                    if (!cfg.customSoundName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PineTealLight
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.AudioFile, contentDescription = null, tint = PineTeal, modifier = Modifier.size(17.dp))
                                Text(
                                    text = "Saved internally: ${cfg.customSoundName}",
                                    color = PineTeal,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Built-in Sound Preset",
                        color = MintInkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SoundPreset.entries.forEach { preset ->
                            val selected = cfg.customSoundPath == null && cfg.soundPreset == preset
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(category, preset) },
                                label = { Text(preset.displayName, fontSize = 12.sp) },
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

                    OutlinedButton(
                        onClick = { onPickCustomAudio(category) },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MintHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("pick_audio_${category.id}")
                    ) {
                        Icon(Icons.Filled.AudioFile, contentDescription = null, tint = PineTeal, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pick Custom Sound (WAV / MP3 / OGG)", color = MintInkPrimary, fontSize = 12.5.sp)
                    }

                    Text(
                        text = "Tapping / Haptic Pattern",
                        color = MintInkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HapticPattern.entries.forEach { pattern ->
                            FilterChip(
                                selected = cfg.hapticPattern == pattern,
                                onClick = { onSelectHapticPattern(category, pattern) },
                                label = { Text(pattern.displayName, fontSize = 12.sp) },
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

                    MintSliderRow(
                        title = "Category Haptic Strength",
                        valuePercent = (cfg.hapticStrength * 100).roundToInt(),
                        value = cfg.hapticStrength,
                        onValueChange = { onCategoryHapticStrength(category, it) },
                        tag = "haptic_slider_${category.id}"
                    )
                }
            }
        }
    }
}

@Composable
private fun MintSliderRow(
    title: String,
    valuePercent: Int,
    value: Float,
    onValueChange: (Float) -> Unit,
    tag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, color = MintInkPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(
                text = "$valuePercent%",
                color = PineTeal,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = PineTeal,
                activeTrackColor = PineTeal,
                inactiveTrackColor = MintChipBg
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun StudioToggleRow(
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = MintInkPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(text = subtitle, color = MintInkSecondary, fontSize = 12.5.sp)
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

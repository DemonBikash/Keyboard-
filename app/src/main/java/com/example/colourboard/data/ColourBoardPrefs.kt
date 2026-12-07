package com.example.colourboard.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KeyboardThemeMode(val id: String, val label: String) {
    LIGHT("light", "Light Prism"),
    DARK("dark", "Obsidian Glow"),
    GLASS("glass", "Frosted Glass");

    companion object {
        fun fromId(id: String?): KeyboardThemeMode =
            entries.firstOrNull { it.id == id } ?: GLASS
    }
}

enum class KeyCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val defaultSound: SoundPreset,
    val defaultHaptic: HapticPattern,
    val defaultHapticStrength: Float
) {
    SMALL_KEYS(
        id = "small_keys",
        title = "Small & Standard Keys",
        subtitle = "Letters Q–P, A–L, Z–M, punctuation & symbols",
        defaultSound = SoundPreset.PRISM_GLASS,
        defaultHaptic = HapticPattern.CRISP_LIGHT,
        defaultHapticStrength = 0.65f
    ),
    LARGE_KEYS(
        id = "large_keys",
        title = "Large & Function Keys",
        subtitle = "Shift, ?123, and Enter action keys",
        defaultSound = SoundPreset.CRISP_CLICK,
        defaultHaptic = HapticPattern.MEDIUM_THUMP,
        defaultHapticStrength = 0.80f
    ),
    SPACEBAR(
        id = "spacebar",
        title = "Spacebar & Cursor Slide",
        subtitle = "Space tap + smooth horizontal cursor glide feedback",
        defaultSound = SoundPreset.SPACE_WOOD,
        defaultHaptic = HapticPattern.SOFT_DEEP,
        defaultHapticStrength = 0.75f
    ),
    BACKSPACE(
        id = "backspace",
        title = "Backspace & Word Erase",
        subtitle = "Delete tap + hold-and-swipe left word deletion",
        defaultSound = SoundPreset.ERASE_WHOOSH,
        defaultHaptic = HapticPattern.DOUBLE_TICK,
        defaultHapticStrength = 0.85f
    ),
    EMOJI_TOOLBAR(
        id = "emoji_toolbar",
        title = "Emoji & Toolbar Actions",
        subtitle = "Emoji, Mic, Clipboard, Undo/Redo & Edit bar",
        defaultSound = SoundPreset.ACTION_CHIME,
        defaultHaptic = HapticPattern.CRISP_LIGHT,
        defaultHapticStrength = 0.60f
    )
}

enum class SoundPreset(val id: String, val displayName: String) {
    PRISM_GLASS("prism_glass", "Prism Glass Tap"),
    SOFT_THOCK("soft_thock", "Creamy Thock"),
    CRISP_CLICK("crisp_click", "Tactile Click"),
    SPACE_WOOD("space_wood", "Deep Space Thud"),
    ERASE_WHOOSH("erase_whoosh", "Crisp Erase Tick"),
    ACTION_CHIME("action_chime", "Glass Chime"),
    SILENT("silent", "Muted");

    companion object {
        fun fromId(id: String?): SoundPreset =
            entries.firstOrNull { it.id == id } ?: PRISM_GLASS
    }
}

enum class HapticPattern(val id: String, val displayName: String) {
    NONE("none", "Off"),
    CRISP_LIGHT("crisp_light", "Crisp Tap"),
    MEDIUM_THUMP("medium_thump", "Solid Thump"),
    SOFT_DEEP("soft_deep", "Soft Deep Pulse"),
    DOUBLE_TICK("double_tick", "Double Detent"),
    SHARP_SNAP("sharp_snap", "Sharp Mechanical");

    companion object {
        fun fromId(id: String?): HapticPattern =
            entries.firstOrNull { it.id == id } ?: CRISP_LIGHT
    }
}

enum class AutoClearTimer(val id: String, val label: String, val durationMs: Long) {
    OFF("off", "Never", 0L),
    ONE_MIN("1m", "1 min", 60_000L),
    FIVE_MIN("5m", "5 min", 5 * 60_000L),
    FIFTEEN_MIN("15m", "15 min", 15 * 60_000L),
    ONE_HOUR("1h", "1 hour", 60 * 60_000L);

    companion object {
        fun fromId(id: String?): AutoClearTimer =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

enum class AnalysisWindow(val id: String, val label: String, val shortLabel: String, val durationMs: Long) {
    ONE_HOUR("1h", "1 Hour", "1h", 60L * 60L * 1000L),
    FIVE_HOURS("5h", "5 Hours", "5h", 5L * 60L * 60L * 1000L);

    companion object {
        fun fromId(id: String?): AnalysisWindow =
            entries.firstOrNull { it.id == id } ?: ONE_HOUR
    }
}

enum class RootChoiceMode(val id: String) {
    UNDECIDED("undecided"),
    ROOT("root"),
    NO_ROOT("no_root");

    companion object {
        fun fromId(id: String?): RootChoiceMode =
            entries.firstOrNull { it.id == id } ?: UNDECIDED
    }
}

data class CategoryFeedbackConfig(
    val soundPreset: SoundPreset,
    val customSoundPath: String?,
    val customSoundName: String?,
    val hapticPattern: HapticPattern,
    val hapticStrength: Float
)

data class ColourBoardSettings(
    val rootChoiceMode: RootChoiceMode = RootChoiceMode.UNDECIDED,
    val rootFeaturesEnabled: Boolean = false,
    val rootGranted: Boolean = false,
    val rootProviderLabel: String = "None",
    val hasCompletedBoot: Boolean = false,
    val themeMode: KeyboardThemeMode = KeyboardThemeMode.GLASS,
    val touchGlowIntensity: Float = 0.78f,
    val masterHapticStrength: Float = 0.75f,
    val masterSoundEnabled: Boolean = true,
    val masterHapticsEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val showNumberRow: Boolean = true,
    val clipboardAutoClear: AutoClearTimer = AutoClearTimer.OFF,
    val analysisWindow: AnalysisWindow = AnalysisWindow.ONE_HOUR,
    val analysisStartTimestampMs: Long = 0L,
    val analysisUnlockedNotified: Boolean = false,
    val categoryConfigs: Map<KeyCategory, CategoryFeedbackConfig> = KeyCategory.entries.associateWith {
        CategoryFeedbackConfig(
            soundPreset = it.defaultSound,
            customSoundPath = null,
            customSoundName = null,
            hapticPattern = it.defaultHaptic,
            hapticStrength = it.defaultHapticStrength
        )
    },
    val settingsVersion: Long = 0L
)

class ColourBoardPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSnapshot())
    val settings: StateFlow<ColourBoardSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSnapshot()
    }

    init {
        ensureAnalysisStartTimestamp()
        _settings.value = readSnapshot()
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun ensureAnalysisStartTimestamp() {
        if (!prefs.contains(KEY_ANALYSIS_START_MS) || prefs.getLong(KEY_ANALYSIS_START_MS, 0L) <= 0L) {
            prefs.edit()
                .putLong(KEY_ANALYSIS_START_MS, System.currentTimeMillis())
                .putBoolean(KEY_ANALYSIS_UNLOCKED_NOTIFIED, false)
                .apply()
        }
    }

    fun release() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun readSnapshot(): ColourBoardSettings {
        val startMs = prefs.getLong(KEY_ANALYSIS_START_MS, 0L).let { existing ->
            if (existing > 0L) existing else System.currentTimeMillis()
        }
        val configs = KeyCategory.entries.associateWith { cat ->
            CategoryFeedbackConfig(
                soundPreset = SoundPreset.fromId(
                    prefs.getString("cat_${cat.id}_sound", cat.defaultSound.id)
                ),
                customSoundPath = prefs.getString("cat_${cat.id}_custom_path", null),
                customSoundName = prefs.getString("cat_${cat.id}_custom_name", null),
                hapticPattern = HapticPattern.fromId(
                    prefs.getString("cat_${cat.id}_haptic", cat.defaultHaptic.id)
                ),
                hapticStrength = prefs.getFloat("cat_${cat.id}_haptic_str", cat.defaultHapticStrength)
            )
        }
        return ColourBoardSettings(
            rootChoiceMode = RootChoiceMode.fromId(
                prefs.getString(KEY_ROOT_CHOICE_MODE, RootChoiceMode.UNDECIDED.id)
            ),
            rootFeaturesEnabled = prefs.getBoolean(KEY_ROOT_FEATURES_ENABLED, false),
            rootGranted = prefs.getBoolean(KEY_ROOT_GRANTED, false),
            rootProviderLabel = prefs.getString(KEY_ROOT_PROVIDER, "None") ?: "None",
            hasCompletedBoot = prefs.getBoolean(KEY_BOOT_DONE, false),
            themeMode = KeyboardThemeMode.fromId(prefs.getString(KEY_THEME, KeyboardThemeMode.GLASS.id)),
            touchGlowIntensity = prefs.getFloat(KEY_GLOW, 0.78f),
            masterHapticStrength = prefs.getFloat(KEY_HAPTIC_STRENGTH, 0.75f),
            masterSoundEnabled = prefs.getBoolean(KEY_MASTER_SOUND, true),
            masterHapticsEnabled = prefs.getBoolean(KEY_MASTER_HAPTIC, true),
            soundVolume = prefs.getFloat(KEY_SOUND_VOLUME, 0.85f),
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, true),
            clipboardAutoClear = AutoClearTimer.fromId(
                prefs.getString(KEY_CLIP_AUTO_CLEAR, AutoClearTimer.OFF.id)
            ),
            analysisWindow = AnalysisWindow.fromId(
                prefs.getString(KEY_ANALYSIS_WINDOW, AnalysisWindow.ONE_HOUR.id)
            ),
            analysisStartTimestampMs = startMs,
            analysisUnlockedNotified = prefs.getBoolean(KEY_ANALYSIS_UNLOCKED_NOTIFIED, false),
            categoryConfigs = configs,
            settingsVersion = prefs.getLong(KEY_VERSION, 0L)
        )
    }

    private fun bump(editor: SharedPreferences.Editor) {
        editor.putLong(KEY_VERSION, System.currentTimeMillis()).apply()
    }

    fun setBootCompleted(done: Boolean) {
        bump(prefs.edit().putBoolean(KEY_BOOT_DONE, done))
    }

    fun saveRootChoice(
        mode: RootChoiceMode,
        enabled: Boolean,
        granted: Boolean,
        providerLabel: String
    ) {
        bump(
            prefs.edit()
                .putString(KEY_ROOT_CHOICE_MODE, mode.id)
                .putBoolean(KEY_ROOT_FEATURES_ENABLED, enabled && granted)
                .putBoolean(KEY_ROOT_GRANTED, granted)
                .putString(KEY_ROOT_PROVIDER, providerLabel)
        )
    }

    fun setRootFeaturesEnabled(enabled: Boolean) {
        val granted = prefs.getBoolean(KEY_ROOT_GRANTED, false)
        bump(
            prefs.edit()
                .putBoolean(KEY_ROOT_FEATURES_ENABLED, enabled && granted)
                .putString(KEY_ROOT_CHOICE_MODE, if (enabled && granted) RootChoiceMode.ROOT.id else RootChoiceMode.NO_ROOT.id)
        )
    }

    fun resetRootChoiceToUndecided() {
        bump(prefs.edit().putString(KEY_ROOT_CHOICE_MODE, RootChoiceMode.UNDECIDED.id))
    }

    fun setThemeMode(mode: KeyboardThemeMode) {
        bump(prefs.edit().putString(KEY_THEME, mode.id))
    }

    fun setTouchGlowIntensity(value: Float) {
        bump(prefs.edit().putFloat(KEY_GLOW, value.coerceIn(0f, 1f)))
    }

    fun setMasterHapticStrength(value: Float) {
        bump(prefs.edit().putFloat(KEY_HAPTIC_STRENGTH, value.coerceIn(0f, 1f)))
    }

    fun setMasterSoundEnabled(enabled: Boolean) {
        bump(prefs.edit().putBoolean(KEY_MASTER_SOUND, enabled))
    }

    fun setMasterHapticsEnabled(enabled: Boolean) {
        bump(prefs.edit().putBoolean(KEY_MASTER_HAPTIC, enabled))
    }

    fun setSoundVolume(value: Float) {
        bump(prefs.edit().putFloat(KEY_SOUND_VOLUME, value.coerceIn(0f, 1f)))
    }

    fun setShowNumberRow(show: Boolean) {
        bump(prefs.edit().putBoolean(KEY_NUMBER_ROW, show))
    }

    fun setClipboardAutoClear(timer: AutoClearTimer) {
        bump(prefs.edit().putString(KEY_CLIP_AUTO_CLEAR, timer.id))
    }

    fun setAnalysisWindow(window: AnalysisWindow) {
        val currentStart = prefs.getLong(KEY_ANALYSIS_START_MS, System.currentTimeMillis())
        val elapsed = (System.currentTimeMillis() - currentStart).coerceAtLeast(0L)
        val stillUnlocked = elapsed >= window.durationMs
        bump(
            prefs.edit()
                .putString(KEY_ANALYSIS_WINDOW, window.id)
                .putBoolean(KEY_ANALYSIS_UNLOCKED_NOTIFIED, stillUnlocked && prefs.getBoolean(KEY_ANALYSIS_UNLOCKED_NOTIFIED, false))
        )
    }

    fun resetAnalysisTimer(nowMs: Long = System.currentTimeMillis()) {
        bump(
            prefs.edit()
                .putLong(KEY_ANALYSIS_START_MS, nowMs)
                .putBoolean(KEY_ANALYSIS_UNLOCKED_NOTIFIED, false)
        )
    }

    fun setAnalysisStartTimestampForTest(timestampMs: Long) {
        bump(
            prefs.edit()
                .putLong(KEY_ANALYSIS_START_MS, timestampMs)
                .putBoolean(KEY_ANALYSIS_UNLOCKED_NOTIFIED, false)
        )
    }

    fun markAnalysisUnlockedNotified() {
        prefs.edit().putBoolean(KEY_ANALYSIS_UNLOCKED_NOTIFIED, true).apply()
    }

    fun setCategorySoundPreset(category: KeyCategory, preset: SoundPreset) {
        bump(
            prefs.edit()
                .putString("cat_${category.id}_sound", preset.id)
                .remove("cat_${category.id}_custom_path")
                .remove("cat_${category.id}_custom_name")
        )
    }

    fun setCategoryCustomSound(category: KeyCategory, localPath: String, displayName: String) {
        bump(
            prefs.edit()
                .putString("cat_${category.id}_custom_path", localPath)
                .putString("cat_${category.id}_custom_name", displayName)
        )
    }

    fun setCategoryHapticPattern(category: KeyCategory, pattern: HapticPattern) {
        bump(prefs.edit().putString("cat_${category.id}_haptic", pattern.id))
    }

    fun setCategoryHapticStrength(category: KeyCategory, strength: Float) {
        bump(prefs.edit().putFloat("cat_${category.id}_haptic_str", strength.coerceIn(0f, 1f)))
    }

    fun resetCategory(category: KeyCategory) {
        bump(
            prefs.edit()
                .putString("cat_${category.id}_sound", category.defaultSound.id)
                .remove("cat_${category.id}_custom_path")
                .remove("cat_${category.id}_custom_name")
                .putString("cat_${category.id}_haptic", category.defaultHaptic.id)
                .putFloat("cat_${category.id}_haptic_str", category.defaultHapticStrength)
        )
    }

    companion object {
        const val PREFS_NAME = "colourboard_prefs"
        private const val KEY_BOOT_DONE = "boot_completed"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_GLOW = "touch_glow_intensity"
        private const val KEY_HAPTIC_STRENGTH = "master_haptic_strength"
        private const val KEY_MASTER_SOUND = "master_sound_enabled"
        private const val KEY_MASTER_HAPTIC = "master_haptics_enabled"
        private const val KEY_SOUND_VOLUME = "sound_volume"
        private const val KEY_NUMBER_ROW = "show_number_row"
        private const val KEY_CLIP_AUTO_CLEAR = "clipboard_auto_clear"
        private const val KEY_ANALYSIS_WINDOW = "analysis_window"
        private const val KEY_ANALYSIS_START_MS = "analysis_start_timestamp_ms"
        private const val KEY_ANALYSIS_UNLOCKED_NOTIFIED = "analysis_unlocked_notified"
        private const val KEY_ROOT_CHOICE_MODE = "root_choice_mode"
        private const val KEY_ROOT_FEATURES_ENABLED = "root_features_enabled"
        private const val KEY_ROOT_GRANTED = "root_granted"
        private const val KEY_ROOT_PROVIDER = "root_provider_label"
        private const val KEY_VERSION = "settings_version"
    }
}

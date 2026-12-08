package com.example.colourboard.ui.studio

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.colourboard.audio.SoundHapticManager
import com.example.colourboard.data.AnalysisWindow
import com.example.colourboard.data.AutoClearTimer
import com.example.colourboard.data.ClipboardEntry
import com.example.colourboard.data.ClipboardHistoryStore
import com.example.colourboard.data.ColourBoardPrefs
import com.example.colourboard.data.ColourBoardSettings
import com.example.colourboard.data.HapticPattern
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.data.KeyboardThemeMode
import com.example.colourboard.data.RootChoiceMode
import com.example.colourboard.data.SoundPreset
import com.example.colourboard.engine.AnalysisStatus
import com.example.colourboard.engine.TypingPatternAnalyzer
import com.example.colourboard.ime.ColourBoardBridge
import com.example.colourboard.root.OcrExtractionResult
import com.example.colourboard.root.OnDeviceOcrEngine
import com.example.colourboard.root.RootCheckResult
import com.example.colourboard.root.RootManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class OnboardingStage {
    ROOT_CHOICE,
    BOOT_SEQUENCE,
    STUDIO
}

data class ImeActivationStatus(
    val isEnabledInSystem: Boolean = false,
    val isSelectedAsDefault: Boolean = false
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    val prefs = ColourBoardPrefs(application)
    val soundHaptic = SoundHapticManager(application, prefs)
    val clipboardStore = ClipboardHistoryStore(application, prefs)
    val typingAnalyzer = TypingPatternAnalyzer(application, prefs)

    val settings: StateFlow<ColourBoardSettings> = prefs.settings
    val clipboardEntries: StateFlow<List<ClipboardEntry>> = clipboardStore.entries

    private val _analysisStatus = MutableStateFlow(typingAnalyzer.getStatus())
    val analysisStatus: StateFlow<AnalysisStatus> = _analysisStatus.asStateFlow()

    private val _imeStatus = MutableStateFlow(ImeActivationStatus())
    val imeStatus: StateFlow<ImeActivationStatus> = _imeStatus.asStateFlow()

    private val _onboardingStage = MutableStateFlow(computeInitialStage())
    val onboardingStage: StateFlow<OnboardingStage> = _onboardingStage.asStateFlow()

    private val _isCheckingRoot = MutableStateFlow(false)
    val isCheckingRoot: StateFlow<Boolean> = _isCheckingRoot.asStateFlow()

    private val _lastRootCheck = MutableStateFlow<RootCheckResult?>(null)
    val lastRootCheck: StateFlow<RootCheckResult?> = _lastRootCheck.asStateFlow()

    private val _isRunningOcr = MutableStateFlow(false)
    val isRunningOcr: StateFlow<Boolean> = _isRunningOcr.asStateFlow()

    private val _ocrOverlayResult = MutableStateFlow<OcrExtractionResult?>(null)
    val ocrOverlayResult: StateFlow<OcrExtractionResult?> = _ocrOverlayResult.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        refreshImeStatus()
        viewModelScope.launch {
            while (true) {
                _analysisStatus.value = typingAnalyzer.getStatus()
                delay(1_000L)
            }
        }
    }

    private fun computeInitialStage(): OnboardingStage {
        val snap = prefs.readSnapshot()
        return when {
            snap.rootChoiceMode == RootChoiceMode.UNDECIDED -> OnboardingStage.ROOT_CHOICE
            !snap.hasCompletedBoot -> OnboardingStage.BOOT_SEQUENCE
            else -> OnboardingStage.STUDIO
        }
    }

    fun requestRootAndContinue() {
        if (_isCheckingRoot.value) return
        viewModelScope.launch {
            _isCheckingRoot.value = true
            _lastRootCheck.value = null
            val result = RootManager.checkAndRequestRoot()
            _lastRootCheck.value = result
            _isCheckingRoot.value = false
            if (result.granted) {
                prefs.saveRootChoice(
                    mode = RootChoiceMode.ROOT,
                    enabled = true,
                    granted = true,
                    providerLabel = result.provider.displayName
                )
                delay(700L)
                _onboardingStage.value = if (prefs.readSnapshot().hasCompletedBoot) {
                    OnboardingStage.STUDIO
                } else {
                    OnboardingStage.BOOT_SEQUENCE
                }
            }
        }
    }

    fun selectNoRootAndContinue() {
        prefs.saveRootChoice(
            mode = RootChoiceMode.NO_ROOT,
            enabled = false,
            granted = false,
            providerLabel = "None"
        )
        _lastRootCheck.value = null
        _onboardingStage.value = if (prefs.readSnapshot().hasCompletedBoot) {
            OnboardingStage.STUDIO
        } else {
            OnboardingStage.BOOT_SEQUENCE
        }
    }

    fun toggleRootFeaturesInStudio(enable: Boolean) {
        if (!enable) {
            prefs.setRootFeaturesEnabled(false)
            _statusBanner.value = "Root features disabled (No Root fallback active)"
            ColourBoardBridge.emitLivePill("No Root mode")
            return
        }
        if (_isCheckingRoot.value) return
        viewModelScope.launch {
            _isCheckingRoot.value = true
            val result = RootManager.checkAndRequestRoot()
            _lastRootCheck.value = result
            _isCheckingRoot.value = false
            if (result.granted) {
                prefs.saveRootChoice(
                    mode = RootChoiceMode.ROOT,
                    enabled = true,
                    granted = true,
                    providerLabel = result.provider.displayName
                )
                _statusBanner.value = result.message
                ColourBoardBridge.emitLivePill("Root active (${result.provider.displayName})")
            } else {
                prefs.saveRootChoice(
                    mode = RootChoiceMode.NO_ROOT,
                    enabled = false,
                    granted = false,
                    providerLabel = "None"
                )
                _statusBanner.value = result.message
            }
        }
    }

    fun verifyRootConnection() {
        if (_isCheckingRoot.value) return
        viewModelScope.launch {
            _isCheckingRoot.value = true
            val result = RootManager.checkAndRequestRoot()
            _lastRootCheck.value = result
            _isCheckingRoot.value = false
            if (result.granted) {
                prefs.saveRootChoice(
                    mode = RootChoiceMode.ROOT,
                    enabled = true,
                    granted = true,
                    providerLabel = result.provider.displayName
                )
                _statusBanner.value = result.message
                ColourBoardBridge.emitLivePill("Root active (${result.provider.displayName})")
            } else {
                prefs.saveRootChoice(
                    mode = RootChoiceMode.NO_ROOT,
                    enabled = false,
                    granted = false,
                    providerLabel = "None"
                )
                _statusBanner.value = result.message
                ColourBoardBridge.emitLivePill("Root unavailable")
            }
        }
    }

    fun reopenRootChoicePage() {
        _lastRootCheck.value = null
        _onboardingStage.value = OnboardingStage.ROOT_CHOICE
    }

    fun rootEnableAndSwitchIme() {
        viewModelScope.launch {
            val snap = prefs.readSnapshot()
            if (!snap.rootFeaturesEnabled || !snap.rootGranted) {
                _statusBanner.value = "Enable Root Mode first to use root IME switch"
                return@launch
            }
            val result = RootManager.enableAndSelectColourBoardIme(getApplication())
            refreshImeStatus()
            _statusBanner.value = result.message
            if (result.success) {
                ColourBoardBridge.emitLivePill("ColourBoard active via root")
            }
        }
    }

    fun runRootScreenOcrTest(openOverlay: Boolean = false) {
        if (_isRunningOcr.value) return
        viewModelScope.launch {
            val snap = prefs.readSnapshot()
            if (!snap.rootFeaturesEnabled || !snap.rootGranted) {
                _statusBanner.value = "Root Mode is off — use Photo OCR or enable Root"
                return@launch
            }
            _isRunningOcr.value = true
            val app = getApplication<Application>()
            val (file, captureMsg) = RootManager.captureScreenForOcr(app)
            if (file == null) {
                _isRunningOcr.value = false
                _statusBanner.value = captureMsg
                return@launch
            }
            val ocr = OnDeviceOcrEngine.extractTextFromFile(app, file, deleteAfter = true)
            _isRunningOcr.value = false
            if (ocr.success) {
                copySampleToClipboard(ocr.extractedText)
                if (openOverlay || ocr.textBlocks.size > 1) {
                    _ocrOverlayResult.value = ocr
                }
                _statusBanner.value = "Screen OCR extracted ${ocr.textBlocks.size} block(s) — copied & ready!"
                ColourBoardBridge.emitLivePill("OCR copied")
            } else {
                _statusBanner.value = ocr.message
            }
        }
    }

    fun runNonRootPhotoOcr(uri: Uri, openOverlay: Boolean = true) {
        if (_isRunningOcr.value) return
        viewModelScope.launch {
            _isRunningOcr.value = true
            val ocr = OnDeviceOcrEngine.extractTextFromUri(getApplication(), uri)
            _isRunningOcr.value = false
            if (ocr.success) {
                copySampleToClipboard(ocr.extractedText)
                if (openOverlay || ocr.textBlocks.size > 1) {
                    _ocrOverlayResult.value = ocr
                }
                _statusBanner.value = "Photo OCR extracted ${ocr.textBlocks.size} block(s) — tap any block to copy/paste!"
                ColourBoardBridge.emitLivePill("Photo OCR copied")
            } else {
                _statusBanner.value = ocr.message
            }
        }
    }

    fun dismissOcrOverlay() {
        _ocrOverlayResult.value = null
    }

    fun completeBootSequence() {
        prefs.setBootCompleted(true)
        _onboardingStage.value = OnboardingStage.STUDIO
    }

    fun replayBootSequence() {
        _onboardingStage.value = OnboardingStage.BOOT_SEQUENCE
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val pkg = ctx.packageName
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        val defaultIme = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull().orEmpty()
        val selected = defaultIme.contains(pkg, ignoreCase = true)
        _imeStatus.value = ImeActivationStatus(
            isEnabledInSystem = enabled,
            isSelectedAsDefault = selected
        )
    }

    fun setThemeMode(mode: KeyboardThemeMode) {
        prefs.setThemeMode(mode)
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        ColourBoardBridge.emitLivePill("Theme: ${mode.label}")
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        prefs.setDynamicColorEnabled(enabled)
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        ColourBoardBridge.emitLivePill(if (enabled) "Dynamic Color ON" else "Dynamic Color OFF")
    }

    fun applyGboardSoundToAll() {
        KeyCategory.entries.forEach { soundHaptic.cleanupCategoryCustomFiles(it) }
        prefs.applyGboardSoundToAllCategories()
        soundHaptic.playKeyFeedback(KeyCategory.SMALL_KEYS)
        _statusBanner.value = "Gboard keypress sound applied to all keys"
        ColourBoardBridge.emitLivePill("Gboard sound active")
    }

    fun setTouchGlowIntensity(value: Float) = prefs.setTouchGlowIntensity(value)
    fun setMasterHapticStrength(value: Float) = prefs.setMasterHapticStrength(value)
    fun setMasterSoundEnabled(enabled: Boolean) = prefs.setMasterSoundEnabled(enabled)
    fun setMasterHapticsEnabled(enabled: Boolean) = prefs.setMasterHapticsEnabled(enabled)
    fun setSoundVolume(value: Float) = prefs.setSoundVolume(value)
    fun setShowNumberRow(show: Boolean) {
        prefs.setShowNumberRow(show)
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
    }

    fun setClipboardAutoClear(timer: AutoClearTimer) {
        prefs.setClipboardAutoClear(timer)
        clipboardStore.pruneExpired()
        ColourBoardBridge.emitLivePill("Auto-clear: ${timer.label}")
    }

    fun setAnalysisWindow(window: AnalysisWindow) {
        prefs.setAnalysisWindow(window)
        _analysisStatus.value = typingAnalyzer.getStatus()
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val status = _analysisStatus.value
        ColourBoardBridge.emitLivePill(
            if (status.isPredictionsUnlocked) "Predictions ready" else "Analysis window: ${window.label}"
        )
    }

    fun resetAnalysisTimer() {
        typingAnalyzer.resetAnalysis(clearLearnedPatterns = false)
        _analysisStatus.value = typingAnalyzer.getStatus()
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        _statusBanner.value = "Analysis restarted (${_analysisStatus.value.window.label} window)"
        ColourBoardBridge.emitLivePill("Analysis active")
    }

    fun selectCategorySoundPreset(category: KeyCategory, preset: SoundPreset) {
        prefs.setCategorySoundPreset(category, preset)
        val cfg = prefs.readSnapshot().categoryConfigs[category]
        soundHaptic.previewPreset(preset, cfg?.hapticPattern ?: category.defaultHaptic, cfg?.hapticStrength ?: 0.7f)
        ColourBoardBridge.emitLivePill("Sound updated")
    }

    fun importCategoryCustomSound(category: KeyCategory, uri: Uri) {
        viewModelScope.launch {
            val imported = soundHaptic.importCustomSound(category, uri)
            if (imported != null) {
                _statusBanner.value = "Loaded custom sound \"${imported.second}\" for ${category.title}"
                ColourBoardBridge.emitLivePill("Sound updated")
            } else {
                _statusBanner.value = "Could not load selected audio file."
            }
        }
    }

    fun selectCategoryHapticPattern(category: KeyCategory, pattern: HapticPattern) {
        prefs.setCategoryHapticPattern(category, pattern)
        val cfg = prefs.readSnapshot().categoryConfigs[category]
        soundHaptic.previewPreset(cfg?.soundPreset ?: category.defaultSound, pattern, cfg?.hapticStrength ?: 0.7f)
    }

    fun setCategoryHapticStrength(category: KeyCategory, strength: Float) {
        prefs.setCategoryHapticStrength(category, strength)
    }

    fun previewCategory(category: KeyCategory) {
        soundHaptic.playKeyFeedback(category)
    }

    fun resetCategory(category: KeyCategory) {
        soundHaptic.cleanupCategoryCustomFiles(category)
        prefs.resetCategory(category)
        soundHaptic.playKeyFeedback(category)
        _statusBanner.value = "Reset ${category.title} to default"
        ColourBoardBridge.emitLivePill("Sound updated")
    }

    fun copySampleToClipboard(text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("ColourBoard Sample", text))
        clipboardStore.addClip(text, showQuickChip = true)
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
    }

    fun triggerSampleScreenshotChip() {
        ColourBoardBridge.notifyScreenshotCaptured(label = "Screenshot ready · Insert")
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        soundHaptic.release()
        prefs.release()
        super.onCleared()
    }
}

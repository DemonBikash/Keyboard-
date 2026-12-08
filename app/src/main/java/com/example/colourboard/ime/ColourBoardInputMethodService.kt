package com.example.colourboard.ime

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.colourboard.audio.SoundHapticManager
import com.example.colourboard.data.AutoClearTimer
import com.example.colourboard.data.ClipboardEntry
import com.example.colourboard.data.ClipboardHistoryStore
import com.example.colourboard.data.ColourBoardPrefs
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.engine.PrefixPredictor
import com.example.colourboard.engine.QuickMathEngine
import com.example.colourboard.engine.QuickMathResult
import com.example.colourboard.engine.TypingPatternAnalyzer
import com.example.colourboard.root.RootSystemExtensionBridge
import com.example.ui.theme.ColourBoardTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ColourBoard Android InputMethodService (Non-Root).
 * Hosts the Compose ColourBoardKeyboardRoot inside a Lifecycle/SavedState-backed ComposeView
 * and connects InputConnection, SoundHapticManager, ClipboardHistoryStore, PrefixPredictor,
 * QuickMathEngine, non-root MediaStore screenshot observation, and VoiceInputBridgeActivity.
 */
class ColourBoardInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    KeyboardActionListener {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var prefs: ColourBoardPrefs
    private lateinit var soundHaptic: SoundHapticManager
    private lateinit var clipboardStore: ClipboardHistoryStore
    private lateinit var typingAnalyzer: TypingPatternAnalyzer
    private lateinit var rootExtension: OptionalSystemExtensionBridge
    private lateinit var systemClipboard: ClipboardManager

    private val undoRedo = UndoRedoManager()
    private val uiState = MutableStateFlow(KeyboardUiState())
    private var livePillJob: Job? = null
    private var autoClearTickerJob: Job? = null
    private var analysisTickerJob: Job? = null
    private var lastSettingsVersion: Long = 0L
    private var backspaceSwipeAnchorEnd: Int = -1
    private var backspaceSwipeBeforeSnapshot: String = ""

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        val clip = systemClipboard.primaryClip
        val text = clip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
        if (!text.isNullOrEmpty()) {
            val added = clipboardStore.addClip(text, showQuickChip = true)
            if (added != null) {
                uiState.update { it.copy(quickPasteClip = added) }
                showLivePill("Copied")
            }
        }
    }

    /**
     * Non-root MediaStore ContentObserver for new image/screenshot events.
     * Displays the Screenshot Quick Action chip smoothly when Android notifies of new media.
     */
    private val mediaObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        private var lastNotifiedMs = 0L
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val now = System.currentTimeMillis()
            if (now - lastNotifiedMs < 2500L) return
            lastNotifiedMs = now
            val uriStr = uri?.toString()
            val label = if (uriStr?.contains("screenshot", ignoreCase = true) == true) {
                "Screenshot ready · Insert"
            } else {
                "New screenshot · Quick note"
            }
            ColourBoardBridge.notifyScreenshotCaptured(label = label, uriString = uriStr)
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        prefs = ColourBoardPrefs(this)
        lastSettingsVersion = prefs.readSnapshot().settingsVersion
        soundHaptic = SoundHapticManager(this, prefs)
        clipboardStore = ClipboardHistoryStore(this, prefs)
        typingAnalyzer = TypingPatternAnalyzer(this, prefs)
        rootExtension = RootSystemExtensionBridge(this, prefs, clipboardStore, serviceScope)
        systemClipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        systemClipboard.addPrimaryClipChangedListener(clipboardListener)

        runCatching {
            contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                mediaObserver
            )
        }

        // Collect live voice results
        serviceScope.launch {
            ColourBoardBridge.voiceResults.collect { spoken ->
                currentInputConnection?.commitText("$spoken ", 1)
                spoken.split(Regex("\\s+")).forEach { token ->
                    typingAnalyzer.recordTypedWord(token)
                }
                undoRedo.recordInsert("$spoken ")
                syncUndoState()
                refreshTextContext()
                showLivePill("Voice typed")
            }
        }

        // Collect live pill notices from Studio
        serviceScope.launch {
            ColourBoardBridge.livePillMessages.collect { msg ->
                showLivePill(msg)
            }
        }

        // Collect screenshot chip events
        serviceScope.launch {
            ColourBoardBridge.latestScreenshot.collect { shot ->
                uiState.update { it.copy(screenshotChip = shot) }
            }
        }

        // Watch settings updates for live feedback + custom audio preload + analysis window updates
        serviceScope.launch {
            prefs.settings.collect { newSettings ->
                if (lastSettingsVersion != 0L && newSettings.settingsVersion != lastSettingsVersion) {
                    soundHaptic.preloadSavedCustomSounds()
                    refreshTextContext()
                    showLivePill("Settings updated")
                }
                lastSettingsVersion = newSettings.settingsVersion
            }
        }

        // Periodic auto-clear timer check for sensitive clipboard items
        autoClearTickerJob = serviceScope.launch {
            while (true) {
                delay(15_000L)
                val removed = clipboardStore.pruneExpired()
                if (removed > 0) {
                    showLivePill("Cleared $removed clip${if (removed > 1) "s" else ""}")
                }
            }
        }

        // Periodic analysis window countdown & automatic prediction unlock ticker
        analysisTickerJob = serviceScope.launch {
            while (true) {
                delay(5_000L)
                refreshTextContext()
            }
        }
    }

    override fun onCreateInputView(): View {
        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by prefs.settings.collectAsState()
                val state by uiState.collectAsState()
                val clips by clipboardStore.entries.collectAsState()

                ColourBoardTheme {
                    ColourBoardKeyboardRoot(
                        uiState = state,
                        settings = settings,
                        clipboardEntries = clips,
                        onSelectAutoClear = { timer ->
                            prefs.setClipboardAutoClear(timer)
                            clipboardStore.pruneExpired()
                            showLivePill("Auto-clear: ${timer.label}")
                        },
                        listener = this@ColourBoardInputMethodService,
                        applyNavBarInsets = true
                    )
                }
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        clipboardStore.reload()
        typingAnalyzer.reload()
        refreshTextContext()

        val inputType = info?.inputType ?: 0
        val inputClass = inputType and InputType.TYPE_MASK_CLASS
        val inputVariation = inputType and InputType.TYPE_MASK_VARIATION
        val isNumericField = inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE
        val isNoAutoCapVariation = inputClass == InputType.TYPE_CLASS_TEXT && (
            inputVariation == InputType.TYPE_TEXT_VARIATION_URI ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                inputVariation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            )
        val shouldCap = !isNumericField && !isNoAutoCapVariation && info != null && info.initialCapsMode != 0

        uiState.update {
            val nextShift = when {
                isNumericField || isNoAutoCapVariation -> ShiftState.OFF
                shouldCap && it.shiftState != ShiftState.CAPS_LOCK -> ShiftState.ONCE
                !shouldCap && it.shiftState == ShiftState.ONCE -> ShiftState.OFF
                else -> it.shiftState
            }
            it.copy(
                activePanel = ActiveKeyboardPanel.KEYS,
                layer = if (isNumericField) KeyboardLayer.SYMBOLS_1 else KeyboardLayer.QWERTY,
                shiftState = nextShift
            )
        }
        if (!typingAnalyzer.getStatus().isPredictionsUnlocked) {
            showLivePill("Analysis active")
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        backspaceSwipeAnchorEnd = -1
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (backspaceSwipeAnchorEnd < 0) {
            refreshTextContext()
        }
    }

    override fun onDestroy() {
        runCatching { systemClipboard.removePrimaryClipChangedListener(clipboardListener) }
        runCatching { contentResolver.unregisterContentObserver(mediaObserver) }
        autoClearTickerJob?.cancel()
        analysisTickerJob?.cancel()
        serviceScope.cancel()
        soundHaptic.release()
        prefs.release()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    // --- KeyboardActionListener Implementation ---

    override fun onCommitText(text: String, isSymbolQuickHold: Boolean) {
        soundHaptic.playKeyFeedback(KeyCategory.SMALL_KEYS)
        if (text.length == 1 && text[0] in ".,!?;:") {
            recordWordBeforeBoundary()
        }
        currentInputConnection?.commitText(text, 1)
        undoRedo.recordInsert(text)
        syncUndoState()

        if (uiState.value.shiftState == ShiftState.ONCE && text.any { it.isLetter() }) {
            uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
        if (isSymbolQuickHold) {
            showLivePill("Quick symbol $text")
        }
        refreshTextContext()
    }

    override fun onSwipeWordCommit(word: String, candidates: List<String>) {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(2, 0)?.toString().orEmpty()
        val needsLeadingSpace = before.isNotEmpty() && !before.last().isWhitespace() && before.last() !in "([{'"
        val commit = if (needsLeadingSpace) " $word " else "$word "
        ic.commitText(commit, 1)
        undoRedo.recordInsert(commit)
        PrefixPredictor.learnWord(word)
        typingAnalyzer.recordTypedWord(word)
        soundHaptic.playSwipeWordCommitFeedback()
        if (uiState.value.shiftState == ShiftState.ONCE) {
            uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
        syncUndoState()
        refreshTextContext()
        showLivePill("Swiped · $word")
    }

    override fun onDeleteChar() {
        soundHaptic.playKeyFeedback(KeyCategory.BACKSPACE)
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            undoRedo.recordDelete(selected.toString())
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
            if (before.isNotEmpty()) {
                undoRedo.recordDelete(before)
                ic.deleteSurroundingText(1, 0)
            }
        }
        syncUndoState()
        refreshTextContext()
    }

    override fun onDeleteWord(): String? {
        val ic = currentInputConnection ?: return null
        val before = ic.getTextBeforeCursor(64, 0)?.toString().orEmpty()
        if (before.isEmpty()) return null

        var i = before.length - 1
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val deleteCount = before.length - (i + 1)
        if (deleteCount <= 0) return null

        val deleted = before.takeLast(deleteCount)
        ic.deleteSurroundingText(deleteCount, 0)
        undoRedo.recordDelete(deleted)
        soundHaptic.playBackspaceWordEraseTick()
        syncUndoState()
        refreshTextContext()
        showLivePill("Deleted \"${deleted.trim()}\"")
        return deleted
    }

    override fun onBackspaceSwipeSelectWords(wordCount: Int) {
        val ic = currentInputConnection ?: return
        if (backspaceSwipeAnchorEnd < 0) {
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
            backspaceSwipeAnchorEnd = extracted?.selectionEnd ?: -1
            backspaceSwipeBeforeSnapshot = if (extracted != null && backspaceSwipeAnchorEnd >= 0) {
                extracted.text.subSequence(0, backspaceSwipeAnchorEnd.coerceAtMost(extracted.text.length)).toString()
            } else {
                ic.getTextBeforeCursor(240, 0)?.toString().orEmpty()
            }
        }
        soundHaptic.playBackspaceSelectTick()
        uiState.update { it.copy(backspaceSelectedWordCount = wordCount) }

        if (backspaceSwipeAnchorEnd >= 0) {
            val charSpan = computeBackwardWordSpan(backspaceSwipeBeforeSnapshot, wordCount)
            val start = (backspaceSwipeAnchorEnd - charSpan).coerceAtLeast(0)
            ic.setSelection(start, backspaceSwipeAnchorEnd)
        }
    }

    override fun onBackspaceSwipeCommitDelete(wordCount: Int) {
        val ic = currentInputConnection
        val anchor = backspaceSwipeAnchorEnd
        val beforeSnap = backspaceSwipeBeforeSnapshot
        backspaceSwipeAnchorEnd = -1
        backspaceSwipeBeforeSnapshot = ""
        uiState.update { it.copy(backspaceSelectedWordCount = 0) }
        if (ic == null) return

        if (wordCount <= 0) {
            if (anchor >= 0) ic.setSelection(anchor, anchor)
            showLivePill("Delete canceled")
            return
        }

        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        if (selected.isNotEmpty()) {
            ic.commitText("", 1)
            undoRedo.recordDelete(selected)
            soundHaptic.playBackspaceWordEraseTick()
            syncUndoState()
            refreshTextContext()
            showLivePill("Deleted $wordCount ${if (wordCount == 1) "word" else "words"}")
        } else {
            val charSpan = computeBackwardWordSpan(beforeSnap, wordCount)
            if (charSpan > 0) {
                val deleted = beforeSnap.takeLast(charSpan)
                ic.deleteSurroundingText(charSpan, 0)
                undoRedo.recordDelete(deleted)
                soundHaptic.playBackspaceWordEraseTick()
                syncUndoState()
                refreshTextContext()
                showLivePill("Deleted $wordCount ${if (wordCount == 1) "word" else "words"}")
            }
        }
    }

    private fun computeBackwardWordSpan(beforeText: String, wordCount: Int): Int {
        if (wordCount <= 0 || beforeText.isEmpty()) return 0
        var i = beforeText.length - 1
        var remaining = wordCount
        while (remaining > 0 && i >= 0) {
            while (i >= 0 && beforeText[i].isWhitespace()) i--
            while (i >= 0 && !beforeText[i].isWhitespace()) i--
            remaining--
        }
        return (beforeText.length - (i + 1)).coerceAtLeast(0)
    }

    override fun onSpaceTap() {
        soundHaptic.playKeyFeedback(KeyCategory.SPACEBAR)
        recordWordBeforeBoundary()
        currentInputConnection?.commitText(" ", 1)
        undoRedo.recordInsert(" ")
        syncUndoState()
        refreshTextContext()
    }

    override fun onSpaceCursorMove(delta: Int) {
        val ic = currentInputConnection ?: return
        val keyCode = if (delta > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        soundHaptic.playSpacebarSlideTick()
        showLivePill(if (delta > 0) "Cursor moved →" else "Cursor moved ←")
    }

    override fun onEnterTap() {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        recordWordBeforeBoundary()
        val ic = currentInputConnection ?: return
        val actionId = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (actionId == EditorInfo.IME_ACTION_SEARCH ||
            actionId == EditorInfo.IME_ACTION_SEND ||
            actionId == EditorInfo.IME_ACTION_GO ||
            actionId == EditorInfo.IME_ACTION_DONE
        ) {
            ic.performEditorAction(actionId)
        } else {
            ic.commitText("\n", 1)
            undoRedo.recordInsert("\n")
            syncUndoState()
        }
        refreshTextContext()
    }

    override fun onShiftTap() {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        uiState.update {
            val next = when (it.shiftState) {
                ShiftState.OFF -> ShiftState.ONCE
                ShiftState.ONCE, ShiftState.CAPS_LOCK -> ShiftState.OFF
            }
            it.copy(shiftState = next)
        }
    }

    override fun onShiftDoubleTap() {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        uiState.update { it.copy(shiftState = ShiftState.CAPS_LOCK) }
        showLivePill("Caps Lock ON")
    }

    override fun onToggleSymbols(targetLayer: KeyboardLayer) {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        uiState.update { it.copy(layer = targetLayer, activePanel = ActiveKeyboardPanel.KEYS) }
    }

    override fun onSuggestionTap(word: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val ic = currentInputConnection ?: return
        val currentWord = extractCurrentWord()
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        val commit = "$word "
        ic.commitText(commit, 1)
        undoRedo.recordReplace(currentWord, commit)
        PrefixPredictor.learnWord(word)
        if (uiState.value.shiftState == ShiftState.ONCE) {
            uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
        syncUndoState()
        refreshTextContext()
    }

    override fun onQuickMathTap(result: QuickMathResult) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val insertText = if (result.endsWithEquals) "${result.formattedResult} " else " = ${result.formattedResult} "
        currentInputConnection?.commitText(insertText, 1)
        undoRedo.recordInsert(insertText)
        syncUndoState()
        refreshTextContext()
        showLivePill("Math = ${result.formattedResult}")
    }

    override fun onQuickPasteTap(entry: ClipboardEntry) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        currentInputConnection?.commitText(entry.text, 1)
        undoRedo.recordInsert(entry.text)
        clipboardStore.dismissQuickClip()
        uiState.update { it.copy(quickPasteClip = null) }
        syncUndoState()
        refreshTextContext()
        showLivePill("Pasted")
    }

    override fun onDismissQuickPaste() {
        clipboardStore.dismissQuickClip()
        uiState.update { it.copy(quickPasteClip = null) }
    }

    override fun onScreenshotChipAction(event: ScreenshotChipEvent) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val note = "[Screenshot captured]"
        currentInputConnection?.commitText("$note ", 1)
        undoRedo.recordInsert("$note ")
        ColourBoardBridge.dismissScreenshotChip()
        syncUndoState()
        refreshTextContext()
        showLivePill("Screenshot action inserted")
    }

    override fun onDismissScreenshotChip() {
        ColourBoardBridge.dismissScreenshotChip()
    }

    override fun onMicTap() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        showLivePill("Listening…")
        val intent = Intent(this, VoiceInputBridgeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun onUndoTap() {
        val op = undoRedo.popUndo() ?: return
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val ic = currentInputConnection ?: return
        if (op.inserted.isNotEmpty()) {
            ic.deleteSurroundingText(op.inserted.length, 0)
        }
        if (op.deleted.isNotEmpty()) {
            ic.commitText(op.deleted, 1)
        }
        syncUndoState()
        refreshTextContext()
        showLivePill("Undo")
    }

    override fun onRedoTap() {
        val op = undoRedo.popRedo() ?: return
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val ic = currentInputConnection ?: return
        if (op.deleted.isNotEmpty()) {
            ic.deleteSurroundingText(op.deleted.length, 0)
        }
        if (op.inserted.isNotEmpty()) {
            ic.commitText(op.inserted, 1)
        }
        syncUndoState()
        refreshTextContext()
        showLivePill("Redo")
    }

    override fun onSelectAll() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
        showLivePill("All selected")
    }

    override fun onCut() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        if (selected.isNotEmpty()) {
            systemClipboard.setPrimaryClip(ClipData.newPlainText("ColourBoard", selected))
            clipboardStore.addClip(selected, showQuickChip = true)
            undoRedo.recordDelete(selected)
        }
        ic.performContextMenuAction(android.R.id.cut)
        syncUndoState()
        refreshTextContext()
        showLivePill("Cut")
    }

    override fun onCopy() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        ic.performContextMenuAction(android.R.id.copy)
        if (selected.isNotEmpty()) {
            clipboardStore.addClip(selected, showQuickChip = true)
        }
        showLivePill("Copied")
    }

    override fun onPaste() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val text = systemClipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrEmpty()) {
            currentInputConnection?.commitText(text, 1)
            undoRedo.recordInsert(text)
            syncUndoState()
            refreshTextContext()
            showLivePill("Pasted")
        } else {
            currentInputConnection?.performContextMenuAction(android.R.id.paste)
            showLivePill("Pasted")
        }
    }

    override fun onSwitchPanel(panel: ActiveKeyboardPanel) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        if (panel == ActiveKeyboardPanel.CLIPBOARD) {
            clipboardStore.reload()
        }
        uiState.update { it.copy(activePanel = panel) }
    }

    override fun onClipboardItemPaste(entry: ClipboardEntry) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        currentInputConnection?.commitText(entry.text, 1)
        undoRedo.recordInsert(entry.text)
        syncUndoState()
        refreshTextContext()
        showLivePill("Pasted")
    }

    override fun onClipboardPinToggle(id: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        clipboardStore.togglePin(id)
        showLivePill("Pin updated")
    }

    override fun onClipboardDelete(id: String) {
        soundHaptic.playKeyFeedback(KeyCategory.BACKSPACE)
        clipboardStore.deleteEntry(id)
        showLivePill("Clip deleted")
    }

    override fun onClipboardClearUnpinned() {
        soundHaptic.playKeyFeedback(KeyCategory.BACKSPACE)
        clipboardStore.clearUnpinned()
        showLivePill("Cleared")
    }

    override fun onEmojiTap(emoji: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        currentInputConnection?.commitText(emoji, 1)
        undoRedo.recordInsert(emoji)
        syncUndoState()
    }

    override fun onRootScreenOcrTap(autoPaste: Boolean) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        if (!rootExtension.isAvailable) {
            showLivePill("Enable Root in Studio")
            return
        }
        if (autoPaste) {
            // Long-press OCR: open interactive OCR Block Selection Overlay
            uiState.update {
                it.copy(
                    activePanel = ActiveKeyboardPanel.OCR_OVERLAY,
                    ocrBlocks = emptyList(),
                    ocrFullText = ""
                )
            }
            showLivePill("Scanning blocks…")
            rootExtension.requestStructuredCapture { result ->
                if (result != null && result.success) {
                    uiState.update {
                        it.copy(
                            activePanel = ActiveKeyboardPanel.OCR_OVERLAY,
                            ocrBlocks = result.textBlocks,
                            ocrFullText = result.extractedText
                        )
                    }
                    showLivePill("Found ${result.textBlocks.size} text block${if (result.textBlocks.size == 1) "" else "s"}")
                } else {
                    uiState.update { it.copy(activePanel = ActiveKeyboardPanel.KEYS) }
                    showLivePill(result?.message ?: "No text found")
                }
            }
        } else {
            showLivePill("OCR scanning screen…")
            rootExtension.requestStructuredCapture { result ->
                if (result != null && result.success && result.extractedText.isNotBlank()) {
                    showLivePill("OCR copied · Tap to paste")
                } else {
                    showLivePill(result?.message ?: "No text found")
                }
            }
        }
    }

    override fun onOcrBlockPaste(text: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        currentInputConnection?.commitText(text, 1)
        undoRedo.recordInsert(text)
        syncUndoState()
        refreshTextContext()
        uiState.update { it.copy(activePanel = ActiveKeyboardPanel.KEYS) }
        showLivePill("OCR pasted")
    }

    override fun onOcrBlockCopy(text: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        systemClipboard.setPrimaryClip(ClipData.newPlainText("ColourBoard OCR", text))
        clipboardStore.addClip(text, showQuickChip = true)
        showLivePill("OCR block copied")
    }

    // --- Helpers ---

    private fun recordWordBeforeBoundary() {
        val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        if (before.isEmpty() || before.last().isWhitespace()) return
        val word = before.takeLastWhile { it.isLetter() || it == '\'' }
        if (word.length >= 2) {
            val prevWord = before.dropLast(word.length).trimEnd().takeLastWhile { it.isLetter() || it == '\'' }
            typingAnalyzer.recordTypedWord(word, prevWord)
        }
    }

    private fun extractCurrentWord(): String {
        val before = currentInputConnection?.getTextBeforeCursor(40, 0)?.toString().orEmpty()
        if (before.isEmpty() || before.last().isWhitespace()) return ""
        return before.takeLastWhile { it.isLetter() || it == '\'' }
    }

    private fun refreshTextContext() {
        val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
        val currentWord = if (before.isNotEmpty() && !before.last().isWhitespace()) {
            before.takeLastWhile { it.isLetter() || it == '\'' }
        } else ""

        val trimmedBeforeWord = before.dropLast(currentWord.length).trimEnd()
        val prevWord = trimmedBeforeWord.takeLastWhile { it.isLetter() || it == '\'' }

        val analysisStatus = typingAnalyzer.getStatus()
        val suggestions = typingAnalyzer.getGatedSuggestions(
            currentPrefix = currentWord,
            previousWord = prevWord
        )
        val math = QuickMathEngine.evaluateTrailing(before)

        val wasUnlocked = uiState.value.analysisStatus.isPredictionsUnlocked
        if (analysisStatus.isPredictionsUnlocked && (!wasUnlocked || !prefs.readSnapshot().analysisUnlockedNotified)) {
            prefs.markAnalysisUnlockedNotified()
            showLivePill("Predictions ready")
        }

        uiState.update { prev ->
            val changed = prev.suggestions != suggestions
            prev.copy(
                currentWord = currentWord,
                suggestions = suggestions,
                suggestionGeneration = if (changed) prev.suggestionGeneration + 1 else prev.suggestionGeneration,
                analysisStatus = analysisStatus,
                quickMath = math
            )
        }
    }

    private fun syncUndoState() {
        uiState.update { it.copy(canUndo = undoRedo.canUndo, canRedo = undoRedo.canRedo) }
    }

    private fun showLivePill(message: String) {
        livePillJob?.cancel()
        uiState.update {
            it.copy(livePillText = message, livePillId = it.livePillId + 1)
        }
        livePillJob = serviceScope.launch {
            delay(1700L)
            uiState.update { it.copy(livePillText = null) }
        }
    }
}

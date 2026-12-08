package com.example.colourboard.ui.studio

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.colourboard.audio.SoundHapticManager
import com.example.colourboard.data.ClipboardEntry
import com.example.colourboard.data.ClipboardHistoryStore
import com.example.colourboard.data.ColourBoardPrefs
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.engine.PrefixPredictor
import com.example.colourboard.engine.QuickMathEngine
import com.example.colourboard.engine.QuickMathResult
import com.example.colourboard.engine.TypingPatternAnalyzer
import com.example.colourboard.ime.ActiveKeyboardPanel
import com.example.colourboard.ime.ColourBoardBridge
import com.example.colourboard.ime.KeyboardActionListener
import com.example.colourboard.ime.KeyboardLayer
import com.example.colourboard.ime.KeyboardUiState
import com.example.colourboard.ime.ScreenshotChipEvent
import com.example.colourboard.ime.ShiftState
import com.example.colourboard.ime.VoiceInputBridgeActivity
import com.example.colourboard.root.RootSystemExtensionBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Interactive in-app Playground controller that binds ColourBoardKeyboardRoot directly
 * to the Studio's TextFieldValue so users can test every feature live immediately
 * (including the 1h / 5h Analysis-First Suggestion Bar Rule).
 */
class InteractivePlaygroundController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val prefs: ColourBoardPrefs,
    private val soundHaptic: SoundHapticManager,
    private val clipboardStore: ClipboardHistoryStore,
    private val typingAnalyzer: TypingPatternAnalyzer
) : KeyboardActionListener {

    private val _textField = MutableStateFlow(TextFieldValue(""))
    val textField: StateFlow<TextFieldValue> = _textField.asStateFlow()

    private val _uiState = MutableStateFlow(
        KeyboardUiState(analysisStatus = typingAnalyzer.getStatus())
    )
    val uiState: StateFlow<KeyboardUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<TextFieldValue>()
    private val redoStack = ArrayDeque<TextFieldValue>()
    private val rootExtension = RootSystemExtensionBridge(context, prefs, clipboardStore, scope)
    private var livePillJob: Job? = null
    private var backspaceAnchorCursor: Int = -1
    var isActive: Boolean = false

    init {
        scope.launch {
            clipboardStore.latestQuickClip.collect { clip ->
                _uiState.update { it.copy(quickPasteClip = clip) }
            }
        }
        scope.launch {
            ColourBoardBridge.latestScreenshot.collect { shot ->
                _uiState.update { it.copy(screenshotChip = shot) }
            }
        }
        scope.launch {
            ColourBoardBridge.voiceResults.collect { spoken ->
                if (!isActive) return@collect
                spoken.split(Regex("\\s+")).forEach { typingAnalyzer.recordTypedWord(it) }
                insertAtCursor("$spoken ")
                showLivePill("Voice typed")
            }
        }
        scope.launch {
            ColourBoardBridge.livePillMessages.collect { msg ->
                showLivePill(msg)
            }
        }
        scope.launch {
            prefs.settings.collect {
                refreshPredictionsAndMath(_textField.value)
            }
        }
        scope.launch {
            while (true) {
                delay(1_000L)
                refreshPredictionsAndMath(_textField.value)
            }
        }
    }

    fun onExternalTextChange(newValue: TextFieldValue) {
        _textField.value = newValue
        refreshPredictionsAndMath(newValue)
    }

    private fun pushUndoSnapshot(snapshot: TextFieldValue) {
        undoStack.addLast(snapshot)
        if (undoStack.size > 60) undoStack.removeFirst()
        redoStack.clear()
        syncUndoFlags()
    }

    private fun syncUndoFlags() {
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty()) }
    }

    private fun insertAtCursor(insert: String) {
        val cur = _textField.value
        pushUndoSnapshot(cur)
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val end = cur.selection.max.coerceIn(0, cur.text.length)
        val updated = cur.text.substring(0, start) + insert + cur.text.substring(end)
        val nextCursor = start + insert.length
        val nextValue = TextFieldValue(updated, TextRange(nextCursor))
        _textField.value = nextValue
        refreshPredictionsAndMath(nextValue)
    }

    override fun onCommitText(text: String, isSymbolQuickHold: Boolean) {
        soundHaptic.playKeyFeedback(KeyCategory.SMALL_KEYS)
        if (text.length == 1 && text[0] in ".,!?;:") {
            recordCurrentWord(_textField.value)
        }
        insertAtCursor(text)
        if (_uiState.value.shiftState == ShiftState.ONCE && text.any { it.isLetter() }) {
            _uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
        if (isSymbolQuickHold) showLivePill("Quick symbol $text")
    }

    override fun onSwipeWordCommit(word: String, candidates: List<String>) {
        val cur = _textField.value
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val beforeChar = if (start > 0) cur.text[start - 1] else null
        val needsLeadingSpace = beforeChar != null && !beforeChar.isWhitespace() && beforeChar !in "([{'"
        val commit = if (needsLeadingSpace) " $word " else "$word "
        insertAtCursor(commit)
        PrefixPredictor.learnWord(word)
        typingAnalyzer.recordTypedWord(word)
        soundHaptic.playSwipeWordCommitFeedback()
        if (_uiState.value.shiftState == ShiftState.ONCE) {
            _uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
        showLivePill("Swiped · $word")
    }

    override fun onDeleteChar() {
        soundHaptic.playKeyFeedback(KeyCategory.BACKSPACE)
        val cur = _textField.value
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val end = cur.selection.max.coerceIn(0, cur.text.length)
        if (start != end) {
            pushUndoSnapshot(cur)
            val updated = cur.text.removeRange(start, end)
            val next = TextFieldValue(updated, TextRange(start))
            _textField.value = next
            refreshPredictionsAndMath(next)
        } else if (start > 0) {
            pushUndoSnapshot(cur)
            val updated = cur.text.removeRange(start - 1, start)
            val next = TextFieldValue(updated, TextRange(start - 1))
            _textField.value = next
            refreshPredictionsAndMath(next)
        }
    }

    override fun onDeleteWord(): String? {
        val cur = _textField.value
        val cursor = cur.selection.min.coerceIn(0, cur.text.length)
        if (cursor == 0) return null
        val before = cur.text.substring(0, cursor)
        var i = before.length - 1
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val newStart = (i + 1).coerceAtLeast(0)
        val deleted = cur.text.substring(newStart, cursor)
        if (deleted.isEmpty()) return null

        pushUndoSnapshot(cur)
        val updated = cur.text.removeRange(newStart, cursor)
        val next = TextFieldValue(updated, TextRange(newStart))
        _textField.value = next
        soundHaptic.playBackspaceWordEraseTick()
        refreshPredictionsAndMath(next)
        showLivePill("Deleted \"${deleted.trim()}\"")
        return deleted
    }

    override fun onBackspaceSwipeSelectWords(wordCount: Int) {
        val cur = _textField.value
        if (backspaceAnchorCursor < 0) {
            backspaceAnchorCursor = cur.selection.max.coerceIn(0, cur.text.length)
        }
        val anchor = backspaceAnchorCursor.coerceIn(0, cur.text.length)
        val before = cur.text.substring(0, anchor)
        val span = computeBackwardWordSpan(before, wordCount)
        val newStart = (anchor - span).coerceAtLeast(0)
        _textField.value = cur.copy(selection = TextRange(newStart, anchor))
        _uiState.update { it.copy(backspaceSelectedWordCount = wordCount) }
        soundHaptic.playBackspaceSelectTick()
    }

    override fun onBackspaceSwipeCommitDelete(wordCount: Int) {
        val cur = _textField.value
        val anchor = backspaceAnchorCursor.coerceIn(0, cur.text.length)
        backspaceAnchorCursor = -1
        _uiState.update { it.copy(backspaceSelectedWordCount = 0) }

        if (wordCount <= 0) {
            _textField.value = cur.copy(selection = TextRange(anchor))
            showLivePill("Delete canceled")
            return
        }
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val end = cur.selection.max.coerceIn(0, cur.text.length)
        if (start < end) {
            pushUndoSnapshot(cur.copy(selection = TextRange(anchor)))
            val updated = cur.text.removeRange(start, end)
            val next = TextFieldValue(updated, TextRange(start))
            _textField.value = next
            soundHaptic.playBackspaceWordEraseTick()
            refreshPredictionsAndMath(next)
            showLivePill("Deleted $wordCount ${if (wordCount == 1) "word" else "words"}")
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
        recordCurrentWord(_textField.value)
        insertAtCursor(" ")
    }

    override fun onSpaceCursorMove(delta: Int) {
        val cur = _textField.value
        val target = (cur.selection.end + delta).coerceIn(0, cur.text.length)
        val next = cur.copy(selection = TextRange(target))
        _textField.value = next
        soundHaptic.playSpacebarSlideTick()
        refreshPredictionsAndMath(next)
        showLivePill(if (delta > 0) "Cursor moved →" else "Cursor moved ←")
    }

    override fun onEnterTap() {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        recordCurrentWord(_textField.value)
        insertAtCursor("\n")
    }

    override fun onShiftTap() {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        _uiState.update {
            val next = when (it.shiftState) {
                ShiftState.OFF -> ShiftState.ONCE
                ShiftState.ONCE, ShiftState.CAPS_LOCK -> ShiftState.OFF
            }
            it.copy(shiftState = next)
        }
    }

    override fun onShiftDoubleTap() {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        _uiState.update { it.copy(shiftState = ShiftState.CAPS_LOCK) }
        showLivePill("Caps Lock ON")
    }

    override fun onToggleSymbols(targetLayer: KeyboardLayer) {
        soundHaptic.playKeyFeedback(KeyCategory.LARGE_KEYS)
        _uiState.update { it.copy(layer = targetLayer, activePanel = ActiveKeyboardPanel.KEYS) }
    }

    override fun onSuggestionTap(word: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val cur = _textField.value
        val cursor = cur.selection.min.coerceIn(0, cur.text.length)
        val currentWord = extractCurrentWord(cur)
        pushUndoSnapshot(cur)
        val replaceStart = (cursor - currentWord.length).coerceAtLeast(0)
        val commit = "$word "
        val updated = cur.text.substring(0, replaceStart) + commit + cur.text.substring(cursor)
        val next = TextFieldValue(updated, TextRange(replaceStart + commit.length))
        _textField.value = next
        PrefixPredictor.learnWord(word)
        if (_uiState.value.shiftState == ShiftState.ONCE) {
            _uiState.update { it.copy(shiftState = ShiftState.OFF) }
        }
        refreshPredictionsAndMath(next)
    }

    override fun onQuickMathTap(result: QuickMathResult) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val suffix = if (result.endsWithEquals) "${result.formattedResult} " else " = ${result.formattedResult} "
        insertAtCursor(suffix)
        showLivePill("Math = ${result.formattedResult}")
    }

    override fun onQuickPasteTap(entry: ClipboardEntry) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        insertAtCursor(entry.text)
        clipboardStore.dismissQuickClip()
        showLivePill("Pasted")
    }

    override fun onDismissQuickPaste() {
        clipboardStore.dismissQuickClip()
    }

    override fun onScreenshotChipAction(event: ScreenshotChipEvent) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        insertAtCursor("[Screenshot captured] ")
        ColourBoardBridge.dismissScreenshotChip()
        showLivePill("Screenshot inserted")
    }

    override fun onDismissScreenshotChip() {
        ColourBoardBridge.dismissScreenshotChip()
    }

    override fun onMicTap() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        showLivePill("Listening…")
        val intent = Intent(context, VoiceInputBridgeActivity::class.java)
        if (context !is android.app.Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { showLivePill("Voice unavailable") }
    }

    override fun onUndoTap() {
        val prev = undoStack.removeLastOrNull() ?: return
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        redoStack.addLast(_textField.value)
        _textField.value = prev
        syncUndoFlags()
        refreshPredictionsAndMath(prev)
        showLivePill("Undo")
    }

    override fun onRedoTap() {
        val next = redoStack.removeLastOrNull() ?: return
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        undoStack.addLast(_textField.value)
        _textField.value = next
        syncUndoFlags()
        refreshPredictionsAndMath(next)
        showLivePill("Redo")
    }

    override fun onSelectAll() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val cur = _textField.value
        _textField.value = cur.copy(selection = TextRange(0, cur.text.length))
        showLivePill("All selected")
    }

    override fun onCut() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val cur = _textField.value
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val end = cur.selection.max.coerceIn(0, cur.text.length)
        if (start == end) {
            showLivePill("Select text first")
            return
        }
        val selected = cur.text.substring(start, end)
        copyToSystemClipboard(selected)
        pushUndoSnapshot(cur)
        val updated = cur.text.removeRange(start, end)
        val next = TextFieldValue(updated, TextRange(start))
        _textField.value = next
        refreshPredictionsAndMath(next)
        showLivePill("Cut")
    }

    override fun onCopy() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val cur = _textField.value
        val start = cur.selection.min.coerceIn(0, cur.text.length)
        val end = cur.selection.max.coerceIn(0, cur.text.length)
        val toCopy = if (start != end) cur.text.substring(start, end) else cur.text
        if (toCopy.isBlank()) {
            showLivePill("Nothing to copy")
            return
        }
        copyToSystemClipboard(toCopy)
        showLivePill("Copied")
    }

    override fun onPaste() {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            ?: clipboardStore.entries.value.firstOrNull()?.text
        if (!clipText.isNullOrEmpty()) {
            insertAtCursor(clipText)
            showLivePill("Pasted")
        } else {
            showLivePill("Clipboard empty")
        }
    }

    override fun onSwitchPanel(panel: ActiveKeyboardPanel) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        if (panel == ActiveKeyboardPanel.CLIPBOARD) clipboardStore.reload()
        _uiState.update { it.copy(activePanel = panel) }
    }

    override fun onClipboardItemPaste(entry: ClipboardEntry) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        insertAtCursor(entry.text)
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
        insertAtCursor(emoji)
    }

    override fun onRootScreenOcrTap(autoPaste: Boolean) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        if (!rootExtension.isAvailable) {
            showLivePill("Root Mode is off")
            return
        }
        if (autoPaste) {
            _uiState.update {
                it.copy(
                    activePanel = ActiveKeyboardPanel.OCR_OVERLAY,
                    ocrBlocks = emptyList(),
                    ocrFullText = ""
                )
            }
            showLivePill("Scanning blocks…")
            rootExtension.requestStructuredCapture { result ->
                if (result != null && result.success) {
                    _uiState.update {
                        it.copy(
                            activePanel = ActiveKeyboardPanel.OCR_OVERLAY,
                            ocrBlocks = result.textBlocks,
                            ocrFullText = result.extractedText
                        )
                    }
                    showLivePill("Found ${result.textBlocks.size} text block${if (result.textBlocks.size == 1) "" else "s"}")
                } else {
                    _uiState.update { it.copy(activePanel = ActiveKeyboardPanel.KEYS) }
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
        insertAtCursor(text)
        _uiState.update { it.copy(activePanel = ActiveKeyboardPanel.KEYS) }
        showLivePill("OCR pasted")
    }

    override fun onOcrBlockCopy(text: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        copyToSystemClipboard(text)
        showLivePill("OCR block copied")
    }

    fun pasteDirectText(text: String) {
        soundHaptic.playKeyFeedback(KeyCategory.EMOJI_TOOLBAR)
        insertAtCursor(text)
        showLivePill("OCR pasted")
    }

    private fun copyToSystemClipboard(text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("ColourBoard", text))
        clipboardStore.addClip(text, showQuickChip = true)
    }

    private fun recordCurrentWord(value: TextFieldValue) {
        val cursor = value.selection.min.coerceIn(0, value.text.length)
        val before = value.text.substring(0, cursor)
        if (before.isEmpty() || before.last().isWhitespace()) return
        val word = before.takeLastWhile { it.isLetter() || it == '\'' }
        if (word.length >= 2) {
            val prevWord = before.dropLast(word.length).trimEnd().takeLastWhile { it.isLetter() || it == '\'' }
            typingAnalyzer.recordTypedWord(word, prevWord)
        }
    }

    private fun extractCurrentWord(value: TextFieldValue): String {
        val cursor = value.selection.min.coerceIn(0, value.text.length)
        val before = value.text.substring(0, cursor)
        if (before.isEmpty() || before.last().isWhitespace()) return ""
        return before.takeLastWhile { it.isLetter() || it == '\'' }
    }

    private fun refreshPredictionsAndMath(value: TextFieldValue) {
        val cursor = value.selection.min.coerceIn(0, value.text.length)
        val before = value.text.substring(0, cursor)
        val currentWord = extractCurrentWord(value)
        val prevWord = before.dropLast(currentWord.length).trimEnd().takeLastWhile { it.isLetter() || it == '\'' }
        val analysisStatus = typingAnalyzer.getStatus()
        val suggestions = typingAnalyzer.getGatedSuggestions(
            currentPrefix = currentWord,
            previousWord = prevWord
        )
        val math = QuickMathEngine.evaluateTrailing(before)

        val wasUnlocked = _uiState.value.analysisStatus.isPredictionsUnlocked
        if (analysisStatus.isPredictionsUnlocked && (!wasUnlocked || !prefs.readSnapshot().analysisUnlockedNotified)) {
            prefs.markAnalysisUnlockedNotified()
            showLivePill("Predictions ready")
        }

        _uiState.update { prev ->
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

    private fun showLivePill(message: String) {
        livePillJob?.cancel()
        _uiState.update { it.copy(livePillText = message, livePillId = it.livePillId + 1) }
        livePillJob = scope.launch {
            delay(1700L)
            _uiState.update { it.copy(livePillText = null) }
        }
    }
}

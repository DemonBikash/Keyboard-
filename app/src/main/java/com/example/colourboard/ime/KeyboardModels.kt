package com.example.colourboard.ime

import com.example.colourboard.data.ClipboardEntry
import com.example.colourboard.engine.AnalysisStatus
import com.example.colourboard.engine.QuickMathResult

enum class KeyboardLayer {
    QWERTY,
    SYMBOLS_1,
    SYMBOLS_2
}

enum class ActiveKeyboardPanel {
    KEYS,
    EMOJI,
    CLIPBOARD,
    EDIT_BAR,
    OCR_OVERLAY
}

enum class ShiftState {
    OFF,
    ONCE,
    CAPS_LOCK
}

data class KeySpec(
    val primary: String,
    val quickHoldSymbol: String? = null,
    val weight: Float = 1f
)

data class KeyboardUiState(
    val layer: KeyboardLayer = KeyboardLayer.QWERTY,
    val activePanel: ActiveKeyboardPanel = ActiveKeyboardPanel.KEYS,
    val shiftState: ShiftState = ShiftState.ONCE,
    val currentWord: String = "",
    val suggestions: List<String> = emptyList(),
    val suggestionGeneration: Long = 0L,
    val analysisStatus: AnalysisStatus = AnalysisStatus(),
    val quickMath: QuickMathResult? = null,
    val quickPasteClip: ClipboardEntry? = null,
    val screenshotChip: ScreenshotChipEvent? = null,
    val livePillText: String? = null,
    val livePillId: Long = 0L,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val wordErasePreviewCount: Int = 0,
    val backspaceSelectedWordCount: Int = 0,
    val swipePreviewWord: String? = null,
    val ocrBlocks: List<String> = emptyList(),
    val ocrFullText: String = ""
)

/**
 * Callback bridge shared between ColourBoardInputMethodService and the in-app Live Playground.
 */
interface KeyboardActionListener {
    fun onCommitText(text: String, isSymbolQuickHold: Boolean = false)
    fun onSwipeWordCommit(word: String, candidates: List<String> = emptyList()) {}
    fun onDeleteChar()
    fun onDeleteWord(): String?
    fun onBackspaceSwipeSelectWords(wordCount: Int) {}
    fun onBackspaceSwipeCommitDelete(wordCount: Int) {}
    fun onSpaceTap()
    fun onSpaceCursorMove(delta: Int)
    fun onEnterTap()
    fun onShiftTap()
    fun onShiftDoubleTap()
    fun onToggleSymbols(targetLayer: KeyboardLayer)
    fun onSuggestionTap(word: String)
    fun onQuickMathTap(result: QuickMathResult)
    fun onQuickPasteTap(entry: ClipboardEntry)
    fun onDismissQuickPaste()
    fun onScreenshotChipAction(event: ScreenshotChipEvent)
    fun onDismissScreenshotChip()
    fun onMicTap()
    fun onUndoTap()
    fun onRedoTap()
    fun onSelectAll()
    fun onCut()
    fun onCopy()
    fun onPaste()
    fun onSwitchPanel(panel: ActiveKeyboardPanel)
    fun onClipboardItemPaste(entry: ClipboardEntry)
    fun onClipboardPinToggle(id: String)
    fun onClipboardDelete(id: String)
    fun onClipboardClearUnpinned()
    fun onEmojiTap(emoji: String)
    fun onRootScreenOcrTap(autoPaste: Boolean = false) {}
    fun onOcrBlockPaste(text: String) {}
    fun onOcrBlockCopy(text: String) {}
}

object KeyboardLayouts {
    val numberRow: List<KeySpec> = listOf(
        KeySpec("1"), KeySpec("2"), KeySpec("3"), KeySpec("4"), KeySpec("5"),
        KeySpec("6"), KeySpec("7"), KeySpec("8"), KeySpec("9"), KeySpec("0")
    )

    val qwertyRow1: List<KeySpec> = listOf(
        KeySpec("q", "1"), KeySpec("w", "2"), KeySpec("e", "3"), KeySpec("r", "4"), KeySpec("t", "5"),
        KeySpec("y", "6"), KeySpec("u", "7"), KeySpec("i", "8"), KeySpec("o", "9"), KeySpec("p", "0")
    )

    val qwertyRow2: List<KeySpec> = listOf(
        KeySpec("a", "@"), KeySpec("s", "#"), KeySpec("d", "$"), KeySpec("f", "_"), KeySpec("g", "&"),
        KeySpec("h", "-"), KeySpec("j", "+"), KeySpec("k", "("), KeySpec("l", ")")
    )

    val qwertyRow3Letters: List<KeySpec> = listOf(
        KeySpec("z", "*"), KeySpec("x", "\""), KeySpec("c", "'"), KeySpec("v", ":"),
        KeySpec("b", ";"), KeySpec("n", "!"), KeySpec("m", "?")
    )

    val symbols1Row1: List<KeySpec> = listOf(
        KeySpec("1"), KeySpec("2"), KeySpec("3"), KeySpec("4"), KeySpec("5"),
        KeySpec("6"), KeySpec("7"), KeySpec("8"), KeySpec("9"), KeySpec("0")
    )

    val symbols1Row2: List<KeySpec> = listOf(
        KeySpec("@"), KeySpec("#"), KeySpec("$"), KeySpec("_"), KeySpec("&"),
        KeySpec("-"), KeySpec("+"), KeySpec("("), KeySpec(")"), KeySpec("/")
    )

    val symbols1Row3: List<KeySpec> = listOf(
        KeySpec("*"), KeySpec("\""), KeySpec("'"), KeySpec(":"),
        KeySpec(";"), KeySpec("!"), KeySpec("?")
    )

    val symbols2Row1: List<KeySpec> = listOf(
        KeySpec("~"), KeySpec("`"), KeySpec("|"), KeySpec("•"), KeySpec("√"),
        KeySpec("π"), KeySpec("÷"), KeySpec("×"), KeySpec("¶"), KeySpec("∆")
    )

    val symbols2Row2: List<KeySpec> = listOf(
        KeySpec("£"), KeySpec("€"), KeySpec("¥"), KeySpec("¢"), KeySpec("^"),
        KeySpec("°"), KeySpec("="), KeySpec("{"), KeySpec("}"), KeySpec("\\")
    )

    val symbols2Row3: List<KeySpec> = listOf(
        KeySpec("%"), KeySpec("©"), KeySpec("®"), KeySpec("™"),
        KeySpec("✓"), KeySpec("["), KeySpec("]")
    )

    data class EmojiCategory(val label: String, val icon: String, val emojis: List<String>)

    val emojiCategories: List<EmojiCategory> = listOf(
        EmojiCategory(
            label = "Smileys",
            icon = "😊",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "🥹", "😂", "🤣", "😊", "😇",
                "🙂", "🙃", "😉", "😌", "😍", "🥰", "😘", "😋", "😛", "😜",
                "🤪", "🤨", "🧐", "🤓", "😎", "🤩", "🥳", "😏", "😒", "😞",
                "🥺", "😭", "😤", "🤯", "😳", "🥵", "🥶", "😱", "🤔", "🫡"
            )
        ),
        EmojiCategory(
            label = "Gestures",
            icon = "👋",
            emojis = listOf(
                "👋", "🤚", "✋", "👌", "🤌", "🤏", "✌️", "🤞", "🤟", "🤘",
                "🤙", "👈", "👉", "👆", "👇", "👍", "👎", "✊", "👊", "👏",
                "🙌", "🫶", "🤝", "🙏", "💪", "✍️", "🤳", "💅", "👀", "🧠"
            )
        ),
        EmojiCategory(
            label = "Sparkles",
            icon = "✨",
            emojis = listOf(
                "❤️", "🧡", "💛", "💚", "🩵", "💙", "💜", "🩷", "🖤", "🤍",
                "💖", "💘", "💝", "🔥", "✨", "🌟", "💫", "⚡", "🌈", "🎉",
                "🎊", "🎈", "🏆", "🥇", "💎", "👑", "🎯", "🚀", "🎨", "🎵"
            )
        ),
        EmojiCategory(
            label = "Tech",
            icon = "📱",
            emojis = listOf(
                "📱", "💻", "⌨️", "🖥️", "🖨️", "🖱️", "🎧", "🎤", "📸", "🎥",
                "🔋", "🔌", "💡", "🔦", "⚙️", "🔧", "🛠️", "🔒", "🔓", "🔑",
                "📌", "📎", "📋", "📝", "📅", "⏰", "🔔", "📣", "💬", "✅"
            )
        ),
        EmojiCategory(
            label = "Food",
            icon = "☕",
            emojis = listOf(
                "☕", "🍵", "🧋", "🧃", "🍕", "🍔", "🍟", "🌮", "🍜", "🍣",
                "🍩", "🍪", "🎂", "🍰", "🍫", "🍿", "🍎", "🍓", "🍑", "🥭",
                "🍉", "🥑", "🌸", "🌺", "🌻", "🍀", "🌙", "☀️", "⛅", "❄️"
            )
        )
    )
}

/**
 * Simple bounded edit history stack for IME & Playground Undo/Redo support.
 */
data class TextEditOp(
    val inserted: String,
    val deleted: String
)

class UndoRedoManager(private val maxDepth: Int = 60) {
    private val undoStack = ArrayDeque<TextEditOp>()
    private val redoStack = ArrayDeque<TextEditOp>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun recordInsert(text: String) {
        if (text.isEmpty()) return
        undoStack.addLast(TextEditOp(inserted = text, deleted = ""))
        if (undoStack.size > maxDepth) undoStack.removeFirst()
        redoStack.clear()
    }

    fun recordDelete(deletedText: String) {
        if (deletedText.isEmpty()) return
        undoStack.addLast(TextEditOp(inserted = "", deleted = deletedText))
        if (undoStack.size > maxDepth) undoStack.removeFirst()
        redoStack.clear()
    }

    fun recordReplace(deletedText: String, insertedText: String) {
        undoStack.addLast(TextEditOp(inserted = insertedText, deleted = deletedText))
        if (undoStack.size > maxDepth) undoStack.removeFirst()
        redoStack.clear()
    }

    fun popUndo(): TextEditOp? {
        val op = undoStack.removeLastOrNull() ?: return null
        redoStack.addLast(op)
        return op
    }

    fun popRedo(): TextEditOp? {
        val op = redoStack.removeLastOrNull() ?: return null
        undoStack.addLast(op)
        return op
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}

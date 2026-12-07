package com.example.colourboard.engine

/**
 * Instant English prefix word predictor with greeting priority ("H" -> "Hi", "Hello", "Hey"),
 * shared everyday vocabulary (used by both PrefixPredictor and SwipeTypingEngine),
 * capitalization preservation, and common next-word bigram predictions.
 */
object PrefixPredictor {

    private val prioritySingleLetter: Map<Char, List<String>> = mapOf(
        'h' to listOf("Hi", "Hello", "Hey", "How", "Have"),
        't' to listOf("The", "That", "Thanks", "This", "There"),
        'w' to listOf("What", "Where", "When", "With", "Welcome"),
        'g' to listOf("Good", "Great", "Going", "Get", "Glad"),
        'y' to listOf("Yes", "You", "Your", "Yeah", "Yesterday"),
        'o' to listOf("Okay", "On", "Of", "Only", "Open"),
        'c' to listOf("Can", "ColourBoard", "Check", "Come", "Cool"),
        'a' to listOf("And", "Are", "About", "Always", "Awesome"),
        'b' to listOf("But", "Best", "Back", "Because", "Better"),
        's' to listOf("Sure", "See", "Send", "Sorry", "Super"),
        'm' to listOf("Morning", "Make", "More", "Maybe", "Message"),
        'p' to listOf("Please", "Perfect", "People", "Photo", "Project"),
        'i' to listOf("I", "I'm", "In", "Is", "It's"),
        'n' to listOf("No", "Nice", "Now", "Need", "Next"),
        'l' to listOf("Let's", "Love", "Like", "Look", "Later"),
        'd' to listOf("Do", "Done", "Don't", "Day", "Design"),
        'f' to listOf("For", "From", "Fine", "Fast", "Fun")
    )

    private val nextWordBigrams: Map<String, List<String>> = mapOf(
        "hi" to listOf("there", "everyone", "how"),
        "hello" to listOf("there", "world", "everyone"),
        "hey" to listOf("there", "how", "what's"),
        "how" to listOf("are", "is", "much"),
        "good" to listOf("morning", "night", "luck"),
        "thank" to listOf("you", "god", "goodness"),
        "thanks" to listOf("a", "for", "so"),
        "see" to listOf("you", "what", "ya"),
        "i" to listOf("am", "will", "have"),
        "i'm" to listOf("good", "on", "here"),
        "what" to listOf("is", "are", "about"),
        "let's" to listOf("go", "do", "meet"),
        "colourboard" to listOf("is", "feels", "looks"),
        "are" to listOf("you", "we", "they"),
        "on" to listOf("my", "the", "time"),
        "swipe" to listOf("typing", "left", "right")
    )

    val dictionary: List<String> = listOf(
        "hi", "hello", "hey", "how", "have", "here", "help", "happy", "home", "hope", "hour", "high", "heart", "history", "haptic", "hold", "hand", "hard", "head", "hear", "house", "huge",
        "the", "that", "thanks", "thank", "this", "there", "they", "think", "time", "today", "tomorrow", "together", "touch", "theme", "typing", "text", "take", "talk", "team", "tell", "test", "than", "then", "thing", "things", "three", "through", "told", "too", "top", "try", "turn", "two", "type", "trail",
        "and", "are", "about", "all", "also", "always", "amazing", "android", "another", "answer", "any", "app", "around", "awesome", "able", "after", "again", "against", "almost", "alone", "already", "ask", "audio", "auto", "away",
        "you", "your", "yes", "yeah", "yesterday", "yet", "young", "year", "years", "yours",
        "what", "where", "when", "why", "who", "with", "will", "would", "work", "world", "welcome", "want", "way", "well", "write", "word", "words", "wait", "walk", "watch", "water", "week", "went", "were", "while", "white", "whole", "window", "wish", "without", "wonderful", "working",
        "good", "great", "going", "get", "glad", "glass", "glow", "gboard", "game", "give", "group", "glide", "grant", "granted", "guess", "guide",
        "can", "colourboard", "color", "coloros", "check", "come", "cool", "copy", "copied", "clipboard", "clear", "clean", "create", "custom", "cursor", "click", "call", "came", "care", "case", "change", "chat", "choose", "close", "code", "coming", "complete", "continue", "could", "capture",
        "please", "perfect", "people", "photo", "project", "phone", "paste", "pasted", "pin", "pinned", "pill", "play", "pretty", "problem", "power", "page", "panel", "part", "pass", "pattern", "pick", "place", "plan", "point", "post", "press", "preview", "print", "prism", "put",
        "sure", "see", "send", "sorry", "super", "smooth", "sound", "sounds", "space", "spacebar", "swipe", "select", "selected", "settings", "setup", "screenshot", "smart", "start", "style", "studio", "system", "said", "same", "save", "say", "scan", "screen", "search", "second", "seem", "set", "share", "she", "short", "should", "show", "side", "simple", "since", "slide", "small", "smile", "some", "someone", "something", "soon", "speak", "speed", "still", "stop", "story", "strong", "stuff", "such", "support", "switch",
        "morning", "make", "more", "maybe", "message", "math", "magic", "meet", "meeting", "minute", "mobile", "modern", "music", "much", "made", "main", "man", "many", "match", "may", "mean", "might", "mind", "miss", "mode", "moment", "money", "month", "most", "move", "moved", "movie", "must", "my",
        "but", "best", "back", "because", "better", "beautiful", "before", "being", "between", "build", "button", "bright", "blur", "bad", "bar", "base", "been", "begin", "believe", "big", "bit", "black", "blue", "board", "book", "both", "box", "boy", "bring", "busy", "buy", "by",
        "for", "from", "fine", "fast", "fun", "feel", "feels", "feature", "features", "feedback", "file", "find", "first", "flow", "font", "friend", "friends", "frosted", "face", "fact", "family", "far", "favorite", "few", "finish", "fix", "fixed", "focus", "follow", "food", "free", "full", "future",
        "do", "done", "don't", "day", "days", "design", "dark", "delete", "deleted", "device", "different", "direct", "display", "download", "data", "deal", "dear", "decide", "deep", "default", "delay", "demo", "did", "didn't", "does", "doing", "door", "down", "drag", "draw", "dream", "drive", "drop",
        "no", "nice", "now", "need", "next", "new", "night", "note", "notes", "number", "numbers", "nothing", "name", "near", "never", "news", "normal", "not", "notice",
        "let's", "love", "like", "look", "looks", "later", "layout", "light", "line", "list", "live", "long", "large", "last", "late", "launch", "learn", "learned", "leave", "left", "less", "let", "letter", "level", "life", "little", "load", "local", "lock", "lot", "lunch",
        "okay", "ok", "on", "of", "only", "open", "one", "our", "out", "over", "option", "off", "often", "old", "once", "online", "or", "order", "other", "outside", "overlay", "own",
        "in", "is", "it", "it's", "i'm", "idea", "image", "important", "input", "instant", "into", "if", "include", "info", "inside", "install", "instead", "item", "items",
        "just", "join", "joy", "jump", "job", "joke", "journey",
        "keyboard", "key", "keys", "keep", "kind", "know", "known", "kernel",
        "quick", "question", "quiet", "quality", "quite",
        "ready", "really", "redo", "reset", "right", "row", "rounded", "run", "rain", "reach", "read", "real", "reason", "recent", "record", "remember", "remove", "reply", "report", "request", "rest", "result", "return", "review", "room", "root",
        "undo", "update", "updated", "use", "user", "using", "ultra", "unlimited", "under", "understand", "unlock", "unlocked", "until", "up", "upload", "us", "useful",
        "very", "vibrate", "vibration", "voice", "view", "visual", "value", "version", "video", "visit",
        "emoji", "edit", "enable", "enabled", "english", "enter", "erase", "every", "everyone", "experience", "easy", "effect", "effects", "each", "early", "else", "email", "empty", "end", "enjoy", "enough", "even", "evening", "ever", "exact", "example", "excellent", "excited", "extract", "extra",
        "zero", "zone", "zoom"
    )

    private val learnedWords = LinkedHashSet<String>()

    fun learnWord(word: String) {
        val clean = word.trim()
        if (clean.length in 2..24 && clean.all { it.isLetter() || it == '\'' }) {
            learnedWords.add(clean)
        }
    }

    fun allKnownWords(): List<String> {
        val merged = LinkedHashSet<String>(learnedWords.size + dictionary.size)
        learnedWords.forEach { merged.add(it.lowercase()) }
        dictionary.forEach { merged.add(it.lowercase()) }
        return merged.toList()
    }

    fun predict(currentPrefix: String, previousWord: String = "", limit: Int = 3): List<String> {
        val trimmed = currentPrefix.trim()
        if (trimmed.isEmpty()) {
            val prevLower = previousWord.trim().lowercase()
            return (nextWordBigrams[prevLower] ?: listOf("Hi", "Hello", "Hey")).take(limit)
        }

        val lower = trimmed.lowercase()
        val isAllCaps = trimmed.length > 1 && trimmed.all { it.isUpperCase() }
        val isCapitalized = trimmed.first().isUpperCase()

        val candidates = LinkedHashSet<String>()

        if (lower.length == 1) {
            prioritySingleLetter[lower[0]]?.forEach { candidates.add(it) }
        }

        learnedWords.filter { it.lowercase().startsWith(lower) && it.lowercase() != lower }
            .forEach { candidates.add(it) }

        dictionary.filter { it.startsWith(lower) }
            .sortedBy { if (it == lower) 0 else 1 }
            .forEach { candidates.add(it) }

        if (candidates.isEmpty()) {
            candidates.add(trimmed)
        }

        return candidates.take(limit).map { word ->
            when {
                isAllCaps -> word.uppercase()
                isCapitalized -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                else -> if (lower.length == 1 && word.first().isUpperCase() && !isCapitalized) {
                    word.lowercase()
                } else {
                    word
                }
            }
        }
    }
}

package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.colourboard.data.AnalysisWindow
import com.example.colourboard.data.ColourBoardPrefs
import com.example.colourboard.engine.PrefixPredictor
import com.example.colourboard.engine.QuickMathEngine
import com.example.colourboard.engine.TypingPatternAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches ColourBoard`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ColourBoard", appName)
    }

    @Test
    fun `prefix predictor suggests greetings for H`() {
        val suggestions = PrefixPredictor.predict("H")
        assertEquals(listOf("Hi", "Hello", "Hey"), suggestions)
    }

    @Test
    fun `quick math evaluates inline expressions`() {
        val addResult = QuickMathEngine.evaluateTrailing("Total 25+75=")
        assertNotNull(addResult)
        assertEquals("100", addResult?.formattedResult)

        val mulResult = QuickMathEngine.evaluateTrailing("120*3=")
        assertNotNull(mulResult)
        assertEquals("360", mulResult?.formattedResult)
    }

    @Test
    fun `analysis gate withholds predictions for 1h and 5h then unlocks learned words`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ColourBoardPrefs(context)
        val analyzer = TypingPatternAnalyzer(context, prefs)
        val startMs = 1_700_000_000_000L

        prefs.setAnalysisWindow(AnalysisWindow.ONE_HOUR)
        analyzer.resetAnalysis(clearLearnedPatterns = true, nowMs = startMs)

        // During the 1-hour analysis phase, predictions must stay empty while words are recorded
        analyzer.recordTypedWord("HyperGlass")
        analyzer.recordTypedWord("HyperGlass")
        val midWindow = startMs + 30L * 60L * 1000L
        assertFalse(analyzer.getStatus(midWindow).isPredictionsUnlocked)
        assertTrue(analyzer.getGatedSuggestions("H", nowMs = midWindow).isEmpty())

        // After 1 hour elapses, predictions unlock with learned words + greeting matches
        val afterOneHour = startMs + AnalysisWindow.ONE_HOUR.durationMs + 1_000L
        assertTrue(analyzer.getStatus(afterOneHour).isPredictionsUnlocked)
        val unlockedSuggestions = analyzer.getGatedSuggestions("H", nowMs = afterOneHour)
        assertEquals("Hyperglass", unlockedSuggestions.first())
        assertTrue(unlockedSuggestions.contains("Hi"))

        // Switching to 5-hour window re-gates at 1 hour and unlocks after 5 hours
        prefs.setAnalysisWindow(AnalysisWindow.FIVE_HOURS)
        assertFalse(analyzer.getStatus(afterOneHour).isPredictionsUnlocked)
        assertTrue(analyzer.getGatedSuggestions("H", nowMs = afterOneHour).isEmpty())

        val afterFiveHours = startMs + AnalysisWindow.FIVE_HOURS.durationMs + 1_000L
        assertTrue(analyzer.getStatus(afterFiveHours).isPredictionsUnlocked)
        assertTrue(analyzer.getGatedSuggestions("H", nowMs = afterFiveHours).isNotEmpty())

        prefs.release()
    }

    @Test
    fun `root choice mode persists and enforces safe non-root fallback`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ColourBoardPrefs(context)

        prefs.resetRootChoiceToUndecided()
        assertEquals(com.example.colourboard.data.RootChoiceMode.UNDECIDED, prefs.readSnapshot().rootChoiceMode)

        // Saving No Root disables root features safely
        prefs.saveRootChoice(
            mode = com.example.colourboard.data.RootChoiceMode.NO_ROOT,
            enabled = false,
            granted = false,
            providerLabel = "None"
        )
        val noRootSnap = prefs.readSnapshot()
        assertEquals(com.example.colourboard.data.RootChoiceMode.NO_ROOT, noRootSnap.rootChoiceMode)
        assertFalse(noRootSnap.rootFeaturesEnabled)
        assertFalse(noRootSnap.rootGranted)

        // Enabling root without granted=true must remain safely disabled
        prefs.saveRootChoice(
            mode = com.example.colourboard.data.RootChoiceMode.ROOT,
            enabled = true,
            granted = false,
            providerLabel = "None"
        )
        assertFalse(prefs.readSnapshot().rootFeaturesEnabled)

        // Saving granted root enables features with provider badge
        prefs.saveRootChoice(
            mode = com.example.colourboard.data.RootChoiceMode.ROOT,
            enabled = true,
            granted = true,
            providerLabel = "Magisk"
        )
        val rootSnap = prefs.readSnapshot()
        assertTrue(rootSnap.rootFeaturesEnabled)
        assertTrue(rootSnap.rootGranted)
        assertEquals("Magisk", rootSnap.rootProviderLabel)

        prefs.release()
    }

    @Test
    fun `swipe typing engine decodes normalized QWERTY glide paths accurately`() {
        // Path tracing h -> e -> l -> o ("hello")
        val helloPath = listOf(
            androidx.compose.ui.geometry.Offset(0.595f, 0.50f), // h
            androidx.compose.ui.geometry.Offset(0.25f, 0.17f),  // e
            androidx.compose.ui.geometry.Offset(0.895f, 0.50f), // l
            androidx.compose.ui.geometry.Offset(0.85f, 0.17f)   // o
        )
        val helloCandidates = com.example.colourboard.engine.SwipeTypingEngine.decodeNormalizedPath(helloPath)
        assertTrue("Expected 'hello' in $helloCandidates", helloCandidates.contains("hello"))

        // Path tracing w -> o -> r -> l -> d ("world")
        val worldPath = listOf(
            androidx.compose.ui.geometry.Offset(0.15f, 0.17f),  // w
            androidx.compose.ui.geometry.Offset(0.85f, 0.17f),  // o
            androidx.compose.ui.geometry.Offset(0.35f, 0.17f),  // r
            androidx.compose.ui.geometry.Offset(0.895f, 0.50f), // l
            androidx.compose.ui.geometry.Offset(0.295f, 0.50f)  // d
        )
        val worldCandidates = com.example.colourboard.engine.SwipeTypingEngine.decodeNormalizedPath(worldPath)
        assertTrue("Expected 'world' in $worldCandidates", worldCandidates.contains("world"))
    }

    @Test
    fun `clipboard clear unpinned keeps pinned items safe`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ColourBoardPrefs(context)
        val store = com.example.colourboard.data.ClipboardHistoryStore(context, prefs)

        val pinnedEntry = store.addClip("Keep me pinned forever", showQuickChip = false)
        assertNotNull(pinnedEntry)
        store.togglePin(pinnedEntry!!.id)
        store.addClip("Temporary unpinned note", showQuickChip = false)

        store.clearUnpinned()
        val remaining = store.entries.value
        assertEquals(1, remaining.size)
        assertEquals("Keep me pinned forever", remaining.first().text)
        assertTrue(remaining.first().pinned)

        prefs.release()
    }
}

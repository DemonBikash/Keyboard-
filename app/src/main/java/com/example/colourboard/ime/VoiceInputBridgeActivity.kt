package com.example.colourboard.ime

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.R
import java.util.Locale

/**
 * Transparent bridge Activity launched when the user taps the Mic key on ColourBoard.
 * Uses Android's standard RecognizerIntent (zero dangerous permissions, non-root)
 * and delivers recognized speech text straight back to the IME via ColourBoardBridge.
 */
class VoiceInputBridgeActivity : ComponentActivity() {

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim()
            if (!spoken.isNullOrEmpty()) {
                ColourBoardBridge.emitVoiceResult(spoken)
            }
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt))
        }

        runCatching {
            speechLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(this, getString(R.string.voice_unavailable), Toast.LENGTH_SHORT).show()
            ColourBoardBridge.emitLivePill("Voice unavailable")
            finish()
        }
    }
}

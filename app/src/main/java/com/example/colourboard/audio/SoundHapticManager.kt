package com.example.colourboard.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import com.example.colourboard.data.ColourBoardPrefs
import com.example.colourboard.data.HapticPattern
import com.example.colourboard.data.KeyCategory
import com.example.colourboard.data.SoundPreset
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Manages authentic Gboard-style keypress sounds (both crisp low-latency Gboard acoustic clicks
 * per key type and native Android AudioManager FX_KEYPRESS effects), built-in synthesized presets,
 * internal-storage custom audio files (WAV/MP3/OGG), MediaPlayer fallback, and per-category haptics.
 */
class SoundHapticManager(
    context: Context,
    private val prefs: ColourBoardPrefs
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val soundPool: SoundPool
    private val builtinSoundIds = mutableMapOf<SoundPreset, Int>()
    private val gboardCategoryIds = mutableMapOf<KeyCategory, Int>()
    private val customSoundIds = ConcurrentHashMap<String, Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()
    private val failedSoundIds = ConcurrentHashMap.newKeySet<Int>()
    private val pendingAutoPlayIds = ConcurrentHashMap.newKeySet<Int>()

    private var slideTickSoundId: Int = 0
    private var eraseSweepSoundId: Int = 0
    private var swipeFinishSoundId: Int = 0
    private var fallbackPlayer: MediaPlayer? = null

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(10)
            .setAudioAttributes(attrs)
            .build()

        soundPool.setOnLoadCompleteListener { pool, sampleId, status ->
            if (status == 0) {
                loadedSoundIds.add(sampleId)
                if (pendingAutoPlayIds.remove(sampleId)) {
                    val vol = prefs.readSnapshot().soundVolume.coerceIn(0.2f, 1f)
                    pool.play(sampleId, vol, vol, 1, 0, 1.0f)
                }
            } else {
                failedSoundIds.add(sampleId)
                pendingAutoPlayIds.remove(sampleId)
            }
        }

        prepareBuiltInSounds()
        preloadSavedCustomSounds()
    }

    private fun prepareBuiltInSounds() {
        val dir = File(appContext.cacheDir, "cb_builtin_sounds").apply { mkdirs() }

        // Dedicated soft, warm, cushioned Gboard matte acoustic voices per key type (v3 quiet-tuned)
        val gboardVoices = mapOf(
            KeyCategory.SMALL_KEYS to ("gboard_std_v3.wav" to synthesizeGboardStandard()),
            KeyCategory.SPACEBAR to ("gboard_space_v3.wav" to synthesizeGboardSpacebar()),
            KeyCategory.BACKSPACE to ("gboard_del_v3.wav" to synthesizeGboardDelete()),
            KeyCategory.LARGE_KEYS to ("gboard_ret_v3.wav" to synthesizeGboardReturn()),
            KeyCategory.EMOJI_TOOLBAR to ("gboard_std_v3.wav" to synthesizeGboardStandard())
        )
        val loadedByFilename = mutableMapOf<String, Int>()
        gboardVoices.forEach { (cat, pair) ->
            val (filename, pcm) = pair
            val soundId = loadedByFilename.getOrPut(filename) {
                val wavFile = File(dir, filename)
                if (!wavFile.exists() || wavFile.length() < 64L) {
                    writeWavFile(wavFile, pcm)
                }
                soundPool.load(wavFile.absolutePath, 1)
            }
            gboardCategoryIds[cat] = soundId
        }
        builtinSoundIds[SoundPreset.GBOARD] = gboardCategoryIds[KeyCategory.SMALL_KEYS] ?: 0

        SoundPreset.entries.forEach { preset ->
            if (preset == SoundPreset.SILENT || preset == SoundPreset.GBOARD || preset == SoundPreset.SYSTEM_GBOARD) {
                return@forEach
            }
            val wavFile = File(dir, "${preset.id}_v1.wav")
            if (!wavFile.exists() || wavFile.length() < 64L) {
                val pcm = synthesizePresetPcm(preset)
                writeWavFile(wavFile, pcm)
            }
            builtinSoundIds[preset] = soundPool.load(wavFile.absolutePath, 1)
        }

        val slideFile = File(dir, "slide_detent_v3.wav")
        if (!slideFile.exists()) {
            writeWavFile(slideFile, synthesizeGboardMicroDetent())
        }
        slideTickSoundId = soundPool.load(slideFile.absolutePath, 1)

        val sweepFile = File(dir, "erase_sweep_v1.wav")
        if (!sweepFile.exists()) {
            writeWavFile(sweepFile, synthesizeEraseSweep())
        }
        eraseSweepSoundId = soundPool.load(sweepFile.absolutePath, 1)

        val swipeFile = File(dir, "swipe_finish_v1.wav")
        if (!swipeFile.exists()) {
            writeWavFile(swipeFile, synthesizeSwipeGlideFinish())
        }
        swipeFinishSoundId = soundPool.load(swipeFile.absolutePath, 1)
    }

    fun preloadSavedCustomSounds() {
        val snapshot = prefs.readSnapshot()
        snapshot.categoryConfigs.values.forEach { config ->
            val path = config.customSoundPath
            if (!path.isNullOrBlank() && File(path).exists() && !customSoundIds.containsKey(path)) {
                customSoundIds[path] = soundPool.load(path, 1)
            }
        }
    }

    /**
     * Copies a user-picked audio file (WAV/MP3/OGG) from SAF URI into app-private internal storage
     * (`filesDir/custom_sounds/`) so the sound remains permanently safe even if the original file
     * on external storage is moved or deleted.
     */
    fun importCustomSound(category: KeyCategory, uri: Uri): Pair<String, String>? {
        return runCatching {
            val resolver = appContext.contentResolver
            var displayName = "Custom Sound"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                }
            }
            val rawExt = displayName.substringAfterLast('.', "wav").lowercase()
            val ext = rawExt.filter { it.isLetterOrDigit() }.take(5).ifEmpty { "wav" }
            val customDir = File(appContext.filesDir, "custom_sounds").apply { mkdirs() }

            cleanupCategoryCustomFiles(category)

            val destFile = File(customDir, "cat_${category.id}_${System.currentTimeMillis()}.$ext")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            if (!destFile.exists() || destFile.length() == 0L) return null

            val soundId = soundPool.load(destFile.absolutePath, 1)
            customSoundIds[destFile.absolutePath] = soundId
            pendingAutoPlayIds.add(soundId)
            prefs.setCategoryCustomSound(category, destFile.absolutePath, displayName)
            destFile.absolutePath to displayName
        }.getOrNull()
    }

    fun cleanupCategoryCustomFiles(category: KeyCategory) {
        val customDir = File(appContext.filesDir, "custom_sounds")
        if (!customDir.exists()) return
        customDir.listFiles { file -> file.name.startsWith("cat_${category.id}_") }?.forEach { old ->
            customSoundIds.remove(old.absolutePath)?.let { id ->
                soundPool.unload(id)
                loadedSoundIds.remove(id)
                failedSoundIds.remove(id)
            }
            runCatching { old.delete() }
        }
    }

    /**
     * Gentle perceptual gain curve so keyboard clicks stay subtle and never harsh/piercing.
     */
    private fun perceptualKeyVolume(rawVolume: Float, ceiling: Float = 0.55f): Float {
        val v = rawVolume.coerceIn(0f, 1f)
        return (v * (0.45f + 0.55f * v) * ceiling).coerceIn(0f, 1f)
    }

    fun playKeyFeedback(category: KeyCategory) {
        val settings = prefs.readSnapshot()
        val config = settings.categoryConfigs[category] ?: return

        if (settings.masterSoundEnabled) {
            val rawVol = settings.soundVolume.coerceIn(0f, 1f)
            val customPath = config.customSoundPath
            if (!customPath.isNullOrBlank() && File(customPath).exists()) {
                val customVol = perceptualKeyVolume(rawVol, ceiling = 0.78f)
                val id = customSoundIds.getOrPut(customPath) { soundPool.load(customPath, 1) }
                when {
                    id != 0 && loadedSoundIds.contains(id) -> soundPool.play(id, customVol, customVol, 1, 0, 1.0f)
                    id != 0 && failedSoundIds.contains(id) -> playViaFallbackMediaPlayer(customPath, customVol)
                    id != 0 -> pendingAutoPlayIds.add(id)
                }
            } else {
                when (config.soundPreset) {
                    SoundPreset.SILENT -> Unit
                    SoundPreset.SYSTEM_GBOARD -> playSystemKeypressEffect(category, perceptualKeyVolume(rawVol, ceiling = 0.42f))
                    SoundPreset.GBOARD -> {
                        val id = gboardCategoryIds[category] ?: builtinSoundIds[SoundPreset.GBOARD] ?: 0
                        if (id != 0) {
                            val vol = perceptualKeyVolume(rawVol, ceiling = 0.48f)
                            val rate = if (category == KeyCategory.SMALL_KEYS) {
                                0.96f + (System.nanoTime() % 5) * 0.01f
                            } else 1.0f
                            soundPool.play(id, vol, vol, 1, 0, rate)
                        }
                    }
                    else -> {
                        val id = builtinSoundIds[config.soundPreset] ?: 0
                        if (id != 0) {
                            val vol = perceptualKeyVolume(rawVol, ceiling = 0.40f)
                            val rate = when (category) {
                                KeyCategory.SMALL_KEYS -> 0.96f + (System.nanoTime() % 5) * 0.01f
                                else -> 1.0f
                            }
                            soundPool.play(id, vol, vol, 1, 0, rate)
                        }
                    }
                }
            }
        }

        if (settings.masterHapticsEnabled) {
            val combined = (settings.masterHapticStrength * config.hapticStrength).coerceIn(0f, 1f)
            triggerHaptic(config.hapticPattern, combined)
        }
    }

    private fun playSystemKeypressEffect(category: KeyCategory, volume: Float) {
        val effect = when (category) {
            KeyCategory.SPACEBAR -> AudioManager.FX_KEYPRESS_SPACEBAR
            KeyCategory.BACKSPACE -> AudioManager.FX_KEYPRESS_DELETE
            KeyCategory.LARGE_KEYS -> AudioManager.FX_KEYPRESS_RETURN
            KeyCategory.SMALL_KEYS, KeyCategory.EMOJI_TOOLBAR -> AudioManager.FX_KEYPRESS_STANDARD
        }
        runCatching {
            audioManager?.playSoundEffect(effect, volume)
        }
    }

    private fun playViaFallbackMediaPlayer(path: String, volume: Float) {
        runCatching {
            fallbackPlayer?.release()
            fallbackPlayer = MediaPlayer().apply {
                setDataSource(path)
                setVolume(volume, volume)
                setOnCompletionListener { it.release() }
                prepare()
                start()
            }
        }
    }

    fun previewPreset(preset: SoundPreset, hapticPattern: HapticPattern, strength: Float) {
        val settings = prefs.readSnapshot()
        val rawVol = settings.soundVolume.coerceIn(0.18f, 1f)
        when (preset) {
            SoundPreset.SILENT -> Unit
            SoundPreset.SYSTEM_GBOARD -> playSystemKeypressEffect(KeyCategory.SMALL_KEYS, perceptualKeyVolume(rawVol, ceiling = 0.42f))
            SoundPreset.GBOARD -> {
                val vol = perceptualKeyVolume(rawVol, ceiling = 0.48f)
                val id = gboardCategoryIds[KeyCategory.SMALL_KEYS] ?: 0
                if (id != 0) soundPool.play(id, vol, vol, 1, 0, 1.0f)
            }
            else -> {
                val vol = perceptualKeyVolume(rawVol, ceiling = 0.40f)
                val id = builtinSoundIds[preset] ?: 0
                if (id != 0) soundPool.play(id, vol, vol, 1, 0, 1.0f)
            }
        }
        triggerHaptic(hapticPattern, (settings.masterHapticStrength * strength).coerceIn(0.1f, 1f))
    }

    fun playSpacebarSlideTick() {
        val settings = prefs.readSnapshot()
        if (settings.masterSoundEnabled && slideTickSoundId != 0) {
            val vol = perceptualKeyVolume(settings.soundVolume, ceiling = 0.24f)
            soundPool.play(slideTickSoundId, vol, vol, 1, 0, 0.96f)
        }
        if (settings.masterHapticsEnabled) {
            val cfg = settings.categoryConfigs[KeyCategory.SPACEBAR]
            val strength = ((cfg?.hapticStrength ?: 0.6f) * settings.masterHapticStrength * 0.5f).coerceIn(0f, 1f)
            triggerHaptic(HapticPattern.CRISP_LIGHT, strength)
        }
    }

    fun playBackspaceSelectTick() {
        val settings = prefs.readSnapshot()
        if (settings.masterSoundEnabled && slideTickSoundId != 0) {
            val vol = perceptualKeyVolume(settings.soundVolume, ceiling = 0.28f)
            soundPool.play(slideTickSoundId, vol, vol, 1, 0, 0.85f)
        }
        if (settings.masterHapticsEnabled) {
            val cfg = settings.categoryConfigs[KeyCategory.BACKSPACE]
            val strength = ((cfg?.hapticStrength ?: 0.7f) * settings.masterHapticStrength * 0.55f).coerceIn(0f, 1f)
            triggerHaptic(HapticPattern.CRISP_LIGHT, strength)
        }
    }

    fun playBackspaceWordEraseTick() {
        val settings = prefs.readSnapshot()
        if (settings.masterSoundEnabled && eraseSweepSoundId != 0) {
            val vol = perceptualKeyVolume(settings.soundVolume, ceiling = 0.36f)
            soundPool.play(eraseSweepSoundId, vol, vol, 1, 0, 0.95f)
        }
        if (settings.masterHapticsEnabled) {
            val cfg = settings.categoryConfigs[KeyCategory.BACKSPACE]
            val strength = ((cfg?.hapticStrength ?: 0.8f) * settings.masterHapticStrength).coerceIn(0f, 1f)
            triggerHaptic(HapticPattern.DOUBLE_TICK, strength)
        }
    }

    fun playSwipeWordCommitFeedback() {
        val settings = prefs.readSnapshot()
        if (settings.masterSoundEnabled && swipeFinishSoundId != 0) {
            val vol = perceptualKeyVolume(settings.soundVolume, ceiling = 0.30f)
            soundPool.play(swipeFinishSoundId, vol, vol, 1, 0, 0.95f)
        }
        if (settings.masterHapticsEnabled) {
            val cfg = settings.categoryConfigs[KeyCategory.SMALL_KEYS]
            val strength = ((cfg?.hapticStrength ?: 0.65f) * settings.masterHapticStrength * 0.75f).coerceIn(0f, 1f)
            triggerHaptic(HapticPattern.SOFT_DEEP, strength)
        }
    }

    private fun triggerHaptic(pattern: HapticPattern, strength: Float) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator() || pattern == HapticPattern.NONE || strength <= 0.02f) return

        val amplitude = (strength * 255f).roundToInt().coerceIn(1, 255)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = when (pattern) {
                HapticPattern.NONE -> return
                HapticPattern.CRISP_LIGHT ->
                    VibrationEffect.createOneShot(11L, (amplitude * 0.70f).roundToInt().coerceIn(1, 255))
                HapticPattern.MEDIUM_THUMP ->
                    VibrationEffect.createOneShot(20L, amplitude)
                HapticPattern.SOFT_DEEP ->
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 26),
                        intArrayOf(0, (amplitude * 0.82f).roundToInt().coerceIn(1, 255)),
                        -1
                    )
                HapticPattern.DOUBLE_TICK ->
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 10, 16, 11),
                        intArrayOf(0, (amplitude * 0.68f).roundToInt().coerceIn(1, 255), 0, amplitude),
                        -1
                    )
                HapticPattern.SHARP_SNAP ->
                    VibrationEffect.createOneShot(14L, (amplitude * 0.96f).roundToInt().coerceIn(1, 255))
            }
            vib.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(12L)
        }
    }

    fun release() {
        runCatching { fallbackPlayer?.release() }
        fallbackPlayer = null
        soundPool.release()
    }

    // --- Warm, Quiet, Cushioned Gboard Matte Click Synthesizers (16-bit mono 44.1kHz WAV) ---

    /**
     * Gboard Standard Key (v3): whisper-soft, warm, low-pitched 12ms cushioned tap.
     * Heavily low-pass filtered so there is zero harsh high-frequency click or hiss.
     */
    private fun synthesizeGboardStandard(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.012).toInt()
        val rng = Random(104729)
        var lp1 = 0.0
        var lp2 = 0.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val attack = (t / 0.0011).coerceAtMost(1.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            // 2-pole warm low-pass for silky muted matte tap
            lp1 += 0.16 * (noise - lp1)
            lp2 += 0.22 * (lp1 - lp2)
            val softTap = lp2 * exp(-t * 820.0) * 0.52
            val warmBody = sin(2.0 * PI * (275.0 - 85.0 * (i.toDouble() / samples)) * t) * exp(-t * 340.0) * 0.58
            val subCushion = sin(2.0 * PI * 155.0 * t) * exp(-t * 280.0) * 0.34
            ((softTap + warmBody + subCushion) * attack * 10500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    /**
     * Gboard Spacebar (v3): soft, warm, deeper 16ms cushioned matte thump (~190Hz).
     */
    private fun synthesizeGboardSpacebar(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.016).toInt()
        val rng = Random(22193)
        var lp1 = 0.0
        var lp2 = 0.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val attack = (t / 0.0014).coerceAtMost(1.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp1 += 0.12 * (noise - lp1)
            lp2 += 0.18 * (lp1 - lp2)
            val softTap = lp2 * exp(-t * 640.0) * 0.44
            val lowBody = sin(2.0 * PI * (195.0 - 55.0 * (i.toDouble() / samples)) * t) * exp(-t * 240.0) * 0.72
            val sub = sin(2.0 * PI * 118.0 * t) * exp(-t * 210.0) * 0.36
            ((softTap + lowBody + sub) * attack * 11200.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    /**
     * Gboard Backspace (v3): gentle, tight 12ms downward-warm matte tick.
     */
    private fun synthesizeGboardDelete(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.012).toInt()
        val rng = Random(88317)
        var lp1 = 0.0
        var lp2 = 0.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val attack = (t / 0.0010).coerceAtMost(1.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp1 += 0.14 * (noise - lp1)
            lp2 += 0.20 * (lp1 - lp2)
            val softTap = lp2 * exp(-t * 760.0) * 0.48
            val body = sin(2.0 * PI * (240.0 - 80.0 * (i.toDouble() / samples)) * t) * exp(-t * 310.0) * 0.62
            ((softTap + body) * attack * 10200.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    /**
     * Gboard Return / Shift / Action (v3): soft, fuller 14ms muted tactile thud.
     */
    private fun synthesizeGboardReturn(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.014).toInt()
        val rng = Random(51907)
        var lp1 = 0.0
        var lp2 = 0.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val attack = (t / 0.0012).coerceAtMost(1.0)
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp1 += 0.15 * (noise - lp1)
            lp2 += 0.20 * (lp1 - lp2)
            val softTap = lp2 * exp(-t * 700.0) * 0.48
            val body = sin(2.0 * PI * (225.0 - 65.0 * (i.toDouble() / samples)) * t) * exp(-t * 270.0) * 0.68
            ((softTap + body) * attack * 10800.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeGboardMicroDetent(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.008).toInt()
        val rng = Random(7741)
        var lp = 0.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp += 0.18 * (noise - lp)
            val tick = (lp * 0.55 + sin(2.0 * PI * 360.0 * t) * 0.45) * exp(-t * 620.0)
            (tick * 7500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    // --- Extra Custom Built-in Synthesized Presets ---

    private fun synthesizePresetPcm(preset: SoundPreset): ShortArray {
        return when (preset) {
            SoundPreset.PRISM_GLASS -> synthesizePrismGlass()
            SoundPreset.SOFT_THOCK -> synthesizeSoftThock()
            SoundPreset.CRISP_CLICK -> synthesizeCrispClick()
            SoundPreset.SPACE_WOOD -> synthesizeSpaceWood()
            SoundPreset.ERASE_WHOOSH -> synthesizeEraseTick()
            SoundPreset.ACTION_CHIME -> synthesizeActionChime()
            SoundPreset.GBOARD -> synthesizeGboardStandard()
            SoundPreset.SYSTEM_GBOARD, SoundPreset.SILENT -> ShortArray(0)
        }
    }

    private fun synthesizePrismGlass(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.036).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 145.0)
            val click = exp(-t * 620.0) * sin(2.0 * PI * 2900.0 * t) * 0.45
            val body = sin(2.0 * PI * (1180.0 - 420.0 * t * 18.0) * t) * 0.65
            val shimmer = sin(2.0 * PI * 2360.0 * t) * 0.25
            ((click + body + shimmer) * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeSoftThock(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.048).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 95.0)
            val low = sin(2.0 * PI * 240.0 * t) * 0.72
            val mid = sin(2.0 * PI * 520.0 * t) * exp(-t * 170.0) * 0.45
            val tap = sin(2.0 * PI * 1480.0 * t) * exp(-t * 480.0) * 0.22
            ((low + mid + tap) * env * 26000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeCrispClick(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.032).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 175.0)
            val snap = sin(2.0 * PI * 3200.0 * t) * exp(-t * 440.0) * 0.55
            val tone = sin(2.0 * PI * 860.0 * t) * 0.55
            ((snap + tone) * env * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeSpaceWood(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.062).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 72.0)
            val thud = sin(2.0 * PI * 165.0 * t) * 0.80
            val cavity = sin(2.0 * PI * 340.0 * t) * exp(-t * 130.0) * 0.48
            val attack = sin(2.0 * PI * 980.0 * t) * exp(-t * 410.0) * 0.25
            ((thud + cavity + attack) * env * 27000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeEraseTick(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.038).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 130.0)
            val freq = 940.0 - 520.0 * (i.toDouble() / samples)
            val wave = sin(2.0 * PI * freq * t) * 0.72 + sin(2.0 * PI * 420.0 * t) * 0.30
            (wave * env * 23000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeEraseSweep(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.055).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val p = i.toDouble() / samples
            val env = sin(PI * p) * exp(-t * 50.0)
            val freq = 760.0 - 440.0 * p
            val wave = sin(2.0 * PI * freq * t) * 0.80 + sin(2.0 * PI * (freq * 1.5) * t) * 0.25
            (wave * env * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeSwipeGlideFinish(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.048).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val p = i.toDouble() / samples
            val env = sin(PI * p) * exp(-t * 65.0)
            val freq = 640.0 + 520.0 * p
            val wave = sin(2.0 * PI * freq * t) * 0.62 + sin(2.0 * PI * (freq * 1.5) * t) * 0.25
            (wave * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthesizeActionChime(): ShortArray {
        val sr = 44100
        val samples = (sr * 0.058).toInt()
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * 82.0)
            val f1 = sin(2.0 * PI * 1320.0 * t) * 0.52
            val f2 = sin(2.0 * PI * 1980.0 * t) * exp(-t * 110.0) * 0.38
            ((f1 + f2) * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray) {
        val sampleRate = 44100
        val dataSize = pcm.size * 2
        val baos = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16)
        header.putShort(1)
        header.putShort(1)
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2)
        header.putShort(2)
        header.putShort(16)
        header.put("data".toByteArray())
        header.putInt(dataSize)
        baos.write(header.array())

        val dataBuf = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) {
            dataBuf.putShort(sample)
        }
        baos.write(dataBuf.array())
        FileOutputStream(file).use { it.write(baos.toByteArray()) }
    }
}

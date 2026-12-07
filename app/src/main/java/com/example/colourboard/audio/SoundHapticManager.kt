package com.example.colourboard.audio

import android.content.Context
import android.media.AudioAttributes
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

/**
 * Manages built-in synthesized PCM key sounds, internal-storage-copied custom audio files
 * (WAV/MP3/OGG), MediaPlayer fallback for large audio clips, and per-category haptic patterns.
 */
class SoundHapticManager(
    context: Context,
    private val prefs: ColourBoardPrefs
) {
    private val appContext = context.applicationContext
    private val soundPool: SoundPool
    private val builtinSoundIds = mutableMapOf<SoundPreset, Int>()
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
        SoundPreset.entries.forEach { preset ->
            if (preset == SoundPreset.SILENT) return@forEach
            val wavFile = File(dir, "${preset.id}_v1.wav")
            if (!wavFile.exists() || wavFile.length() < 64L) {
                val pcm = synthesizePresetPcm(preset)
                writeWavFile(wavFile, pcm)
            }
            builtinSoundIds[preset] = soundPool.load(wavFile.absolutePath, 1)
        }

        val slideFile = File(dir, "slide_detent_v1.wav")
        if (!slideFile.exists()) {
            writeWavFile(slideFile, synthesizeMicroTick(freqHz = 1850.0, durationMs = 14, decay = 210.0))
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
     * on external storage is moved or deleted. Automatically cleans up replaced files and previews.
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

            // Clean up older custom copies for this category before storing the new internal copy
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

    fun playKeyFeedback(category: KeyCategory) {
        val settings = prefs.readSnapshot()
        val config = settings.categoryConfigs[category] ?: return

        if (settings.masterSoundEnabled) {
            val vol = settings.soundVolume.coerceIn(0f, 1f)
            val customPath = config.customSoundPath
            if (!customPath.isNullOrBlank() && File(customPath).exists()) {
                val id = customSoundIds.getOrPut(customPath) { soundPool.load(customPath, 1) }
                when {
                    id != 0 && loadedSoundIds.contains(id) -> soundPool.play(id, vol, vol, 1, 0, 1.0f)
                    id != 0 && failedSoundIds.contains(id) -> playViaFallbackMediaPlayer(customPath, vol)
                    id != 0 -> pendingAutoPlayIds.add(id)
                }
            } else if (config.soundPreset != SoundPreset.SILENT) {
                val id = builtinSoundIds[config.soundPreset] ?: 0
                if (id != 0) {
                    val rate = when (category) {
                        KeyCategory.SMALL_KEYS -> 0.97f + (System.nanoTime() % 6) * 0.01f
                        else -> 1.0f
                    }
                    soundPool.play(id, vol, vol, 1, 0, rate)
                }
            }
        }

        if (settings.masterHapticsEnabled) {
            val combined = (settings.masterHapticStrength * config.hapticStrength).coerceIn(0f, 1f)
            triggerHaptic(config.hapticPattern, combined)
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
        if (preset != SoundPreset.SILENT) {
            val id = builtinSoundIds[preset] ?: 0
            val vol = settings.soundVolume.coerceIn(0.2f, 1f)
            if (id != 0) soundPool.play(id, vol, vol, 1, 0, 1.0f)
        }
        triggerHaptic(hapticPattern, (settings.masterHapticStrength * strength).coerceIn(0.1f, 1f))
    }

    fun playSpacebarSlideTick() {
        val settings = prefs.readSnapshot()
        if (settings.masterSoundEnabled && slideTickSoundId != 0) {
            val vol = (settings.soundVolume * 0.45f).coerceIn(0f, 1f)
            soundPool.play(slideTickSoundId, vol, vol, 1, 0, 1.05f)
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
            val vol = (settings.soundVolume * 0.55f).coerceIn(0f, 1f)
            soundPool.play(slideTickSoundId, vol, vol, 1, 0, 0.88f)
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
            val vol = (settings.soundVolume * 0.85f).coerceIn(0f, 1f)
            soundPool.play(eraseSweepSoundId, vol, vol, 1, 0, 1.0f)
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
            val vol = (settings.soundVolume * 0.72f).coerceIn(0f, 1f)
            soundPool.play(swipeFinishSoundId, vol, vol, 1, 0, 1.0f)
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
                    VibrationEffect.createOneShot(12L, (amplitude * 0.72f).roundToInt().coerceIn(1, 255))
                HapticPattern.MEDIUM_THUMP ->
                    VibrationEffect.createOneShot(22L, amplitude)
                HapticPattern.SOFT_DEEP ->
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 28),
                        intArrayOf(0, (amplitude * 0.85f).roundToInt().coerceIn(1, 255)),
                        -1
                    )
                HapticPattern.DOUBLE_TICK ->
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 10, 18, 12),
                        intArrayOf(0, (amplitude * 0.7f).roundToInt().coerceIn(1, 255), 0, amplitude),
                        -1
                    )
                HapticPattern.SHARP_SNAP ->
                    VibrationEffect.createOneShot(15L, (amplitude * 0.98f).roundToInt().coerceIn(1, 255))
            }
            vib.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(14L)
        }
    }

    fun release() {
        runCatching { fallbackPlayer?.release() }
        fallbackPlayer = null
        soundPool.release()
    }

    // --- Procedural PCM Sound Synthesizer (16-bit mono 44.1kHz WAV) ---

    private fun synthesizePresetPcm(preset: SoundPreset): ShortArray {
        return when (preset) {
            SoundPreset.PRISM_GLASS -> synthesizePrismGlass()
            SoundPreset.SOFT_THOCK -> synthesizeSoftThock()
            SoundPreset.CRISP_CLICK -> synthesizeCrispClick()
            SoundPreset.SPACE_WOOD -> synthesizeSpaceWood()
            SoundPreset.ERASE_WHOOSH -> synthesizeEraseTick()
            SoundPreset.ACTION_CHIME -> synthesizeActionChime()
            SoundPreset.SILENT -> ShortArray(0)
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

    private fun synthesizeMicroTick(freqHz: Double, durationMs: Int, decay: Double): ShortArray {
        val sr = 44100
        val samples = (sr * durationMs) / 1000
        return ShortArray(samples) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * decay)
            (sin(2.0 * PI * freqHz * t) * env * 18000.0).toInt().coerceIn(-32767, 32767).toShort()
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

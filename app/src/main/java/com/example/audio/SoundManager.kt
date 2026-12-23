package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ultra-low-latency, zero-stutter procedural game audio engine backed by [SoundPool].
 * - Tracks true async decode readiness via [SoundPool.setOnLoadCompleteListener] so no sound drops.
 * - Reuses cached WAV assets across launches so cold startup is nearly instantaneous.
 * - Dispatches play & vibration IPC calls off the UI thread so animations never hitch.
 * - Applies smooth micro-fades to eliminate clicks/crackles at sample boundaries.
 */
class SoundManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val playExecutor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = false
    @Volatile var vibrationEnabled: Boolean = true

    private var musicJob: Job? = null
    private var appInForeground: Boolean = true

    @Volatile private var soundPool: SoundPool? = null
    private val loadedIds = ConcurrentHashMap.newKeySet<Int>()

    @Volatile private var sfxClick = 0
    @Volatile private var sfxDiceRoll = 0
    @Volatile private var sfxTokenHopLow = 0
    @Volatile private var sfxTokenHopMid = 0
    @Volatile private var sfxTokenHopHigh = 0
    @Volatile private var sfxSixBonus = 0
    @Volatile private var sfxSafeStar = 0
    @Volatile private var sfxCapture = 0
    @Volatile private var sfxTokenHome = 0
    @Volatile private var sfxVictory = 0
    @Volatile private var sfxCoinReward = 0

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        scope.launch {
            initSoundPool()
        }
    }

    private fun initSoundPool() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(attrs)
                .build()

            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    loadedIds.add(sampleId)
                }
            }

            val cacheDir = File(context.cacheDir, "ludo_sfx_v3").apply { mkdirs() }

            fun loadWav(name: String, generator: () -> ShortArray): Int {
                val wavFile = File(cacheDir, "$name.wav")
                if (!wavFile.exists() || wavFile.length() <= 44L) {
                    writeWavFile(wavFile, generator(), sampleRate)
                }
                return pool.load(wavFile.absolutePath, 1)
            }

            // Load highest-frequency gameplay SFX first so dice & hop are ready immediately!
            sfxDiceRoll = loadWav("dice_roll") { synthDiceRattle() }
            sfxTokenHopLow = loadWav("hop_low") { synthWoodenPop(0.96) }
            sfxTokenHopMid = loadWav("hop_mid") { synthWoodenPop(1.02) }
            sfxTokenHopHigh = loadWav("hop_high") { synthWoodenPop(1.08) }
            sfxClick = loadWav("click") { synthUiClick() }
            sfxSixBonus = loadWav("six_bonus") { synthSixChime() }
            sfxSafeStar = loadWav("safe_star") { synthSafeStarPing() }
            sfxCapture = loadWav("capture") { synthCaptureEffect() }
            sfxTokenHome = loadWav("token_home") { synthHomeArpeggio() }
            sfxVictory = loadWav("victory") { synthVictoryFanfare() }
            sfxCoinReward = loadWav("coin_reward") { synthCoinSparkle() }

            soundPool = pool
        } catch (_: Exception) {
            // Safe ignore in headless JVM / Robolectric environments
        }
    }

    private fun playId(soundId: Int, volume: Float = 1f, rate: Float = 1f) {
        if (!sfxEnabled || soundId == 0) return
        val pool = soundPool ?: return
        if (soundId !in loadedIds) return
        try {
            playExecutor.execute {
                try {
                    pool.play(soundId, volume, volume, 1, 0, rate)
                } catch (_: Exception) {
                    // Safe ignore if released mid-flight
                }
            }
        } catch (_: Exception) {
            // Safe ignore if executor shut down
        }
    }

    fun updateSettings(sfx: Boolean, music: Boolean, vibration: Boolean) {
        sfxEnabled = sfx
        vibrationEnabled = vibration
        musicEnabled = music
        syncMusicPlayback()
    }

    fun setForeground(foreground: Boolean) {
        appInForeground = foreground
        syncMusicPlayback()
    }

    private fun syncMusicPlayback() {
        if (musicEnabled && appInForeground) {
            if (musicJob?.isActive != true) {
                startBackgroundMusic()
            }
        } else {
            musicJob?.cancel()
            musicJob = null
        }
    }

    private fun startBackgroundMusic() {
        val melodyHz = doubleArrayOf(
            261.63, 329.63, 392.00, 523.25,
            392.00, 329.63, 293.66, 392.00,
            440.00, 523.25, 392.00, 329.63,
            293.66, 329.63, 261.63, 0.0
        )
        musicJob = scope.launch {
            var idx = 0
            while (isActive && musicEnabled && appInForeground) {
                val freq = melodyHz[idx % melodyHz.size]
                if (freq > 0.0) {
                    playMusicTrack(synthBellNote(freq, durationMs = 420, volume = 0.055f))
                }
                idx++
                delay(520)
            }
        }
    }

    fun playClick() {
        playId(sfxClick, volume = 0.65f)
        vibrateAsync(10)
    }

    fun playDiceRoll() {
        playId(sfxDiceRoll, volume = 0.96f, rate = 0.97f + Random.nextFloat() * 0.06f)
        vibrateAsync(22)
    }

    fun playTokenHop(stepNumber: Int = 0) {
        val id = when (stepNumber % 3) {
            0 -> sfxTokenHopLow
            1 -> sfxTokenHopMid
            else -> sfxTokenHopHigh
        }
        val pitchRate = 0.98f + (stepNumber.coerceIn(0, 6) * 0.015f)
        playId(id, volume = 0.88f, rate = pitchRate)
        vibrateAsync(9)
    }

    fun playSixBonus() {
        playId(sfxSixBonus, volume = 0.80f)
        vibrateAsync(28)
    }

    fun playSafeStar() {
        playId(sfxSafeStar, volume = 0.62f)
    }

    fun playCapture() {
        playId(sfxCapture, volume = 0.96f)
        vibrateAsync(55)
    }

    fun playTokenHome() {
        playId(sfxTokenHome, volume = 0.92f)
        vibrateAsync(45)
    }

    fun playVictory() {
        playId(sfxVictory, volume = 1.0f)
        vibrateAsync(100)
    }

    fun playCoinReward() {
        playId(sfxCoinReward, volume = 0.85f)
        vibrateAsync(25)
    }

    /** Runs vibrator IPC strictly off the main UI thread so frame rendering stays silky smooth. */
    private fun vibrateAsync(ms: Long) {
        if (!vibrationEnabled) return
        try {
            playExecutor.execute {
                try {
                    val vib = vibrator ?: return@execute
                    if (!vib.hasVibrator()) return@execute
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(ms)
                    }
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
    }

    // -----------------------------------------------------------------------------------------
    // Procedural PCM Waveform Synthesizers (with clean edge micro-fades to eliminate crackle)
    // -----------------------------------------------------------------------------------------

    private fun synthUiClick(): ShortArray {
        val count = (sampleRate * 0.042).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 95.0)
            val body = sin(2.0 * PI * (920.0 - 380.0 * t * 18.0) * t)
            out[i] = (body * env * 0.55).toFloat()
        }
        return toPcm16(out, normalizePeak = 0.78f)
    }

    private fun synthDiceRattle(): ShortArray {
        val totalMs = 310
        val count = (sampleRate * totalMs) / 1000
        val out = FloatArray(count)
        val rng = Random(42)

        val strikeTimesMs = listOf(8, 34, 62, 92, 125, 160, 198, 238, 276)
        val strikeAmps = listOf(0.85, 0.72, 0.92, 0.76, 0.96, 0.80, 0.70, 0.62, 0.88)

        strikeTimesMs.forEachIndexed { idx, ms ->
            val startIdx = (ms * sampleRate) / 1000
            val clackLen = (sampleRate * 0.026).toInt()
            val woodFreq1 = 1550.0 + (idx % 4) * 260.0 + rng.nextDouble(-90.0, 90.0)
            val woodFreq2 = 2480.0 + ((idx + 1) % 3) * 320.0 + rng.nextDouble(-120.0, 120.0)
            val bodyFreq = 460.0 + (idx % 3) * 85.0
            val amp = strikeAmps[idx]

            var prevNoise = 0.0
            for (k in 0 until clackLen) {
                val pos = startIdx + k
                if (pos >= count) break
                val t = k.toDouble() / sampleRate
                val fastDecay = exp(-t * 240.0)
                val bodyDecay = exp(-t * 140.0)

                val rawNoise = rng.nextDouble(-1.0, 1.0)
                val hpNoise = rawNoise - prevNoise * 0.65
                prevNoise = rawNoise

                val click = (
                    0.42 * hpNoise * exp(-t * 420.0) +
                        0.32 * sin(2.0 * PI * woodFreq1 * t) * fastDecay +
                        0.26 * sin(2.0 * PI * woodFreq2 * t) * fastDecay +
                        0.22 * sin(2.0 * PI * bodyFreq * t) * bodyDecay
                    )
                out[pos] += (click * amp * 0.72).toFloat()
            }
        }
        return toPcm16(out, normalizePeak = 0.90f)
    }

    private fun synthWoodenPop(pitchScale: Double = 1.0): ShortArray {
        val count = (sampleRate * 0.092).toInt()
        val out = FloatArray(count)
        var phaseBody = 0.0
        var phaseTap = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val norm = i.toDouble() / count

            val fBody = (470.0 + 520.0 * norm * norm) * pitchScale
            phaseBody += 2.0 * PI * fBody / sampleRate
            val attack = (i / 36.0).coerceAtMost(1.0)
            val envBody = attack * exp(-t * 34.0)

            val fTap = (1620.0 - 540.0 * norm) * pitchScale
            phaseTap += 2.0 * PI * fTap / sampleRate
            val envTap = attack * exp(-t * 78.0)

            out[i] = (0.62 * sin(phaseBody) * envBody + 0.38 * sin(phaseTap) * envTap).toFloat()
        }
        return toPcm16(out, normalizePeak = 0.86f)
    }

    private fun synthSixChime(): ShortArray {
        val count = (sampleRate * 0.24).toInt()
        val out = FloatArray(count)
        addBellNote(out, startMs = 0, freq = 880.0, durationMs = 150, volume = 0.42)
        addBellNote(out, startMs = 68, freq = 1318.51, durationMs = 170, volume = 0.46)
        return toPcm16(out, normalizePeak = 0.82f)
    }

    private fun synthSafeStarPing(): ShortArray {
        val count = (sampleRate * 0.20).toInt()
        val out = FloatArray(count)
        addBellNote(out, startMs = 0, freq = 1396.91, durationMs = 190, volume = 0.35)
        addBellNote(out, startMs = 20, freq = 2093.0, durationMs = 160, volume = 0.18)
        return toPcm16(out, normalizePeak = 0.65f)
    }

    private fun synthCaptureEffect(): ShortArray {
        val count = (sampleRate * 0.38).toInt()
        val out = FloatArray(count)
        val rng = Random(99)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val norm = i.toDouble() / count
            if (t < 0.09) {
                val f = 780.0 - 460.0 * (t / 0.09)
                phase += 2.0 * PI * f / sampleRate
                val env = exp(-t * 28.0)
                val pop = rng.nextDouble(-0.4, 0.4) * exp(-t * 95.0)
                out[i] = ((sin(phase) * 0.78 + pop) * env).toFloat()
            } else {
                val ts = t - 0.09
                val f = (1280.0 * exp(-ts * 4.8)).coerceAtLeast(220.0)
                phase += 2.0 * PI * f / sampleRate
                val env = ((1.0 - norm) * 1.3).coerceIn(0.0, 1.0) * (1.0 - exp(-ts * 60.0))
                out[i] = (sin(phase) * env * 0.68).toFloat()
            }
        }
        addBellNote(out, startMs = 110, freq = 783.99, durationMs = 140, volume = 0.34)
        addBellNote(out, startMs = 185, freq = 1046.50, durationMs = 180, volume = 0.38)
        return toPcm16(out, normalizePeak = 0.90f)
    }

    private fun synthHomeArpeggio(): ShortArray {
        val count = (sampleRate * 0.72).toInt()
        val out = FloatArray(count)
        val notes = listOf(1046.50, 1318.51, 1567.98, 2093.00)
        notes.forEachIndexed { idx, freq ->
            addBellNote(out, startMs = idx * 68, freq = freq, durationMs = 340, volume = 0.36)
        }
        return toPcm16(out, normalizePeak = 0.88f)
    }

    private fun synthVictoryFanfare(): ShortArray {
        val count = (sampleRate * 1.28).toInt()
        val out = FloatArray(count)
        val fanfare = listOf(
            Triple(0, 1046.50, 260),
            Triple(85, 1318.51, 260),
            Triple(170, 1567.98, 300),
            Triple(260, 1760.00, 280),
            Triple(350, 2093.00, 620),
            Triple(430, 1318.51, 560),
            Triple(430, 1567.98, 560),
            Triple(520, 2637.02, 720),
            Triple(640, 2093.00, 600)
        )
        fanfare.forEach { (startMs, freq, durMs) ->
            addBellNote(out, startMs = startMs, freq = freq, durationMs = durMs, volume = 0.25)
        }
        return toPcm16(out, normalizePeak = 0.92f)
    }

    private fun synthCoinSparkle(): ShortArray {
        val count = (sampleRate * 0.35).toInt()
        val out = FloatArray(count)
        addBellNote(out, startMs = 0, freq = 1174.66, durationMs = 150, volume = 0.40)
        addBellNote(out, startMs = 70, freq = 1760.00, durationMs = 260, volume = 0.44)
        return toPcm16(out, normalizePeak = 0.85f)
    }

    private fun addBellNote(
        buffer: FloatArray,
        startMs: Int,
        freq: Double,
        durationMs: Int,
        volume: Double
    ) {
        val startIdx = (startMs * sampleRate) / 1000
        val len = (durationMs * sampleRate) / 1000
        for (k in 0 until len) {
            val pos = startIdx + k
            if (pos >= buffer.size) break
            val t = k.toDouble() / sampleRate
            val attack = (k / 55.0).coerceAtMost(1.0)
            val env = attack * exp(-t * 7.2)
            val wave = 0.68 * sin(2.0 * PI * freq * t) +
                0.22 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 9.0) +
                0.10 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 14.0)
            buffer[pos] += (wave * env * volume).toFloat()
        }
    }

    private fun synthBellNote(freq: Double, durationMs: Int, volume: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = FloatArray(count)
        addBellNote(out, startMs = 0, freq = freq, durationMs = durationMs, volume = volume.toDouble())
        return toPcm16(out)
    }

    private fun toPcm16(samples: FloatArray, normalizePeak: Float = 0f): ShortArray {
        val len = samples.size
        var scale = 1f
        if (normalizePeak > 0f) {
            var maxAbs = 0f
            for (s in samples) {
                val a = abs(s)
                if (a > maxAbs) maxAbs = a
            }
            if (maxAbs > 0.001f) {
                scale = normalizePeak / maxAbs
            }
        }
        val fadeSamples = minOf(66, len / 6) // ~3ms edge anti-click micro-fade
        return ShortArray(len) { i ->
            val fade = when {
                i < fadeSamples -> i.toFloat() / fadeSamples
                i > len - fadeSamples -> (len - i).toFloat() / fadeSamples
                else -> 1f
            }
            val v = (samples[i] * scale * fade).coerceIn(-1f, 1f)
            (v * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataBytes = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataBytes)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataBytes)
        }.array()

        val pcmBytes = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        pcm.forEach { pcmBytes.putShort(it) }

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmBytes.array())
        }
    }

    private fun playMusicTrack(samples: ShortArray) {
        try {
            val bufferBytes = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 40L)
            track.stop()
            track.release()
        } catch (_: Exception) {
        }
    }

    fun release() {
        musicJob?.cancel()
        try {
            soundPool?.release()
        } catch (_: Exception) {
        }
        soundPool = null
        loadedIds.clear()
        playExecutor.shutdownNow()
        scope.cancel()
    }
}

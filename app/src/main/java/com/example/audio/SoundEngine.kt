package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopMusic()
        }

    fun playJump(isDouble: Boolean = false) {
        if (!soundEnabled) return
        val start = if (isDouble) 420f else 280f
        val end = if (isDouble) 860f else 620f
        playSweep(start, end, 110, 0.22f, wave = WaveType.TRIANGLE)
    }

    fun playDash() {
        if (!soundEnabled) return
        playSweep(640f, 180f, 120, 0.16f, wave = WaveType.SAW)
    }

    fun playCoin(combo: Int = 1) {
        if (!soundEnabled) return
        val pitchBoost = (combo.coerceAtMost(8) - 1) * 45f
        scope.launch {
            playToneBlocking(880f + pitchBoost, 65, 0.18f, WaveType.SINE)
            playToneBlocking(1318f + pitchBoost, 95, 0.16f, WaveType.SINE)
        }
    }

    fun playStar() {
        if (!soundEnabled) return
        scope.launch {
            val notes = listOf(587.3f, 784f, 987.8f, 1174.7f, 1568f)
            for (n in notes) {
                playToneBlocking(n, 70, 0.20f, WaveType.TRIANGLE)
            }
        }
    }

    fun playStomp() {
        if (!soundEnabled) return
        playSweep(240f, 75f, 120, 0.26f, wave = WaveType.SQUARE)
    }

    fun playPowerUp() {
        if (!soundEnabled) return
        scope.launch {
            val notes = listOf(392f, 523.3f, 659.3f, 784f, 1046.5f)
            for (n in notes) {
                playToneBlocking(n, 65, 0.20f, WaveType.TRIANGLE)
            }
        }
    }

    fun playFireball() {
        if (!soundEnabled) return
        playSweep(520f, 190f, 95, 0.18f, wave = WaveType.SAW)
    }

    fun playSpring() {
        if (!soundEnabled) return
        playSweep(210f, 920f, 190, 0.22f, wave = WaveType.SINE)
    }

    fun playCheckpoint() {
        if (!soundEnabled) return
        scope.launch {
            playToneBlocking(523.3f, 90, 0.20f, WaveType.TRIANGLE)
            playToneBlocking(659.3f, 90, 0.20f, WaveType.TRIANGLE)
            playToneBlocking(784f, 180, 0.22f, WaveType.SINE)
        }
    }

    fun playRespawn() {
        if (!soundEnabled) return
        scope.launch {
            playSweepBlocking(340f, 160f, 130, 0.20f, WaveType.TRIANGLE)
            playSweepBlocking(260f, 520f, 130, 0.16f, WaveType.SINE)
        }
    }

    fun playBossHit() {
        if (!soundEnabled) return
        scope.launch {
            playSweepBlocking(180f, 58f, 160, 0.30f, WaveType.SQUARE)
            playToneBlocking(440f, 60, 0.14f, WaveType.SAW)
        }
    }

    fun playBossRoar() {
        if (!soundEnabled) return
        playSweep(190f, 68f, 340, 0.26f, wave = WaveType.SAW)
    }

    fun playBlockBump() {
        if (!soundEnabled) return
        playSweep(170f, 95f, 80, 0.20f, wave = WaveType.SQUARE)
    }

    fun playVictory(isBoss: Boolean) {
        if (!soundEnabled) return
        scope.launch {
            val fanfare = if (isBoss) {
                listOf(523.3f, 659.3f, 784f, 1046.5f, 987.8f, 1046.5f, 1318.5f, 1568f)
            } else {
                listOf(523.3f, 659.3f, 784f, 1046.5f, 1318.5f)
            }
            for ((idx, note) in fanfare.withIndex()) {
                playToneBlocking(note, if (idx == fanfare.lastIndex) 260 else 95, 0.22f, WaveType.TRIANGLE)
            }
        }
    }

    fun startMusic(worldIndex: Int = 1, isBoss: Boolean = false, levelNumber: Int = 1) {
        if (!musicEnabled) return
        stopMusic()

        // Nine original chiptune themes, one for each regular stage slot.
        // Each world transposes the theme slightly; boss stages get their own darker motif.
        val stageThemes = listOf(
            listOf(392f, 523.3f, 659.3f, 784f, 659.3f, 523.3f, 440f, 523.3f, 587.3f, 659.3f, 784f, 880f, 784f, 659.3f, 523.3f, 0f),
            listOf(330f, 392f, 494f, 587.3f, 494f, 392f, 330f, 294f, 392f, 494f, 587.3f, 659.3f, 587.3f, 494f, 392f, 0f),
            listOf(440f, 554.4f, 659.3f, 880f, 784f, 659.3f, 554.4f, 440f, 494f, 659.3f, 784f, 988f, 880f, 784f, 659.3f, 0f),
            listOf(392f, 493.9f, 587.3f, 698.5f, 587.3f, 493.9f, 392f, 349.2f, 440f, 587.3f, 698.5f, 784f, 698.5f, 587.3f, 493.9f, 0f),
            listOf(523.3f, 659.3f, 784f, 1046.5f, 784f, 659.3f, 587.3f, 523.3f, 659.3f, 784f, 880f, 1046.5f, 880f, 784f, 659.3f, 0f),
            listOf(349.2f, 440f, 523.3f, 698.5f, 659.3f, 523.3f, 440f, 349.2f, 392f, 523.3f, 659.3f, 784f, 659.3f, 523.3f, 440f, 0f),
            listOf(392f, 466.2f, 587.3f, 698.5f, 587.3f, 466.2f, 392f, 311.1f, 349.2f, 466.2f, 587.3f, 698.5f, 659.3f, 587.3f, 466.2f, 0f),
            listOf(440f, 523.3f, 659.3f, 784f, 880f, 784f, 659.3f, 523.3f, 494f, 587.3f, 698.5f, 880f, 784f, 698.5f, 587.3f, 0f),
            listOf(293.7f, 392f, 493.9f, 587.3f, 698.5f, 587.3f, 493.9f, 392f, 349.2f, 440f, 523.3f, 659.3f, 587.3f, 523.3f, 440f, 0f)
        )
        val melody = if (isBoss) {
            listOf(196f, 233.1f, 261.6f, 233.1f, 196f, 174.6f, 196f, 293.7f, 261.6f, 233.1f, 220f, 196f)
        } else {
            val stage = ((levelNumber - 1) % 10).coerceIn(0, 8)
            val worldShift = when ((worldIndex - 1) % 5) {
                0 -> 1.0f
                1 -> 1.059f
                2 -> 0.944f
                3 -> 1.122f
                else -> 0.891f
            }
            stageThemes[stage].map { it * worldShift }
        }
        val stepMs = if (isBoss) 185L else 205L
        musicJob = scope.launch {
            var idx = 0
            while (isActive && musicEnabled) {
                val freq = melody[idx % melody.size]
                if (freq > 1f) {
                    playToneBlocking(freq, (stepMs * 0.72f).toInt(), if (isBoss) 0.065f else 0.060f, WaveType.TRIANGLE)
                }
                delay(if (freq > 1f) (stepMs * 0.28f).toLong() else stepMs)
                idx++
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }

    private enum class WaveType { SINE, TRIANGLE, SQUARE, SAW }

    private fun playSweep(startHz: Float, endHz: Float, durationMs: Int, volume: Float, wave: WaveType) {
        scope.launch {
            playSweepBlocking(startHz, endHz, durationMs, volume, wave)
        }
    }

    private fun playToneBlocking(freqHz: Float, durationMs: Int, volume: Float, wave: WaveType) {
        playSweepBlocking(freqHz, freqHz, durationMs, volume, wave)
    }

    private fun playSweepBlocking(startHz: Float, endHz: Float, durationMs: Int, volume: Float, wave: WaveType) {
        val sampleCount = (sampleRate * (durationMs / 1000f)).toInt().coerceAtLeast(128)
        val pcm = ShortArray(sampleCount)
        var phase = 0.0
        for (i in 0 until sampleCount) {
            val t = i.toFloat() / sampleCount
            val hz = startHz + (endHz - startHz) * t
            phase += (2.0 * PI * hz) / sampleRate
            val normalized = when (wave) {
                WaveType.SINE -> sin(phase)
                WaveType.TRIANGLE -> {
                    val p = (phase / (2.0 * PI)) % 1.0
                    4.0 * kotlin.math.abs(p - 0.5) - 1.0
                }
                WaveType.SQUARE -> if (sin(phase) >= 0.0) 0.7 else -0.7
                WaveType.SAW -> {
                    val p = (phase / (2.0 * PI)) % 1.0
                    (2.0 * p - 1.0) * 0.75
                }
            }
            val attack = (i / 60f).coerceAtMost(1f)
            val decay = exp(-3.4f * t)
            val sample = (normalized * attack * decay * volume * Short.MAX_VALUE).toInt()
            pcm[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleCount * 2)
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 18L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Audio device unavailable on headless unit tests or busy container — fail silently
        }
    }
}

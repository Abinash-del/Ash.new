package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false

    fun playThrow() = playSequence(listOf(320.0 to 50, 520.0 to 55, 760.0 to 65), 0.22f)

    fun playBounce() = playSequence(listOf(180.0 to 45, 110.0 to 70), 0.28f)

    fun playShake() = playSequence(listOf(420.0 to 35, 340.0 to 45), 0.16f)

    fun playEscape() = playSequence(listOf(460.0 to 70, 340.0 to 80, 220.0 to 120), 0.24f)

    fun playCatchFanfare() = playSequence(
        listOf(523.25 to 90, 659.25 to 90, 783.99 to 110, 1046.50 to 260),
        0.30f
    )

    fun playShinySparkle() = playSequence(
        listOf(880.0 to 65, 1174.66 to 65, 1396.91 to 65, 1760.0 to 75, 2093.0 to 180),
        0.26f,
        waveform = Waveform.SINE
    )

    fun playAttackHit(superEffective: Boolean = false) {
        if (superEffective) {
            playSequence(listOf(640.0 to 45, 960.0 to 55, 420.0 to 70), 0.28f, Waveform.SQUARE)
        } else {
            playSequence(listOf(280.0 to 45, 170.0 to 55), 0.22f, Waveform.SQUARE)
        }
    }

    fun playSpecialZap() = playSequence(
        listOf(720.0 to 45, 1080.0 to 45, 860.0 to 55, 1320.0 to 80),
        0.22f,
        Waveform.SAW
    )

    fun playLevelUp() = playSequence(
        listOf(440.0 to 80, 554.37 to 80, 659.25 to 80, 880.0 to 120, 1108.73 to 240),
        0.28f
    )

    fun playMegaEvolution() = playSequence(
        listOf(
            261.63 to 90, 329.63 to 90, 392.0 to 90, 523.25 to 110,
            659.25 to 110, 783.99 to 130, 1046.5 to 150, 1567.98 to 320
        ),
        0.30f,
        Waveform.SAW
    )

    fun playMegaIslandFanfare() = playSequence(
        listOf(
            392.0 to 120, 493.88 to 120, 587.33 to 120,
            783.99 to 160, 987.77 to 180, 1174.66 to 340
        ),
        0.30f
    )

    fun playStep() = playSequence(listOf(140.0 to 25), 0.08f, Waveform.SINE)

    fun playSelect() = playSequence(listOf(587.33 to 45, 880.0 to 55), 0.14f)

    fun playVictory() = playSequence(
        listOf(523.25 to 100, 659.25 to 100, 783.99 to 100, 659.25 to 70, 1046.5 to 300),
        0.28f
    )

    fun playDefeat() = playSequence(
        listOf(392.0 to 140, 349.23 to 140, 311.13 to 140, 261.63 to 280),
        0.22f
    )

    private enum class Waveform { SINE, SQUARE, SAW }

    private fun playSequence(
        notes: List<Pair<Double, Int>>,
        amplitude: Float,
        waveform: Waveform = Waveform.SINE
    ) {
        if (isMuted) return
        scope.launch {
            try {
                val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
                if (totalSamples <= 0) return@launch
                val pcm = ShortArray(totalSamples)
                var offset = 0
                for ((freq, durationMs) in notes) {
                    val count = (sampleRate * durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val phase = 2.0 * PI * freq * t
                        val raw = when (waveform) {
                            Waveform.SINE -> sin(phase)
                            Waveform.SQUARE -> if (sin(phase) >= 0) 0.7 else -0.7
                            Waveform.SAW -> ((freq * t) % 1.0) * 1.4 - 0.7
                        }
                        val env = (1.0 - i.toDouble() / count).coerceAtLeast(0.05) *
                            (1.0 - exp(-i.toDouble() / 60.0))
                        val sample = (raw * env * amplitude * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        if (offset + i < pcm.size) pcm[offset + i] = sample.toShort()
                    }
                    offset += count
                }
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = notes.sumOf { it.second }.toLong() + 80L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Ignore transient audio device errors in headless/emulated environments
            }
        }
    }
}

package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Real-time PCM waveform synthesizer using Android AudioTrack with zero external audio assets.
 * Pre-renders crisp organic waveforms on initialization and plays them off the UI thread.
 */
class SoundSynth {

    private val sampleRate = 44100
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    @Volatile
    var isEnabled: Boolean = true

    private val liftPcm: ShortArray by lazy { synthSine(freqHz = 420.0, durationMs = 60, gain = 0.28) }
    private val dropPcm: ShortArray by lazy { synthSine(freqHz = 580.0, durationMs = 80, gain = 0.34, secondHarmonic = 0.14) }
    private val potBloomPcm: ShortArray by lazy { synthArpeggio(listOf(523.25, 659.25, 783.99), noteMs = 95, gain = 0.32) }
    private val lockBreakPcm: ShortArray by lazy { synthMetallicSlide(startHz = 220.0, endHz = 110.0, durationMs = 210, gain = 0.36) }
    private val invalidPcm: ShortArray by lazy { synthSawtooth(freqHz = 240.0, durationMs = 100, gain = 0.22) }
    private val boosterPcm: ShortArray by lazy { synthTriangle(freqHz = 620.0, durationMs = 120, gain = 0.28) }
    private val revealPcm: ShortArray by lazy { synthArpeggio(listOf(587.33, 880.0), noteMs = 70, gain = 0.25) }
    private val victoryPcm: ShortArray by lazy { synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), noteMs = 110, gain = 0.32) }

    fun playLift() = playAsync(liftPcm)
    fun playDrop() = playAsync(dropPcm)
    fun playPotBloom() = playAsync(potBloomPcm)
    fun playLockBreak() = playAsync(lockBreakPcm)
    fun playInvalid() = playAsync(invalidPcm)
    fun playBooster() = playAsync(boosterPcm)
    fun playReveal() = playAsync(revealPcm)
    fun playVictory() = playAsync(victoryPcm)

    fun release() {
        executor.shutdownNow()
    }

    private fun playAsync(pcm: ShortArray) {
        if (!isEnabled) return
        try {
            executor.execute {
                var track: AudioTrack? = null
                try {
                    val byteCount = pcm.size * 2
                    track = AudioTrack.Builder()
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
                        .setBufferSizeInBytes(byteCount)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val sleepMs = (pcm.size * 1000L) / sampleRate + 25L
                    Thread.sleep(sleepMs)
                } catch (_: Throwable) {
                    // Fail silently if audio device is unavailable (e.g. headless test container)
                } finally {
                    try {
                        track?.stop()
                        track?.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun synthSine(
        freqHz: Double,
        durationMs: Int,
        gain: Double,
        secondHarmonic: Double = 0.0,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / count
            val env = envelope(progress, attack = 0.08, decay = 4.5)
            val sample = sin(2.0 * PI * freqHz * t) + secondHarmonic * sin(2.0 * PI * freqHz * 2.0 * t)
            toPcm16(sample * env * gain / (1.0 + secondHarmonic))
        }
    }

    private fun synthTriangle(freqHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / count
            val env = envelope(progress, attack = 0.05, decay = 5.0)
            val phase = (freqHz * t) % 1.0
            val tri = if (phase < 0.5) (phase * 4.0 - 1.0) else (3.0 - phase * 4.0)
            toPcm16(tri * env * gain)
        }
    }

    private fun synthSawtooth(freqHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / count
            val env = envelope(progress, attack = 0.04, decay = 3.2)
            val phase = (freqHz * t) % 1.0
            val saw = phase * 2.0 - 1.0
            toPcm16(saw * env * gain)
        }
    }

    private fun synthMetallicSlide(
        startHz: Double,
        endHz: Double,
        durationMs: Int,
        gain: Double,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        var phase = 0.0
        return ShortArray(count) { i ->
            val p = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = envelope(p, attack = 0.03, decay = 3.8)
            val metallic = sin(phase) * 0.65 + sin(phase * 2.71) * 0.25 + sin(phase * 4.13) * 0.10
            toPcm16(metallic * env * gain)
        }
    }

    private fun synthArpeggio(freqs: List<Double>, noteMs: Int, gain: Double): ShortArray {
        val noteSamples = (sampleRate * noteMs) / 1000
        val overlapTail = (sampleRate * 110) / 1000
        val total = freqs.size * noteSamples + overlapTail
        val mix = DoubleArray(total)
        freqs.forEachIndexed { idx, freq ->
            val start = idx * noteSamples
            val len = noteSamples + overlapTail
            for (j in 0 until len) {
                val target = start + j
                if (target >= total) break
                val t = j.toDouble() / sampleRate
                val p = j.toDouble() / len
                val env = envelope(p, attack = 0.05, decay = 5.2)
                mix[target] += (sin(2.0 * PI * freq * t) + 0.18 * sin(2.0 * PI * freq * 2.0 * t)) * env * gain
            }
        }
        return ShortArray(total) { i -> toPcm16(mix[i].coerceIn(-1.0, 1.0)) }
    }

    private fun envelope(progress: Double, attack: Double, decay: Double): Double {
        return if (progress < attack) {
            progress / attack
        } else {
            val tail = (progress - attack) / (1.0 - attack).coerceAtLeast(0.001)
            exp(-decay * tail) * (1.0 - tail * 0.2)
        }
    }

    private fun toPcm16(sample: Double): Short {
        return (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
    }
}

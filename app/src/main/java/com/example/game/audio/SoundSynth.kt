package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Real-time PCM waveform synthesizer using Android AudioTrack with zero external audio assets.
 * Features:
 * - Soft wooden/harp pluck on flower pickup
 * - Pitch-ascending marimba/chime notes when linking matching flowers (scales with chain/combo)
 * - Gentle muted wooden thud on invalid drop
 * - Escalating Full Bloom chime arpeggio
 * - Crystalline golden bell shimmer for mosaic tile unlock
 * - Triumphant major-9th chord fanfare on Victory ("IMPRESSIVE!")
 */
class SoundSynth {

    private val sampleRate = 44100
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    @Volatile
    var isEnabled: Boolean = true

    private val pickupPcm: ShortArray by lazy { synthHarpPluck(freqHz = 440.0, durationMs = 90, gain = 0.28) }
    private val invalidThudPcm: ShortArray by lazy { synthWoodenThud(startHz = 168.0, endHz = 76.0, durationMs = 115, gain = 0.34) }
    private val lockBreakPcm: ShortArray by lazy { synthMetallicSlide(startHz = 220.0, endHz = 110.0, durationMs = 210, gain = 0.32) }
    private val boosterPcm: ShortArray by lazy { synthMarimbaNote(freqHz = 622.25, durationMs = 130, gain = 0.26) }
    private val revealPcm: ShortArray by lazy { synthArpeggio(listOf(587.33, 880.0), noteMs = 70, gain = 0.26) }
    private val tileUnlockPcm: ShortArray by lazy { synthArpeggio(listOf(659.25, 987.77, 1318.51), noteMs = 85, gain = 0.28) }
    private val victoryFanfarePcm: ShortArray by lazy { synthVictoryFanfare() }

    // Pre-rendered ascending pentatonic marimba chimes (C5 -> D5 -> E5 -> G5 -> A5 -> C6 -> D6 -> E6)
    private val marimbaScalePcm: List<ShortArray> by lazy {
        val baseNotes = listOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.50, 1174.66, 1318.51)
        baseNotes.map { freq -> synthMarimbaNote(freqHz = freq, durationMs = 155, gain = 0.30) }
    }

    fun playPickup() = playAsync(pickupPcm)

    fun playLinkDrop(chainOrComboStep: Int) {
        val idx = chainOrComboStep.coerceIn(0, marimbaScalePcm.lastIndex)
        playAsync(marimbaScalePcm[idx])
    }

    fun playInvalidDrop() = playAsync(invalidThudPcm)

    fun playFullBloom(comboCount: Int) {
        val transpose = 2.0.pow(((comboCount - 1).coerceIn(0, 4) * 2) / 12.0)
        val notes = listOf(523.25 * transpose, 659.25 * transpose, 783.99 * transpose, 1046.50 * transpose)
        playAsync(synthArpeggio(notes, noteMs = 82, gain = 0.30))
    }

    fun playLockBreak() = playAsync(lockBreakPcm)
    fun playBooster() = playAsync(boosterPcm)
    fun playReveal() = playAsync(revealPcm)
    fun playTileUnlock() = playAsync(tileUnlockPcm)
    fun playVictoryFanfare() = playAsync(victoryFanfarePcm)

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

    /** Soft wooden/harp pluck using warm odd+even harmonics with fast crisp decay. */
    private fun synthHarpPluck(freqHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val env = envelope(p, attack = 0.03, decay = 5.4)
            val body = sin(2.0 * PI * freqHz * t) * 0.65 +
                sin(2.0 * PI * freqHz * 2.0 * t) * 0.25 * exp(-8.0 * p) +
                sin(2.0 * PI * freqHz * 3.0 * t) * 0.10 * exp(-14.0 * p)
            toPcm16(body * env * gain)
        }
    }

    /** Warm resonant marimba/chime note with soft wooden mallet transient. */
    private fun synthMarimbaNote(freqHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val p = i.toDouble() / count
            val env = envelope(p, attack = 0.025, decay = 4.6)
            val sample = sin(2.0 * PI * freqHz * t) * 0.72 +
                sin(2.0 * PI * freqHz * 3.99 * t) * 0.20 * exp(-16.0 * p) +
                sin(2.0 * PI * freqHz * 2.0 * t) * 0.12 * exp(-9.0 * p)
            toPcm16(sample * env * gain)
        }
    }

    /** Gentle muted wooden thud for invalid drop feedback. */
    private fun synthWoodenThud(startHz: Double, endHz: Double, durationMs: Int, gain: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        var phase = 0.0
        return ShortArray(count) { i ->
            val p = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * p.pow(0.6)
            phase += 2.0 * PI * freq / sampleRate
            val env = envelope(p, attack = 0.04, decay = 6.2)
            val knock = sin(phase) * 0.85 + sin(phase * 1.9) * 0.15 * exp(-12.0 * p)
            toPcm16(knock * env * gain)
        }
    }

    private fun synthMetallicSlide(startHz: Double, endHz: Double, durationMs: Int, gain: Double): ShortArray {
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
        val overlapTail = (sampleRate * 130) / 1000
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
                val env = envelope(p, attack = 0.035, decay = 4.8)
                mix[target] += (sin(2.0 * PI * freq * t) + 0.18 * sin(2.0 * PI * freq * 2.0 * t)) * env * gain
            }
        }
        return ShortArray(total) { i -> toPcm16(mix[i].coerceIn(-1.0, 1.0)) }
    }

    /** Triumphant rising chord fanfare for "IMPRESSIVE!" victory celebration. */
    private fun synthVictoryFanfare(): ShortArray {
        val chordEvents = listOf(
            Triple(0, 140, listOf(523.25, 659.25)),                  // C5 + E5
            Triple(115, 160, listOf(587.33, 783.99)),                // D5 + G5
            Triple(235, 180, listOf(659.25, 880.0)),                 // E5 + A5
            Triple(365, 580, listOf(523.25, 659.25, 783.99, 1046.5, 1174.66)), // Warm Cmaj9 bloom!
        )
        val totalMs = 980
        val totalSamples = (sampleRate * totalMs) / 1000
        val mix = DoubleArray(totalSamples)

        chordEvents.forEach { (startMs, durMs, freqs) ->
            val startIdx = (sampleRate * startMs) / 1000
            val durSamples = (sampleRate * durMs) / 1000
            val perVoiceGain = 0.30 / freqs.size.coerceAtLeast(1)
            for (j in 0 until durSamples) {
                val target = startIdx + j
                if (target >= totalSamples) break
                val t = j.toDouble() / sampleRate
                val p = j.toDouble() / durSamples
                val env = envelope(p, attack = 0.05, decay = 3.2)
                var sum = 0.0
                for (f in freqs) {
                    sum += sin(2.0 * PI * f * t) * 0.72 +
                        sin(2.0 * PI * f * 2.0 * t) * 0.20 +
                        sin(2.0 * PI * f * 3.0 * t) * 0.08 * exp(-6.0 * p)
                }
                mix[target] += sum * env * perVoiceGain
            }
        }
        return ShortArray(totalSamples) { i -> toPcm16(mix[i].coerceIn(-1.0, 1.0)) }
    }

    private fun envelope(progress: Double, attack: Double, decay: Double): Double {
        return if (progress < attack) {
            progress / attack
        } else {
            val tail = (progress - attack) / (1.0 - attack).coerceAtLeast(0.001)
            exp(-decay * tail) * (1.0 - tail * 0.15)
        }
    }

    private fun toPcm16(sample: Double): Short =
        (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
}

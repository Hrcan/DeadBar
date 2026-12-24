package com.hrcan.deadbar.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight 8-bit procedural chiptune SFX synthesizer using Android AudioTrack.
 * Zero external audio assets needed; throttled so 3x speed never clips or lags.
 */
class RetroSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 16000
    @Volatile
    var enabled: Boolean = true

    private var lastShotMs = 0L
    private var lastSkillMs = 0L

    fun playShot() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastShotMs < 110L) return
        lastShotMs = now
        playNoiseBurst(durationMs = 45, startFreq = 420f, endFreq = 110f, volume = 0.14f)
    }

    fun playCrit() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastShotMs < 90L) return
        lastShotMs = now
        playTone(durationMs = 70, startFreq = 880f, endFreq = 1320f, volume = 0.18f, square = true)
    }

    fun playSkill() {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastSkillMs < 240L) return
        lastSkillMs = now
        playTone(durationMs = 110, startFreq = 520f, endFreq = 240f, volume = 0.20f, square = true)
    }

    fun playCrate() {
        if (!enabled) return
        playArpeggio(floatArrayOf(523f, 659f, 784f, 1046f), stepMs = 45, volume = 0.20f)
    }

    fun playBoss() {
        if (!enabled) return
        playTone(durationMs = 260, startFreq = 150f, endFreq = 75f, volume = 0.28f, square = true)
    }

    private fun playTone(durationMs: Int, startFreq: Float, endFreq: Float, volume: Float, square: Boolean) {
        scope.launch {
            runCatching {
                val count = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val freq = startFreq + (endFreq - startFreq) * t
                    phase += 2.0 * PI * freq / sampleRate
                    val raw = if (square) (if (sin(phase) >= 0) 1.0 else -1.0) else sin(phase)
                    val env = (1f - t)
                    buffer[i] = (raw * env * volume * Short.MAX_VALUE).toInt().toShort()
                }
                writeTrack(buffer)
            }
        }
    }

    private fun playNoiseBurst(durationMs: Int, startFreq: Float, endFreq: Float, volume: Float) {
        scope.launch {
            runCatching {
                val count = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(count)
                var phase = 0.0
                for (i in 0 until count) {
                    val t = i.toFloat() / count
                    val freq = startFreq + (endFreq - startFreq) * t
                    phase += 2.0 * PI * freq / sampleRate
                    val noise = Random.nextDouble(-1.0, 1.0) * 0.65 + (if (sin(phase) >= 0) 0.35 else -0.35)
                    val env = (1f - t) * (1f - t)
                    buffer[i] = (noise * env * volume * Short.MAX_VALUE).toInt().toShort()
                }
                writeTrack(buffer)
            }
        }
    }

    private fun playArpeggio(freqs: FloatArray, stepMs: Int, volume: Float) {
        scope.launch {
            runCatching {
                val stepSamples = (sampleRate * stepMs) / 1000
                val buffer = ShortArray(stepSamples * freqs.size)
                var idx = 0
                for (f in freqs) {
                    var phase = 0.0
                    for (i in 0 until stepSamples) {
                        phase += 2.0 * PI * f / sampleRate
                        val raw = if (sin(phase) >= 0) 1.0 else -1.0
                        val env = 1f - (i.toFloat() / stepSamples) * 0.4f
                        buffer[idx++] = (raw * env * volume * Short.MAX_VALUE).toInt().toShort()
                    }
                }
                writeTrack(buffer)
            }
        }
    }

    private fun writeTrack(samples: ShortArray) {
        val byteSize = samples.size * 2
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
            .setBufferSizeInBytes(byteSize.coerceAtLeast(1024))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(samples, 0, samples.size)
        track.play()
        val sleepMs = (samples.size * 1000L / sampleRate) + 30L
        Thread.sleep(sleepMs)
        track.release()
    }
}

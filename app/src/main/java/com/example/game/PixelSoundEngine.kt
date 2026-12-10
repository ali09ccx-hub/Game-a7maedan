package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class PixelSoundEngine {

    @Volatile
    var isMuted: Boolean = false

    private val sampleRate = 22050

    private val jumpPcm by lazy { synthSweep(260.0, 560.0, 95, Wave.SQUARE, 0.22f) }
    private val dashPcm by lazy { synthNoiseBurst(110, 0.20f) }
    private val spearPcm by lazy { synthSweep(720.0, 240.0, 80, Wave.SQUARE, 0.20f) }
    private val coinPcm by lazy { synthTwoTone(880.0, 1318.5, 110, Wave.SQUARE, 0.20f) }
    private val drumPcm by lazy { synthSweep(180.0, 75.0, 130, Wave.TRIANGLE, 0.35f) }
    private val hitPcm by lazy { synthSweep(220.0, 95.0, 90, Wave.SQUARE, 0.28f) }
    private val checkpointPcm by lazy { synthArpeggio(listOf(523.25, 659.25, 783.99), 180, 0.22f) }
    private val deathPcm by lazy { synthArpeggio(listOf(349.23, 293.66, 220.0, 146.83), 320, 0.26f) }
    private val bossRoarPcm by lazy { synthSweep(160.0, 55.0, 340, Wave.SQUARE, 0.32f) }
    private val victoryPcm by lazy { synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.5), 380, 0.25f) }

    fun playJump() = playAsync(jumpPcm)
    fun playDash() = playAsync(dashPcm)
    fun playSpear() = playAsync(spearPcm)
    fun playCoin() = playAsync(coinPcm)
    fun playDrum() = playAsync(drumPcm)
    fun playHit() = playAsync(hitPcm)
    fun playCheckpoint() = playAsync(checkpointPcm)
    fun playDeath() = playAsync(deathPcm)
    fun playBossRoar() = playAsync(bossRoarPcm)
    fun playVictory() = playAsync(victoryPcm)

    private fun playAsync(pcm: ShortArray) {
        if (isMuted) return
        Thread {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((pcm.size * 1000L / sampleRate) + 30L)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio device errors on headless/muted environments
            }
        }.start()
    }

    private enum class Wave { SQUARE, TRIANGLE }

    private fun synthSweep(startHz: Double, endHz: Double, ms: Int, wave: Wave, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t).coerceIn(0.0, 1.0)
            val sample = when (wave) {
                Wave.SQUARE -> if (sin(phase) >= 0.0) 1.0 else -1.0
                Wave.TRIANGLE -> 2.0 * kotlin.math.abs(2.0 * (phase / (2.0 * PI) - kotlin.math.floor(phase / (2.0 * PI) + 0.5))) - 1.0
            }
            out[i] = (sample * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTwoTone(hz1: Double, hz2: Double, ms: Int, wave: Wave, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = if (t < 0.45) hz1 else hz2
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t * 0.85).coerceIn(0.0, 1.0)
            val s = if (sin(phase) >= 0.0) 1.0 else -1.0
            out[i] = (s * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: List<Double>, totalMs: Int, gain: Float): ShortArray {
        val count = (sampleRate * totalMs / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val idx = (t * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val freq = notes[idx]
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t * 0.7).coerceIn(0.0, 1.0)
            val s = if (sin(phase) >= 0.0) 1.0 else -1.0
            out[i] = (s * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthNoiseBurst(ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = (1.0 - t).coerceIn(0.0, 1.0)
            val n = rng.nextDouble() * 2.0 - 1.0
            out[i] = (n * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

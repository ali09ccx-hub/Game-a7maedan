package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

class PixelSoundEngine {

    @Volatile
    var isMuted: Boolean = false
        set(value) {
            field = value
            if (value) {
                stopMusic()
            }
        }

    private val sampleRate = 22050

    @Volatile
    private var musicRunning = false
    @Volatile
    private var activeMusicIsBoss: Boolean? = null
    private var musicThread: Thread? = null
    private val musicLock = Any()

    private val jumpPcm by lazy { synthLayeredSweep(240.0, 580.0, 105, 0.24f) }
    private val dashPcm by lazy { synthWhooshBurst(135, 0.25f) }
    private val spearPcm by lazy { synthLayeredSweep(820.0, 210.0, 95, 0.24f) }
    private val coinPcm by lazy { synthChime(987.77, 1318.51, 130, 0.22f) }
    private val drumPcm by lazy { synthTaikoDrum(165.0, 52.0, 165, 0.38f) }
    private val hitPcm by lazy { synthImpact(210.0, 68.0, 115, 0.32f) }
    private val checkpointPcm by lazy { synthArpeggio(listOf(440.0, 554.37, 659.25, 880.0), 240, 0.24f) }
    private val deathPcm by lazy { synthArpeggio(listOf(329.63, 277.18, 220.0, 146.83), 380, 0.28f) }
    private val bossRoarPcm by lazy { synthRoar(145.0, 48.0, 420, 0.36f) }
    private val victoryPcm by lazy { synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 480, 0.26f) }
    private val clangPcm by lazy { synthMetallicClang(1340.0, 980.0, 110, 0.30f) }
    private val jarBreakPcm by lazy { synthWhooshBurst(110, 0.26f) }
    private val voiceHeroPcm by lazy { synthLayeredSweep(390.0, 460.0, 38, 0.12f) }
    private val voiceBossPcm by lazy { synthLayeredSweep(165.0, 130.0, 46, 0.15f) }

    // Seamless 4-bar Kushite Pentatonic Ambient Loop (approx 4.8 seconds)
    private val kushThemeLoop: ShortArray by lazy { synthKushAmbientLoop(isBoss = false) }
    private val bossThemeLoop: ShortArray by lazy { synthKushAmbientLoop(isBoss = true) }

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
    fun playClang() = playAsync(clangPcm)
    fun playJarBreak() = playAsync(jarBreakPcm)
    fun playVoiceBlip(isBoss: Boolean) = playAsync(if (isBoss) voiceBossPcm else voiceHeroPcm)

    fun startMusic(isBossStage: Boolean) {
        if (isMuted) return
        synchronized(musicLock) {
            if (musicRunning && activeMusicIsBoss == isBossStage) return
            if (musicRunning) {
                musicRunning = false
                try {
                    musicThread?.join(150L)
                } catch (_: InterruptedException) {
                }
            }
            activeMusicIsBoss = isBossStage
            musicRunning = true
            val loopPcm = if (isBossStage) bossThemeLoop else kushThemeLoop
            val t = Thread {
                var track: AudioTrack? = null
                try {
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT
                    ).coerceAtLeast(4096)
                    track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(minBuf * 2)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build()
                    track.play()
                    val chunk = 2048
                    var offset = 0
                    while (musicRunning && !isMuted) {
                        val toWrite = minOf(chunk, loopPcm.size - offset)
                        track.write(loopPcm, offset, toWrite)
                        offset += toWrite
                        if (offset >= loopPcm.size) offset = 0
                    }
                } catch (_: Throwable) {
                    // Graceful no-op on environments without audio hardware
                } finally {
                    try {
                        track?.stop()
                        track?.release()
                    } catch (_: Throwable) {
                    }
                    musicRunning = false
                }
            }.apply {
                isDaemon = true
                name = "KushMusicLoop"
            }
            musicThread = t
            t.start()
        }
    }

    fun stopMusic() {
        synchronized(musicLock) {
            musicRunning = false
            musicThread = null
        }
    }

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

    private fun synthKushAmbientLoop(isBoss: Boolean): ShortArray {
        val bpm = if (isBoss) 128.0 else 96.0
        val beatSec = 60.0 / bpm
        val beats = 8
        val totalSec = beatSec * beats
        val count = (sampleRate * totalSec).toInt()
        val out = ShortArray(count)
        // Kushite / Sudanese Pentatonic Scale (D minor pentatonic + flat 2nd flavor)
        val scale = if (isBoss) {
            listOf(293.66, 311.13, 392.00, 440.00, 466.16, 587.33, 440.00, 349.23)
        } else {
            listOf(293.66, 349.23, 392.00, 440.00, 523.25, 440.00, 392.00, 329.63)
        }
        val droneHz = if (isBoss) 73.42 else 146.83
        var phaseMel = 0.0
        var phaseDrone = 0.0
        var phaseDrum = 0.0

        for (i in 0 until count) {
            val sec = i.toDouble() / sampleRate
            val beatPos = sec / beatSec
            val beatIdx = floor(beatPos).toInt().coerceIn(0, scale.lastIndex)
            val beatFrac = beatPos - beatIdx

            // Plucked kisir / lyre string
            val melHz = scale[beatIdx]
            phaseMel += 2.0 * PI * melHz / sampleRate
            val pluckEnv = exp(-beatFrac * 4.5)
            val mel = (sin(phaseMel) * 0.65 + sin(phaseMel * 2.0) * 0.25 + sin(phaseMel * 3.0) * 0.10) * pluckEnv

            // Warm tanbur drone
            phaseDrone += 2.0 * PI * droneHz / sampleRate
            val drone = (sin(phaseDrone) * 0.6 + sin(phaseDrone * 1.5) * 0.25) * 0.28

            // Subtle Sudanese war drum pulse on beats 0, 2, 4, 6 (+ offbeat on boss)
            val drumHit = (beatIdx % 2 == 0) || (isBoss && beatIdx % 2 == 1 && beatFrac < 0.5)
            val drumFrac = if (drumHit) beatFrac else 1.0
            val drumHz = 115.0 * exp(-drumFrac * 6.0) + 48.0
            phaseDrum += 2.0 * PI * drumHz / sampleRate
            val drum = sin(phaseDrum) * exp(-drumFrac * 8.0) * 0.55

            val mix = (mel * 0.34 + drone + drum * 0.32) * 0.22
            out[i] = (mix.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthLayeredSweep(startHz: Double, endHz: Double, ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - t) * (1.0 - exp(-t * 25.0))
            val sample = sin(phase) * 0.65 + sin(phase * 2.0) * 0.25 + sin(phase * 3.0) * 0.10
            out[i] = (sample * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTaikoDrum(startHz: Double, endHz: Double, ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = endHz + (startHz - endHz) * exp(-t * 7.0)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 4.5)
            val s = sin(phase) * 0.8 + sin(phase * 0.5) * 0.2
            out[i] = (s * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthImpact(startHz: Double, endHz: Double, ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(7)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 6.0)
            val punch = sin(phase) * 0.7 + (rng.nextDouble() * 2.0 - 1.0) * 0.3 * (1.0 - t)
            out[i] = (punch * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthRoar(startHz: Double, endHz: Double, ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t + sin(t * 36.0) * 14.0
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(t * PI)
            val wave = sin(phase) * 0.5 + sin(phase * 1.5) * 0.3 + sin(phase * 2.0) * 0.2
            out[i] = (wave * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthChime(hz1: Double, hz2: Double, ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = if (t < 0.42) hz1 else hz2
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 3.5)
            val s = sin(phase) * 0.75 + sin(phase * 2.0) * 0.25
            out[i] = (s * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthMetallicClang(hz1: Double, hz2: Double, ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            p1 += 2.0 * PI * hz1 / sampleRate
            p2 += 2.0 * PI * (hz2 * 1.414) / sampleRate
            val env = exp(-t * 7.5)
            val s = (sin(p1) + sin(p2)) * 0.5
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
            val localT = (t * notes.size) - idx
            val env = exp(-localT * 2.5) * (1.0 - t * 0.35)
            val s = sin(phase) * 0.65 + sin(phase * 2.0) * 0.25 + sin(phase * 3.0) * 0.10
            out[i] = (s * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthWhooshBurst(ms: Int, gain: Float): ShortArray {
        val count = (sampleRate * ms / 1000).coerceAtLeast(1)
        val out = ShortArray(count)
        val rng = Random(42)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = sin(t * PI) * (1.0 - t * 0.4)
            val raw = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.65 + raw * 0.35
            out[i] = (abs(lp) * (if (lp < 0) -1.0 else 1.0) * env * gain * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

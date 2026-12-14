package com.rocksky.msboard.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.rocksky.msboard.data.BoardRepository
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffects {
    private const val SAMPLE_RATE = 22050
    private const val PREF_MUTE = "msboard_sfx_muted"
    private const val PREF_BGM = "msboard_bgm_enabled"

    @Volatile
    var isMuted: Boolean = false
        private set

    @Volatile
    var isBgmEnabled: Boolean = false
        private set

    @Volatile
    private var bgmRunning = false

    fun init(context: Context) {
        isMuted = BoardRepository.loadConfig(context, PREF_MUTE) == "true"
        isBgmEnabled = BoardRepository.loadConfig(context, PREF_BGM) == "true"
    }

    fun setMuted(context: Context, muted: Boolean) {
        isMuted = muted
        BoardRepository.saveConfig(context, PREF_MUTE, muted.toString())
        if (muted) stopBgm()
    }

    fun setBgmEnabled(context: Context, enabled: Boolean) {
        isBgmEnabled = enabled
        BoardRepository.saveConfig(context, PREF_BGM, enabled.toString())
        if (!enabled || isMuted) stopBgm() else startBgm()
    }

    fun playClick() = playTone(680f, 38, 0.25f)
    fun playDiceRoll() = playSequence(listOf(340f to 35, 420f to 35, 510f to 40, 620f to 55), 0.3f)
    fun playPickTick() = playTone(760f, 28, 0.22f)
    fun playPickWin() = playSequence(listOf(523f to 70, 659f to 70, 784f to 130), 0.35f)
    fun playJump() = playSweep(320f, 760f, 95, 0.3f)
    fun playShoot() = playSweep(980f, 260f, 75, 0.25f)
    fun playScore() = playSequence(listOf(587f to 55, 880f to 90), 0.3f)
    fun playHit() = playSweep(220f, 90f, 110, 0.38f)
    fun playGameOver() = playSequence(listOf(392f to 120, 349f to 120, 311f to 140, 261f to 220), 0.35f)
    fun playWin() = playSequence(listOf(523f to 80, 659f to 80, 784f to 80, 1046f to 180), 0.35f)
    fun playBounce() = playTone(460f, 32, 0.24f)
    fun playPowerup() = playSequence(listOf(523f to 45, 659f to 45, 784f to 55, 1046f to 90), 0.32f)
    fun playExplosion() = playSweep(190f, 55f, 150, 0.40f)

    fun playDrumBeat(strength: Float = 1f) {
        if (isMuted) return
        val gain = (0.45f * strength.coerceIn(0.35f, 1.2f)).coerceAtMost(0.65f)
        thread(isDaemon = true) {
            val durationMs = 260
            val count = (SAMPLE_RATE * durationMs) / 1000
            val pcm = ShortArray(count)
            var phase1 = 0.0
            var phase2 = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val f1 = 168f * exp(-5.5 * t).toFloat() + 56f
                val f2 = 255f * exp(-7.0 * t).toFloat() + 92f
                phase1 += 2.0 * PI * f1 / SAMPLE_RATE
                phase2 += 2.0 * PI * f2 / SAMPLE_RATE
                val envBody = exp(-4.8 * t)
                val envSnap = exp(-38.0 * t)
                val sample = (sin(phase1) * 0.72 * envBody + sin(phase2) * 0.28 * envBody + sin(2.0 * PI * 920.0 * i / SAMPLE_RATE) * 0.22 * envSnap) * gain
                pcm[i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writePcm(pcm)
        }
    }

    fun playClack(strength: Float = 1f) {
        if (isMuted) return
        val gain = (0.34f * strength.coerceIn(0.3f, 1.1f)).coerceAtMost(0.48f)
        thread(isDaemon = true) {
            val count = (SAMPLE_RATE * 55) / 1000
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val env = exp(-18.0 * t)
                val s = (sin(2.0 * PI * 2150.0 * i / SAMPLE_RATE) * 0.6 + sin(2.0 * PI * 3420.0 * i / SAMPLE_RATE) * 0.4) * env * gain
                pcm[i] = (s * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writePcm(pcm)
        }
    }

    fun playBubble() = playSweep(380f, 880f, 65, 0.22f)
    fun playSpark() = playSweep(1400f, 480f, 55, 0.20f)
    fun playHeartbeat() = playSequence(listOf(88f to 55, 72f to 75), 0.35f)

    fun startBgm() {
        if (isMuted || !isBgmEnabled || bgmRunning) return
        bgmRunning = true
        thread(isDaemon = true, name = "MsBoardBgm") {
            val notes = floatArrayOf(
                261.6f, 329.6f, 392.0f, 329.6f,
                293.7f, 349.2f, 440.0f, 349.2f,
                261.6f, 329.6f, 392.0f, 523.3f,
                392.0f, 329.6f, 293.7f, 261.6f
            )
            var idx = 0
            while (bgmRunning && !isMuted && isBgmEnabled) {
                val freq = notes[idx % notes.size]
                playToneBlocking(freq, 175, 0.08f)
                idx++
                try {
                    Thread.sleep(30)
                } catch (_: InterruptedException) {
                    break
                }
            }
            bgmRunning = false
        }
    }

    fun stopBgm() {
        bgmRunning = false
    }

    private fun playTone(freqHz: Float, durationMs: Int, gain: Float) {
        if (isMuted) return
        thread(isDaemon = true) { playToneBlocking(freqHz, durationMs, gain) }
    }

    private fun playSweep(startHz: Float, endHz: Float, durationMs: Int, gain: Float) {
        if (isMuted) return
        thread(isDaemon = true) {
            val count = (SAMPLE_RATE * durationMs) / 1000
            if (count <= 0) return@thread
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toFloat() / count
                val freq = startHz + (endHz - startHz) * t
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = exp(-3.5 * t)
                pcm[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            writePcm(pcm)
        }
    }

    private fun playSequence(notes: List<Pair<Float, Int>>, gain: Float) {
        if (isMuted) return
        thread(isDaemon = true) {
            for ((f, d) in notes) {
                if (isMuted) break
                playToneBlocking(f, d, gain)
            }
        }
    }

    private fun playToneBlocking(freqHz: Float, durationMs: Int, gain: Float) {
        val count = (SAMPLE_RATE * durationMs) / 1000
        if (count <= 0) return
        val pcm = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = exp(-3.0 * t)
            val sample = sin(2.0 * PI * freqHz * i / SAMPLE_RATE) * env * gain
            pcm[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writePcm(pcm)
    }

    private fun writePcm(pcm: ShortArray) {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufBytes = maxOf(minBuf, pcm.size * 2)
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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 20L)
            track.stop()
            track.release()
        }
    }
}

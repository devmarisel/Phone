package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class SoundEffect {
    UI_CLICK,
    WHISTLE_SHORT,
    WHISTLE_FULL,
    KICK_PASS,
    KICK_SHOT,
    GOAL_ROAR,
    TACKLE,
    CARD_ALERT,
    REWARD_CHIME,
}

/**
 * Lightweight procedural PCM audio synthesizer using Android AudioTrack.
 * Produces whistles, ball impacts, crowd roars, UI clicks, and stadium ambience
 * with zero large MP3 asset overhead (ideal for low-end 4GB Android phones).
 */
class MatchAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ambienceJob: Job? = null

    @Volatile
    var sfxVolume: Float = 0.8f

    @Volatile
    var musicVolume: Float = 0.45f

    @Volatile
    var isMuted: Boolean = false

    fun play(effect: SoundEffect) {
        if (isMuted || sfxVolume <= 0.01f) return
        val vol = sfxVolume.coerceIn(0f, 1f)
        scope.launch {
            runCatching {
                val samples = synthesize(effect, vol)
                playPcm(samples)
            }
        }
    }

    fun startStadiumAmbience() {
        if (ambienceJob?.isActive == true) return
        ambienceJob = scope.launch {
            while (isActive) {
                if (!isMuted && musicVolume > 0.05f) {
                    runCatching {
                        val samples = synthesizeCrowdPad(musicVolume.coerceIn(0f, 1f) * 0.22f)
                        playPcm(samples)
                    }
                }
                delay(1800L)
            }
        }
    }

    fun stopStadiumAmbience() {
        ambienceJob?.cancel()
        ambienceJob = null
    }

    fun release() {
        stopStadiumAmbience()
        scope.cancel()
    }

    private fun synthesize(effect: SoundEffect, volume: Float): ShortArray {
        val sr = SAMPLE_RATE
        return when (effect) {
            SoundEffect.UI_CLICK -> {
                val n = (sr * 0.045f).toInt()
                ShortArray(n) { i ->
                    val t = i.toFloat() / sr
                    val env = exp(-t * 65f)
                    (sin(2.0 * PI * 880.0 * t) * env * volume * 11000).toInt().toShort()
                }
            }
            SoundEffect.KICK_PASS -> {
                val n = (sr * 0.08f).toInt()
                ShortArray(n) { i ->
                    val t = i.toFloat() / sr
                    val env = exp(-t * 48f)
                    val freq = 140.0 * exp(-t * 14f)
                    (sin(2.0 * PI * freq * t) * env * volume * 18000).toInt().toShort()
                }
            }
            SoundEffect.KICK_SHOT -> {
                val n = (sr * 0.14f).toInt()
                ShortArray(n) { i ->
                    val t = i.toFloat() / sr
                    val env = exp(-t * 28f)
                    val thump = sin(2.0 * PI * (185.0 * exp(-t * 12f)) * t)
                    val snap = (Random.nextFloat() * 2f - 1f) * exp(-t * 70f) * 0.4f
                    ((thump + snap) * env * volume * 22000).toInt().coerceIn(-32000, 32000).toShort()
                }
            }
            SoundEffect.TACKLE -> {
                val n = (sr * 0.12f).toInt()
                ShortArray(n) { i ->
                    val t = i.toFloat() / sr
                    val env = exp(-t * 32f)
                    val noise = (Random.nextFloat() * 2f - 1f) * 0.7f + sin(2.0 * PI * 110.0 * t) * 0.3
                    (noise * env * volume * 16000).toInt().coerceIn(-32000, 32000).toShort()
                }
            }
            SoundEffect.WHISTLE_SHORT -> synthesizeWhistle(0.28f, volume)
            SoundEffect.WHISTLE_FULL -> {
                val w1 = synthesizeWhistle(0.18f, volume)
                val gap = ShortArray((sr * 0.08f).toInt())
                val w2 = synthesizeWhistle(0.36f, volume)
                w1 + gap + w2
            }
            SoundEffect.GOAL_ROAR -> {
                val n = (sr * 0.95f).toInt()
                var lp = 0f
                ShortArray(n) { i ->
                    val t = i.toFloat() / sr
                    val env = (t / 0.15f).coerceAtMost(1f) * exp(-((t - 0.15f).coerceAtLeast(0f)) * 1.8f)
                    val raw = Random.nextFloat() * 2f - 1f
                    lp = lp * 0.84f + raw * 0.16f
                    val chord = sin(2.0 * PI * 220.0 * t) * 0.15 + sin(2.0 * PI * 330.0 * t) * 0.12
                    ((lp * 1.4 + chord) * env * volume * 21000).toInt().coerceIn(-32000, 32000).toShort()
                }
            }
            SoundEffect.CARD_ALERT -> {
                val n = (sr * 0.22f).toInt()
                ShortArray(n) { i ->
                    val t = i.toFloat() / sr
                    val env = exp(-t * 10f)
                    val tone = sin(2.0 * PI * 520.0 * t) + 0.5 * sin(2.0 * PI * 780.0 * t)
                    (tone * env * volume * 12000).toInt().coerceIn(-32000, 32000).toShort()
                }
            }
            SoundEffect.REWARD_CHIME -> {
                val n = (sr * 0.38f).toInt()
                ShortArray(n) { i ->
                    val t = i.toFloat() / sr
                    val freq = if (t < 0.15f) 587.33 else 880.0
                    val env = exp(-(t % 0.15f) * 9f)
                    (sin(2.0 * PI * freq * t) * env * volume * 14000).toInt().coerceIn(-32000, 32000).toShort()
                }
            }
        }
    }

    private fun synthesizeWhistle(durationSec: Float, volume: Float): ShortArray {
        val n = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            val trill = 1.0 + 0.04 * sin(2.0 * PI * 38.0 * t)
            val env = (t / 0.02f).coerceAtMost(1f) * ((durationSec - t) / 0.04f).coerceIn(0f, 1f)
            val wave = sin(2.0 * PI * 2780.0 * trill * t) * 0.65 + sin(2.0 * PI * 2920.0 * t) * 0.35
            (wave * env * volume * 14500).toInt().coerceIn(-32000, 32000).toShort()
        }
    }

    private fun synthesizeCrowdPad(volume: Float): ShortArray {
        val n = (SAMPLE_RATE * 1.4f).toInt()
        var lp = 0f
        return ShortArray(n) { i ->
            val t = i.toFloat() / SAMPLE_RATE
            val fade = (t / 0.25f).coerceAtMost(1f) * ((1.4f - t) / 0.25f).coerceIn(0f, 1f)
            val white = Random.nextFloat() * 2f - 1f
            lp = lp * 0.92f + white * 0.08f
            (lp * fade * volume * 12000).toInt().coerceIn(-32000, 32000).toShort()
        }
    }

    private fun playPcm(samples: ShortArray) {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val bufferBytes = maxOf(minBuf, samples.size * 2)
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
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(bufferBytes)
            .build()

        try {
            track.write(samples, 0, samples.size)
            track.play()
            val ms = (samples.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(ms)
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 16000
    }
}

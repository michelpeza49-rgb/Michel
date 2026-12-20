package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.example.game.model.WeaponSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural PCM Audio Engine generating crisp weapon gunfire, explosions, reloads,
 * hit confirmations, victory/defeat chords, and rhythmic tactical combat music
 * without external audio assets.
 */
class TacticalAudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var sfxEnabled = true
    private var musicEnabled = true
    private var sfxVolume = 0.85f
    private var musicVolume = 0.45f

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    private val rifleSamples = synthGunshot(durationSec = 0.14f, baseFreq = 160f, decay = 22f, punch = 1.0f)
    private val smgSamples = synthGunshot(durationSec = 0.09f, baseFreq = 230f, decay = 32f, punch = 0.85f)
    private val shotgunSamples = synthGunshot(durationSec = 0.24f, baseFreq = 95f, decay = 13f, punch = 1.35f)
    private val sniperSamples = synthGunshot(durationSec = 0.28f, baseFreq = 120f, decay = 11f, punch = 1.3f)
    private val explosionSamples = synthExplosion(durationSec = 0.72f)
    private val reloadSamples = synthReload()
    private val hitSamples = synthTone(freq = 1280f, durationSec = 0.045f, decay = 48f)
    private val killSamples = synthTwoTone(freq1 = 980f, freq2 = 1480f, durationSec = 0.13f)
    private val pickupSamples = synthTwoTone(freq1 = 620f, freq2 = 930f, durationSec = 0.18f)
    private val victorySamples = synthChord(floatArrayOf(261.6f, 329.6f, 392.0f, 523.2f), 0.75f)
    private val defeatSamples = synthChord(floatArrayOf(220.0f, 207.6f, 164.8f), 0.75f)

    // Keep track of concurrent AudioTrack shots capped to avoid AudioFlinger saturation
    @Volatile
    private var activeSfxCount = 0

    fun updateSettings(
        musicEnabled: Boolean,
        sfxEnabled: Boolean,
        musicVolume: Float,
        sfxVolume: Float
    ) {
        this.musicEnabled = musicEnabled
        this.sfxEnabled = sfxEnabled
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        if (!musicEnabled) {
            stopMusic()
        }
    }

    fun playWeaponFire(weapon: WeaponSpec) {
        val pcm = when (weapon) {
            WeaponSpec.KR9_VIPER -> smgSamples
            WeaponSpec.SG12_BASTION -> shotgunSamples
            WeaponSpec.MR77_PHANTOM -> sniperSamples
            WeaponSpec.M4_VALKYRIE, WeaponSpec.MG400_TITAN -> rifleSamples
        }
        playPcm(pcm, sfxVolume * 0.9f)
    }

    fun playEnemyFire() {
        playPcm(smgSamples, sfxVolume * 0.35f)
    }

    fun playExplosion() {
        playPcm(explosionSamples, sfxVolume)
    }

    fun playReload() {
        playPcm(reloadSamples, sfxVolume * 0.75f)
    }

    fun playHitMarker(isKill: Boolean) {
        playPcm(if (isKill) killSamples else hitSamples, sfxVolume * 0.7f)
    }

    fun playPickup() {
        playPcm(pickupSamples, sfxVolume * 0.8f)
    }

    fun playVictory() {
        playPcm(victorySamples, sfxVolume * 0.85f)
    }

    fun playDefeat() {
        playPcm(defeatSamples, sfxVolume * 0.85f)
    }

    fun startCombatMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val loopPcm = synthTacticalLoop()
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(loopPcm.size * 2)

            val track = runCatching {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            musicTrack = track
            try {
                track.play()
                while (isActive && musicEnabled) {
                    track.setVolume(musicVolume * 0.45f)
                    track.write(loopPcm, 0, loopPcm.size)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
                if (musicTrack === track) musicTrack = null
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        val t = musicTrack
        musicTrack = null
        if (t != null) {
            runCatching { t.pause() }
            runCatching { t.flush() }
            runCatching { t.release() }
        }
    }

    fun release() {
        stopMusic()
    }

    private fun playPcm(samples: ShortArray, volume: Float) {
        if (!sfxEnabled || volume <= 0.01f || activeSfxCount >= 8) return
        activeSfxCount++
        scope.launch {
            var track: AudioTrack? = null
            try {
                val byteCount = samples.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(byteCount)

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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                val ms = (samples.size * 1000L / sampleRate) + 40L
                delay(ms)
            } catch (_: Exception) {
            } finally {
                activeSfxCount = (activeSfxCount - 1).coerceAtLeast(0)
                if (track != null) {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    private fun synthGunshot(durationSec: Float, baseFreq: Float, decay: Float, punch: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(baseFreq.toInt())
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val noise = (rng.nextFloat() * 2f - 1f)
            val thump = sin(2.0 * PI * baseFreq * exp(-t * 16f) * t).toFloat()
            val sample = ((noise * 0.65f + thump * 0.55f) * env * punch).coerceIn(-1f, 1f)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthExplosion(durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rng = Random(991)
        var lp = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 4.2f)
            val white = rng.nextFloat() * 2f - 1f
            lp = lp * 0.86f + white * 0.14f
            val sub = sin(2.0 * PI * 48.0 * t).toFloat() * exp(-t * 5.5f)
            val s = ((lp * 1.9f + sub * 0.7f) * env).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthReload(): ShortArray {
        val count = (sampleRate * 0.22f).toInt()
        val out = ShortArray(count)
        val rng = Random(404)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val click1 = if (t in 0.0f..0.03f) exp(-t * 80f) else 0f
            val click2 = if (t in 0.12f..0.17f) exp(-(t - 0.12f) * 70f) else 0f
            val metallic = sin(2.0 * PI * 1150.0 * t).toFloat() * 0.4f + (rng.nextFloat() * 2f - 1f) * 0.6f
            val s = (metallic * (click1 + click2)).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTone(freq: Float, durationSec: Float, decay: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val s = (sin(2.0 * PI * freq * t).toFloat() * env * 0.75f).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTwoTone(freq1: Float, freq2: Float, durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val half = count / 2
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val f = if (i < half) freq1 else freq2
            val localT = (if (i < half) i else i - half).toFloat() / sampleRate
            val env = exp(-localT * 24f)
            val s = (sin(2.0 * PI * f * t).toFloat() * env * 0.75f).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthChord(freqs: FloatArray, durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 3.0f)
            var sum = 0f
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t).toFloat()
            }
            val s = ((sum / freqs.size) * env * 0.85f).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTacticalLoop(): ShortArray {
        // 4-second driving military bass & pulse loop at 120 BPM
        val durationSec = 4.0f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val bassNotes = floatArrayOf(73.42f, 73.42f, 87.31f, 65.41f, 73.42f, 73.42f, 98.00f, 82.41f)
        val rng = Random(77)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val step = ((t * 2f).toInt()) % bassNotes.size
            val beatT = t % 0.5f
            val kickEnv = exp(-beatT * 18f)
            val kick = sin(2.0 * PI * (55f + 70f * exp(-beatT * 25f)) * beatT).toFloat() * kickEnv
            val eighthT = t % 0.25f
            val hat = (rng.nextFloat() * 2f - 1f) * exp(-eighthT * 45f) * 0.16f
            val bass = sin(2.0 * PI * bassNotes[step] * t).toFloat() * 0.35f * exp(-beatT * 2.2f)
            val pad = sin(2.0 * PI * bassNotes[step] * 2.0 * t).toFloat() * 0.10f
            val s = (kick * 0.45f + bass + pad + hat).coerceIn(-1f, 1f)
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}

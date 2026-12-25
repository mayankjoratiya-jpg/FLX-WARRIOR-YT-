package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.AudioPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-asset procedural PCM sound synthesizer + haptic recoil engine.
 * Pre-computes compact 16-bit mono PCM buffers on a background thread for instant playback.
 */
class TacticalAudioEngine(private val context: Context) {

  private val sampleRate = 22050
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  private val audioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_GAME)
    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
    .build()

  private val audioFormat = AudioFormat.Builder()
    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
    .setSampleRate(sampleRate)
    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
    .build()

  private val samples = mutableMapOf<String, ShortArray>()

  @Volatile
  var audioEnabled: Boolean = true

  @Volatile
  var hapticsEnabled: Boolean = true

  init {
    scope.launch {
      samples["pulse"] = synthesizePulseRifle()
      samples["blaster"] = synthesizeRapidBlaster()
      samples["cannon"] = synthesizeHeavyCannon()
      samples["burst"] = synthesizeBurstPistol()
      samples["reload"] = synthesizeReload()
      samples["hit"] = synthesizeHitMarker(isKo = false)
      samples["ko"] = synthesizeHitMarker(isKo = true)
      samples["damage"] = synthesizeIncomingDamage()
      samples["respawn"] = synthesizeRespawnChime()
      samples["empty"] = synthesizeDryFire()
    }
  }

  fun playWeaponShot(preset: AudioPreset, recoilKick: Float) {
    val key = when (preset) {
      AudioPreset.PULSE -> "pulse"
      AudioPreset.BLASTER -> "blaster"
      AudioPreset.CANNON -> "cannon"
      AudioPreset.BURST -> "burst"
    }
    playSample(key, volume = if (preset == AudioPreset.CANNON) 0.95f else 0.78f)
    val durationMs = (24L + (recoilKick * 18f).toLong()).coerceIn(20L, 65L)
    val amplitude = (110 + (recoilKick * 55f)).toInt().coerceIn(80, 255)
    vibrate(durationMs, amplitude)
  }

  fun playReload() {
    playSample("reload", volume = 0.65f)
    vibrate(22L, 90)
  }

  fun playHitMarker(isKo: Boolean) {
    playSample(if (isKo) "ko" else "hit", volume = if (isKo) 0.9f else 0.7f)
    if (isKo) {
      vibrate(80L, 220)
    } else {
      vibrate(18L, 120)
    }
  }

  fun playIncomingDamage(isKo: Boolean) {
    playSample("damage", volume = 0.9f)
    vibrate(if (isKo) 180L else 60L, if (isKo) 255 else 190)
  }

  fun playRespawn() {
    playSample("respawn", volume = 0.65f)
  }

  fun playEmptyClick() {
    playSample("empty", volume = 0.5f)
  }

  private fun playSample(key: String, volume: Float) {
    if (!audioEnabled) return
    val pcm = samples[key] ?: return
    scope.launch(Dispatchers.IO) {
      try {
        val byteLen = pcm.size * 2
        val track = AudioTrack.Builder()
          .setAudioAttributes(audioAttributes)
          .setAudioFormat(audioFormat)
          .setBufferSizeInBytes(byteLen)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(pcm, 0, pcm.size)
        track.setVolume(volume)
        track.play()
        val durationMs = (pcm.size * 1000L / sampleRate) + 40L
        Thread.sleep(durationMs)
        track.stop()
        track.release()
      } catch (_: Throwable) {
        // Gracefully ignore audio focus/hardware errors on headless emulators
      }
    }
  }

  private fun vibrate(durationMs: Long, amplitude: Int) {
    if (!hapticsEnabled) return
    try {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      } ?: return
      if (!vibrator.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(durationMs)
      }
    } catch (_: Throwable) {
      // Ignore if vibrator unavailable
    }
  }

  private fun synthesizePulseRifle(): ShortArray {
    val count = (sampleRate * 0.14).toInt()
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val freq = 1050.0 * exp(-t * 18.0) + 140.0
      phase += 2.0 * PI * freq / sampleRate
      val env = exp(-t * 20.0)
      val noise = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 55.0) * 0.35
      val signal = (sin(phase) * 0.72 + sin(phase * 1.98) * 0.22 + noise) * env
      out[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.85).toInt().toShort()
    }
    return out
  }

  private fun synthesizeRapidBlaster(): ShortArray {
    val count = (sampleRate * 0.085).toInt()
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val freq = 1480.0 * exp(-t * 30.0) + 280.0
      phase += 2.0 * PI * freq / sampleRate
      val env = exp(-t * 34.0)
      val signal = (sin(phase) * 0.85 + sin(phase * 2.5) * 0.15) * env
      out[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.72).toInt().toShort()
    }
    return out
  }

  private fun synthesizeHeavyCannon(): ShortArray {
    val count = (sampleRate * 0.32).toInt()
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val freq = 340.0 * exp(-t * 12.0) + 52.0
      phase += 2.0 * PI * freq / sampleRate
      val env = exp(-t * 8.5)
      val crack = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 28.0) * 0.55
      val signal = (sin(phase) * 0.9 + sin(phase * 0.5) * 0.35 + crack) * env
      out[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.96).toInt().toShort()
    }
    return out
  }

  private fun synthesizeBurstPistol(): ShortArray {
    val count = (sampleRate * 0.095).toInt()
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val freq = 920.0 * exp(-t * 24.0) + 210.0
      phase += 2.0 * PI * freq / sampleRate
      val env = exp(-t * 28.0)
      val snap = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 70.0) * 0.45
      val signal = (sin(phase) * 0.75 + snap) * env
      out[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.8).toInt().toShort()
    }
    return out
  }

  private fun synthesizeReload(): ShortArray {
    val count = (sampleRate * 0.38).toInt()
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val click1 = if (t in 0.02..0.06) (Random.nextDouble() * 2.0 - 1.0) * exp(-(t - 0.02) * 90.0) * 0.6 else 0.0
      val charge = if (t > 0.12) {
        val u = t - 0.12
        val freq = 360.0 + u * 1850.0
        phase += 2.0 * PI * freq / sampleRate
        sin(phase) * 0.38 * sin((u / 0.26).coerceIn(0.0, 1.0) * PI)
      } else 0.0
      val click2 = if (t in 0.30..0.35) (Random.nextDouble() * 2.0 - 1.0) * exp(-(t - 0.30) * 85.0) * 0.7 else 0.0
      val s = click1 + charge + click2
      out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.78).toInt().toShort()
    }
    return out
  }

  private fun synthesizeHitMarker(isKo: Boolean): ShortArray {
    val dur = if (isKo) 0.24 else 0.065
    val count = (sampleRate * dur).toInt()
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val signal = if (isKo) {
        val f = if (t < 0.09) 1320.0 else 1980.0
        sin(2.0 * PI * f * t) * exp(-t * 10.0) * 0.78
      } else {
        (sin(2.0 * PI * 2150.0 * t) * 0.5 + sin(2.0 * PI * 3200.0 * t) * 0.3) * exp(-t * 58.0)
      }
      out[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.85).toInt().toShort()
    }
    return out
  }

  private fun synthesizeIncomingDamage(): ShortArray {
    val count = (sampleRate * 0.18).toInt()
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val freq = 180.0 * exp(-t * 10.0) + 55.0
      phase += 2.0 * PI * freq / sampleRate
      val noise = (Random.nextDouble() * 2.0 - 1.0) * 0.4
      val env = exp(-t * 16.0)
      val signal = (sin(phase) * 0.8 + noise) * env
      out[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.92).toInt().toShort()
    }
    return out
  }

  private fun synthesizeRespawnChime(): ShortArray {
    val count = (sampleRate * 0.28).toInt()
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val freq = when {
        t < 0.09 -> 523.25
        t < 0.18 -> 659.25
        else -> 1046.5
      }
      val env = exp(-t * 6.0)
      out[i] = (sin(2.0 * PI * freq * t) * env * Short.MAX_VALUE * 0.65).toInt().toShort()
    }
    return out
  }

  private fun synthesizeDryFire(): ShortArray {
    val count = (sampleRate * 0.04).toInt()
    val out = ShortArray(count)
    for (i in 0 until count) {
      val t = i.toDouble() / sampleRate
      val signal = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 120.0) * 0.7
      out[i] = (signal.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }
}

package com.example.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface

/**
 * Lightweight gyroscope listener for AR parallax and aim drift.
 * Uses DisplayManager for unified rotation remapping (API 24-37+).
 */
class TacticalSensorController(
  private val context: Context,
  private val onDeltaAim: (dx: Float, dy: Float) -> Unit,
) : SensorEventListener {

  private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val gyroscope: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
  private val displayManager = context.getSystemService(DisplayManager::class.java)

  val isGyroAvailable: Boolean
    get() = gyroscope != null

  private var lastTimestampNs: Long = 0L
  private var isRegistered = false

  fun start() {
    if (isRegistered || gyroscope == null) return
    lastTimestampNs = 0L
    sensorManager?.registerListener(this, gyroscope, SensorManager.SENSOR_DELAY_GAME)
    isRegistered = true
  }

  fun stop() {
    if (!isRegistered) return
    sensorManager?.unregisterListener(this)
    isRegistered = false
    lastTimestampNs = 0L
  }

  override fun onSensorChanged(event: SensorEvent) {
    if (event.sensor.type != Sensor.TYPE_GYROSCOPE) return
    if (lastTimestampNs == 0L) {
      lastTimestampNs = event.timestamp
      return
    }
    val dt = ((event.timestamp - lastTimestampNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
    lastTimestampNs = event.timestamp

    val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    val gx = event.values[0]
    val gy = event.values[1]

    val (mappedX, mappedY) = when (rotation) {
      Surface.ROTATION_90 -> gx to -gy
      Surface.ROTATION_270 -> -gx to gy
      Surface.ROTATION_180 -> -gy to -gx
      else -> gy to gx
    }

    // Ignore micro-jitter
    val deadZone = 0.03f
    val filteredX = if (kotlin.math.abs(mappedX) > deadZone) mappedX else 0f
    val filteredY = if (kotlin.math.abs(mappedY) > deadZone) mappedY else 0f

    if (filteredX != 0f || filteredY != 0f) {
      onDeltaAim(filteredX * dt * 0.42f, filteredY * dt * 0.35f)
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

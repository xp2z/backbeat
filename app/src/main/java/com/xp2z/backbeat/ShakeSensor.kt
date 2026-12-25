package com.xp2z.backbeat

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/** Feeds the accelerometer into [ShakeDetector] while started. Main thread only. */
class ShakeSensor(context: Context, private val onShake: () -> Unit) {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val detector = ShakeDetector()
    private var running = false

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val v = event.values
            if (detector.onSample(v[0], v[1], v[2], event.timestamp / 1_000_000)) onShake()
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start() {
        if (running || accelerometer == null) return
        running = sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        if (!running) return
        sensorManager?.unregisterListener(listener)
        detector.reset()
        running = false
    }
}

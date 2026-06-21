package tech.kissolutions.ricardo.focusmode.device

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import tech.kissolutions.ricardo.focusmode.domain.DistractionReason
import tech.kissolutions.ricardo.focusmode.domain.SensorMonitor
import tech.kissolutions.ricardo.focusmode.domain.SensorMonitorStatus
import tech.kissolutions.ricardo.focusmode.domain.SensorSignal
import kotlin.math.abs
import kotlin.math.sqrt

class AccelerometerMovementMonitor(
    context: Context,
) : SensorMonitor, SensorEventListener {
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var callback: ((SensorSignal) -> Unit)? = null

    override fun start(
        onSignal: (SensorSignal) -> Unit,
        onStatus: (SensorMonitorStatus) -> Unit,
    ) {
        callback = onSignal
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
        onStatus(SensorMonitorStatus.Monitoring)
    }

    override fun stop() {
        sensorManager.unregisterListener(this)
        callback = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values.getOrNull(0) ?: return
        val y = event.values.getOrNull(1) ?: return
        val z = event.values.getOrNull(2) ?: return
        val magnitude = sqrt(x * x + y * y + z * z)
        val movement = abs(magnitude - SensorManager.GRAVITY_EARTH)
        callback?.invoke(
            SensorSignal(
                reason = DistractionReason.Movement,
                value = movement,
                timestampMillis = System.currentTimeMillis(),
            ),
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

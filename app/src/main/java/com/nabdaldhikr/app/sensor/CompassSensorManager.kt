package com.nabdaldhikr.app.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.nabdaldhikr.app.util.QiblaMathUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CompassSensorData(
    val rawHeading: Float = 0f,
    val filteredHeading: Float = 0f,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
    val isAvailable: Boolean = true
)

class CompassSensorManager(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val rotationVectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gravitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelerometerSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magneticSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _compassData = MutableStateFlow(
        CompassSensorData(
            isAvailable = rotationVectorSensor != null ||
                ((gravitySensor != null || accelerometerSensor != null) && magneticSensor != null)
        )
    )
    val compassData: StateFlow<CompassSensorData> = _compassData.asStateFlow()

    private val rotationMatrix = FloatArray(9)
    private val lastGravity = FloatArray(3)
    private val lastMagnetometer = FloatArray(3)
    private var isGravitySet = false
    private var isMagnetometerSet = false

    private var isListening = false
    private var currentFilteredHeading = 0f
    private var currentMagAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

    fun startListening() {
        if (isListening) return

        var registered = false
        if (rotationVectorSensor != null) {
            registered = sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME)
            if (magneticSensor != null) {
                sensorManager.registerListener(this, magneticSensor, SensorManager.SENSOR_DELAY_UI)
            }
        }

        if (!registered && magneticSensor != null) {
            val tiltSensor = gravitySensor ?: accelerometerSensor
            if (tiltSensor != null) {
                val tiltReg = sensorManager.registerListener(this, tiltSensor, SensorManager.SENSOR_DELAY_GAME)
                val magReg = sensorManager.registerListener(this, magneticSensor, SensorManager.SENSOR_DELAY_GAME)
                registered = tiltReg && magReg
            }
        }

        isListening = registered
        if (!registered) {
            _compassData.value = _compassData.value.copy(isAvailable = false)
        }
    }

    fun stopListening() {
        if (!isListening) return
        sensorManager.unregisterListener(this)
        isListening = false
        isGravitySet = false
        isMagnetometerSet = false
        currentFilteredHeading = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                processRotationMatrix(rotationMatrix)
            }
            Sensor.TYPE_GRAVITY -> {
                System.arraycopy(event.values, 0, lastGravity, 0, 3)
                isGravitySet = true
                if (isMagnetometerSet) computeOrientationFromGravityAndMag()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                if (gravitySensor == null) {
                    val alpha = 0.08f
                    for (i in 0..2) {
                        lastGravity[i] = alpha * event.values[i] + (1f - alpha) * lastGravity[i]
                    }
                    isGravitySet = true
                    if (isMagnetometerSet) computeOrientationFromGravityAndMag()
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                currentMagAccuracy = event.accuracy
                System.arraycopy(event.values, 0, lastMagnetometer, 0, 3)
                isMagnetometerSet = true
                if (rotationVectorSensor == null && isGravitySet) {
                    computeOrientationFromGravityAndMag()
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
            currentMagAccuracy = accuracy
            _compassData.value = _compassData.value.copy(accuracy = accuracy)
        }
    }

    private fun computeOrientationFromGravityAndMag() {
        if (SensorManager.getRotationMatrix(rotationMatrix, null, lastGravity, lastMagnetometer)) {
            processRotationMatrix(rotationMatrix)
        }
    }

    private fun processRotationMatrix(matrix: FloatArray) {
        val normalizedRaw = QiblaMathUtils.extractHorizontalHeading(matrix, isCameraMode = false)
        currentFilteredHeading = if (currentFilteredHeading == 0f) {
            normalizedRaw
        } else {
            QiblaMathUtils.lowPassFilter(normalizedRaw, currentFilteredHeading, alpha = 0.14f)
        }

        _compassData.value = CompassSensorData(
            rawHeading = normalizedRaw,
            filteredHeading = currentFilteredHeading,
            accuracy = currentMagAccuracy,
            isAvailable = true
        )
    }
}

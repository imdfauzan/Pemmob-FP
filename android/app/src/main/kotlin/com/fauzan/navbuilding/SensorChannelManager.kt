package com.fauzan.navbuilding

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import kotlin.math.sqrt

/**
 * Manages Android hardware sensor [EventChannel] streams and availability queries.
 * Listeners are only registered while Flutter actively listens and the Activity is resumed.
 */
class SensorChannelManager(
    private val context: Context,
    messenger: BinaryMessenger,
) : MethodChannel.MethodCallHandler {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val controlChannel = MethodChannel(messenger, CHANNEL_CONTROL)
    private val streamHandlers: List<Pair<EventChannel, SensorStreamHandler>>

    init {
        controlChannel.setMethodCallHandler(this)

        streamHandlers = listOf(
            EventChannel(messenger, CHANNEL_STEP_DETECTOR) to SensorStreamHandler(
                sensorType = Sensor.TYPE_STEP_DETECTOR,
                samplingPeriodUs = SensorManager.SENSOR_DELAY_FASTEST,
                mapper = { event ->
                    mapOf(
                        "timestampNs" to event.timestamp,
                        "value" to (event.values.firstOrNull()?.toDouble() ?: 1.0),
                    )
                },
            ),
            EventChannel(messenger, CHANNEL_GAME_ROTATION_VECTOR) to SensorStreamHandler(
                sensorType = Sensor.TYPE_GAME_ROTATION_VECTOR,
                samplingPeriodUs = SensorManager.SENSOR_DELAY_GAME,
                mapper = { event ->
                    val (yawDeg, pitchDeg, rollDeg) = computeOrientationDeg(event.values)
                    mapOf(
                        "timestampNs" to event.timestamp,
                        "yawDeg" to yawDeg,
                        "pitchDeg" to pitchDeg,
                        "rollDeg" to rollDeg,
                    )
                },
            ),
            EventChannel(messenger, CHANNEL_ROTATION_VECTOR) to SensorStreamHandler(
                sensorType = Sensor.TYPE_ROTATION_VECTOR,
                samplingPeriodUs = SensorManager.SENSOR_DELAY_GAME,
                mapper = { event ->
                    val (azimuthDeg, _, _) = computeOrientationDeg(event.values)
                    mapOf(
                        "timestampNs" to event.timestamp,
                        "azimuthDeg" to azimuthDeg,
                        "accuracy" to event.accuracy,
                    )
                },
            ),
            EventChannel(messenger, CHANNEL_PRESSURE) to SensorStreamHandler(
                sensorType = Sensor.TYPE_PRESSURE,
                samplingPeriodUs = SensorManager.SENSOR_DELAY_NORMAL,
                mapper = { event ->
                    mapOf(
                        "timestampNs" to event.timestamp,
                        "hpa" to (event.values.firstOrNull()?.toDouble() ?: 0.0),
                    )
                },
            ),
            EventChannel(messenger, CHANNEL_ACCELEROMETER) to SensorStreamHandler(
                sensorType = Sensor.TYPE_ACCELEROMETER,
                samplingPeriodUs = SensorManager.SENSOR_DELAY_UI,
                mapper = { event ->
                    val x = event.values.getOrElse(0) { 0f }.toDouble()
                    val y = event.values.getOrElse(1) { 0f }.toDouble()
                    val z = event.values.getOrElse(2) { 0f }.toDouble()
                    mapOf(
                        "timestampNs" to event.timestamp,
                        "x" to x,
                        "y" to y,
                        "z" to z,
                        "magnitude" to sqrt(x * x + y * y + z * z),
                    )
                },
            ),
            EventChannel(messenger, CHANNEL_MAGNETIC_FIELD) to SensorStreamHandler(
                sensorType = Sensor.TYPE_MAGNETIC_FIELD,
                samplingPeriodUs = SensorManager.SENSOR_DELAY_UI,
                mapper = { event ->
                    val x = event.values.getOrElse(0) { 0f }.toDouble()
                    val y = event.values.getOrElse(1) { 0f }.toDouble()
                    val z = event.values.getOrElse(2) { 0f }.toDouble()
                    mapOf(
                        "timestampNs" to event.timestamp,
                        "x" to x,
                        "y" to y,
                        "z" to z,
                        "magnitudeUt" to sqrt(x * x + y * y + z * z),
                        "accuracy" to event.accuracy,
                    )
                },
            ),
        )

        for ((channel, handler) in streamHandlers) {
            channel.setStreamHandler(handler)
        }
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "getAvailability" -> result.success(queryAvailability())
            else -> result.notImplemented()
        }
    }

    fun pauseAll() {
        for ((_, handler) in streamHandlers) {
            handler.unregister()
        }
    }

    fun resumeAll() {
        for ((_, handler) in streamHandlers) {
            handler.registerIfListening()
        }
    }

    fun dispose() {
        controlChannel.setMethodCallHandler(null)
        for ((channel, handler) in streamHandlers) {
            handler.unregister()
            channel.setStreamHandler(null)
        }
    }

    private fun queryAvailability(): Map<String, Boolean> {
        return mapOf(
            "stepDetector" to (sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null),
            "gameRotationVector" to (sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) != null),
            "rotationVector" to (sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null),
            "pressure" to (sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE) != null),
            "accelerometer" to (sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null),
            "magneticField" to (sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null),
        )
    }

    private fun computeOrientationDeg(values: FloatArray): Triple<Double, Double, Double> {
        val rotationMatrix = FloatArray(9)
        SensorManager.getRotationMatrixFromVector(rotationMatrix, values)
        val remapped = OrientationMath.remapRotationMatrixForDisplay(
            rotationMatrix,
            currentDisplayRotation(),
        )
        return OrientationMath.extractOrientationDeg(remapped)
    }

    @Suppress("DEPRECATION")
    private fun currentDisplayRotation(): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display.rotation
            } else {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            }
        } catch (_: Throwable) {
            Surface.ROTATION_0
        }
    }

    private inner class SensorStreamHandler(
        private val sensorType: Int,
        private val samplingPeriodUs: Int,
        private val mapper: (SensorEvent) -> Map<String, Any>,
    ) : EventChannel.StreamHandler, SensorEventListener {

        private var eventSink: EventChannel.EventSink? = null
        private var isRegistered = false

        override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
            unregister()
            eventSink = events
            registerIfListening()
        }

        override fun onCancel(arguments: Any?) {
            unregister()
            eventSink = null
        }

        fun registerIfListening() {
            val sink = eventSink ?: return
            if (isRegistered) return

            val sensor = sensorManager.getDefaultSensor(sensorType)
            if (sensor == null) {
                sink.error(
                    "SENSOR_UNAVAILABLE",
                    "Hardware sensor type $sensorType is unavailable on this device.",
                    null,
                )
                return
            }

            val registered = sensorManager.registerListener(this, sensor, samplingPeriodUs)
            if (!registered) {
                sink.error(
                    "SENSOR_REGISTER_FAILED",
                    "Failed to register listener for sensor type $sensorType.",
                    null,
                )
                return
            }
            isRegistered = true
        }

        fun unregister() {
            if (!isRegistered) return
            sensorManager.unregisterListener(this)
            isRegistered = false
        }

        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null) return
            eventSink?.success(mapper(event))
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            // Accuracy is included directly on readings where relevant.
        }
    }

    companion object {
        private const val CHANNEL_CONTROL = "com.fauzan.navbuilding/sensors/control"
        private const val CHANNEL_STEP_DETECTOR = "com.fauzan.navbuilding/sensors/step_detector"
        private const val CHANNEL_GAME_ROTATION_VECTOR =
            "com.fauzan.navbuilding/sensors/game_rotation_vector"
        private const val CHANNEL_ROTATION_VECTOR = "com.fauzan.navbuilding/sensors/rotation_vector"
        private const val CHANNEL_PRESSURE = "com.fauzan.navbuilding/sensors/pressure"
        private const val CHANNEL_ACCELEROMETER = "com.fauzan.navbuilding/sensors/accelerometer"
        private const val CHANNEL_MAGNETIC_FIELD = "com.fauzan.navbuilding/sensors/magnetic_field"
    }
}

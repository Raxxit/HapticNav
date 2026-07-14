package com.example.hapticnav.ui.debug

import android.content.Context
import android.hardware.*
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import kotlin.math.sqrt

class D2DebugFragment : Fragment(), SensorEventListener {

    private lateinit var sensorManager: SensorManager

    private var accelerometer: Sensor? = null
    private var barometer: Sensor? = null
    private var rotationVector: Sensor? = null
    private var stepDetector: Sensor? = null

    private var baselinePressure: Float = 0f
    private var stepCount: Int = 0
    private var lastKnownPressure: Float = 0f

    private lateinit var tvAccel: TextView
    private lateinit var tvPressure: TextView
    private lateinit var tvAltitude: TextView
    private lateinit var tvCompass: TextView
    private lateinit var tvSteps: TextView
    private lateinit var tvSensorAvailability: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = buildDebugLayout(requireContext())

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager

        accelerometer  = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        barometer      = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
        rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        stepDetector   = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

        tvSensorAvailability.text = buildString {
            appendLine("Sensors on this device:")
            appendLine("  Accelerometer: ${if (accelerometer != null) "✓" else "✗ MISSING"}")
            appendLine("  Barometer:     ${if (barometer != null) "✓" else "✗ MISSING — floor detection won't work"}")
            appendLine("  Rotation vec:  ${if (rotationVector != null) "✓" else "✗ MISSING — use TYPE_MAGNETIC_FIELD fallback"}")
            appendLine("  Step detector: ${if (stepDetector != null) "✓" else "✗ MISSING — use accel threshold fallback"}")
        }

        registerSensors()
    }

    private fun registerSensors() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        barometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        rotationVector?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        stepDetector?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt(x*x + y*y + z*z)
                tvAccel.text = "Accel: x=%.2f y=%.2f z=%.2f\nMagnitude: %.2f m/s²"
                    .format(x, y, z, magnitude)
            }

            Sensor.TYPE_PRESSURE -> {
                val currentPressure = event.values[0]
                lastKnownPressure = currentPressure
                tvPressure.text = "Pressure: %.2f hPa".format(currentPressure)

                if (baselinePressure > 0f) {
                    val altitudeDelta = (baselinePressure - currentPressure) * 8.3
                    val floorEstimate = (altitudeDelta / 3.5).toInt()
                    tvAltitude.text = "Δ Altitude: ${"%.1f".format(altitudeDelta)}m  " +
                            "(~${if (floorEstimate >= 0) "+$floorEstimate" else "$floorEstimate"} floors)"
                } else {
                    tvAltitude.text = "Tap 'Set baseline' to enable floor detection"
                }
            }

            Sensor.TYPE_ROTATION_VECTOR -> {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)

                val headingDegrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
                val normalised = (headingDegrees + 360f) % 360f

                val cardinalDirection = when {
                    normalised < 22.5 || normalised >= 337.5 -> "N"
                    normalised < 67.5  -> "NE"
                    normalised < 112.5 -> "E"
                    normalised < 157.5 -> "SE"
                    normalised < 202.5 -> "S"
                    normalised < 247.5 -> "SW"
                    normalised < 292.5 -> "W"
                    else               -> "NW"
                }

                tvCompass.text = "Heading: ${"%.1f".format(normalised)}° ($cardinalDirection)"
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                stepCount++
                tvSteps.text = "Steps since baseline: $stepCount"
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onStop() {
        super.onStop()
        sensorManager.unregisterListener(this)
    }

    private fun buildDebugLayout(context: Context): View {
        val scroll = android.widget.ScrollView(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        scroll.addView(root)

        fun header(text: String) = TextView(context).apply {
            this.text = "── $text ──"
            textSize = 15f
            setPadding(0, 24, 0, 8)
            root.addView(this)
        }

        header("SENSOR AVAILABILITY")
        tvSensorAvailability = TextView(context).apply {
            text = "Checking..."
            textSize = 12f
            root.addView(this)
        }

        header("ACCELEROMETER")
        tvAccel = TextView(context).apply {
            text = "Waiting for data..."
            root.addView(this)
        }

        header("BAROMETER")
        tvPressure = TextView(context).apply {
            text = "Waiting for data..."
            root.addView(this)
        }
        tvAltitude = TextView(context).apply {
            text = "Set a baseline first"
            root.addView(this)
        }
        Button(context).apply {
            text = "Set pressure baseline (= I'm here)"
            setOnClickListener {
                stepCount = 0
                tvSteps.text = "Steps since baseline: 0"
                baselinePressure = lastKnownPressure
                tvAltitude.text = "Baseline set at %.2f hPa".format(baselinePressure)
            }
            root.addView(this)
        }

        header("COMPASS (ROTATION VECTOR)")
        tvCompass = TextView(context).apply {
            text = "Waiting for data..."
            root.addView(this)
        }

        header("STEP DETECTOR")
        tvSteps = TextView(context).apply {
            text = "Steps since baseline: 0"
            root.addView(this)
        }

        return scroll
    }
}

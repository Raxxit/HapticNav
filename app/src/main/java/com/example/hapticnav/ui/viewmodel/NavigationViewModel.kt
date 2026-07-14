package com.example.hapticnav.ui.viewmodel

import android.content.Context
import android.hardware.*
import androidx.lifecycle.*
import com.example.hapticnav.data.*
import com.example.hapticnav.di.AppModule
import com.example.hapticnav.gps.*
import com.example.hapticnav.haptic.HapticNavigationService
import com.example.hapticnav.navigation.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class NavigationViewModel(
    private val appModule: AppModule
) : ViewModel() {

    private val context: Context = appModule.context

    // ── Repositories (D1 owns these) ────────────────────────
    private val locationAverager = LocationAverager(context)

    // ── Sensor manager (D2 feeds into this) ─────────────────
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    // ── Exposed state — fragments observe these ──────────────
    private val _direction = MutableStateFlow(Direction.STRAIGHT)
    val direction: StateFlow<Direction> = _direction.asStateFlow()

    private val _distanceMetres = MutableStateFlow(0.0)
    val distanceMetres: StateFlow<Double> = _distanceMetres.asStateFlow()

    private val _compassHeading = MutableStateFlow(0f)
    val compassHeading: StateFlow<Float> = _compassHeading.asStateFlow()

    private val _currentLocation = MutableStateFlow<LatLng?>(null)
    val currentLocation: StateFlow<LatLng?> = _currentLocation.asStateFlow()

    // Save screen status — "Averaging...", "Saved!", error messages
    private val _saveStatus = MutableStateFlow<SaveStatus>(SaveStatus.Idle)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    // Floor delta for indoor mode (D2 fills this in)
    private val _floorDelta = MutableStateFlow(0)
    val floorDelta: StateFlow<Int> = _floorDelta.asStateFlow()

    // Room flows — auto-update when DB changes
    val savedLocations: Flow<List<SavedLocation>> =
        appModule.savedLocationDao.getAllLocations()
    val savedPaths: Flow<List<SavedPath>> =
        appModule.savedPathDao.getAllPaths()

    // ── Internal state ───────────────────────────────────────
    private var targetLocation: SavedLocation? = null
    private var isNavigating = false
    private var savedBaselinePressure: Float = 0f
    private var gpsJob: Job? = null
    private var sensorJob: Job? = null

    // ── COMPASS SENSOR ───────────────────────────────────────
    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                val rotMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotMatrix, orientation)
                val heading = Math.toDegrees(orientation[0].toDouble()).toFloat()
                _compassHeading.value = (heading + 360f) % 360f
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    // ── PUBLIC API ───────────────────────────────────────────

    fun startGpsNavigation(location: SavedLocation) {
        stopNavigation()
        targetLocation = location
        savedBaselinePressure = location.pressureHpa
        isNavigating = true
        startCompassSensor()

        gpsJob = viewModelScope.launch {
            appModule.gpsRepository.liveLocation().collect { currentPos: LatLng ->
                _currentLocation.value = currentPos
                updateNavigationFor(currentPos, compassHeading.value)
            }
        }

        viewModelScope.launch {
            appModule.sensorRepository.pressure.collect { currentPressure ->
                if (savedBaselinePressure > 0f) {
                    _floorDelta.value = appModule.sensorRepository.floorDelta(
                        savedBaselinePressure, currentPressure
                    )
                }
            }
        }
    }

    suspend fun saveCurrentLocation(label: String, mode: NavigationMode): Long {
        _saveStatus.value = SaveStatus.Averaging

        val averaged = locationAverager.averagedLocation()
            ?: run {
                _saveStatus.value = SaveStatus.Error("Could not get GPS fix. Are you outdoors?")
                return -1L
            }

        val entity = SavedLocation(
            label = label,
            mode = mode,
            latitude = averaged.latitude,
            longitude = averaged.longitude,
            compassBearing = _compassHeading.value,
            pressureHpa = appModule.lastKnownPressure,
            stepCount = appModule.lastKnownStepCount
        )
        val id = appModule.savedLocationDao.insert(entity)
        _saveStatus.value = SaveStatus.Saved
        return id
    }

    fun stopNavigation() {
        gpsJob?.cancel()
        gpsJob = null
        sensorManager.unregisterListener(sensorListener)
        HapticNavigationService.stop(context)
        _saveStatus.value = SaveStatus.Idle
    }

    suspend fun deleteLocation(location: SavedLocation) =
        appModule.savedLocationDao.delete(location)

    suspend fun deletePath(path: SavedPath) =
        appModule.savedPathDao.delete(path)

    fun startPathRecording(label: String) {
        // Stub for Week 2/3 path recording
        _saveStatus.value = SaveStatus.Idle
    }

    fun stopPathRecording() {
        // Stub for Week 2/3 path recording
        _saveStatus.value = SaveStatus.Saved
    }

    fun startPathRetracing(path: SavedPath) {
        // Stub for Week 2/3 path retracing
        isNavigating = true
    }

    // ── PRIVATE HELPERS ──────────────────────────────────────

    private fun updateNavigationFor(currentPos: LatLng, heading: Float) {
        val target = targetLocation ?: return
        val targetPos = LatLng(target.latitude, target.longitude)

        val distance = BearingCalculator.distanceMetres(currentPos, targetPos)
        _distanceMetres.value = distance

        val direction = DirectionClassifier.classify(
            currentPosition = currentPos,
            targetPosition = targetPos,
            compassHeadingDegrees = heading
        )
        _direction.value = direction

        HapticNavigationService.updateDirection(context, direction)
    }

    private fun startCompassSensor() {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)?.let {
            sensorManager.registerListener(
                sensorListener, it, SensorManager.SENSOR_DELAY_UI
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopNavigation()
    }
}

package com.example.hapticnav.ui.viewmodel

import android.content.Context
import androidx.lifecycle.*
import com.example.hapticnav.data.*
import com.example.hapticnav.di.AppModule
import com.example.hapticnav.gps.LocationAverager
import com.example.hapticnav.haptic.HapticNavigationService
import com.example.hapticnav.navigation.*
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class NavigationViewModel(
    private val appModule: AppModule
) : ViewModel() {

    private val context: Context = appModule.context
    private val locationAverager = LocationAverager(context)

    // ── Exposed state ─────────────────────────────────────────
    private val _direction = MutableStateFlow(Direction.STRAIGHT)
    val direction: StateFlow<Direction> = _direction.asStateFlow()

    private val _distanceMetres = MutableStateFlow(0.0)
    val distanceMetres: StateFlow<Double> = _distanceMetres.asStateFlow()

    private val _compassHeading = MutableStateFlow(0f)
    val compassHeading: StateFlow<Float> = _compassHeading.asStateFlow()

    private val _currentLocation = MutableStateFlow<LatLng?>(null)
    val currentLocation: StateFlow<LatLng?> = _currentLocation.asStateFlow()

    private val _saveStatus = MutableStateFlow<SaveStatus>(SaveStatus.Idle)
    val saveStatus: StateFlow<SaveStatus> = _saveStatus.asStateFlow()

    private val _floorDelta = MutableStateFlow(0)
    val floorDelta: StateFlow<Int> = _floorDelta.asStateFlow()

    // Room flows
    val savedLocations: Flow<List<SavedLocation>> =
        appModule.savedLocationDao.getAllLocations()
    val savedPaths: Flow<List<SavedPath>> =
        appModule.savedPathDao.getAllPaths()

    // ── Internal state ────────────────────────────────────────
    private companion object {
        const val STEP_LENGTH_M = 0.75  // average adult stride length in metres
    }

    private var targetLocation: SavedLocation? = null
    private var navigationJob: Job? = null
    private var pressureJob: Job? = null

    // Path recording state
    private var recordingPathId: Long = -1L
    private var waypointIndex: Int = 0

    // ── Always-on sensors ─────────────────────────────────────
    init {
        viewModelScope.launch {
            appModule.sensorRepository.compass.collect { heading ->
                _compassHeading.value = heading
            }
        }
        viewModelScope.launch {
            appModule.sensorRepository.pressure.collect { p ->
                appModule.lastKnownPressure = p
            }
        }
        viewModelScope.launch {
            appModule.sensorRepository.stepCount.collect { steps ->
                appModule.lastKnownStepCount = steps
            }
        }
    }

    // ── PUBLIC API ────────────────────────────────────────────

    fun startGpsNavigation(location: SavedLocation) {
        stopNavigation()
        targetLocation = location
        HapticNavigationService.start(context)

        navigationJob = viewModelScope.launch {
            appModule.gpsRepository.liveLocation().collect { pos ->
                _currentLocation.value = pos
                updateNavigationFor(pos, _compassHeading.value)
            }
        }

        pressureJob = viewModelScope.launch {
            val baseline = location.pressureHpa
            if (baseline > 0f) {
                appModule.sensorRepository.pressure.collect { p ->
                    _floorDelta.value =
                        appModule.sensorRepository.floorDelta(baseline, p)
                }
            }
        }
    }

    fun startIndoorNavigation(location: SavedLocation) {
        stopNavigation()
        targetLocation = location
        HapticNavigationService.start(context)

        navigationJob = viewModelScope.launch {
            var estimatedPos: LatLng? = null
            var lastStepCount = -1

            // GPS: opportunistic correction whenever a fix is available indoors.
            // Runs concurrently with the step-counter collector below.
            launch {
                appModule.gpsRepository.liveLocation().collect { pos ->
                    estimatedPos = pos
                    _currentLocation.value = pos
                }
            }

            // Step counter: primary position source indoors.
            // Each step advances the estimated position by STEP_LENGTH_M
            // in the current compass direction.
            appModule.sensorRepository.stepCount.collect { steps ->
                if (lastStepCount < 0) {
                    lastStepCount = steps          // establish baseline on first reading
                } else {
                    val delta = steps - lastStepCount
                    if (delta > 0) {
                        lastStepCount = steps
                        val current = estimatedPos
                        if (current != null) {
                            estimatedPos = deadReckon(
                                from      = current,
                                headingDeg = _compassHeading.value,
                                distanceM  = delta * STEP_LENGTH_M
                            )
                        }
                    }
                }
                estimatedPos?.let { updateNavigationFor(it, _compassHeading.value) }
            }
        }

        pressureJob = viewModelScope.launch {
            val baseline = location.pressureHpa
            if (baseline > 0f) {
                appModule.sensorRepository.pressure.collect { p ->
                    _floorDelta.value =
                        appModule.sensorRepository.floorDelta(baseline, p)
                }
            }
        }
    }

    suspend fun saveCurrentLocation(label: String, mode: NavigationMode): Long {
        _saveStatus.value = SaveStatus.Averaging

        val averaged = locationAverager.averagedLocation()
            ?: run {
                _saveStatus.value =
                    SaveStatus.Error("Could not get GPS fix. Are you outdoors?")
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
        navigationJob?.cancel()
        navigationJob = null
        pressureJob?.cancel()
        pressureJob = null
        HapticNavigationService.stop(context)
        _saveStatus.value = SaveStatus.Idle
    }

    suspend fun deleteLocation(location: SavedLocation) =
        appModule.savedLocationDao.delete(location)

    suspend fun deletePath(path: SavedPath) {
        appModule.pathWaypointDao.deleteForPath(path.id)
        appModule.savedPathDao.delete(path)
    }

    // ── PATH RECORDING ────────────────────────────────────────

    fun startPathRecording(label: String) {
        stopNavigation()
        waypointIndex = 0
        recordingPathId = -1L

        navigationJob = viewModelScope.launch {
            recordingPathId = appModule.savedPathDao.insert(
                SavedPath(label = label, waypointCount = 0)
            )
            appModule.gpsRepository.liveLocation().collect { pos ->
                appModule.pathWaypointDao.insert(
                    PathWaypoint(
                        pathId = recordingPathId,
                        sequenceIndex = waypointIndex++,
                        latitude = pos.latitude,
                        longitude = pos.longitude
                    )
                )
            }
        }
    }

    suspend fun stopPathRecording() {
        navigationJob?.cancel()
        navigationJob = null
        if (recordingPathId >= 0L && waypointIndex > 0) {
            appModule.savedPathDao.updateWaypointCount(recordingPathId, waypointIndex)
        }
        _saveStatus.value = SaveStatus.Saved
    }

    // ── PATH RETRACING ────────────────────────────────────────

    fun startPathRetracing(path: SavedPath) {
        stopNavigation()
        HapticNavigationService.start(context)

        navigationJob = viewModelScope.launch {
            val waypoints = appModule.pathWaypointDao
                .getWaypointsForPath(path.id)
                .first()

            if (waypoints.isEmpty()) return@launch

            var waypointIdx = 0

            appModule.gpsRepository.liveLocation().collect { pos ->
                _currentLocation.value = pos
                val target = waypoints[waypointIdx]
                val targetPos = LatLng(target.latitude, target.longitude)

                _distanceMetres.value =
                    BearingCalculator.distanceMetres(pos, targetPos)

                val direction = DirectionClassifier.classify(
                    currentPosition = pos,
                    targetPosition = targetPos,
                    compassHeadingDegrees = _compassHeading.value
                )
                _direction.value = direction
                HapticNavigationService.updateDirection(context, direction)

                if (direction == Direction.ARRIVED) {
                    waypointIdx++
                    if (waypointIdx >= waypoints.size) {
                        stopNavigation()  // final waypoint reached
                    }
                }
            }
        }
    }

    // ── PRIVATE HELPERS ───────────────────────────────────────

    private fun updateNavigationFor(pos: LatLng, heading: Float) {
        val target = targetLocation ?: return
        val targetPos = LatLng(target.latitude, target.longitude)

        _distanceMetres.value = BearingCalculator.distanceMetres(pos, targetPos)

        val direction = DirectionClassifier.classify(
            currentPosition = pos,
            targetPosition = targetPos,
            compassHeadingDegrees = heading
        )
        _direction.value = direction
        HapticNavigationService.updateDirection(context, direction)

        if (direction == Direction.ARRIVED) {
            stopNavigation()
        }
    }

    // Advances a position by distanceM metres along headingDeg (0 = north, 90 = east).
    private fun deadReckon(from: LatLng, headingDeg: Float, distanceM: Double): LatLng {
        val earthR    = 6_371_000.0
        val bearingRad = Math.toRadians(headingDeg.toDouble())
        val latRad    = Math.toRadians(from.latitude)
        val lngRad    = Math.toRadians(from.longitude)
        val newLat = latRad + (distanceM / earthR) * cos(bearingRad)
        val newLng = lngRad + (distanceM / earthR) * sin(bearingRad) / cos(latRad)
        return LatLng(Math.toDegrees(newLat), Math.toDegrees(newLng))
    }

    override fun onCleared() {
        super.onCleared()
        stopNavigation()
    }
}
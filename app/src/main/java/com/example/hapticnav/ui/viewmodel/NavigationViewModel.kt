package com.example.hapticnav.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hapticnav.data.NavigationMode
import com.example.hapticnav.data.SavedLocation
import com.example.hapticnav.di.AppModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NavigationViewModel(private val appModule: AppModule) : ViewModel() {

    val savedLocations: StateFlow<List<SavedLocation>> = appModule.savedLocationDao
        .getAll()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _direction = MutableStateFlow("N")
    val direction: StateFlow<String> = _direction

    private val _distanceMetres = MutableStateFlow(0.0)
    val distanceMetres: StateFlow<Double> = _distanceMetres

    private val _compassHeading = MutableStateFlow(0.0)
    val compassHeading: StateFlow<Double> = _compassHeading

    suspend fun saveCurrentLocation(label: String, mode: NavigationMode) {
        // Stub for saving location
        val newLocation = SavedLocation(label = label, mode = mode)
        appModule.savedLocationDao.insert(newLocation)
    }

    fun startGpsNavigation(location: SavedLocation) {
        // Stub for starting navigation
    }
}

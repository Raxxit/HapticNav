package com.example.hapticnav.di

import android.content.Context
import com.example.hapticnav.data.HapticNavDatabase
import com.example.hapticnav.gps.GpsRepository
import com.example.hapticnav.gps.SensorRepository

class AppModule(val context: Context) {

    // Repositories
    val gpsRepository = GpsRepository(context)
    val sensorRepository = SensorRepository(context)

    // Shared sensor state updated by D2 in Week 2
    var lastKnownPressure: Float = 0f
    var lastKnownStepCount: Int = 0

    // Single instance of the database
    val database: HapticNavDatabase by lazy {
        HapticNavDatabase.getInstance(context)
    }

    // DAOs — derived from the database
    val savedLocationDao by lazy { database.savedLocationDao() }
    val savedPathDao by lazy { database.savedPathDao() }
    val pathWaypointDao by lazy { database.pathWaypointDao() }
}

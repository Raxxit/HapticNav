package com.example.hapticnav.di

import android.content.Context
import com.example.hapticnav.data.HapticNavDatabase

class AppModule(private val context: Context) {

    // Single instance of the database
    val database: HapticNavDatabase by lazy {
        HapticNavDatabase.getInstance(context)
    }

    // DAOs — derived from the database
    val savedLocationDao by lazy { database.savedLocationDao() }
    val savedPathDao by lazy { database.savedPathDao() }
    val pathWaypointDao by lazy { database.pathWaypointDao() }
}

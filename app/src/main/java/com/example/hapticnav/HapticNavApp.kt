package com.example.hapticnav

import android.app.Application
import com.example.hapticnav.di.AppModule

class HapticNavApp : Application() {

    // Lazily initialised singletons — pass appModule to ViewModels
    // via a ViewModelFactory (see AppModule below)
    lateinit var appModule: AppModule

    override fun onCreate() {
        super.onCreate()
        appModule = AppModule(this)
    }
}

package com.example.hapticnav.haptic

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.example.hapticnav.navigation.Direction

class HapticNavigationService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun stop(context: Context) {
            val intent = Intent(context, HapticNavigationService::class.java)
            context.stopService(intent)
        }

        fun updateDirection(context: Context, direction: Direction) {
            // Placeholder for updating service with new direction
            // Implementation will follow in Week 3
        }
    }
}

package com.example.hapticnav.haptic

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.hapticnav.navigation.Direction

class HapticNavigationService : Service() {

    private lateinit var hapticDispatcher: HapticDispatcher

    override fun onCreate() {
        super.onCreate()
        hapticDispatcher = HapticDispatcher(this)
        instance = this
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onDestroy() {
        super.onDestroy()
        hapticDispatcher.cancel()
        instance = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Haptic Navigation",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Haptic Navigation Active")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "haptic_nav_channel"
        private const val NOTIFICATION_ID = 1

        // Weak reference to the running instance — set in onCreate,
        // cleared in onDestroy. Lets static helpers dispatch without
        // a Binder or broadcast overhead.
        @Volatile
        private var instance: HapticNavigationService? = null

        fun start(context: Context) {
            val intent = Intent(context, HapticNavigationService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            instance?.hapticDispatcher?.cancel()
            context.stopService(Intent(context, HapticNavigationService::class.java))
        }

        fun updateDirection(context: Context, direction: Direction) {
            instance?.hapticDispatcher?.dispatch(direction)
        }
    }
}
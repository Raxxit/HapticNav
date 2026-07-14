package com.example.hapticnav.haptic

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.hapticnav.navigation.Direction

class HapticDispatcher(context: Context) {

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    fun dispatch(direction: Direction) {
        val effect = when (direction) {
            Direction.STRAIGHT -> createStraightEffect()
            Direction.LEFT -> createLeftEffect()
            Direction.RIGHT -> createRightEffect()
            Direction.ARRIVED -> createArrivedEffect()
        }
        vibrator.vibrate(effect)
    }

    fun cancel() {
        vibrator.cancel()
    }

    private fun createStraightEffect(): VibrationEffect {
        // STRAIGHT: single calm long pulse
        return VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    private fun createLeftEffect(): VibrationEffect {
        // LEFT: two distinct short pulses
        val timings = longArrayOf(0, 150, 100, 150)
        val amplitudes = intArrayOf(0, 255, 0, 255)
        return VibrationEffect.createWaveform(timings, amplitudes, -1)
    }

    private fun createRightEffect(): VibrationEffect {
        // RIGHT: three short pulses
        val timings = longArrayOf(0, 100, 100, 100, 100, 100)
        val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255)
        return VibrationEffect.createWaveform(timings, amplitudes, -1)
    }

    private fun createArrivedEffect(): VibrationEffect {
        // ARRIVED: rapid burst
        val timings = longArrayOf(0, 50, 50, 50, 50, 50, 50, 50, 50, 50)
        val amplitudes = intArrayOf(0, 255, 0, 255, 0, 255, 0, 255, 0, 255)
        return VibrationEffect.createWaveform(timings, amplitudes, -1)
    }
}

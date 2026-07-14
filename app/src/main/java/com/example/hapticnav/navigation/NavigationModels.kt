package com.example.hapticnav.navigation

import kotlin.math.*

data class LatLng(val latitude: Double, val longitude: Double)

object BearingCalculator {
    fun distanceMetres(start: LatLng, end: LatLng): Double {
        val r = 6371000.0 // Earth radius in meters
        val lat1 = Math.toRadians(start.latitude)
        val lat2 = Math.toRadians(end.latitude)
        val deltaLat = Math.toRadians(end.latitude - start.latitude)
        val deltaLng = Math.toRadians(end.longitude - start.longitude)

        val a = sin(deltaLat / 2).pow(2) +
                cos(lat1) * cos(lat2) *
                sin(deltaLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun bearingDegrees(start: LatLng, end: LatLng): Float {
        val lat1 = Math.toRadians(start.latitude)
        val lat2 = Math.toRadians(end.latitude)
        val deltaLng = Math.toRadians(end.longitude - start.longitude)

        val y = sin(deltaLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLng)
        val bearing = atan2(y, x)
        return ((Math.toDegrees(bearing) + 360) % 360).toFloat()
    }

    fun average(samples: List<LatLng>): LatLng {
        if (samples.isEmpty()) return LatLng(0.0, 0.0)
        return LatLng(
            samples.map { it.latitude }.average(),
            samples.map { it.longitude }.average()
        )
    }
}

object DirectionClassifier {
    fun classify(
        currentPosition: LatLng,
        targetPosition: LatLng,
        compassHeadingDegrees: Float
    ): Direction {
        val distance = BearingCalculator.distanceMetres(currentPosition, targetPosition)
        if (distance < 5.0) return Direction.ARRIVED

        val targetBearing = BearingCalculator.bearingDegrees(currentPosition, targetPosition)
        // Relative angle: how much user needs to turn
        var relativeAngle = (targetBearing - compassHeadingDegrees + 360) % 360

        return when {
            relativeAngle < 30 || relativeAngle > 330 -> Direction.STRAIGHT
            relativeAngle < 180 -> Direction.RIGHT
            else -> Direction.LEFT
        }
    }
}

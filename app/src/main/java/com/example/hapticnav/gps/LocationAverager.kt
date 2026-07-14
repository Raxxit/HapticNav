package com.example.hapticnav.gps

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.*
import com.example.hapticnav.navigation.LatLng
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class LocationAverager(context: Context) {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun averagedLocation(
        sampleCount: Int = 5,
        intervalMs: Long = 2_000L
    ): LatLng? {
        val samples = mutableListOf<LatLng>()

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            intervalMs
        ).build()

        val result = withTimeoutOrNull(sampleCount * intervalMs + 5_000L) {
            repeat(sampleCount) {
                val fix = awaitSingleFix(request) ?: return@withTimeoutOrNull null
                samples.add(fix)
            }
            samples
        }

        return if (result.isNullOrEmpty()) null
        else LatLng(
            result.sumOf { it.latitude } / result.size,
            result.sumOf { it.longitude } / result.size
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun awaitSingleFix(request: LocationRequest): LatLng? =
        suspendCancellableCoroutine { cont ->
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    fusedClient.removeLocationUpdates(this)
                    val loc = result.lastLocation
                    if (loc != null) {
                        cont.resume(LatLng(loc.latitude, loc.longitude))
                    } else {
                        cont.resume(null)
                    }
                }
            }
            // FIX: Looper.getMainLooper() instead of null
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        cont.invokeOnCancellation { fusedClient.removeLocationUpdates(callback) }

        }
}

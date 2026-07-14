package com.example.hapticnav.ui.debug

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.*
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.gms.location.*
import com.example.hapticnav.haptic.HapticDispatcher
import com.example.hapticnav.navigation.Direction

class D1DebugFragment : Fragment() {

    // ── GPS ──────────────────────────────────────────────────
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    // ── Haptic ───────────────────────────────────────────────
    private lateinit var hapticDispatcher: HapticDispatcher

    // ── UI refs ───────────────────────────────────────────────
    private lateinit var tvGpsStatus: TextView
    private lateinit var tvLat: TextView
    private lateinit var tvLng: TextView
    private lateinit var tvAccuracy: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Build layout programmatically so D1 doesn't need to
        // touch XML files — D3 owns those.
        return buildDebugLayout(requireContext())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        hapticDispatcher = HapticDispatcher(requireContext())
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        // Wire up GPS
        setupLocationCallback()
        startGpsIfPermitted()
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return

                tvGpsStatus.text = "GPS: Active ✓"
                tvLat.text = "Lat: ${"%.6f".format(location.latitude)}"
                tvLng.text = "Lng: ${"%.6f".format(location.longitude)}"
                tvAccuracy.text = "Accuracy: ±${"%.1f".format(location.accuracy)}m"
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGpsIfPermitted() {
        val hasPermission = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            tvGpsStatus.text = "GPS: Permission denied"
            return
        }

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            2_000L  // 2 second interval
        ).build()

        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback,
            null
        )
    }

    private fun fireHaptic(direction: Direction) {
        hapticDispatcher.dispatch(direction)
    }

    override fun onStop() {
        super.onStop()
        fusedLocationClient.removeLocationUpdates(locationCallback)
        hapticDispatcher.cancel()
    }

    private fun buildDebugLayout(context: Context): View {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        // GPS status section
        TextView(context).apply {
            text = "── GPS DEBUG ──"
            textSize = 16f
            setPadding(0, 0, 0, 16)
            root.addView(this)
        }

        tvGpsStatus = TextView(context).apply {
            text = "GPS: waiting..."
            textSize = 14f
            root.addView(this)
        }
        tvLat = TextView(context).apply { text = "Lat: —"; root.addView(this) }
        tvLng = TextView(context).apply { text = "Lng: —"; root.addView(this) }
        tvAccuracy = TextView(context).apply {
            text = "Accuracy: —"
            setPadding(0, 0, 0, 32)
            root.addView(this)
        }

        // Haptic test section
        TextView(context).apply {
            text = "── HAPTIC DEBUG ──"
            textSize = 16f
            setPadding(0, 0, 0, 16)
            root.addView(this)
        }

        listOf(
            "Test STRAIGHT" to Direction.STRAIGHT,
            "Test LEFT"     to Direction.LEFT,
            "Test RIGHT"    to Direction.RIGHT,
            "Test ARRIVED"  to Direction.ARRIVED
        ).forEach { (label, direction) ->
            Button(context).apply {
                text = label
                setOnClickListener { fireHaptic(direction) }
                root.addView(this)
            }
        }

        return root
    }
}

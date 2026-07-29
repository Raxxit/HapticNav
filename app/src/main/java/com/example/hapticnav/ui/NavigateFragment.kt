package com.example.hapticnav.ui

import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.hapticnav.HapticNavApp
import com.example.hapticnav.R
import com.example.hapticnav.ui.viewmodel.NavigationViewModel
import com.example.hapticnav.ui.viewmodel.NavigationViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NavigateFragment : Fragment() {

    private val viewModel: NavigationViewModel by activityViewModels {
        val app = requireActivity().application as HapticNavApp
        NavigationViewModelFactory(app.appModule)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_navigate, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val tvDirection = view.findViewById<TextView>(R.id.tv_direction)
        val tvDistance  = view.findViewById<TextView>(R.id.tv_distance)
        val tvHeading   = view.findViewById<TextView>(R.id.tv_heading)

        // Collect the live StateFlows from the ViewModel
        lifecycleScope.launch {
            viewModel.direction.collectLatest { dir ->
                tvDirection.text = "Direction: $dir"
            }
        }
        lifecycleScope.launch {
            viewModel.distanceMetres.collectLatest { dist ->
                tvDistance.text = "Distance: ${"%.1f".format(dist)}m"
            }
        }
        lifecycleScope.launch {
            viewModel.compassHeading.collectLatest { heading ->
                tvHeading.text = "Heading: ${"%.0f".format(heading)}°"
            }
        }
    }
}

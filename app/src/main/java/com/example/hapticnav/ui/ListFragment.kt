package com.example.hapticnav.ui

import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.hapticnav.HapticNavApp
import com.example.hapticnav.R
import com.example.hapticnav.data.NavigationMode
import com.example.hapticnav.data.SavedLocation
import com.example.hapticnav.data.SavedPath
import com.example.hapticnav.ui.viewmodel.NavigationViewModel
import com.example.hapticnav.ui.viewmodel.NavigationViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ListFragment : Fragment() {

    private val viewModel: NavigationViewModel by activityViewModels {
        val app = requireActivity().application as HapticNavApp
        NavigationViewModelFactory(app.appModule)
    }

    private lateinit var tabGroup: RadioGroup
    private lateinit var listView: ListView
    private lateinit var tvEmpty: TextView

    private var currentLocations: List<SavedLocation> = emptyList()
    private var currentPaths: List<SavedPath> = emptyList()
    private var showingLocations = true

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_list, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tabGroup = view.findViewById(R.id.tab_group)
        listView = view.findViewById(R.id.lv_locations)
        tvEmpty  = view.findViewById(R.id.tv_empty)

        tabGroup.setOnCheckedChangeListener { _, checkedId ->
            showingLocations = checkedId == R.id.rb_locations
            refreshList()
        }

        listView.setOnItemClickListener { _, _, index, _ ->
            if (showingLocations) {
                val location = currentLocations[index]
                when (location.mode) {
                    NavigationMode.INDOOR -> viewModel.startIndoorNavigation(location)
                    else                  -> viewModel.startGpsNavigation(location)
                }
                findNavController().navigate(R.id.action_list_to_navigate)
            } else {
                val path = currentPaths[index]
                viewModel.startPathRetracing(path)
                findNavController().navigate(R.id.action_list_to_navigate)
            }
        }

        listView.setOnItemLongClickListener { _, _, index, _ ->
            val label = if (showingLocations)
                currentLocations[index].label
            else
                currentPaths[index].label

            AlertDialog.Builder(requireContext())
                .setTitle("Delete \"$label\"?")
                .setPositiveButton("Delete") { _, _ ->
                    lifecycleScope.launch {
                        if (showingLocations) {
                            viewModel.deleteLocation(currentLocations[index])
                        } else {
                            viewModel.deletePath(currentPaths[index])
                        }
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
            true
        }

        lifecycleScope.launch {
            viewModel.savedLocations.collectLatest { locations ->
                currentLocations = locations
                if (showingLocations) refreshList()
            }
        }

        lifecycleScope.launch {
            viewModel.savedPaths.collectLatest { paths ->
                currentPaths = paths
                if (!showingLocations) refreshList()
            }
        }
    }

    private fun refreshList() {
        if (showingLocations) {
            val labels = currentLocations.map { loc ->
                val modeIcon = when (loc.mode) {
                    NavigationMode.GPS    -> "🚗"
                    NavigationMode.INDOOR -> "📍"
                    NavigationMode.PATH   -> "🗺"
                }
                "$modeIcon ${loc.label}"
            }
            listView.adapter = ArrayAdapter(
                requireContext(), android.R.layout.simple_list_item_1, labels
            )
            tvEmpty.visibility = if (labels.isEmpty()) View.VISIBLE else View.GONE
        } else {
            val labels = currentPaths.map { path ->
                "🗺 ${path.label}  (${path.waypointCount} waypoints)"
            }
            listView.adapter = ArrayAdapter(
                requireContext(), android.R.layout.simple_list_item_1, labels
            )
            tvEmpty.visibility = if (labels.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}
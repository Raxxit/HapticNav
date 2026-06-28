package com.example.hapticnav.ui

import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.hapticnav.HapticNavApp
import com.example.hapticnav.R
import com.example.hapticnav.data.SavedLocation
import com.example.hapticnav.ui.viewmodel.NavigationViewModel
import com.example.hapticnav.ui.viewmodel.NavigationViewModelFactory
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ListFragment : Fragment() {

    private val viewModel: NavigationViewModel by viewModels {
        val app = requireActivity().application as HapticNavApp
        NavigationViewModelFactory(app.appModule)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_list, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val listView = view.findViewById<ListView>(R.id.lv_locations)

        lifecycleScope.launch {
            viewModel.savedLocations.collectLatest { locations ->
                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_list_item_1,
                    locations.map { "${it.label} (${it.mode.name})" }
                )
                listView.adapter = adapter

                listView.setOnItemClickListener { _, _, index, _ ->
                    val selected = locations[index]
                    viewModel.startGpsNavigation(selected)
                    findNavController().navigate(R.id.action_list_to_navigate)
                }
            }
        }
    }
}

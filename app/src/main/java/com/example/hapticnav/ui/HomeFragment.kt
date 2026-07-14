package com.example.hapticnav.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.hapticnav.R
import com.example.hapticnav.data.NavigationMode

class HomeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_home, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Navigate to SaveFragment with the chosen mode bundled as an argument
        view.findViewById<Button>(R.id.btn_parking).setOnClickListener {
            navigateToSave(NavigationMode.GPS)
        }
        view.findViewById<Button>(R.id.btn_object).setOnClickListener {
            navigateToSave(NavigationMode.INDOOR)
        }
        view.findViewById<Button>(R.id.btn_path).setOnClickListener {
            navigateToSave(NavigationMode.PATH)
        }
        view.findViewById<Button>(R.id.btn_list).setOnClickListener {
            findNavController().navigate(R.id.action_home_to_list)
        }
        view.findViewById<Button>(R.id.btn_debug)?.setOnClickListener {
            findNavController().navigate(R.id.debugFragment)
        }
        view.findViewById<Button>(R.id.btn_debug2)?.setOnClickListener {
            findNavController().navigate(R.id.debug2Fragment)
        }
    }

    private fun navigateToSave(mode: NavigationMode) {
        val bundle = Bundle().apply { putString("mode", mode.name) }
        findNavController().navigate(R.id.action_home_to_save, bundle)
    }
}

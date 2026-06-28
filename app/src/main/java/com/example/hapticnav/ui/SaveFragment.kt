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
import com.example.hapticnav.data.NavigationMode
import com.example.hapticnav.ui.viewmodel.NavigationViewModel
import com.example.hapticnav.ui.viewmodel.NavigationViewModelFactory
import kotlinx.coroutines.launch

class SaveFragment : Fragment() {

    private val mode: NavigationMode by lazy {
        NavigationMode.valueOf(requireArguments().getString("mode", "GPS"))
    }

    private val viewModel: NavigationViewModel by viewModels {
        val app = requireActivity().application as HapticNavApp
        NavigationViewModelFactory(app.appModule)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_save, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val labelInput = view.findViewById<EditText>(R.id.et_label)
        val saveButton = view.findViewById<Button>(R.id.btn_save)
        val statusText = view.findViewById<TextView>(R.id.tv_status)

        statusText.text = "Mode: ${mode.name}"

        saveButton.setOnClickListener {
            val label = labelInput.text.toString().ifBlank { "Unnamed" }
            saveButton.isEnabled = false
            statusText.text = "Averaging GPS samples..."

            lifecycleScope.launch {
                viewModel.saveCurrentLocation(label, mode)
                statusText.text = "Saved!"
                findNavController().popBackStack()
            }
        }
    }
}

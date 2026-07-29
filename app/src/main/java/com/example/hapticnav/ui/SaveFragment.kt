package com.example.hapticnav.ui

import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.hapticnav.HapticNavApp
import com.example.hapticnav.R
import com.example.hapticnav.data.NavigationMode
import com.example.hapticnav.ui.viewmodel.NavigationViewModel
import com.example.hapticnav.ui.viewmodel.NavigationViewModelFactory
import com.example.hapticnav.ui.viewmodel.SaveStatus
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SaveFragment : Fragment() {

    private val mode: NavigationMode by lazy {
        NavigationMode.valueOf(requireArguments().getString("mode", "GPS"))
    }

    private val viewModel: NavigationViewModel by activityViewModels {
        val app = requireActivity().application as HapticNavApp
        NavigationViewModelFactory(app.appModule)
    }

    private lateinit var etLabel: EditText
    private lateinit var btnSave: Button
    private lateinit var btnStopPath: Button
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_save, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        etLabel    = view.findViewById(R.id.et_label)
        btnSave    = view.findViewById(R.id.btn_save)
        btnStopPath = view.findViewById(R.id.btn_stop_path)
        tvStatus   = view.findViewById(R.id.tv_status)
        progressBar = view.findViewById(R.id.progress_bar)

        when (mode) {
            NavigationMode.GPS -> {
                tvStatus.text = "Ready to save car location"
                btnSave.text = "Save car spot"
                btnStopPath.isVisible = false
            }
            NavigationMode.INDOOR -> {
                tvStatus.text = "Stand at the object location, then save"
                btnSave.text = "Save object location"
                btnStopPath.isVisible = false
            }
            NavigationMode.PATH -> {
                tvStatus.text = "Walk your path — tap Stop when done"
                btnSave.text = "Start recording path"
                btnStopPath.isVisible = false
            }
        }

        btnSave.setOnClickListener {
            val label = etLabel.text.toString().ifBlank { defaultLabel() }

            when (mode) {
                NavigationMode.PATH -> {
                    lifecycleScope.launch {
                        viewModel.startPathRecording(label)
                        btnSave.isVisible = false
                        btnStopPath.isVisible = true
                        tvStatus.text = "Recording path... walk now"
                    }
                }
                else -> {
                    lifecycleScope.launch {
                        viewModel.saveCurrentLocation(label, mode)
                    }
                }
            }
        }

        btnStopPath.setOnClickListener {
            lifecycleScope.launch {
                viewModel.stopPathRecording()
            }
        }

        lifecycleScope.launch {
            viewModel.saveStatus.collectLatest { status ->
                when (status) {
                    is SaveStatus.Idle -> {
                        progressBar.isVisible = false
                        btnSave.isEnabled = true
                    }
                    is SaveStatus.Averaging -> {
                        progressBar.isVisible = true
                        btnSave.isEnabled = false
                        tvStatus.text = "Averaging GPS (10 seconds)..."
                    }
                    is SaveStatus.Saved -> {
                        progressBar.isVisible = false
                        tvStatus.text = "Saved!"
                        kotlinx.coroutines.delay(800)
                        findNavController().popBackStack()
                    }
                    is SaveStatus.Error -> {
                        progressBar.isVisible = false
                        btnSave.isEnabled = true
                        tvStatus.text = "Error: ${status.message}"
                    }
                }
            }
        }
    }

    private fun defaultLabel(): String = when (mode) {
        NavigationMode.GPS    -> "My car"
        NavigationMode.INDOOR -> "Object"
        NavigationMode.PATH   -> "Path"
    }
}
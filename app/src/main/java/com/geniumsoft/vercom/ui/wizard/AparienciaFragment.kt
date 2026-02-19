package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentAparienciaBinding

/**
 * An example full-screen fragment that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
class AparienciaFragment : Fragment() {

    private var _binding: FragmentAparienciaBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAparienciaBinding.inflate(inflater, container, false)
        return binding.root // 👈 solo devuelve el layout de este fragment
    }



    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setDarkMode(isChecked)
        }
        binding.btnSiguiente.setOnClickListener {
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 5
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
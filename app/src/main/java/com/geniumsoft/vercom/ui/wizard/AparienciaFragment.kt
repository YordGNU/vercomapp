package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.core.utils.ThemePreferences
import com.geniumsoft.vercom.databinding.FragmentAparienciaBinding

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
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Inicializar estado visual basado en lo guardado o el ViewModel
        val isDark = viewModel.darkMode.value ?: ThemePreferences.isDarkMode(requireContext())
        updateVisualSelection(isDark)

        // Observar cambios en el ViewModel
        viewModel.darkMode.observe(viewLifecycleOwner) { enabled ->
            val darkMode = enabled == true
            updateVisualSelection(darkMode)
            
            // Solo aplicar si es diferente para evitar recreaciones infinitas o crasheos de ciclo de vida
            val currentMode = AppCompatDelegate.getDefaultNightMode()
            val targetMode = if (darkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            
            if (currentMode != targetMode) {
                ThemePreferences.setDarkMode(requireContext(), darkMode)
                AppCompatDelegate.setDefaultNightMode(targetMode)
            }
        }

        binding.imgLight.setOnClickListener { viewModel.setDarkMode(false) }
        binding.imgDark.setOnClickListener { viewModel.setDarkMode(true) }

        binding.btnAtras.setOnClickListener {
            val viewPager = (requireActivity() as WizardActivity).binding.viewPagerWizard
            val posicionActual = viewPager.currentItem

            if (posicionActual > 0) {
                viewPager.currentItem = posicionActual - 1
            }
        }

        binding.btnSiguiente.setOnClickListener {
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 5
        }
    }

    private fun updateVisualSelection(darkMode: Boolean) {
        if (darkMode) {
            binding.imgDark.alpha = 1f
            binding.imgLight.alpha = 0.4f
            binding.iconSelectedDark.visibility = View.VISIBLE
            binding.iconSelectedLight.visibility = View.GONE
        } else {
            binding.imgLight.alpha = 1f
            binding.imgDark.alpha = 0.4f
            binding.iconSelectedLight.visibility = View.VISIBLE
            binding.iconSelectedDark.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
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

        // Aplicar tema guardado al entrar
        ThemePreferences.applyTheme(requireContext())

        // Inicializar estado visual
        marcarSeleccion(ThemePreferences.isDarkMode(requireContext()))

        // Observar cambios en el ViewModel
        viewModel.darkMode.observe(viewLifecycleOwner) { enabled ->
            marcarSeleccion(enabled == true)
            ThemePreferences.setDarkMode(requireContext(), enabled == true)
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

    private fun marcarSeleccion(darkMode: Boolean) {
        // Aplicar apariencia
        if (darkMode) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            binding.imgDark.alpha = 1f
            binding.imgLight.alpha = 0.4f
            binding.iconSelectedDark.visibility = View.VISIBLE
            binding.iconSelectedLight.visibility = View.GONE
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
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
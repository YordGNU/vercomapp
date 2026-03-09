package com.geniumsoft.vercom.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import com.geniumsoft.vercom.databinding.FragmentSettingsBinding
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import dagger.hilt.android.AndroidEntryPoint
import androidx.core.widget.doAfterTextChanged

@AndroidEntryPoint
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefsHelper: PreferencesHelper

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        prefsHelper = PreferencesHelper(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Inicializar valores desde el helper
        binding.switchTheme.isChecked = prefsHelper.darkMode
        binding.inputApiUrl.setText(prefsHelper.apiUrl)
        binding.inputPuntoVenta.setText(prefsHelper.puntoVentaNombre)
        binding.inputOperador.setText(prefsHelper.operadorInicial)

        // Listener para tema
        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            prefsHelper.darkMode = isChecked
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
            requireActivity().overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        }

        // Guardar otros ajustes en tiempo real
        binding.inputApiUrl.doAfterTextChanged {
            prefsHelper.apiUrl = it.toString()
        }

        binding.inputPuntoVenta.doAfterTextChanged {
            prefsHelper.puntoVentaNombre = it.toString()
        }

        binding.inputOperador.doAfterTextChanged {
            prefsHelper.operadorInicial = it.toString()
        }

        // Botón guardar (opcional, si quieres persistir manualmente)
        binding.btnGuardar.setOnClickListener {
            prefsHelper.apiUrl = binding.inputApiUrl.text.toString()
            prefsHelper.puntoVentaNombre = binding.inputPuntoVenta.text.toString()
            prefsHelper.operadorInicial = binding.inputOperador.text.toString()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
package com.geniumsoft.vercom.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import com.geniumsoft.vercom.databinding.FragmentSettingsBinding
import dagger.hilt.android.AndroidEntryPoint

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

        setupUI()
        setupListeners()
    }

    private fun setupUI() {
        // Inicializar valores desde el helper
        binding.switchTheme.isChecked = prefsHelper.darkMode
        binding.inputApiUrl.setText(prefsHelper.apiUrl)
        binding.switchOffline.isChecked = prefsHelper.offlineMode
        binding.inputPuntoVenta.setText(prefsHelper.puntoVentaNombre)
        binding.inputOperador.setText(prefsHelper.operadorInicial)
        binding.switchSync.isChecked = prefsHelper.autoSync
        binding.switchNotifications.isChecked = prefsHelper.notificationsEnabled
    }

    private fun setupListeners() {
        // Listener para tema
        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            val targetMode = if (isChecked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
                prefsHelper.darkMode = isChecked
                AppCompatDelegate.setDefaultNightMode(targetMode)
            }
        }

        // Listener para modo offline
        binding.switchOffline.setOnCheckedChangeListener { _, isChecked ->
            prefsHelper.offlineMode = isChecked
            if (isChecked) {
                Toast.makeText(requireContext(), "Modo Offline activado", Toast.LENGTH_SHORT).show()
            }
        }

        // Sincronización y Notificaciones
        binding.switchSync.setOnCheckedChangeListener { _, isChecked ->
            prefsHelper.autoSync = isChecked
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            prefsHelper.notificationsEnabled = isChecked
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

        // Limpiar caché
        binding.btnClearCache.setOnClickListener {
            prefsHelper.clearCache()
            Toast.makeText(requireContext(), "Caché limpiada", Toast.LENGTH_SHORT).show()
        }

        // Botón guardar manual
        binding.btnGuardar.setOnClickListener {
            val url = binding.inputApiUrl.text.toString()
            val pv = binding.inputPuntoVenta.text.toString()
            val op = binding.inputOperador.text.toString()

            prefsHelper.apiUrl = url
            prefsHelper.puntoVentaNombre = pv
            prefsHelper.operadorInicial = op

            Toast.makeText(requireContext(), "Configuración guardada correctamente", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

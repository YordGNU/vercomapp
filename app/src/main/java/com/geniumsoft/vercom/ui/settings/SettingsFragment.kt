package com.geniumsoft.vercom.ui.settings

import android.content.Context
import android.os.Bundle
import android.transition.AutoTransition
import android.transition.Fade
import android.transition.TransitionManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.databinding.FragmentSettingsBinding
import dagger.hilt.android.AndroidEntryPoint
import androidx.core.content.edit
@AndroidEntryPoint
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)

        // Inicializar valores
        binding.switchTheme.isChecked = prefs.getBoolean("darkMode", false)
        binding.inputApiUrl.setText(prefs.getString("apiUrl", ""))
        binding.inputPuntoVenta.setText(prefs.getString("puntoVenta", ""))
        binding.inputOperador.setText(prefs.getString("operadorInicial", ""))

        // Listener para tema
        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit { putBoolean("darkMode", isChecked) }
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )
            requireActivity().overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
        }

        // Guardar otros ajustes
        binding.btnGuardar.setOnClickListener {
            prefs.edit {
                putString("apiUrl", binding.inputApiUrl.text.toString())
                putString("puntoVenta", binding.inputPuntoVenta.text.toString())
                putString("operadorInicial", binding.inputOperador.text.toString())
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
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

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        val root: View = binding.root

        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        val darkMode = prefs.getBoolean("darkMode", false)

        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->

            val rootView = requireActivity().window.decorView.rootView
            val fade = Fade(Fade.IN)
            fade.duration = 300
            TransitionManager.beginDelayedTransition(rootView as ViewGroup, fade)

            // Guardar preferencia
            prefs.edit { putBoolean("darkMode", isChecked) }

            // Cambiar ícono
            binding.icTheme.setImageResource(
                if (isChecked) R.drawable.ic_theme_nigth else R.drawable.ic_theme_light
            )

            // Cambiar modo
            AppCompatDelegate.setDefaultNightMode(
                if (isChecked) AppCompatDelegate.MODE_NIGHT_YES
                else AppCompatDelegate.MODE_NIGHT_NO
            )

            // Animación entre Activities (fade in/out)
            requireActivity().overridePendingTransition(
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )

        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
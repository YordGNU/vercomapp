package com.geniumsoft.vercom

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.geniumsoft.vercom.WizardActivity.Companion.AUTO_HIDE
import com.geniumsoft.vercom.WizardActivity.Companion.AUTO_HIDE_DELAY_MILLIS
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import com.geniumsoft.vercom.databinding.ActivityWizardBinding
import com.geniumsoft.vercom.ui.wizard.AparienciaFragment
import com.geniumsoft.vercom.ui.wizard.ApiConfigFragment
import com.geniumsoft.vercom.ui.wizard.BienvenidaFragment
import com.geniumsoft.vercom.ui.wizard.ConfirmacionFragment
import com.geniumsoft.vercom.ui.wizard.OperadorFragment
import com.geniumsoft.vercom.ui.wizard.PermisosFragment
import com.geniumsoft.vercom.ui.wizard.PuntoVentaFragment
import com.geniumsoft.vercom.ui.wizard.SincronizarFragment
import com.geniumsoft.vercom.ui.wizard.WizardViewModel
import dagger.hilt.android.AndroidEntryPoint

/**
 * An example full-screen activity that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
@AndroidEntryPoint
class WizardActivity : AppCompatActivity() {

    private val viewModel: WizardViewModel by viewModels()
    lateinit var binding: ActivityWizardBinding
    private val hideHandler = Handler(Looper.myLooper()!!)
    private var isFullscreen: Boolean = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN)
        binding = ActivityWizardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        isFullscreen = true
        val viewPager = binding.viewPagerWizard
        // Deshabilitar swipe manual
        viewPager.isUserInputEnabled = false
        val adapter = WizardAdapter(this)
        binding.viewPagerWizard.adapter = adapter
        // Bloquear swipe
        binding.viewPagerWizard.isUserInputEnabled = false
        // TabLayout como indicador visual
        binding.dotsIndicator.attachTo(binding.viewPagerWizard)
    }

    fun finalizarWizard(
        apiUrl: String,
        darkMode: Boolean,
        offlineMode: Boolean,
        operador: String,
        puntoVentaID: Int,
        puntoVentaNombre: String
    ) {
        val prefsHelper = PreferencesHelper(this)

        prefsHelper.apiUrl = apiUrl
        prefsHelper.darkMode = darkMode
        prefsHelper.offlineMode = offlineMode
        prefsHelper.operadorInicial = operador
        prefsHelper.puntoVentaId = puntoVentaID
        prefsHelper.puntoVentaNombre = puntoVentaNombre
        prefsHelper.firstRun = false

        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    companion object {
        /**
         * Whether or not the system UI should be auto-hidden after
         * [AUTO_HIDE_DELAY_MILLIS] milliseconds.
         */
        private const val AUTO_HIDE = true

        /**
         * If [AUTO_HIDE] is set, the number of milliseconds to wait after
         * user interaction before hiding the system UI.
         */
        private const val AUTO_HIDE_DELAY_MILLIS = 3000

        /**
         * Some older devices needs a small delay between UI widget updates
         * and a change of the status and navigation bar.
         */
        private const val UI_ANIMATION_DELAY = 300
    }

    class WizardAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {

        override fun getItemCount() = 8 // Bienvenida, API, Apariencia, Operador, PuntoVenta, Confirmación

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> BienvenidaFragment()
                1 -> ApiConfigFragment()
                2 -> PuntoVentaFragment()
                3 -> OperadorFragment()
                4 -> AparienciaFragment()
                5 -> PermisosFragment()
                6 -> ConfirmacionFragment()
                7-> SincronizarFragment()
                else -> BienvenidaFragment()
            }
        }
    }
}
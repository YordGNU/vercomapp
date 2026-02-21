package com.geniumsoft.vercom.ui.wizard

import android.R
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.data.remote.RetrofitClient
import com.geniumsoft.vercom.data.remote.api.ApiService
import com.geniumsoft.vercom.databinding.FragmentPuntoVentaBinding
import kotlinx.coroutines.launch

/**
 * An example full-screen fragment that shows and hides the system UI (i.e.
 * status bar and navigation/system bar) with user interaction.
 */
class PuntoVentaFragment : Fragment() {

    private var _binding: FragmentPuntoVentaBinding? = null
    private lateinit var api: ApiService
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPuntoVentaBinding.inflate(inflater, container, false)
        return binding.root // 👈 solo devuelve el layout de este fragment
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        cargarPuntosVenta()
        binding.btnSiguiente.setOnClickListener {
            val punto = binding.txtPuntoVenta.text.toString()
            viewModel.setPuntoVenta(punto)
            (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 3
        }
    }

    private fun cargarPuntosVenta() {
        lifecycleScope.launch {
            try {
                val lista = RetrofitClient.api.getPuntosVenta()

                val sugerencias = lista.map { "${it.id} - ${it.nombre}" }

                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    sugerencias
                )

                binding.txtPuntoVenta.setAdapter(adapter)
                binding.txtPuntoVenta.threshold = 1

            } catch (ex: Exception) {
                Log.e("PV", "Error cargando puntos de venta", ex)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
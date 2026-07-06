package com.geniumsoft.vercom.ui.wizard

import android.content.Intent
import android.graphics.PorterDuff
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.MainActivity
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.databinding.FragmentSincronizarBinding

class SincronizarFragment : Fragment() {

    private var _binding: FragmentSincronizarBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSincronizarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Productos
        viewModel.productosApi.observe(viewLifecycleOwner) { lista ->
            if (lista.isNotEmpty()) {
                binding.txtInfoProductos.text = "Pendientes a sincronizar: ${lista.size}"
                binding.iconCheckProductos.visibility = View.VISIBLE
            } else {
                binding.txtInfoProductos.text = "Modo offline: no se descargaron productos"
                binding.iconCheckProductos.visibility = View.GONE
            }
        }

        // Categorías
        viewModel.categoriasApi.observe(viewLifecycleOwner) { lista ->
            if (lista.isNotEmpty()) {
                binding.txtInfoCategorias.text = "Pendientes a sincronizar: ${lista.size}"
                binding.iconCheckCategorias.visibility = View.VISIBLE
            } else {
                binding.txtInfoCategorias.text = "Modo offline: no se descargaron categorías"
                binding.iconCheckCategorias.visibility = View.GONE
            }
        }

        // Categorías
        viewModel.unidadApi.observe(viewLifecycleOwner) { lista ->
            if (lista.isNotEmpty()) {
                binding.txtInfoUnidades.text = "Pendientes a sincronizar: ${lista.size}"
                binding.iconCheckUnidades.visibility = View.VISIBLE
            } else {
                binding.txtInfoUnidades.text = "Modo offline: no se descargaron unidades"
                binding.iconCheckUnidades.visibility = View.GONE
            }
        }

        viewModel.operadores.observe(viewLifecycleOwner) { lista ->
           /* if (lista.isNotEmpty()) {
                binding.txtInfoOperadores.text = "Pendientes a sincronizar: ${lista.size}"
                binding.iconCheckOperadores.visibility = View.VISIBLE
            } else {
                binding.txtInfoOperadores.text = "Modo offline: no se descargaron operadores"
                binding.iconCheckOperadores.visibility = View.GONE
            }*/
        }

        binding.btnSincronizarTodo.setOnClickListener {
            val wizardActivity = requireActivity() as WizardActivity
            binding.progressBar.visibility = View.VISIBLE
            binding.progressBar.progress = 0
            binding.txtInfo.text = "Sincronizando datos..."

            viewModel.sincronizarTodo(
                onProgress = { progreso ->
                    binding.progressBar.progress = progreso
                },
                onFinish = {
                    binding.iconCheckProductos.setImageResource(R.drawable.ic_check_circle)
                    binding.iconCheckCategorias.setImageResource(R.drawable.ic_check_circle)
                    binding.iconCheckUnidades.setImageResource(R.drawable.ic_check_circle)
                   // binding.iconCheckOperadores.setImageResource(R.drawable.ic_check_circle)

                    binding.imgProducto.setColorFilter(
                        ContextCompat.getColor(requireContext(), R.color.vercom_success_light),
                        PorterDuff.Mode.SRC_IN
                    )
                    binding.imgCategoria.setColorFilter(
                        ContextCompat.getColor(requireContext(), R.color.vercom_success_light),
                        PorterDuff.Mode.SRC_IN
                    )
                    binding.imgUnidades.setColorFilter(
                        ContextCompat.getColor(requireContext(), R.color.vercom_success_light),
                        PorterDuff.Mode.SRC_IN
                    )
                  /*  binding.imgOperador.setColorFilter(
                        ContextCompat.getColor(requireContext(), R.color.vercom_success_light),
                        PorterDuff.Mode.SRC_IN
                    )*/

                    binding.txtInfoProductos.text = "Sincronizado correctamente"
                    binding.txtInfoCategorias.text = "Sincronizado correctamente"
                    binding.txtInfoUnidades.text = "Sincronizado correctamente"
                   // binding.txtInfoOperadores.text = "Sincronizado correctamente"

                    binding.txtInfo.text = "✅ Sincronización completada"

                    Toast.makeText(requireContext(), "Datos sincronizados correctamente", Toast.LENGTH_LONG).show()

                    wizardActivity.finalizarWizard(
                        apiUrl = viewModel.apiUrl.value ?: "",
                        darkMode = viewModel.darkMode.value ?: false,
                        operador = viewModel.operador.value ?: "",
                        puntoVentaID = viewModel.puntoVentaId.value?:0,
                        puntoVentaNombre = viewModel.puntoVentaNombre.value?:"",
                        offlineMode = viewModel.offlineMode.value?: false
                    )
                }
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
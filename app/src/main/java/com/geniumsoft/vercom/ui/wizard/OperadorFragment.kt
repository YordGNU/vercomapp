package com.geniumsoft.vercom.ui.wizard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.geniumsoft.vercom.WizardActivity
import com.geniumsoft.vercom.core.utils.SecurityUtils
import com.geniumsoft.vercom.data.local.entities.Usuario
import com.geniumsoft.vercom.databinding.FragmentOperadorBinding

class OperadorFragment : Fragment() {

    private var _binding: FragmentOperadorBinding? = null
    private val binding get() = _binding!!
    private val viewModel: WizardViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOperadorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.offlineMode.observe(viewLifecycleOwner) { isOffline ->
            if (isOffline) {
                binding.layoutOnline.visibility = View.GONE
                binding.layoutOffline.visibility = View.VISIBLE
            } else {
                binding.layoutOnline.visibility = View.VISIBLE
                binding.layoutOffline.visibility = View.GONE
                cargarOperadoresOnline()
            }
        }

        binding.btnAtras.setOnClickListener {
            val viewPager = (requireActivity() as WizardActivity).binding.viewPagerWizard
            val posicionActual = viewPager.currentItem
            if (posicionActual > 0) {
                viewPager.currentItem = posicionActual - 1
            }
        }

        binding.btnSiguiente.setOnClickListener {
            if (viewModel.offlineMode.value == true) {
                manejarSiguienteOffline()
            } else {
                manejarSiguienteOnline()
            }
        }
    }

    private fun cargarOperadoresOnline() {
        binding.txtEstadoCarga.text = "Cargando operadores del punto..."
        binding.progressOperadores.visibility = View.VISIBLE

        viewModel.operadores.observe(viewLifecycleOwner) { lista ->
            binding.progressOperadores.visibility = View.GONE
            if (lista.isNullOrEmpty()) {
                binding.txtEstadoCarga.text = "⚠️ No se pudieron cargar los operadores"
            } else {
                binding.txtEstadoCarga.text = "✅ Operadores sincronizados"
                val adapter = ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_dropdown_item,
                    lista.map { "${it.userID} - ${it.userName}" }
                )
                binding.etOperador.setAdapter(adapter)
                binding.etOperador.setOnClickListener { binding.etOperador.showDropDown() }
                binding.etOperador.setOnItemClickListener { _, _, position, _ ->
                    val seleccionado = lista[position]
                    viewModel.setOperador(seleccionado.userName)
                    // También podríamos guardar el ID si el ViewModel lo requiere
                }
            }
        }
    }

    private fun manejarSiguienteOnline() {
        val operador = binding.etOperador.text.toString()
        if (operador.isBlank()) {
            binding.tilOperador.error = "Seleccione un operador"
            return
        }
        binding.tilOperador.error = null
        val nombreSeleccionado = operador.split(" - ").getOrNull(1)
        if (nombreSeleccionado == null) {
            binding.tilOperador.error = "Formato inválido"
            return
        }
        viewModel.setOperador(nombreSeleccionado)
        (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 4
    }

    private fun manejarSiguienteOffline() {
        val username = binding.etLocalUser.text.toString().trim()
        val password = binding.etLocalPass.text.toString().trim()

        if (username.isEmpty()) {
            binding.tilLocalUser.error = "Ingrese un usuario"
            return
        }
        if (password.isEmpty()) {
            binding.tilLocalPass.error = "Ingrese una contraseña"
            return
        }

        val nuevoUsuario = Usuario(
            userName = username,
            password = SecurityUtils.hashPassword(password),
            isApproved = true,
            inactive = false,
            roleName = "ADMIN"
        )
        
        viewModel.crearUsuarioLocal(nuevoUsuario)
        viewModel.setOperador(username)
        
        (requireActivity() as WizardActivity).binding.viewPagerWizard.currentItem = 4
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

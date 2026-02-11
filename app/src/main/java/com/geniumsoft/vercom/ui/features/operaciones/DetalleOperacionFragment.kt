package com.geniumsoft.vercom.ui.features.operaciones

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.core.view.children
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.databinding.FragmentDetalleOperacionBinding
import com.geniumsoft.vercom.databinding.ItemDetalleOperacionBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DetalleOperacionFragment : Fragment() {

    private var _binding: FragmentDetalleOperacionBinding? = null
    private val binding get() = _binding!!

    private val viewModel: OperacionViewModel by viewModels()
    private lateinit var adapter: DetalleOperacionAdapter

    object Notification {

        fun show(
            context: Context,
            title: String,
            message: String,
            type: TipoNotificacion
        ) {
            NotificacionHelper(context, title, message, type).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetalleOperacionBinding.inflate(inflater, container, false)

        // Adapter especializado para edición
        adapter = DetalleOperacionAdapter(viewModel)

        adapter.onEliminarClick = { detalle ->
            val dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.view_confirmacion, null)

            val dialog = Dialog(requireContext())
            dialog.setContentView(dialogView)
            dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

            // Configurar título y mensaje dinámico
            dialogView.findViewById<TextView>(R.id.tvTitle).text = "Confirmar"
            dialogView.findViewById<TextView>(R.id.tvMessage).text =
                "¿Desea eliminar el producto '${detalle.nombreProducto}' de la operación?"

            // Botón confirmar
            dialogView.findViewById<MaterialButton>(R.id.btnConfDone).setOnClickListener {
                viewModel.eliminarProducto(detalle)
                dialog.dismiss()
            }

            // Botón cancelar
            dialogView.findViewById<MaterialButton>(R.id.btnConfCancel).setOnClickListener {
                dialog.dismiss()
            }

            dialog.show()
        }

        binding.rvProductsDetail.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@DetalleOperacionFragment.adapter
        }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Recibir operacionId desde argumentos
        val operacionId = arguments?.getInt("operacionId") ?: -1
        if (operacionId != -1) {
            viewModel.cargarOperacion(operacionId)
        }

        observarViewModel()

        binding.btnSync.setOnClickListener {
            if (operacionId != -1) {
              // viewModel.sincronizarOperacion(operacionId)
            }
        }

        binding.btnDelete.setOnClickListener {
            if (operacionId != -1) {
                mostrarDialogoEliminarOperacion()
            }
        }


        binding.btnGuardarOperacion.setOnClickListener {
            viewModel.confirmarActualizacion()
        }

        configurarNotificaciones()
    }

    private fun observarViewModel() {
        viewModel.estaCerrada.observe(viewLifecycleOwner){ cerrada ->
          configurarUI(cerrada)
        }

        // Datos generales de la operación
        viewModel.operacion.observe(viewLifecycleOwner) { op ->
            if (op != null) {
                binding.txtTipoOperacion.text =
                    viewModel.getTipoOperacionByID(op.tipoOperacionId ?: 0)
                binding.txtFecha.text = op.fecha.toString()
            } else {
                // ✅ Evitas NullPointerException
                binding.txtTipoOperacion.text = ""
                binding.txtFecha.text = ""
            }
        }

        // Lista de detalles (productos)
        viewModel.productos.observe(viewLifecycleOwner) { lista ->
            binding.rvProductsDetail.post {
                adapter.submitList(lista)
            }
        }

        // Resumen (subtotal, IVA, total)
        viewModel.resumen.observe(viewLifecycleOwner) { r ->
            binding.textTotalProductos.text = r.totalProductos.toString()
            binding.textTotal.text = "$" + String.format("%.2f", r.subtotal)
        }


        // Notificaciones (SweetAlert o tu NotificationHelper)
        configurarNotificaciones()
    }
    private fun configurarUI(turnoCerrado: Boolean) {
        if (turnoCerrado) {
            // 🔹 Deshabilitar botones
            binding.btnGuardarOperacion.isEnabled = false
            binding.btnDelete.isEnabled = false
            // 🔹 Deshabilitar edición en campos
            binding.rvProductsDetail.isEnabled = false
            // 🔹 Aplicar color gris a todo el contenido
            binding.root.alpha = 0.5f
        } else {
            // 🔹 Habilitar normalmente
            binding.btnGuardarOperacion.isEnabled = true
            binding.btnDelete.isEnabled = true
            binding.rvProductsDetail.isEnabled = true
            binding.root.alpha = 1f
        }
    }

    private fun configurarNotificaciones() {
        viewModel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                Notification.show(
                    requireContext(),
                    title = it.tipo.name,
                    message = it.mensaje,
                    type = it.tipo
                )
                // ✅ limpiar desde el NotificationManager
                viewModel.notificationManager.limpiar()
            }
        }
    }

    private fun mostrarDialogoEliminarOperacion() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.view_confirmacion, null)

        val dialog = Dialog(requireContext())
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvTitle).text = "Eliminar operación"
        dialogView.findViewById<TextView>(R.id.tvMessage).text =
            "¿Está seguro que desea eliminar la operación completa y todos sus detalles asociados?"

        dialogView.findViewById<MaterialButton>(R.id.btnConfDone).setOnClickListener {
            viewModel.eliminarOperacion()
            dialog.dismiss()
            // ✅ Redirigir al fragment principal
            findNavController().navigate(R.id.action_detallesOperacion_to_nav_operaciones)
        }
        dialogView.findViewById<MaterialButton>(R.id.btnConfCancel).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    class DetalleOperacionAdapter(
        private val viewModel: OperacionViewModel
    ) : ListAdapter<OperacionDetalle, DetalleOperacionAdapter.ViewHolder>(DiffDetalleCallback()) {

        // Listener para eliminar
        var onEliminarClick: ((OperacionDetalle) -> Unit)? = null

        inner class ViewHolder(val binding: ItemDetalleOperacionBinding) :
            RecyclerView.ViewHolder(binding.root) {

            init {
                // Listener de foco (solo una vez)
                binding.txtCantidad.setOnFocusChangeListener { _, hasFocus ->
                    val detalle = getItem(bindingAdapterPosition)
                    if (hasFocus) {
                        viewModel.onEditarCantidadStart(detalle.productoId)
                    } else {
                        val cantidad = binding.txtCantidad.text.toString().toDoubleOrNull() ?: 1.0
                        viewModel.actualizarCantidad(detalle.productoId, cantidad)
                        viewModel.onEditarCantidadEnd(detalle.productoId)
                    }
                }

                // Listener IME (solo una vez)
                binding.txtCantidad.setOnEditorActionListener { _, actionId, _ ->
                    if (actionId == EditorInfo.IME_ACTION_DONE) {
                        val detalle = getItem(bindingAdapterPosition)
                        val cantidad = binding.txtCantidad.text.toString().toDoubleOrNull() ?: 1.0
                        viewModel.actualizarCantidad(detalle.productoId, cantidad)
                        binding.txtCantidad.clearFocus()
                        val imm = binding.root.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.hideSoftInputFromWindow(binding.txtCantidad.windowToken, 0)
                        true
                    } else false
                }

                // Botón +
                binding.btnMas.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    viewModel.incrementarCantidad(detalle.productoId)
                }

                // Botón -
                binding.btnMenos.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    viewModel.decrementarCantidad(detalle.productoId)
                }

                binding.swTanfer.setOnClickListener {
                    var isTranfer = binding.swTanfer.isChecked
                    var detalle = getItem(bindingAdapterPosition)
                    detalle.metodoPago = isTranfer
                }

                binding.btnEliminar.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    onEliminarClick?.invoke(detalle)
                }
            }

            fun bind(detalle: OperacionDetalle) {
                binding.txtNombre.text = detalle.nombreProducto
                binding.txtPrecio.text = "Precio: $${"%.2f".format(detalle.precioUnitario)}"
                binding.txtCantidad.setText(detalle.cantidad.toInt().toString())
                binding.txtImporte.text = "Importe: $${"%.2f".format(detalle.importe)}"
                if(viewModel.operacion.value?.tipoOperacionId == 2){
                    binding.swTanfer.isEnabled = true
                }
                if(viewModel.estaCerrada.value == true){
                    binding.btnMas.isEnabled = false
                    binding.btnMenos.isEnabled = false
                    binding.btnEliminar.isEnabled = false
                    binding.swTanfer.isEnabled = false
                    binding.txtCantidad.isEnabled = false
                }

                if(detalle.metodoPago == true){
                    binding.swTanfer.isChecked = true
                }
                // Imagen si existe
                if (!detalle.productoImg.isNullOrEmpty()) {
                    val bitmap = Utils.decodeBitmapCorrigiendoOrientacion(detalle.productoImg, 200)
                    binding.imgProducto.setImageBitmap(bitmap)
                }
            }

            fun bindPayloads(payload: Bundle) {
                payload.getDouble("cantidad", -1.0).takeIf { it >= 0 }?.let {
                    binding.txtCantidad.setText(it.toInt().toString())
                }
                payload.getDouble("importe", -1.0).takeIf { it >= 0 }?.let {
                    binding.txtImporte.text = "Importe: $${"%.2f".format(it)}"
                }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemDetalleOperacionBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return ViewHolder(binding)
        }
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(getItem(position))
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: MutableList<Any>) {
            if (payloads.isNotEmpty()) {
                val bundle = payloads[0] as Bundle
                holder.bindPayloads(bundle)
            } else {
                onBindViewHolder(holder, position)
            }
        }    }

    class DiffDetalleCallback : DiffUtil.ItemCallback<OperacionDetalle>() {
        override fun areItemsTheSame(oldItem: OperacionDetalle, newItem: OperacionDetalle): Boolean {
            return oldItem.productoId == newItem.productoId
        }

        override fun areContentsTheSame(oldItem: OperacionDetalle, newItem: OperacionDetalle): Boolean {
            return oldItem == newItem
        }

        override fun getChangePayload(oldItem: OperacionDetalle, newItem: OperacionDetalle): Any? {
            val diff = Bundle()

            if (oldItem.cantidad != newItem.cantidad) {
                diff.putDouble("cantidad", newItem.cantidad)
            }

            if (oldItem.importe != newItem.importe) {
                diff.putDouble("importe", newItem.importe)
            }
            return if (diff.isEmpty) null else diff
        }
    }
}
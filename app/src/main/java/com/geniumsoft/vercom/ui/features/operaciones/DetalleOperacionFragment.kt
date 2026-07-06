package com.geniumsoft.vercom.ui.features.operaciones

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.children
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.databinding.FragmentDetalleOperacionBinding
import com.geniumsoft.vercom.databinding.ItemDetalleOperacionBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.google.android.material.button.MaterialButton
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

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
                viewModel.eliminarProducto(detalle.productoId, detalle.metodoPago)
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
        configurarBuscador()
        configurarBotones()

       /* binding.btnSync.setOnClickListener {
            if (operacionId != -1) {
              // viewModel.sincronizarOperacion(operacionId)
            }
        }*/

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
        if (!turnoCerrado) {
            binding.btnGuardarOperacion.isEnabled = true
            binding.btnDelete.isEnabled = true
            binding.rvProductsDetail.isEnabled = true
        }
    }

    @OptIn(FlowPreview::class)
    private fun configurarBuscador() {
        val adapterDropdown = ArrayAdapter<Producto>(
            requireContext(),
            R.layout.simple_producto_list,
            mutableListOf()
        )
        binding.autoBuscarProducto.setAdapter(adapterDropdown)

        binding.autoBuscarProducto.setOnItemClickListener { _, _, position, _ ->
            val productoSeleccionado = adapterDropdown.getItem(position)
            binding.autoBuscarProducto.setText(productoSeleccionado.toString(), false)
            viewModel.setProductoSeleccionado(productoSeleccionado)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            callbackFlow<String> {
                val watcher = binding.autoBuscarProducto.addTextChangedListener { texto ->
                    trySend(texto?.toString()?.trim().orEmpty())
                }
                awaitClose { binding.autoBuscarProducto.removeTextChangedListener(watcher) }
            }
                .debounce(300) // 🔹 aquí sí tiene sentido
                .distinctUntilChanged()
                .collectLatest { query ->
                    viewModel.buscarProducto(query).collectLatest { productos ->
                        adapterDropdown.clear()
                        adapterDropdown.addAll(productos)
                        adapterDropdown.notifyDataSetChanged()

                        if (productos.isNotEmpty()) {
                            binding.autoBuscarProducto.post {
                                binding.autoBuscarProducto.showDropDown()
                            }
                        }
                    }
                }
        }
    }


    private fun configurarBotones(){
        binding.btnAgregarProducto.setOnClickListener {
            val producto = viewModel.productoSeleccionado.value
            val cantidadTexto = binding.editCantidad.text?.toString()?.trim()
            val cantidad = cantidadTexto?.toDoubleOrNull()

            if (producto == null) {
                Toast.makeText(
                    requireContext(),
                    "Debe seleccionar un producto válido de la lista",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            if (cantidad == null || cantidad <= 0) {
                Toast.makeText(requireContext(), "Ingrese una cantidad válida", Toast.LENGTH_SHORT)
                    .show()
                return@setOnClickListener
            }

            // 🔹 Usar el ViewModel en vez del Adapter directamente
            viewModel.agregarProducto(
                productoId = producto.idLocal,
                add_cantidad = cantidad,
            )

            // 🔹 Limpiar campos
            binding.autoBuscarProducto.setText("")
            binding.editCantidad.setText("")
            viewModel.setProductoSeleccionado(null)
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

                // Botón +
                binding.btnMas.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    viewModel.incrementarCantidad(detalle.productoId, detalle.metodoPago)
                }
                // Botón -
                binding.btnMenos.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    viewModel.decrementarCantidad(detalle.productoId, detalle.metodoPago)
                }
                // Listener de foco
                binding.txtCantidad.setOnFocusChangeListener { _, hasFocus ->
                    val detalle = getItem(bindingAdapterPosition)
                    if (hasFocus) {
                        viewModel.onEditarCantidadStart(detalle.productoId)
                    } else {
                        val cantidad = binding.txtCantidad.text.toString().toDoubleOrNull() ?: 1.0
                        viewModel.actualizarCantidad(detalle.productoId, detalle.metodoPago, cantidad)
                        viewModel.onEditarCantidadEnd(detalle.productoId)
                    }
                }
                // Listener IME
                binding.txtCantidad.setOnEditorActionListener { _, actionId, _ ->
                    if (actionId == EditorInfo.IME_ACTION_DONE) {
                        val detalle = getItem(bindingAdapterPosition)
                        val cantidad = binding.txtCantidad.text.toString().toDoubleOrNull() ?: 1.0
                        viewModel.actualizarCantidad(detalle.productoId, detalle.metodoPago, cantidad)
                        binding.txtCantidad.clearFocus()
                        val imm = binding.root.context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.hideSoftInputFromWindow(binding.txtCantidad.windowToken, 0)
                        true
                    } else false
                }

                binding.btnEliminar.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    onEliminarClick?.invoke(detalle)
                }
            }

            fun bind(detalle: OperacionDetalle) {
                binding.txtNombre.text = detalle.nombreProducto
                binding.txtSKU.text = "SKU: ${detalle.productoSKU}"
                binding.txtPrecio.text = "PRECIO: ${Utils.formatCurrency(detalle.precioUnitario)}"
                binding.txtCantidad.setText(detalle.cantidad.toInt().toString())
                binding.txtImporte.text = "IMP: ${Utils.formatCurrency(detalle.importe)}"
                if(viewModel.operacion.value?.tipoOperacionId == 2){
                    binding.swTransfer.isEnabled = true
                }
                if(viewModel.estaCerrada.value == true){
                    binding.btnMas.isEnabled = false
                    binding.btnMenos.isEnabled = false
                    binding.btnEliminar.isEnabled = false
                    binding.swTransfer.isEnabled = false
                    binding.txtCantidad.isEnabled = false
                }
                if(detalle.metodoPago == true){
                    binding.swTransfer.isChecked = true
                }
                binding.swTransfer.setOnCheckedChangeListener(null)

                binding.swTransfer.setOnClickListener {
                    viewModel.actualizarMetodoPago(detalle.productoId, binding.swTransfer.isChecked)
                }

                // Imagen si existe
                if (!detalle.productoImg.isNullOrEmpty()) {
                    val bitmap = Utils.decodeBitmapCorrigiendoOrientacion(detalle.productoImg, 200)
                    binding.imgProducto.setImageBitmap(bitmap)
                }
            }

            fun bindPayloads(payload: Bundle) {
                payload.getDouble("CANT:", -1.0).takeIf { it >= 0 }?.let {
                    binding.txtCantidad.setText(it.toInt().toString())
                }
                payload.getDouble("IMP:", -1.0).takeIf { it >= 0 }?.let {
                    binding.txtImporte.text = "IMP: $${"%.2f".format(it)}"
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
                diff.putDouble("CANT:", newItem.cantidad)
            }

            if (oldItem.importe != newItem.importe) {
                diff.putDouble("IMP:", newItem.importe)
            }
            return if (diff.isEmpty) null else diff
        }
    }
}
package com.geniumsoft.vercom.ui.features.operaciones

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.NotificacionHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Operacion
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.TipoOperacion
import com.geniumsoft.vercom.databinding.FragmentAgregarOperacionBinding
import com.geniumsoft.vercom.databinding.ItemProductoOperacionBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.geniumsoft.vercom.ui.features.scanner.ScannerSharedViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalDateTime.*
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale


@AndroidEntryPoint
class AgregarOperacionFragment() : Fragment() {

    private var _binding: FragmentAgregarOperacionBinding? = null
    private var tipoOperacion: Int? = null
    private var fechaOperacion: String? = null

    private val binding get() = _binding!!
    private var productoSeleccionado: Producto? = null
    private val viewmodel: OperacionViewModel by viewModels()
    private val sharedViewModel: ScannerSharedViewModel by activityViewModels()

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

    private lateinit var productoAdapter: ProductoAdapter


    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
        tipoOperacion = arguments?.getInt("tipoOperacion")
        fechaOperacion = LocalDate.now().toString() // yyyy-MM-dd
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAgregarOperacionBinding.inflate(inflater, container, false)
        return binding.root
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        configurarRecyclerView()
        configurarBotones()
        configurarSelectorTipoOperacion()
        configurarFecha()
        observarCodigoQR()
        configurarSwipe()
        configurarBuscador()
        configurarNotificaciones()

    }


    private fun configurarNotificaciones() {
        viewmodel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                AgregarOperacionFragment.Notification.show(
                    requireContext(),
                    title = it.tipo.name,
                    message = it.mensaje,
                    type = it.tipo
                )
                // ✅ limpiar desde el NotificationManager
                viewmodel.notificationManager.limpiar()
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_agregar_operacion, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }

    @Deprecated("Deprecated in Java")
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_scan -> {
                findNavController().navigate(R.id.action_agregarOperacion_to_zxing_barcode_scanner)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun configurarRecyclerView() {
        // Crear adapter una sola vez
        productoAdapter = ProductoAdapter(
            viewModel = viewmodel
        )

        // Configurar RecyclerView (una sola asignaci贸n)
        binding.recyclerProductos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = productoAdapter
            setHasFixedSize(true) // mejora rendimiento
        }

        // Observer de productos con submitList seguro (evita ANR)
        viewmodel.productos.observe(viewLifecycleOwner) { lista ->
            binding.recyclerProductos.post {
                productoAdapter.submitList(lista)
            }
        }

        //Observe actualizar resumen
        viewmodel.resumen.observe(viewLifecycleOwner) { r ->
            binding.textTotalProductos.text = r.totalProductos.toString()
            binding.textTotal.text = "$" + String.format("%.2f", r.subtotal)
        }

        // Ocultar/mostrar formulario sin relayout pesado
        viewmodel.enEdicionCantidad.observe(viewLifecycleOwner) { enEdicion ->
            if(enEdicion) {
                ocultarFormulario()
            }else{
                mostrarFormulario()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.HONEYCOMB)
    private fun configurarBuscador() {
        val adapterDropdown = ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            mutableListOf()
        )
        binding.autoBuscarProducto.setAdapter(adapterDropdown)

        var listaProductos: List<Producto> = emptyList()

        binding.autoBuscarProducto.setOnItemClickListener { _, _, position, _ ->
            val textoSeleccionado = adapterDropdown.getItem(position)
            productoSeleccionado = listaProductos.firstOrNull {
                "${it.nombre} (SKU: ${it.codigo})" == textoSeleccionado
            }
            binding.autoBuscarProducto.setText(textoSeleccionado, false)
        }

        binding.autoBuscarProducto.addTextChangedListener { texto ->
            val query = texto?.toString()?.trim().orEmpty()

            lifecycleScope.launch {
                viewmodel.buscarProducto(query).collect { productos ->
                    listaProductos = productos
                    val nombres = productos.map { "${it.nombre} (SKU: ${it.codigo})" }

                    adapterDropdown.clear()
                    adapterDropdown.addAll(nombres)
                    adapterDropdown.notifyDataSetChanged()

                    if (nombres.isNotEmpty()) {
                        binding.autoBuscarProducto.post {
                            binding.autoBuscarProducto.showDropDown()
                        }
                    }
                }
            }
        }
    }

    // 馃敼 Configurar bot贸n Agregar Producto
    private fun configurarBotones() {
        // 馃敼 Bot贸n para agregar producto
        binding.btnAgregarProducto.setOnClickListener {
            val producto = productoSeleccionado
            val cantidadTexto = binding.editCantidad.text?.toString()?.trim()
            val cantidad = cantidadTexto?.toDoubleOrNull()

            if (producto == null) {
                Toast.makeText(requireContext(), "Seleccione un producto primero", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (cantidad == null || cantidad <= 0) {
                Toast.makeText(requireContext(), "Ingrese una cantidad v谩lida", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val fecha = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

            // 馃敼 Usar el ViewModel en vez del Adapter directamente
            viewmodel.agregarProducto(
                productoId = producto.idLocal,
                cantidad = cantidad,
                tipoOperacionId = tipoOperacion
            )

            // 馃敼 Limpiar campos
            binding.autoBuscarProducto.setText("")
            binding.editCantidad.setText("")
            productoSeleccionado = null
        }
        binding.btnGuardarOperacion.setOnClickListener {
            val fechaTexto = binding.editFecha.text?.toString()?.trim()
            val tipoOperacionId = obtenerTipoOperacionSeleccionado() // 1=Entrada, 2=Venta, etc.
            val detalles = viewmodel.productos.value ?: emptyList() // 馃敼 usar ViewModel

            // Validaciones
            if (fechaTexto == null) {
                Toast.makeText(requireContext(), "Ingrese una fecha v谩lida", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (tipoOperacionId == null) {
                Toast.makeText(requireContext(), "Seleccione el tipo de operaci贸n", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (detalles.isEmpty()) {
                Toast.makeText(requireContext(), "Agregue al menos un producto", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            var fechaformat = Utils.parseFechaConHoraActual(fechaTexto)

            // Calcular importe total
            val importeTotal = detalles.sumOf { it.importe }

            // Crear entidad Operacion (coincide con tu DAO)
            val operacion = Operacion(
                puntoVentaId = 1, // o el que corresponda
                fecha = fechaformat,
                tipoOperacionId = tipoOperacionId,
                importeTotal = importeTotal,
                pendienteSync = true
            )

            lifecycleScope.launch {
                // 馃敼 Insertar operaci贸n en BD con detalles
                viewmodel.insertarOperacion(operacion, detalles)
            }
        }

    }
    val items = listOf(
        TipoOperacion(1, "Entrada"),
        TipoOperacion(2, "Venta"),
        TipoOperacion(3, "Devolucion"),
        TipoOperacion(4, "Merma"),
    )

    private fun configurarSelectorTipoOperacion() {

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            items.map { it.nombre }   // solo nombres
        )
        binding.editTipoOperacion.setAdapter(adapter)

        // Seleccionar autom谩ticamente la opci贸n recibida
        tipoOperacion?.let {
            val index = items.indexOfFirst { item -> item.id == it }
            if (index >= 0) {
                binding.editTipoOperacion.setText(items[index].nombre, false)
                viewmodel.setTipoOperacion(items[index].id)
            }
        }

        // Listener para capturar selecci贸n
        binding.editTipoOperacion.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                val tipoOperacionId = when (position) {
                    0 -> 1 // Entrada
                    1 -> 2 // Venta
                    2 -> 3 // Devoluci贸n
                    3 -> 4 // Merma
                    else -> 1
                }
                viewmodel.setTipoOperacion(tipoOperacionId)
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }

    private fun obtenerTipoOperacionSeleccionado(): Int? {
        val posicion = items.indexOfFirst {
            it.nombre == binding.editTipoOperacion.text.toString()
        }
        return if (posicion >= 0) items[posicion].id else null
    }

    private fun observarCodigoQR() {
        sharedViewModel.codigoQR.observe(viewLifecycleOwner) { codigo ->
            if (codigo != null) {
                viewmodel.obtenerPorCodigoDirecto(codigo) { producto ->
                    if (producto != null) {
                        productoSeleccionado = producto
                        val textoSeleccionado = "${producto.nombre} (SKU: ${producto.codigo})"
                        binding.autoBuscarProducto.setText(textoSeleccionado, false)
                    }
                }
                sharedViewModel.limpiar()
            }
        }
    }

    private fun configurarSwipe() {
        val swipeCallback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                return false // No soportamos mover items
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val detalle = productoAdapter.currentList[position]

                // 馃敟 Eliminar desde el ViewModel (lista estable)
                viewmodel.eliminarProducto(detalle)

                Toast.makeText(requireContext(), "Producto eliminado", Toast.LENGTH_SHORT).show()
            }

            // 馃敟 Dibujar fondo rojo + icono de basura
            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean
            ) {
                val itemView = viewHolder.itemView
                val background = ColorDrawable(Color.parseColor("#FF4444"))
                val icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_delete_white_24dp)

                // Fondo rojo
                if (dX > 0) { // derecha
                    background.setBounds(itemView.left, itemView.top, itemView.left + dX.toInt(), itemView.bottom)
                } else { // izquierda
                    background.setBounds(itemView.right + dX.toInt(), itemView.top, itemView.right, itemView.bottom)
                }
                background.draw(c)

                // Icono centrado verticalmente
                icon?.let {
                    val iconMargin = (itemView.height - it.intrinsicHeight) / 2
                    val iconTop = itemView.top + iconMargin
                    val iconBottom = iconTop + it.intrinsicHeight

                    if (dX > 0) { // derecha
                        val iconLeft = itemView.left + iconMargin
                        val iconRight = iconLeft + it.intrinsicWidth
                        it.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                    } else { // izquierda
                        val iconRight = itemView.right - iconMargin
                        val iconLeft = iconRight - it.intrinsicWidth
                        it.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                    }

                    it.draw(c)
                }

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        }

        ItemTouchHelper(swipeCallback).attachToRecyclerView(binding.recyclerProductos)
    }

    private fun ocultarFormulario() {
        binding.layoutFormulario.animate()
            .alpha(0f)
            .setDuration(150) // m谩s corto y suave
            .withEndAction {
                binding.layoutFormulario.visibility = View.GONE
                binding.layoutFormulario.alpha = 1f // reset para futuras animaciones
            }
        binding.footer.animate()
            .alpha(0f)
            .setDuration(150) // m谩s corto y suave
            .withEndAction {
                binding.footer.visibility = View.GONE
                binding.footer.alpha = 1f // reset para futuras animaciones
            }
    }

    private fun mostrarFormulario() {
        binding.layoutFormulario.apply {
            alpha = 0f
            visibility = View.VISIBLE
            animate()
                .alpha(1f)
                .setDuration(150)
                .start()
        }
        binding.footer.apply {
            alpha = 0f
            visibility = View.VISIBLE
            animate()
                .alpha(1f)
                .setDuration(150)
                .start()
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun configurarFecha() {
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        val fechaActual = now().format(formatter)
        binding.editFecha.setText(fechaActual)
        binding.editFecha.setOnClickListener {
            val calendario = Calendar.getInstance()
            val year = calendario.get(Calendar.YEAR)
            val mes = calendario.get(Calendar.MONTH)
            val day = calendario.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    // 🔥 Aquí solo seleccionas fecha, pero puedes fijar hora actual también
                    val fechaSeleccionada = of(
                        year, month + 1, dayOfMonth,
                        LocalTime.now().hour, LocalTime.now().minute
                    ).format(formatter)

                    binding.editFecha.setText(fechaSeleccionada)
                },
                year, mes, day
            )
            datePicker.show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    class ProductoAdapter(
        private val viewModel: OperacionViewModel
    ) : ListAdapter<OperacionDetalle, ProductoAdapter.ViewHolder>(DiffPOperacionCallback()) {


        inner class ViewHolder(val binding: ItemProductoOperacionBinding) :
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
            }

            @SuppressLint("SetTextI18n")
            fun bind(detalle: OperacionDetalle) {
                binding.txtNombre.text = detalle.nombreProducto
                binding.txtPrecio.text = "Precio: $${"%.2f".format(detalle.precioUnitario)}"
                binding.txtCantidad.setText(detalle.cantidad.toInt().toString())
                binding.txtImporte.text = "Importe: $${"%.2f".format(detalle.importe)}"
                if(viewModel.tipoOperacionId.value == 2) {
                     binding.swTanfer.isEnabled = true
                     detalle.metodoPago = false
                }

                if (!detalle.productoImg.isNullOrEmpty()) {
                    val bitmap = Utils.decodeBitmapCorrigiendoOrientacion(detalle.productoImg, 200)
                    binding.imgProducto.setImageBitmap(bitmap)
                }
            }

            @SuppressLint("SetTextI18n")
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
            val inflater = LayoutInflater.from(parent.context)
            val binding = ItemProductoOperacionBinding.inflate(inflater, parent, false)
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
        }
    }

    class DiffPOperacionCallback : DiffUtil.ItemCallback<OperacionDetalle>() {

        override fun areItemsTheSame(oldItem: OperacionDetalle, newItem: OperacionDetalle): Boolean {
            return if (oldItem.metodoPago != null) {
                oldItem.productoId == newItem.productoId &&
                        oldItem.metodoPago == newItem.metodoPago
            } else {
                // 🔹 Otros → solo productoId
                oldItem.productoId == newItem.productoId
            }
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


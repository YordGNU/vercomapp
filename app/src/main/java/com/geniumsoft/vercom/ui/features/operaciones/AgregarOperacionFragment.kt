package com.geniumsoft.vercom.ui.features.operaciones

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RoundRectShape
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime.now
import java.time.LocalDateTime.of
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Calendar


@AndroidEntryPoint
class AgregarOperacionFragment : Fragment() {

    private var _binding: FragmentAgregarOperacionBinding? = null
    private val binding get() = _binding!!

    private var tipoOperacion: Int? = null
    private var fechaOperacion: String? = null

    private val viewmodel: OperacionViewModel by activityViewModels()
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
        viewmodel.setTipoOperacion(tipoOperacion?:2)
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
        observarTipoOperacion()
        configurarFecha()
        configurarSwipe()
        configurarBuscador()
        configurarNotificaciones()
    }


    private fun configurarNotificaciones() {
        viewmodel.notificationManager.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                Notification.show(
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
                findNavController().navigate(R.id.action_agregarOperacion_to_scannerListQRFragment)
                true
            }

            else -> {
                super.onOptionsItemSelected(item)
            }
        }
    }

    private fun configurarRecyclerView() {
        // Crear adapter una sola vez
        productoAdapter = ProductoAdapter(viewModel = viewmodel)
        // Configurar RecyclerView
        binding.recyclerProductos.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = productoAdapter
            setHasFixedSize(false) // 🔑 permite recalcular altura dinámicamente
            isNestedScrollingEnabled = false // 🔑 integra el scroll con el NestedScrollView
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewmodel.productos.observe(viewLifecycleOwner) { lista ->
                    productoAdapter.submitList(lista.toList())
                }
            }
        }
        // Observer para actualizar resumen
        viewmodel.resumen.observe(viewLifecycleOwner) { r ->
            binding.textTotalProductos.text = r.totalProductos.toString()
            binding.textTotal.text = "$${String.format("%.2f", r.subtotal)}"
            binding.listCount.text = "ITEM ACTUALES (${r.item})"
        }
        // Ocultar/mostrar footer sin relayout pesado
        viewmodel.enEdicionCantidad.observe(viewLifecycleOwner) { enEdicion ->
            if (enEdicion) ocultarFooter() else mostrarFooter()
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
            viewmodel.setProductoSeleccionado(productoSeleccionado)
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
                    viewmodel.buscarProducto(query).collectLatest { productos ->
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




    private fun configurarBotones() {
        binding.btnCancelar.setOnClickListener {
            sharedViewModel.limpiarLista()
            findNavController().navigateUp()
        }

        // 馃敼 Bot贸n para agregar producto
        binding.btnAgregarProducto.setOnClickListener {
            val producto = viewmodel.productoSeleccionado.value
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
            viewmodel.agregarProducto(
                productoId = producto.idLocal,
                cantidad = cantidad,
            )

            // 🔹 Limpiar campos
            binding.autoBuscarProducto.setText("")
            binding.editCantidad.setText("")
            viewmodel.setProductoSeleccionado(null)
        }

        binding.btnGuardarOperacion.setOnClickListener {
            val fechaTexto = binding.editFecha.text?.toString()?.trim()
            val tipoOperacionId = viewmodel.tipoOperacionId.value // 1=Entrada, 2=Venta, etc.
            val detalles = viewmodel.productos.value ?: emptyList() // 馃敼 usar ViewModel

            // Validaciones
            if (fechaTexto == null) {
                Toast.makeText(requireContext(), "Ingrese una fecha v谩lida", Toast.LENGTH_SHORT)
                    .show()
                return@setOnClickListener
            }
            if (tipoOperacionId == null) {
                Toast.makeText(
                    requireContext(),
                    "Seleccione el tipo de operaci贸n",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }
            if (detalles.isEmpty()) {
                Toast.makeText(requireContext(), "Agregue al menos un producto", Toast.LENGTH_SHORT)
                    .show()
                return@setOnClickListener
            }

            val fechaformat = Utils.parseFechaConHoraActual(fechaTexto)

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

            lifecycleScope.launch(Dispatchers.IO) {
                viewmodel.insertarOperacion(operacion, detalles)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Operación guardada correctamente", Toast.LENGTH_SHORT).show()
                    productoAdapter.submitList(emptyList())
                }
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
            items.map { it.nombre }
        )
        binding.editTipoOperacion.setAdapter(adapter)

        // Seleccionar automáticamente la opción recibida
        tipoOperacion?.let {
            val index = items.indexOfFirst { item -> item.id == it }
            if (index >= 0) {
                binding.editTipoOperacion.setText(items[index].nombre, false)
                viewmodel.setTipoOperacion(items[index].id)
            }
        }

        // Listener correcto para AutoCompleteTextView
        binding.editTipoOperacion.setOnItemClickListener { _, _, position, _ ->
            val tipoOperacionId = items[position].id
            viewmodel.setTipoOperacion(tipoOperacionId)
        }
    }

    private fun obtenerTipoOperacionSeleccionado(): Int? {
        val posicion = items.indexOfFirst {
            it.nombre == binding.editTipoOperacion.text.toString()
        }
        return if (posicion >= 0) items[posicion].id else null
    }


    private fun observarTipoOperacion() {
        viewmodel.tipoOperacionId.observe(viewLifecycleOwner) { tipo ->
            // 🔹 Repintar lista para que los switches se habiliten/deshabiliten
            productoAdapter.submitList(viewmodel.productos.value?.toList())
        }

    }


    private fun configurarSwipe() {
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val producto = productoAdapter.currentList[position]

                viewmodel.eliminarProducto(producto.productoId, producto.metodoPago)
                productoAdapter.notifyItemChanged(position)
            }

            override fun onChildDraw(
                c: Canvas,
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                dX: Float,
                dY: Float,
                actionState: Int,
                isCurrentlyActive: Boolean,
            ) {
                val itemView = viewHolder.itemView
                val context = recyclerView.context

                val icon: Drawable?
                val backgroundColor: Int

                if (dX > 0) {
                    backgroundColor = context.getColor(R.color.vercom_error_light)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_delete_48)
                } else {
                    backgroundColor = context.getColor(R.color.vercom_error_light)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_delete_48)
                }

                // 🔹 Fondo redondeado
                val cornerRadius = 32f
                val background = ShapeDrawable(
                    RoundRectShape(
                        FloatArray(8) { cornerRadius }, // esquinas redondeadas
                        null,
                        null
                    )
                )
                background.paint.color = backgroundColor

                // Ajustar al área del item
                if (dX > 0) {
                    background.setBounds(
                        itemView.left,
                        itemView.top,
                        itemView.left + dX.toInt(),
                        itemView.bottom
                    )
                } else {
                    background.setBounds(
                        itemView.right + dX.toInt(),
                        itemView.top,
                        itemView.right,
                        itemView.bottom
                    )
                }

                background.draw(c)

                // 🔹 Dibujar el ícono centrado verticalmente
                icon?.let {
                    val iconMargin = (itemView.height - it.intrinsicHeight) / 2
                    val iconTop = itemView.top + iconMargin
                    val iconBottom = iconTop + it.intrinsicHeight

                    if (dX > 0) {
                        val iconLeft = itemView.left + iconMargin
                        val iconRight = iconLeft + it.intrinsicWidth
                        it.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                    } else {
                        val iconRight = itemView.right - iconMargin
                        val iconLeft = iconRight - it.intrinsicWidth
                        it.setBounds(iconLeft, iconTop, iconRight, iconBottom)
                    }
                    it.draw(c)
                }

                super.onChildDraw(
                    c,
                    recyclerView,
                    viewHolder,
                    dX,
                    dY,
                    actionState,
                    isCurrentlyActive
                )
            }
        })
        itemTouchHelper.attachToRecyclerView(binding.recyclerProductos)
    }

    private fun ocultarFooter() {
        binding.footer.animate()
            .alpha(0f)
            .setDuration(150) // m谩s corto y suave
            .withEndAction {
                binding.footer.visibility = View.GONE
                binding.footer.alpha = 1f // reset para futuras animaciones
            }
    }

    private fun mostrarFooter() {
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
    ) : ListAdapter<OperacionDetalle, ProductoAdapter.ProductoViewHolder>(DiffPOperacionCallback()) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
            val binding = ItemProductoOperacionBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return ProductoViewHolder(binding)
        }

        override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
            holder.bind(getItem(position))
        }

        override fun onBindViewHolder(
            holder: ProductoViewHolder,
            position: Int,
            payloads: MutableList<Any>
        ) {
            if (payloads.isNotEmpty()) {
                val bundle = payloads[0] as Bundle
                holder.bindPayloads(bundle)
            } else {
                super.onBindViewHolder(holder, position, payloads)
            }
        }

        inner class ProductoViewHolder(private val binding: ItemProductoOperacionBinding) :
            RecyclerView.ViewHolder(binding.root) {

            init {
                // Botón +
                binding.btnMas.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    val nuevaCantidad = detalle.cantidad + 1
                    viewModel.actualizarCantidad(detalle.productoId, detalle.metodoPago, nuevaCantidad)
                }
                // Botón -
                binding.btnMenos.setOnClickListener {
                    val detalle = getItem(bindingAdapterPosition)
                    val nuevaCantidad = (detalle.cantidad - 1).coerceAtLeast(1.0)
                    viewModel.actualizarCantidad(detalle.productoId, detalle.metodoPago, nuevaCantidad)
                }
                // Listener de foco
                binding.txtCantidad.setOnFocusChangeListener { _, hasFocus ->
                    val detalle = getItem(bindingAdapterPosition)
                    if (!hasFocus) {
                        val cantidad = binding.txtCantidad.text.toString().toDoubleOrNull() ?: 1.0
                        viewModel.actualizarCantidad(detalle.productoId, detalle.metodoPago, cantidad)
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
            }

            @SuppressLint("SetTextI18n")
            fun bind(detalle: OperacionDetalle) {
                binding.txtNombre.text = detalle.nombreProducto
                binding.txtSKU.text = "SKU: ${detalle.productoSKU}"
                binding.txtPrecio.text = "PRECIO: $${"%.2f".format(detalle.precioUnitario)}"
                binding.txtCantidad.setText(detalle.cantidad.toInt().toString())
                binding.txtImporte.text = "IMP: $${"%.2f".format(detalle.importe)}"

                // 🔹 Resetear listener para evitar bucles
                binding.swTransfer.setOnCheckedChangeListener(null)

                // 🔹 Estado visual
                binding.swTransfer.isChecked = detalle.metodoPago == true

                // 🔹 Habilitar solo si tipoOperacionId == 2 (Venta)
                val esVenta = viewModel.tipoOperacionId.value == 2
                binding.swTransfer.isEnabled = esVenta

                if (esVenta) {
                    binding.swTransfer.setOnCheckedChangeListener { _, isChecked ->
                        viewModel.actualizarMetodoPago(detalle.productoId, isChecked)
                    }
                }

                Glide.with(itemView.context)
                    .load(detalle.productoImg)
                    .placeholder(R.drawable.ic_placeholder)
                    .error(R.drawable.ic_producto)
                    .into(binding.imgProducto)
            }

            @SuppressLint("SetTextI18n")
            fun bindPayloads(payload: Bundle) {
                payload.keySet().forEach { key ->
                    when (key) {
                        "CANTIDAD" -> binding.txtCantidad.setText(payload.getDouble(key).toInt().toString())
                        "IMPORTE" -> binding.txtImporte.text =
                            "IMP: $${"%.2f".format(payload.getDouble(key))}"
                    }
                }
            }
        }
    }

    class DiffPOperacionCallback : DiffUtil.ItemCallback<OperacionDetalle>() {
        override fun areItemsTheSame(oldItem: OperacionDetalle, newItem: OperacionDetalle): Boolean {
            return oldItem.productoId == newItem.productoId &&
                    oldItem.metodoPago == newItem.metodoPago
        }

        override fun areContentsTheSame(oldItem: OperacionDetalle, newItem: OperacionDetalle): Boolean {
            return oldItem.cantidad == newItem.cantidad &&
                    oldItem.importe == newItem.importe &&
                    oldItem.metodoPago == newItem.metodoPago
        }

        override fun getChangePayload(oldItem: OperacionDetalle, newItem: OperacionDetalle): Any? {
            val diff = Bundle()
            if (oldItem.cantidad != newItem.cantidad) {
                diff.putDouble("CANTIDAD", newItem.cantidad)
            }
            if (oldItem.importe != newItem.importe) {
                diff.putDouble("IMPORTE", newItem.importe)
            }
            return if (diff.isEmpty) null else diff
        }
    }

}


package com.geniumsoft.vercom.ui.features.productos

import android.app.Dialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RoundRectShape
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.geniumsoft.vercom.MainActivity
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.BannerHelper
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.repository.interfaces.UnidadRepository
import com.geniumsoft.vercom.databinding.FragmentAbrirTurnoBinding
import com.geniumsoft.vercom.databinding.FragmentProductosBinding
import com.geniumsoft.vercom.domain.models.TipoNotificacion
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@AndroidEntryPoint
class ProductosFragment : Fragment(R.layout.fragment_productos) {

    private var _binding: FragmentProductosBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ProductoAdapter
    private val viewModel: ProductosViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProductosBinding.bind(view)

        configurarRecycler()
        configurarObservers()
        configurarBuscador()
        configurarSwipe()
        configurarBotones()
    }

    private fun configurarRecycler() {
        binding.rvProductos.layoutManager = LinearLayoutManager(requireContext())

        adapter = ProductoAdapter(
            onEditar = { producto -> mostrarDialogoEditar(producto) },
            onEliminar = { producto -> mostrarDialogoEliminarProducto(producto) },
            onDetalles = { producto ->
                val bundle = Bundle().apply {
                    putSerializable("producto", producto)
                }
                findNavController().navigate(
                    R.id.action_nav_productos_to_detalleProducto,
                    bundle
                )
            },
            onStockCritico = { producto ->
                viewModel.emitirNotificacion(
                    TipoNotificacion.ERROR,
                    "El producto ${producto.nombre} está agotado",
                    "Detalles",
                    producto
                )
            }

        )

        binding.rvProductos.adapter = adapter
    }

    private fun configurarObservers() {
        // Observa productos filtrados
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.productosFiltrados.collectLatest { lista ->
                adapter.submitList(lista)
            }
        }

        viewModel.notificacion.observe(viewLifecycleOwner) { notif ->
            notif?.let {
                BannerHelper.mostrar(
                    binding.bannerNotificacion,
                    it.tipo,
                    it.mensaje,
                    it.accionTexto ?: "Cerrar"
                ) {
                    it.producto?.let { prod ->
                        abrirDetallesProductoAgotado(prod)
                    }
                }
                //viewModel.limpiarNotificacion()
            }
        }

        // Observa categorías y llena el ChipGroup
        viewModel.categoriasLocal.observe(viewLifecycleOwner) { categorias ->

            binding.chipGroup.removeAllViews()

            // Chip "Todas"
            val chipTodas = Chip(requireContext()).apply {
                text = "Todas"
                isCheckable = true
                isChecked = true
                setOnClickListener {
                    viewModel.setCategoriaSeleccionada(0, null, "Todas")
                    // 🔹 Ajuste: forzar null en el ID para que el filtro muestre todo
                    viewModel.filtrarProductos("")
                    viewModel.setCategoriaSeleccionada(idLocal = 0, idRemote = null, nombre = "Todas")
                    viewModel.resetCategoriaSeleccionada()
                }
            }

            binding.chipGroup.addView(chipTodas)

            categorias.forEach { categoria ->
                val chip = Chip(requireContext()).apply {
                    text = categoria.nombre
                    isCheckable = true
                    setOnClickListener {
                        viewModel.setCategoriaSeleccionada(
                            categoria.id,
                            categoria.idremote,
                            categoria.nombre
                        )
                    }
                }
                binding.chipGroup.addView(chip)
            }
        }
    }

    private fun abrirDetallesProductoAgotado(producto: Producto) {
        val bundle = Bundle().apply {
            putSerializable("producto", producto) // o el tipo que uses en tu modelo
        }
        findNavController().navigate(
            R.id.action_nav_productos_to_detalleProducto, // id del destino en tu nav_graph
            bundle
        )
    }

    private fun configurarBuscador() {
        val cont = viewModel.productos.value.size
        binding.etSearch.hint = "Filtrar de $cont registros"
        binding.etSearch.addTextChangedListener { texto ->
            val query = texto?.toString()?.trim().orEmpty()
            viewModel.filtrarProductos(query)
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
                val producto = adapter.currentList[position]

                when (direction) {
                    ItemTouchHelper.RIGHT -> {
                        viewModel.marcarComoSincronizado(producto)
                        Snackbar.make(
                            requireView(),
                            "Marcado como sincronizado",
                            Snackbar.LENGTH_SHORT
                        ).show()
                    }

                    ItemTouchHelper.LEFT -> {
                        mostrarDialogoEliminarProducto(producto)
                    }
                }
                adapter.notifyItemChanged(position)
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
                    backgroundColor = context.getColor(R.color.vercom_success_light)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_sync_48)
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
                    background.setBounds(itemView.left, itemView.top, itemView.left + dX.toInt(), itemView.bottom)
                } else {
                    background.setBounds(itemView.right + dX.toInt(), itemView.top, itemView.right, itemView.bottom)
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

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
            }
        })
        itemTouchHelper.attachToRecyclerView(binding.rvProductos)

    }

    private fun configurarBotones(){
        binding.fabAddProducto.setOnClickListener {
            findNavController().navigate(R.id.action_nav_productos_to_agregarProducto)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun mostrarDialogoEliminarProducto(producto: Producto) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.view_confirmacion, null)

        val dialog = Dialog(requireContext())
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<TextView>(R.id.tvTitle).text = "Eliminar producto"
        dialogView.findViewById<TextView>(R.id.tvMessage).text =
            "¿Está seguro(a) que desea eliminar el producto: ${producto.nombre} (${producto.codigo}), esta acción es irreversible?"

        dialogView.findViewById<MaterialButton>(R.id.btnConfDone).setOnClickListener {
            viewModel.eliminarProducto(producto.idLocal)
            dialog.dismiss()
        }
        dialogView.findViewById<MaterialButton>(R.id.btnConfCancel).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun mostrarDialogoEditar(producto: Producto) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_editar_producto, null)

        val etNombre = dialogView.findViewById<EditText>(R.id.etProductName)
        val etPrecio = dialogView.findViewById<EditText>(R.id.etProductPrice)
        val etCosto = dialogView.findViewById<EditText>(R.id.etProductCosto)

        etNombre.setText(producto.nombre)
        etPrecio.setText(producto.precio.toString())
        etCosto.setText(producto.costo.toString())

        val dialog = Dialog(requireContext())
        dialog.setContentView(dialogView)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<MaterialButton>(R.id.btnConfDone).setOnClickListener {
            val nuevoNombre = etNombre.text.toString()
            val nuevoPrecio = etPrecio.text.toString().toDoubleOrNull() ?: producto.precio
            val nuevoCosto = etCosto.text.toString().toDoubleOrNull() ?: producto.costo
            viewModel.actualizarProducto(
                producto.idLocal,
                nuevoNombre,
                nuevoPrecio,
                nuevoCosto,
            )
            dialog.dismiss()
        }
        dialogView.findViewById<MaterialButton>(R.id.btnConfCancel).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }

    class ProductoAdapter(
        private val onEditar: (Producto) -> Unit,
        private val onEliminar: (Producto) -> Unit,
        private val onDetalles: (Producto) -> Unit,
        private val onStockCritico: (Producto) -> Unit
    ) : ListAdapter<Producto, ProductoAdapter.ProductoViewHolder>(DiffCallback()) {

        class ProductoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val imgProducto: ShapeableImageView = view.findViewById(R.id.imgProducto)
            val badgeEstado: ShapeableImageView = view.findViewById(R.id.badgeEstado)
            val tvIndicador: TextView = view.findViewById(R.id.tvIndicador) // 🔹 indicador visual
            val tvNombre: TextView = view.findViewById(R.id.txtNombre)
            val tvCodigo: TextView = view.findViewById(R.id.txtCodigo)
            val tvPrecio: TextView = view.findViewById(R.id.txtPrecio)
            val tvStock: TextView = view.findViewById(R.id.txtStock)
            val btnMenu: ImageButton = view.findViewById(R.id.btnMenu)

            fun bind(
                producto: Producto,
                onEditar: (Producto) -> Unit,
                onEliminar: (Producto) -> Unit,
                onDetalles: (Producto) -> Unit,
                onStockCritico: (Producto) -> Unit
            ) {
                // Nombre, código, precio, stock
                tvNombre.text = producto.nombre
                tvCodigo.text = "SKU: ${producto.codigo}"
                tvPrecio.text = "PRECIO: ${Utils.formatCurrency(producto.precio)}"
                // Mostrar stock según permiteDecimales
                if (producto.permiteDecimales) {
                    tvStock.text = "STOCK: ${Utils.formatPercent(producto.stock)} ${producto.unidad}"
                } else {
                    tvStock.text = "STOCK: ${producto.stock.toInt()}"
                }

                // Imagen del producto con Glide
                Glide.with(itemView.context)
                    .load(producto.imagenUri)
                    .placeholder(R.drawable.ic_placeholder)
                    .error(R.drawable.ic_producto)
                    .into(imgProducto)

                // Estado de sincronización
                if (producto.pendienteSync) {
                    badgeEstado.setStrokeColorResource(R.color.vercom_error_light)
                } else {
                    badgeEstado.setStrokeColorResource(R.color.vercom_success_light)
                }

                // Definir umbrales dinámicos
                val umbralAlto = if (producto.permiteDecimales) 5.0 else 20.0
                val umbralBajo = if (producto.permiteDecimales) 1.0 else 5.0

                when {
                    producto.stock > umbralAlto -> {
                        tvIndicador.setTextColor(ContextCompat.getColor(itemView.context, R.color.vercom_success_light))
                        tvIndicador.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_stock_ok, 0, 0, 0)
                    }
                    producto.stock > umbralBajo -> {
                        tvIndicador.setTextColor(ContextCompat.getColor(itemView.context, R.color.vercom_warning_light))
                        tvIndicador.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_stock_low, 0, 0, 0)
                    }
                    producto.stock <= 0.0 -> {
                        tvIndicador.setTextColor(ContextCompat.getColor(itemView.context, R.color.vercom_error_light))
                        tvIndicador.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_stock_empty, 0, 0, 0)
                        onStockCritico(producto)
                    }
                }

                // Menú contextual
                btnMenu.setOnClickListener { view ->
                    val popup = PopupMenu(view.context, view)
                    popup.menuInflater.inflate(R.menu.menu_producto, popup.menu)

                    popup.setOnMenuItemClickListener { item ->
                        when (item.itemId) {
                            R.id.action_editar -> { onEditar(producto); true }
                            R.id.action_eliminar -> { onEliminar(producto); true }
                            R.id.action_detalles -> { onDetalles(producto); true }
                            else -> false
                        }
                    }
                    popup.show()
                }

                // Long click → editar
                itemView.setOnLongClickListener {
                    onEditar(producto)
                    true
                }

                // Click → detalles
                itemView.setOnClickListener {
                    onDetalles(producto)
                }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_producto, parent, false)
            return ProductoViewHolder(view)
        }

        override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
            val producto = getItem(position)
            holder.bind(producto, onEditar, onEliminar, onDetalles, onStockCritico)
        }

        class DiffCallback : DiffUtil.ItemCallback<Producto>() {
            override fun areItemsTheSame(oldItem: Producto, newItem: Producto) =
                oldItem.idLocal == newItem.idLocal

            override fun areContentsTheSame(oldItem: Producto, newItem: Producto) =
                oldItem == newItem
        }
    }
}

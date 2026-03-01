package com.geniumsoft.vercom.ui.features.productos

import android.app.Dialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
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
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Producto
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
class ProductosFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ProductoAdapter
    private lateinit var chipGroup: ChipGroup

    private lateinit var etSearch: TextInputEditText

    private val viewModel: ProductosViewModel by viewModels()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setHasOptionsMenu(true)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_productos, container, false)

        recyclerView = view.findViewById(R.id.rvProductos)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        chipGroup = view.findViewById(R.id.chipGroup)


        adapter = ProductoAdapter(
            onEditar = { producto -> mostrarDialogoEditar(producto) },
            onEliminar = { producto -> mostrarDialogoEliminarProducto(producto) },
            onDetalles = { producto ->
                val bundle = Bundle().apply {
                    putSerializable("producto", producto)
                }
                findNavController().navigate(R.id.action_nav_productos_to_detalleProducto, bundle)
            }
        )

        recyclerView.adapter = adapter

        // Observa productos filtrados
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.productosFiltrados.collectLatest { lista ->
                Log.d("ProductosFragment", "Productos cargados: ${lista.size}")
                adapter.submitList(lista)
            }
        }

        // Observa categorías y llena el Spinner
        viewModel.categoriasLocal.observe(viewLifecycleOwner) { categorias ->
            chipGroup.removeAllViews()

            // Agregar chip "Todas"
            val chipTodas = Chip(requireContext()).apply {
                text = "Todas"
                isCheckable = true
                isChecked = true
                setOnClickListener { viewModel.setCategoriaSeleccionada(0,  "Todas") }
            }
            chipGroup.addView(chipTodas)

            categorias.forEach { categoria ->
                val chip = Chip(requireContext()).apply {
                    text = categoria.nombre
                    isCheckable = true
                    setOnClickListener { viewModel.setCategoriaSeleccionada(categoria.idremote?:0, categoria.nombre) }
                }
                chipGroup.addView(chip)
            }
        }


        etSearch = view.findViewById(R.id.etSearch)

        // Escuchar cambios de texto en tiempo real
        etSearch.addTextChangedListener { texto ->
            val query = texto?.toString()?.trim().orEmpty()
            viewModel.filtrarProductos(query)
        }



        // Swipe gestures (sin cambios)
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
                        Snackbar.make(requireView(), "Marcado como sincronizado", Snackbar.LENGTH_SHORT).show()
                    }
                    ItemTouchHelper.LEFT -> {
                        mostrarDialogoEliminarProducto(producto)
                    }
                }
            }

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
                val context = recyclerView.context

                val icon: Drawable?
                val background = ColorDrawable()

                if (dX > 0) {
                    background.color = context.getColor(R.color.vercom_success_light)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_sync)
                } else {
                    background.color = context.getColor(R.color.vercom_error_light)
                    icon = ContextCompat.getDrawable(context, R.drawable.ic_delete)
                }

                background.setBounds(itemView.left, itemView.top, itemView.right, itemView.bottom)
                background.draw(c)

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
        itemTouchHelper.attachToRecyclerView(recyclerView)
        return view
    }


    override fun onResume() {
        super.onResume()
        (requireActivity() as AppCompatActivity).supportActionBar?.hide()
    }

    override fun onStop() {
        super.onStop()
        (requireActivity() as AppCompatActivity).supportActionBar?.show()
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
        private val onDetalles: (Producto) -> Unit
    ) : ListAdapter<Producto, ProductoAdapter.ProductoViewHolder>(DiffCallback()) {

        class ProductoViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val imgProducto: ShapeableImageView = view.findViewById(R.id.imgProducto)
            val badgeEstado: ShapeableImageView = view.findViewById(R.id.badgeEstado)
            val tvNombre: TextView = view.findViewById(R.id.txtNombre)
            val tvCodigo: TextView = view.findViewById(R.id.txtCodigo)
            val tvPrecio: TextView = view.findViewById(R.id.txtPrecio)
            val tvCosto: TextView = view.findViewById(R.id.txtCosto)
            val tvStock: TextView = view.findViewById(R.id.txtStock)
            val btnMenu: ImageButton = view.findViewById(R.id.btnMenu)

            fun bind(
                producto: Producto,
                onEditar: (Producto) -> Unit,
                onEliminar: (Producto) -> Unit,
                onDetalles: (Producto) -> Unit
            ) {
                // Nombre, código, precio, stock
                tvNombre.text = producto.nombre
                tvCodigo.text = "SKU: ${producto.codigo}"
                tvPrecio.text = "PRECIO: ${Utils.formatCurrency(producto.precio)}"
                tvCosto.text = "COSTO: ${Utils.formatCurrency(producto.costo)}"
                tvStock.text = "STOCK: ${producto.stock}"

                // Imagen del producto
                producto.imagenUri?.let {
                    imgProducto.setImageBitmap(Utils.decodeBitmapCorrigiendoOrientacion(it))
                }

                // Estado de sincronización
                if (producto.pendienteSync) {
                    badgeEstado.setStrokeColorResource(R.color.vercom_error_light)
                } else {
                    badgeEstado.setStrokeColorResource(R.color.vercom_success_light)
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
            holder.bind(producto, onEditar, onEliminar, onDetalles)
        }

        class DiffCallback : DiffUtil.ItemCallback<Producto>() {
            override fun areItemsTheSame(oldItem: Producto, newItem: Producto) =
                oldItem.idLocal == newItem.idLocal

            override fun areContentsTheSame(oldItem: Producto, newItem: Producto) =
                oldItem == newItem
        }
    }
}
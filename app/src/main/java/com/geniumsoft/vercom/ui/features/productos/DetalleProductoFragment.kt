package com.geniumsoft.vercom.ui.features.productos

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.ui.features.synclog.SyncLogAdapter
import com.google.android.material.chip.Chip
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DetalleProductoFragment : Fragment(R.layout.fragment_detalle_producto) {


    private val viewModel: ProductosViewModel by viewModels()
    private lateinit var tomarFoto: ActivityResultLauncher<Uri>
    private var fotoUri: Uri? = null
    private var imagenSeleccionada: String? = null


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val producto = arguments?.getSerializable("producto") as? Producto ?: return

        val recyclerLogs = view.findViewById<RecyclerView>(R.id.rvSyncHistory)
        val imgProducto: ShapeableImageView = view.findViewById(R.id.ivProduct)
        val tvNombre = view.findViewById<TextView>(R.id.tvNombreDetalle)
        val tvPrecio = view.findViewById<TextView>(R.id.tvPrecioDetalle)
        val tvCosto = view.findViewById<TextView>(R.id.tvCostoDetalle)
        val tvStock = view.findViewById<TextView>(R.id.tvStockDetalle)
        val tvEstado = view.findViewById<Chip>(R.id.tvEstadoDetalle)

        val btnEditar = view.findViewById<Button>(R.id.btnEdit)
        val btnSincronizar = view.findViewById<Button>(R.id.btnSyncNow)
        val btnEliminar = view.findViewById<Button>(R.id.btnDelete)

        if (producto.imagenUri != null) {
            imgProducto.setImageBitmap(Utils.decodeBitmapCorrigiendoOrientacion(producto.imagenUri))
        }

        tvNombre.text = producto.nombre
        tvPrecio.text = "Precio: $${producto.precio}"
        tvPrecio.text = "Costo: $${producto.costo}"
        tvStock.text = "Stock: ${producto.stock}"
        tvEstado.text = if (producto.pendienteSync) "Pendiente de sincronizar" else "Sincronizado"

        val logAdapter = SyncLogAdapter()
        recyclerLogs.adapter = logAdapter
        recyclerLogs.layoutManager = LinearLayoutManager(requireContext())

        lifecycleScope.launch {
            viewModel.obtenerLogs(producto.idLocal).collectLatest { logs ->
                logAdapter.submitList(logs)
            }
        }


        // Acción editar
        btnEditar.setOnClickListener {
            mostrarDialogoEditar(producto)
        }

        // Acción sincronizar
        btnSincronizar.setOnClickListener {
            viewModel.sincronizarProducto(producto)
            Snackbar.make(view, "Intentando sincronizar...", Snackbar.LENGTH_SHORT).show()
        }

        // Acción eliminar
        btnEliminar.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Eliminar producto")
                .setMessage("¿Seguro que deseas eliminar \"${producto.nombre}\"?")
                .setPositiveButton("Eliminar") { _, _ ->
                    viewModel.eliminarProducto(producto.idLocal)
                    findNavController().popBackStack() // volver atrás
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun mostrarDialogoEditar(producto: Producto) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_editar_producto, null)
        val etNombre = dialogView.findViewById<EditText>(R.id.etProductName)
        val etPrecio = dialogView.findViewById<EditText>(R.id.etProductPrice)
        val etCosto = dialogView.findViewById<EditText>(R.id.etProductCosto)


        etNombre.setText(producto.nombre)
        etPrecio.setText(producto.precio.toString())
        etCosto.setText(producto.costo.toString())

        AlertDialog.Builder(requireContext())
            .setTitle("Editar producto")
            .setView(dialogView)
            .setPositiveButton("Guardar") { _, _ ->
                val nuevoNombre = etNombre.text.toString()
                val nuevoPrecio = etPrecio.text.toString().toDoubleOrNull() ?: producto.precio
                val nuevoCosto = etCosto.text.toString().toDoubleOrNull() ?: producto.costo

                viewModel.actualizarProducto(producto.idLocal, nuevoNombre, nuevoPrecio, nuevoCosto)
                Snackbar.make(requireView(), "Producto actualizado", Snackbar.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
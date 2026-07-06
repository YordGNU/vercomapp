package com.geniumsoft.vercom.ui.features.operaciones

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaHoraString
import com.geniumsoft.vercom.data.local.entities.OperacionConDetalles
import com.geniumsoft.vercom.databinding.FragmentOperacionesBinding
import com.google.android.material.card.MaterialCardView
import com.tbuonomo.viewpagerdotsindicator.setBackgroundCompat
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class OperacionFragment : Fragment() {

    private var _binding: FragmentOperacionesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: OperacionViewModel by viewModels()
    private lateinit var adapter: OperacionAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOperacionesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.cargarDatos()
        configurarRecycler()
        accionTarjetas()
        configurarBotones()
        configurarObservers()
    }

    private fun animarCard(card: View) {
        card.animate()
            .scaleX(0.95f)
            .scaleY(0.95f)
            .setDuration(100)
            .withEndAction {
                card.animate().scaleX(1f).scaleY(1f).duration = 100
            }
    }

    private fun configurarObservers(){

        viewModel.turno.observe(viewLifecycleOwner){ turno ->
            if (turno?.abierto == true) {
                binding.ivOpenTurno.setBackgroundResource(R.drawable.bg_circle_light_green)
                binding.cardCierre.isEnabled = true
            }else{
                binding.cardCierre.isEnabled = false
                binding.cardCierre.setCardBackgroundColor(Color.parseColor("#1FBDBCBC"))
                binding.ivOpenTurno.setBackgroundResource(R.drawable.bg_circle_light_red)
            }
        }
        viewModel.cont_entrada.observe(viewLifecycleOwner) { entrada ->
            binding.tvcontEntrada.text = if (entrada != 0){
                binding.tvcontEntrada.visibility = View.VISIBLE
                "+${entrada}"
            }  else{
                binding.tvcontEntrada.visibility = View.GONE
                return@observe
            }
        }
        viewModel.cont_venta.observe(viewLifecycleOwner) { venta ->
            binding.tvcontVenta.text = if (venta != 0){
                binding.tvcontVenta.visibility = View.VISIBLE
                "+${venta}"
            }  else{
                binding.tvcontVenta.visibility = View.GONE
                return@observe
            }
        }
        viewModel.cont_devol.observe(viewLifecycleOwner) { devolucion ->
            binding.tvcontDevolucion.text = if (devolucion != 0){
                binding.tvcontDevolucion.visibility = View.VISIBLE
                "+${devolucion}"
            }  else{
                binding.tvcontDevolucion.visibility = View.GONE
                return@observe
            }
        }
        viewModel.cont_merma.observe(viewLifecycleOwner) { merma ->
            binding.tvcontMerma.text = if (merma != 0){
                binding.tvcontMerma.visibility = View.VISIBLE
                "+${merma}"
            }  else{
                binding.tvcontMerma.visibility = View.GONE
                return@observe
            }
        }
    }

    private fun configurarRecycler(){
        // ✅ Inicializar Adapter solo una vez
        adapter = OperacionAdapter(
            onItemClick = { operacion ->
                val bundle = Bundle().apply {
                    putInt("operacionId", operacion.operacion.id)
                }
                findNavController().navigate(R.id.action_nav_operaciones_to_detallesOperacion, bundle)
            },
            onQuantityClick = { operacion ->
                // Acción rápida sobre cantidad
            }
        )

        // ✅ Configurar RecyclerView
        binding.rvOperations.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOperations.adapter = adapter
        viewModel.operacionesLast.observe(viewLifecycleOwner) { lista ->
            adapter.submitList(lista)
        }
    }
    private fun accionTarjetas(){
        // ✅ Acciones de las tarjetas
        binding.cardEntrada.setOnClickListener {
            animarCard(it)
            navegarAgregarOperacion(1)
        }
        binding.cardVenta.setOnClickListener {
            animarCard(it)
            navegarAgregarOperacion(2)
        }
        binding.cardDevolucion.setOnClickListener {
            animarCard(it)
            navegarAgregarOperacion(3)
        }
        binding.cardMerma.setOnClickListener {
            animarCard(it)
            navegarAgregarOperacion(4)
        }
        binding.cardCierre.setOnClickListener {
            animarCard(it)
            findNavController().navigate(R.id.action_nav_operaciones_to_cerrarTurnoFragment)
        }
        binding.cardTurno.setOnClickListener {
            animarCard(it)
            findNavController().navigate(R.id.action_nav_operaciones_to_turnoFragment)
        }
    }

    private fun configurarBotones(){
        binding.tabVerTodos.setOnClickListener {
           // findNavController().navigate(R.id.action_nav_operaciones_to_itemListFragment)
        }
    }

    private fun navegarAgregarOperacion(tipo: Int) {
        val bundle = Bundle().apply {
            putInt("tipoOperacion", tipo)
        }
        findNavController().navigate(R.id.action_nav_operaciones_to_agregarOperacion, bundle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // ✅ Si tu DAO no expone LiveData, fuerza recarga manual
    override fun onResume() {
        super.onResume()
        viewModel.recargarOperaciones()
    }

    class OperacionAdapter(
        private val onItemClick: (OperacionConDetalles) -> Unit = {},
        private val onQuantityClick: (OperacionConDetalles) -> Unit = {}
    ) : ListAdapter<OperacionConDetalles, OperacionAdapter.ViewHolder>(DiffCallback()) {

        inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

            private val iconContainer: MaterialCardView = itemView.findViewById(R.id.iconContainer)
            private val ivOperationType: ImageView = itemView.findViewById(R.id.ivOperationType)
            private val tvProductName: TextView = itemView.findViewById(R.id.tvProductName)
            private val tvOperationMeta: TextView = itemView.findViewById(R.id.tvOperationMeta)
            private val quantityBadge: MaterialCardView = itemView.findViewById(R.id.quantityBadge)
            private val tvOperacionImporte: TextView = itemView.findViewById(R.id.tvOperationImporte)
            private val tvQuantityChange: TextView = itemView.findViewById(R.id.tvQuantityChange)

            fun bind(item: OperacionConDetalles) {
                val tipo = when (item.operacion.tipoOperacionId) {
                    1 -> "ENTRADA"
                    2 -> "VENTA"
                    3 -> "DEVOLUCIÓN"
                    4 -> "MERMA"
                    else -> "OTRO"
                }

                val style = when (item.operacion.tipoOperacionId) {
                    1 -> OperationStyle(R.drawable.ic_entrada, "#F0E6FF", "#E8F5E9", "#2E7D32")
                    2 -> OperationStyle(R.drawable.ic_venta, "#E0E7FF", "#FFF3E0", "#E65100")
                    3 -> OperationStyle(R.drawable.ic_devolucion, "#FFE4E8", "#FFEBEE", "#C62828")
                    4 -> OperationStyle(R.drawable.ic_merma, "#E8EAF6", "#E8EAF6", "#424242")
                    else -> OperationStyle(R.drawable.ic_file_download, "#E6E1E5", "#EEEEEE", "#424242")
                }

                iconContainer.setCardBackgroundColor(Color.parseColor(style.colorHex))
                ivOperationType.setImageResource(style.iconRes)
                val fechaFormateada = item.operacion.fecha?.toFechaHoraString()

                tvProductName.text = tipo
                tvOperationMeta.text = fechaFormateada
                tvOperacionImporte.text = "Total: ${item.operacion.importeTotal}"

                tvQuantityChange.text = if (item.detalles.isNotEmpty()) "+${item.detalles.size}" else "${item.detalles.count()}"

                quantityBadge.setCardBackgroundColor(style.badgeColor.toColorInt())
                tvQuantityChange.setTextColor(style.badgeTextColor.toColorInt())

                itemView.setOnClickListener { onItemClick(item) }
                quantityBadge.setOnClickListener { onQuantityClick(item) }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_operacion, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(getItem(position))
        }

        class DiffCallback : DiffUtil.ItemCallback<OperacionConDetalles>() {
            override fun areItemsTheSame(old: OperacionConDetalles, new: OperacionConDetalles): Boolean =
                old.operacion.id == new.operacion.id

            override fun areContentsTheSame(old: OperacionConDetalles, new: OperacionConDetalles): Boolean =
                old == new
        }

        data class OperationStyle(
            val iconRes: Int,
            val colorHex: String,
            val badgeColor: String,
            val badgeTextColor: String
        )
    }
}
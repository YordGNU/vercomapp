package com.geniumsoft.vercom.ui.features.cierre.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.data.local.entities.Turno
import java.text.SimpleDateFormat
import java.util.Locale

class HistorialCierreAdapter(
    private val onItemClick: (Turno) -> Unit
) : ListAdapter<Turno, HistorialCierreAdapter.CierreViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CierreViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_cierre, parent, false)
        return CierreViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: CierreViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class CierreViewHolder(
        itemView: View,
        private val onItemClick: (Turno) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private val tvFechas: TextView = itemView.findViewById(R.id.tvFechas)
        private val tvSaldo: TextView = itemView.findViewById(R.id.tvSaldo)
        private val tvObs: TextView = itemView.findViewById(R.id.tvObs)

        fun bind(turno: Turno) {
            val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

            val inicio = turno.saldoInicialFecha?.let { formato.format(it) } ?: "-"
            val fin = turno.saldoFinalFecha?.let { formato.format(it) } ?: "-"

            tvFechas.text = "Inicio: $inicio\nFin: $fin"
            tvSaldo.text = "S.Inicial: ${turno.saldoInicial} | S.Final: ${turno.saldoFinal}"
            tvObs.text = "Obs: ${turno.observaciones ?: ""}"

            // 🔹 Acción de click
            itemView.setOnClickListener {
                onItemClick(turno)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Turno>() {
        override fun areItemsTheSame(oldItem: Turno, newItem: Turno): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Turno, newItem: Turno): Boolean =
            oldItem == newItem
    }
}
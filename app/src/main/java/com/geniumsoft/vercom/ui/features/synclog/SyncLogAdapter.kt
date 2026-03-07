package com.geniumsoft.vercom.ui.features.synclog

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.data.local.entities.SyncLog

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SyncLogAdapter : ListAdapter<SyncLog, SyncLogAdapter.LogViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sync_log, parent, false)
        return LogViewHolder(view)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        val log = getItem(position)
        val tvFecha = holder.itemView.findViewById<TextView>(R.id.tvSyncTime)
        val tvEstado = holder.itemView.findViewById<TextView>(R.id.tvSyncTitle)
        val tvMensaje = holder.itemView.findViewById<TextView>(R.id.tvSyncDetails)

        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        tvFecha.text = sdf.format(Date(log.fecha))
        tvEstado.text = log.estado?:""
        tvMensaje.text = log.mensaje?: ""
    }

    class LogViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)

    class DiffCallback : DiffUtil.ItemCallback<SyncLog>() {
        override fun areItemsTheSame(oldItem: SyncLog, newItem: SyncLog) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: SyncLog, newItem: SyncLog) = oldItem == newItem
    }
}
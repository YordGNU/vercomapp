package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_logs")
data class SyncLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val referenciaId: Int, // productoId u operacionId
    val fecha: Long,
    val estado: String,
    val mensaje: String?
)
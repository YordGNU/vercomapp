package com.geniumsoft.vercom.data.local.entities

import androidx.room.Embedded
import androidx.room.Relation

data class OperacionConDetalles(
    @Embedded val operacion: Operacion,

    @Relation(
        parentColumn = "id",
        entityColumn = "operacionId"
    )
    val detalles: List<OperacionDetalle>

)
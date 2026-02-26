package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Usuario")
data class Usuario (
    @PrimaryKey(autoGenerate = true) val idLocal: Int = 0,
    val idExterno: Int? = null,
    val roleName: String? = "",
    val userName: String,
    val password: String,
    val email: String? = "",
    val isApproved: Boolean,
    val inactive: Boolean,
)
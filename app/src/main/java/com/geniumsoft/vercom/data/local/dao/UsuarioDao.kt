package com.geniumsoft.vercom.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

import com.geniumsoft.vercom.data.local.entities.Usuario

@Dao
interface UsuarioDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarUsuarios(lista: List<Usuario>)

    @Query("SELECT * FROM usuario WHERE userName = :userName LIMIT 1")
    suspend fun getUsuarioByUserName(userName: String): Usuario?

}
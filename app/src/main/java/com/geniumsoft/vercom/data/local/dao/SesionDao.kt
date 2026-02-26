package com.geniumsoft.vercom.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.geniumsoft.vercom.data.local.entities.Sesion

@Dao
interface SesionDao {
    @Query("SELECT * FROM sesion LIMIT 1")
    suspend fun getSesionActiva(): Sesion?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun iniciarSesion(sesion: Sesion)

    @Query("DELETE FROM sesion")
    suspend fun cerrarSesion()
}
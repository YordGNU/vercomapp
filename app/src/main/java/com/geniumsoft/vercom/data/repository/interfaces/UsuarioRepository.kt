package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.dao.UsuarioDao
import com.geniumsoft.vercom.data.local.entities.Usuario
import javax.inject.Inject

class UsuarioRepository @Inject constructor(
    private val usuarioDao: UsuarioDao
){
    suspend fun insertarUsuarios(usuarios: List<Usuario>){
        usuarioDao.insertarUsuarios(usuarios)
    }
}
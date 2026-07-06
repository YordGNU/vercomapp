package com.geniumsoft.vercom.ui.features.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import com.geniumsoft.vercom.data.local.dao.SesionDao
import com.geniumsoft.vercom.data.local.dao.UsuarioDao
import com.geniumsoft.vercom.ui.features.login.data.LoginDataSource
import com.geniumsoft.vercom.data.repository.interfaces.LoginRepository

/**
 * ViewModel provider factory to instantiate LoginViewModel.
 * Required given LoginViewModel has a non-empty constructor
 */
class LoginViewModelFactory(
    private val usuarioDao: UsuarioDao,
    private val sesionDao: SesionDao,
    private val prefs: PreferencesHelper
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            return LoginViewModel(
                loginRepository = LoginRepository(
                    dataSource = LoginDataSource(usuarioDao)
                ),
                sesionDao = sesionDao,
                prefs = prefs
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
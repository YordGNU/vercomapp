package com.geniumsoft.vercom.ui.features.login

import android.util.Patterns
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.R
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import com.geniumsoft.vercom.data.local.dao.SesionDao
import com.geniumsoft.vercom.data.local.entities.Sesion
import com.geniumsoft.vercom.data.repository.interfaces.LoginRepository
import com.geniumsoft.vercom.ui.features.login.data.Result
import kotlinx.coroutines.launch


class LoginViewModel(
    private val loginRepository: LoginRepository, 
    private val sesionDao: SesionDao,
    private val prefs: PreferencesHelper
) : ViewModel() {

    private val _loginForm = MutableLiveData<LoginFormState>()
    val loginFormState: LiveData<LoginFormState> = _loginForm

    private val _loginResult = MutableLiveData<LoginResult>()
    val loginResult: LiveData<LoginResult> = _loginResult

    fun login(username: String, password: String) {
        viewModelScope.launch {
            val result = loginRepository.login(username, password)
            if (result is Result.Success) {
                val loggedUser = result.data

                val puntoVentaId = prefs.puntoVentaId

                _loginResult.postValue(
                    LoginResult(success = LoggedInUserView(loggedUser.displayName))
                )

                sesionDao.iniciarSesion(
                    Sesion(
                        userId = loggedUser.userId.toInt(),
                        userName = loggedUser.displayName,
                        puntoVentaId = if (puntoVentaId != -1) puntoVentaId else null,
                        fechaLogin = System.currentTimeMillis()
                    )
                )
            } else {
                _loginResult.postValue(LoginResult(error = R.string.login_failed))
            }
        }
    }

    fun loginDataChanged(username: String, password: String) {
        if (!isUserNameValid(username)) {
            _loginForm.value = LoginFormState(usernameError = R.string.invalid_username)
        } else if (!isPasswordValid(password)) {
            _loginForm.value = LoginFormState(passwordError = R.string.invalid_password)
        } else {
            _loginForm.value = LoginFormState(isDataValid = true)
        }
    }


    // A placeholder username validation check
    private fun isUserNameValid(username: String): Boolean {
        return username.isNotBlank()
    }

    // A placeholder password validation check
    private fun isPasswordValid(password: String): Boolean {
        return password.isNotBlank()
    }
}
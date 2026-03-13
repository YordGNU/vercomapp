package com.geniumsoft.vercom.ui.features.login

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.geniumsoft.vercom.R

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.login_container, LoginFragment())
                .commitNow()
        }
    }

}
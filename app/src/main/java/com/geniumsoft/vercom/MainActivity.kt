package com.geniumsoft.vercom

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import androidx.navigation.ui.setupWithNavController
import com.geniumsoft.vercom.core.utils.ThemePreferences
import com.geniumsoft.vercom.data.local.AppDatabase
import com.geniumsoft.vercom.databinding.ActivityMainBinding
import com.geniumsoft.vercom.ui.features.login.LoginActivity
import com.google.android.material.navigation.NavigationView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ThemePreferences.applyTheme(this) se movió a VercomApp para evitar recreaciones prematuras y ClassCastException en algunos dispositivos
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.appBarMain.toolbar as Toolbar?)

        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        val firstRun = prefs.getBoolean("firstRun", true)


        // Caso 1: primera ejecución → lanzar Wizard
        if (firstRun) {
            startActivity(Intent(this, WizardActivity::class.java))
            finish()
            return
        }

        val sesionDao = AppDatabase.getInstance(this).sesionDao()
        lifecycleScope.launch {
            val sesion = sesionDao.getSesionActiva()
            if (sesion == null) {
                // Caso 2: no hay sesión → lanzar LoginActivity
                val intent = Intent(this@MainActivity, LoginActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                // Caso 3: sesión activa → configurar navegación normal
                val navHostFragment = supportFragmentManager
                    .findFragmentById(R.id.nav_host_fragment_content_main) as NavHostFragment
                val navController = navHostFragment.navController

                navController.navigate(R.id.nav_home)

                binding.navView?.let {
                    appBarConfiguration = AppBarConfiguration(
                        setOf(
                            R.id.nav_home, R.id.nav_productos, R.id.nav_operaciones,
                            R.id.nav_reportes, R.id.nav_ajustes
                        ),
                        binding.drawerLayout
                    )
                    setupActionBarWithNavController(navController, appBarConfiguration)
                    it.setupWithNavController(navController)
                }



                binding.appBarMain.contentMain.bottomNavView?.let {
                    appBarConfiguration = AppBarConfiguration(
                        setOf(
                            R.id.nav_home, R.id.nav_productos, R.id.nav_operaciones,
                            R.id.nav_reportes, R.id.nav_ajustes
                        )
                    )
                    setupActionBarWithNavController(navController, appBarConfiguration)
                    it.setupWithNavController(navController)
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        val result = super.onCreateOptionsMenu(menu)
        val navView: NavigationView? = findViewById(R.id.nav_view)
        if (navView == null) {
            menuInflater.inflate(R.menu.overflow, menu)
        }
        return result
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_ajustes -> {
                val navController = findNavController(R.id.nav_host_fragment_content_main)
                navController.navigate(R.id.nav_ajustes)
                return true
            }
            R.id.nav_logout -> {
                lifecycleScope.launch {
                    AppDatabase.getInstance(this@MainActivity).sesionDao().cerrarSesion()
                    val intent = Intent(this@MainActivity, LoginActivity::class.java)
                    startActivity(intent)
                    finish()
                }
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
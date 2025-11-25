package com.example.kebumy_app.ui.admin

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.kebumy_app.R
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.databinding.ActivityAdminBinding
import com.example.kebumy_app.ui.admin.fragments.AdminDashboardFragment
import com.example.kebumy_app.ui.admin.fragments.AdminOrdersFragment
import com.example.kebumy_app.ui.admin.fragments.AdminProductsFragment
import com.example.kebumy_app.ui.admin.fragments.AdminUsersFragment
import com.example.kebumy_app.ui.auth.LoginActivity

/**
 * AdminActivity - Actividad principal para administradores
 * Equivalente a vista_administrador.html del proyecto web
 * Usa fragments para dashboard, productos, usuarios y órdenes
 */
class AdminActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityAdminBinding
    private lateinit var preferencesManager: PreferencesManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        preferencesManager = PreferencesManager(this)
        
        // Verificar si el usuario está logueado y es administrador
        if (!preferencesManager.isUserLoggedIn() || !preferencesManager.isAdmin()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        
        setupToolbar()
        setupBottomNavigation()
        
        // Mostrar dashboard por defecto
        if (savedInstanceState == null) {
            loadFragment(AdminDashboardFragment())
        }
    }
    
    /**
     * Configurar toolbar
     */
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.admin_panel)
            subtitle = "Bienvenido, ${preferencesManager.getLoggedInUser()?.name ?: "Administrador"}"
        }
    }
    
    /**
     * Configurar navegación inferior
     */
    private fun setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> {
                    loadFragment(AdminDashboardFragment())
                    true
                }
                R.id.nav_products -> {
                    loadFragment(AdminProductsFragment())
                    true
                }
                R.id.nav_users -> {
                    loadFragment(AdminUsersFragment())
                    true
                }
                R.id.nav_orders -> {
                    loadFragment(AdminOrdersFragment())
                    true
                }
                else -> false
            }
        }
    }
    
    /**
     * Cargar fragment
     */
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
    
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.admin_menu, menu)
        return true
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                logout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    /**
     * Cerrar sesión
     */
    private fun logout() {
        preferencesManager.logout()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
package com.example.kebumy_app.ui.client

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.appbar.MaterialToolbar
import com.example.kebumy_app.R
import com.example.kebumy_app.ui.auth.LoginActivity
import com.example.kebumy_app.ui.client.fragments.ClientCatalogFragment
import com.example.kebumy_app.ui.client.fragments.ClientCartFragment
import com.example.kebumy_app.ui.client.fragments.ClientOrdersFragment
import com.example.kebumy_app.ui.client.fragments.ClientProfileFragment
import com.example.kebumy_app.data.local.PreferencesManager

class ClientActivity : AppCompatActivity() {
            private var isProfileVisible = false
            override fun onCreateOptionsMenu(menu: android.view.Menu?): Boolean {
                // Only show logout when profile is visible
                if (isProfileVisible) {
                    menuInflater.inflate(R.menu.client_profile_menu, menu)
                    return true
                }
                return false
            }

            override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
                if (item.itemId == R.id.action_logout) {
                    performLogout()
                    return true
                }
                return super.onOptionsItemSelected(item)
            }
        override fun onWindowFocusChanged(hasFocus: Boolean) {
            super.onWindowFocusChanged(hasFocus)
            if (hasFocus) {
                hideSystemNavigationBarCompat()
            }
        }

        private fun hideSystemNavigationBarCompat() {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                window.insetsController?.let { controller ->
                    controller.hide(android.view.WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                )
            }
        }
    
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var toolbar: MaterialToolbar
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_client)
        
        // Verificar autenticación
        preferencesManager = PreferencesManager(this)
        if (!preferencesManager.isUserLoggedIn()) {
            redirectToLogin()
            return
        }
        
        // Verificar que es un usuario cliente
        if (preferencesManager.isAdmin()) {
            Log.w("ClientActivity", "Usuario admin intentando acceder a vista cliente")
            finish()
            return
        }
        
        initViews()
        setupBottomNavigation()
        
        // Mostrar fragmento inicial
        if (savedInstanceState == null) {
            handleNavigationIntent()
        }
    }
    
    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        bottomNavigation = findViewById(R.id.bottom_navigation)
        
        setSupportActionBar(toolbar)
    }
    
    private fun setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_catalog -> {
                    loadFragment(ClientCatalogFragment())
                    updateToolbarTitle("🛍️ Catálogo")
                    isProfileVisible = false
                    invalidateOptionsMenu()
                    true
                }
                R.id.nav_cart -> {
                    loadFragment(ClientCartFragment())
                    updateToolbarTitle("🛒 Mi Carrito")
                    isProfileVisible = false
                    invalidateOptionsMenu()
                    true
                }
                R.id.nav_orders -> {
                    loadFragment(ClientOrdersFragment())
                    updateToolbarTitle("📦 Mis Pedidos")
                    isProfileVisible = false
                    invalidateOptionsMenu()
                    true
                }
                R.id.nav_profile -> {
                    loadFragment(ClientProfileFragment())
                    updateToolbarTitle("👤 Mi Perfil")
                    isProfileVisible = true
                    invalidateOptionsMenu()
                    true
                }
                else -> false
            }
        }
        
        // Seleccionar el primer item por defecto
        bottomNavigation.selectedItemId = R.id.nav_catalog
    }
    
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
    
    private fun updateToolbarTitle(title: String) {
        toolbar.title = title
    }
    
    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    private fun handleNavigationIntent() {
        when {
            intent.getBooleanExtra("open_orders", false) -> {
                // Navegar a la sección de pedidos
                bottomNavigation.selectedItemId = R.id.nav_orders
            }
            intent.getBooleanExtra("open_catalog", false) -> {
                // Navegar al catálogo
                bottomNavigation.selectedItemId = R.id.nav_catalog
            }
            else -> {
                // Fragmento por defecto
                loadFragment(ClientCatalogFragment())
            }
        }
    }
    
    // Métodos para navegación programática
    fun goToCart() {
        bottomNavigation.selectedItemId = R.id.nav_cart
    }
    
    fun goToCatalog() {
        bottomNavigation.selectedItemId = R.id.nav_catalog
    }
    
    private fun performLogout() {
        // Limpiar sesión
        preferencesManager.logout()
        
        // Navegar al login
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
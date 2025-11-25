package com.example.kebumy_app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.databinding.ActivityMainBinding
import com.example.kebumy_app.ui.admin.AdminActivity
import com.example.kebumy_app.ui.auth.LoginActivity
import com.example.kebumy_app.ui.client.ClientActivity

/**
 * MainActivity - Splash Screen y Router
 * Equivalente al flujo de redirección automática del proyecto web
 * Verifica si el usuario está logueado y redirige según su rol
 */
class MainActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var preferencesManager: PreferencesManager
    
    companion object {
        private const val SPLASH_DELAY = 2000L // 2 segundos
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Inicializar binding
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Inicializar PreferencesManager
        preferencesManager = PreferencesManager(this)
        
        // Configurar UI del splash
        setupSplashScreen()
        
        // Navegar después del delay
        Handler(Looper.getMainLooper()).postDelayed({
            navigateToAppropriateScreen()
        }, SPLASH_DELAY)
    }
    
    /**
     * Configurar pantalla de splash
     */
    private fun setupSplashScreen() {
        // Aquí se puede mostrar el logo de Kebumy, animaciones, etc.
        // Por ahora mantenemos la configuración básica
    }
    
    /**
     * Navegar a la pantalla apropiada según el estado de autenticación
     * Equivale a la lógica de redirección del login.js del web
     */
    private fun navigateToAppropriateScreen() {
        val isLoggedIn = preferencesManager.isUserLoggedIn()
        val isAdmin = preferencesManager.isAdmin()
        val userRole = preferencesManager.getUserRole()
        val currentUser = preferencesManager.getLoggedInUser()
        
        // Debug logs
        android.util.Log.d("MainActivity", "=== NAVEGACIÓN DESDE MAIN ACTIVITY ===")
        android.util.Log.d("MainActivity", "isUserLoggedIn(): $isLoggedIn")
        android.util.Log.d("MainActivity", "isAdmin(): $isAdmin")
        android.util.Log.d("MainActivity", "getUserRole(): $userRole")
        android.util.Log.d("MainActivity", "Usuario actual: $currentUser")
        
        when {
            !isLoggedIn -> {
                // No está logueado -> LoginActivity
                android.util.Log.d("MainActivity", "Navegando a LoginActivity")
                startActivity(Intent(this, LoginActivity::class.java))
            }
            isAdmin -> {
                // Es administrador -> AdminActivity
                android.util.Log.d("MainActivity", "Navegando a AdminActivity")
                startActivity(Intent(this, AdminActivity::class.java))
            }
            else -> {
                // Es usuario regular -> ClientActivity
                android.util.Log.d("MainActivity", "Navegando a ClientActivity")
                startActivity(Intent(this, ClientActivity::class.java))
            }
        }
        
        // Cerrar MainActivity para que no esté en el stack
        finish()
    }
}
package com.example.kebumy_app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.kebumy_app.R
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.repository.AuthRepository
import com.example.kebumy_app.databinding.ActivityLoginBinding
import com.example.kebumy_app.ui.admin.AdminActivity
import com.example.kebumy_app.ui.client.ClientActivity
import com.example.kebumy_app.utils.ValidationUtils
import kotlinx.coroutines.launch

/**
 * LoginActivity - Pantalla de inicio de sesión
 * Equivalente a Inicio_sesion.html y la lógica de login.js del proyecto web
 */
class LoginActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLoginBinding
    private lateinit var authRepository: AuthRepository
    private lateinit var preferencesManager: PreferencesManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Inicializar dependencias
        preferencesManager = PreferencesManager(this)
        authRepository = AuthRepository(preferencesManager)
        
        setupViews()
        setupClickListeners()
    }
    
    /**
     * Configurar vistas iniciales
     */
    private fun setupViews() {
        // Si ya está logueado, redirigir
        if (authRepository.isUserLoggedIn()) {
            redirectToAppropriateScreen()
            return
        }
        
        // Configurar toolbar si es necesario
        supportActionBar?.hide()
    }
    
    /**
     * Configurar listeners de clicks
     */
    private fun setupClickListeners() {
        // Botón de login
        binding.btnLogin.setOnClickListener {
            performLogin()
        }
        
        // Link para registro
        binding.tvRegisterLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        
        // Link de olvidé contraseña (por implementar)
        binding.tvForgotPassword.setOnClickListener {
            Toast.makeText(this, "Funcionalidad por implementar", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Realizar login
     * Equivale al fetch de /api/usuarios/login del web
     */
    private fun performLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        
        // Validaciones
        if (!validateInputs(email, password)) {
            return
        }
        
        // Mostrar loading
        setLoadingState(true)
        
        // Realizar login
        lifecycleScope.launch {
            when (val result = authRepository.login(email, password)) {
                is ApiResult.Success -> {
                    setLoadingState(false)
                    
                    val authResponse = result.data
                    if (authResponse.success && authResponse.user != null) {
                        // Guardar sesión
                        authRepository.saveUserSession(authResponse.user, authResponse.token)
                        
                        // Mostrar mensaje de éxito
                        Toast.makeText(
                            this@LoginActivity,
                            getString(R.string.login_success),
                            Toast.LENGTH_SHORT
                        ).show()
                        
                        // Redirigir según rol
                        redirectToAppropriateScreen()
                    } else {
                        showError(authResponse.message ?: "Error desconocido")
                    }
                }
                
                is ApiResult.Error -> {
                    setLoadingState(false)
                    showError(result.message)
                }
                
                is ApiResult.Loading -> {
                    // Ya se maneja arriba
                }
            }
        }
    }
    
    /**
     * Validar inputs del formulario
     * Equivale a las validaciones de login.js del web
     */
    private fun validateInputs(email: String, password: String): Boolean {
        // Limpiar errores previos
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        
        var isValid = true
        
        // Validar email
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.field_required)
            isValid = false
        } else if (!ValidationUtils.isValidEmail(email)) {
            binding.tilEmail.error = getString(R.string.invalid_email)
            isValid = false
        }
        
        // Validar password
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.field_required)
            isValid = false
        }
        
        return isValid
    }
    
    /**
     * Establecer estado de carga
     */
    private fun setLoadingState(isLoading: Boolean) {
        binding.btnLogin.isEnabled = !isLoading
        binding.btnLogin.text = if (isLoading) {
            getString(R.string.loading)
        } else {
            getString(R.string.login_button)
        }
        
        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
    }
    
    /**
     * Mostrar error
     */
    private fun showError(message: String) {
        val userMessage = if (message.contains("403") || message.contains("contraseña incorrecta", true)) {
            "Contraseña incorrecta"
        } else {
            message
        }
        Toast.makeText(this, userMessage, Toast.LENGTH_LONG).show()
    }
    
    /**
     * Redirigir a la pantalla apropiada según el rol
     * Equivale a la lógica de redirección después del login del web
     */
    private fun redirectToAppropriateScreen() {
        val currentUser = authRepository.getCurrentUser()
        val isAdmin = authRepository.isAdmin()
        val userRole = preferencesManager.getUserRole()
        
        // Debug logs
        android.util.Log.d("LoginActivity", "Usuario actual: $currentUser")
        android.util.Log.d("LoginActivity", "typeUser: ${currentUser?.typeUser}")
        android.util.Log.d("LoginActivity", "isAdmin(): $isAdmin")
        android.util.Log.d("LoginActivity", "getUserRole(): $userRole")
        
        val intent = if (isAdmin) {
            android.util.Log.d("LoginActivity", "Redirigiendo a AdminActivity")
            Intent(this, AdminActivity::class.java)
        } else {
            android.util.Log.d("LoginActivity", "Redirigiendo a ClientActivity")
            Intent(this, ClientActivity::class.java)
        }
        
        startActivity(intent)
        finish() // Cerrar LoginActivity
    }
}
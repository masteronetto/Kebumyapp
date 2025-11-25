package com.example.kebumy_app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.kebumy_app.R
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.User
import com.example.kebumy_app.data.repository.AuthRepository
import com.example.kebumy_app.databinding.ActivityRegisterBinding
import com.example.kebumy_app.ui.admin.AdminActivity
import com.example.kebumy_app.ui.client.ClientActivity
import com.example.kebumy_app.utils.ValidationUtils
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityRegisterBinding
    private lateinit var authRepository: AuthRepository
    private lateinit var preferencesManager: PreferencesManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        preferencesManager = PreferencesManager(this)
        authRepository = AuthRepository(preferencesManager)
        
        setupClickListeners()
    }
    
    private fun setupClickListeners() {
        binding.btnRegister.setOnClickListener {
            if (validateInputs()) {
                performRegistration()
            }
        }
        
        binding.tvLoginLink.setOnClickListener {
            navigateToLogin()
        }
    }
    
    private fun validateInputs(): Boolean {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirmPassword = binding.etConfirmPassword.text.toString()
        
        // Reset previous error states
        binding.tilName.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null
        
        var isValid = true
        
        // Validate name
        if (name.isEmpty()) {
            binding.tilName.error = getString(R.string.error_name_required)
            isValid = false
        } else if (name.length < 2) {
            binding.tilName.error = getString(R.string.error_name_too_short)
            isValid = false
        }
        
        // Validate email
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.error_email_required)
            isValid = false
        } else if (!ValidationUtils.isValidEmail(email)) {
            binding.tilEmail.error = getString(R.string.error_invalid_email)
            isValid = false
        }
        
        // Validate password
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_password_required)
            isValid = false
        } else if (password.length < 8) {
            binding.tilPassword.error = "La contraseña debe tener al menos 8 caracteres"
            isValid = false
        } else if (!password.any { it.isLetter() }) {
            binding.tilPassword.error = "La contraseña debe contener al menos una letra"
            isValid = false
        }
        
        // Validate confirm password
        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.error = getString(R.string.error_confirm_password_required)
            isValid = false
        } else if (password != confirmPassword) {
            binding.tilConfirmPassword.error = getString(R.string.error_passwords_not_match)
            isValid = false
        }
        
        return isValid
    }
    
    private fun performRegistration() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString()
        
        // Show loading state
        setLoadingState(true)
        
        lifecycleScope.launch {
            when (val result = authRepository.register(name, email, password)) {
                is ApiResult.Success -> {
                    val authResponse = result.data
                    Log.d("RegisterActivity", "Respuesta de registro: $authResponse")
                    
                    // Verificar si tenemos datos del usuario
                    val user = authResponse.user
                    if (user != null && user.name != "Usuario" && user.email != "unknown@kebumy.com") {
                        Log.d("RegisterActivity", "Usuario válido obtenido: $user")
                        handleRegistrationSuccess(user, authResponse.token)
                    } else {
                        Log.w("RegisterActivity", "Usuario con datos por defecto, posible problema en Xano")
                        handleRegistrationError("Registro exitoso pero no se pudieron obtener los datos del usuario. Intenta hacer login.")
                    }
                }
                is ApiResult.Error -> {
                    val errorMessage = when {
                        result.message.contains("email", ignoreCase = true) -> getString(R.string.error_email_already_exists)
                        result.message.contains("network", ignoreCase = true) -> getString(R.string.error_network)
                        else -> result.message.ifEmpty { getString(R.string.error_registration_failed) }
                    }
                    handleRegistrationError(errorMessage)
                }
                is ApiResult.Loading -> {
                    // Loading state already handled
                }
            }
            setLoadingState(false)
        }
    }
    
    private fun handleRegistrationSuccess(user: User, token: String?) {
        // Save user session
        authRepository.saveUserSession(user, token)
        
        // Show success message
        Snackbar.make(
            binding.root,
            getString(R.string.registration_success),
            Snackbar.LENGTH_SHORT
        ).show()
        
        // Navigate to appropriate screen based on role
        if (authRepository.isAdmin()) {
            navigateToAdminActivity()
        } else {
            navigateToClientActivity()
        }
        
        finish()
    }
    
    private fun handleRegistrationError(errorMessage: String) {
        Snackbar.make(
            binding.root,
            errorMessage,
            Snackbar.LENGTH_LONG
        ).show()
    }
    
    private fun setLoadingState(isLoading: Boolean) {
        binding.btnRegister.isEnabled = !isLoading
        binding.btnRegister.text = if (isLoading) {
            getString(R.string.registering)
        } else {
            getString(R.string.register_button)
        }
        
        // Disable/enable input fields
        binding.etName.isEnabled = !isLoading
        binding.etEmail.isEnabled = !isLoading
        binding.etPassword.isEnabled = !isLoading
        binding.etConfirmPassword.isEnabled = !isLoading
        binding.tvLoginLink.isEnabled = !isLoading
        
        // Show/hide progress indicator
        if (isLoading) {
            binding.btnRegister.icon = getDrawable(android.R.drawable.ic_popup_sync)
        } else {
            binding.btnRegister.icon = null
        }
    }
    
    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }
    
    private fun navigateToAdminActivity() {
        val intent = Intent(this, AdminActivity::class.java)
        startActivity(intent)
    }
    
    private fun navigateToClientActivity() {
        val intent = Intent(this, ClientActivity::class.java)
        startActivity(intent)
    }
}
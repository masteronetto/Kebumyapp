package com.example.kebumy_app.data.repository

import android.util.Log
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.*

/**
 * Repository para manejo de autenticación
 * Equivalente a las funciones de login.js del proyecto web
 */
class AuthRepository(private val preferencesManager: PreferencesManager) {
    
    private val authService = ApiClient.authService
    
    companion object {
        private const val TAG = "AuthRepository"
    }
    
    /**
     * Login de usuario
     * Equivale al fetch de /api/usuarios/login del web
     */
    suspend fun login(email: String, password: String): ApiResult<AuthResponse> {
        Log.d(TAG, "Iniciando login para email: $email")
        val request = LoginRequest(email, password)
        Log.d(TAG, "Request de login: $request")
        
        // Paso 1: Hacer login para obtener token
        val loginResult = safeApiCall {
            Log.d(TAG, "Realizando llamada a authService.login")
            authService.login(request)
        }
        
        return when (loginResult) {
            is ApiResult.Success -> {
                val loginResponse = loginResult.data
                Log.d(TAG, "Login exitoso, obteniendo datos del usuario...")
                
                // Paso 2: Usar el token para obtener datos completos del usuario
                val userInfoResult = safeApiCall {
                    authService.validateToken("Bearer ${loginResponse.authToken}")
                }
                
                when (userInfoResult) {
                    is ApiResult.Success -> {
                        val userInfo = userInfoResult.data // Ya es User directamente
                        // Crear AuthResponse con datos completos del usuario
                        val completeAuthResponse = AuthResponse(
                            authToken = loginResponse.authToken,
                            id = userInfo.id,
                            createdAt = userInfo.createdAt,
                            name = userInfo.name,
                            email = userInfo.email,
                            role = userInfo.role,
                            typeUser = userInfo.typeUser
                        )
                        Log.d(TAG, "Datos completos del usuario obtenidos: $completeAuthResponse")
                        ApiResult.Success(completeAuthResponse)
                    }
                    is ApiResult.Error -> {
                        Log.e(TAG, "Error al obtener datos del usuario: ${userInfoResult.message}")
                        ApiResult.Error("Error al obtener datos del usuario: ${userInfoResult.message}")
                    }
                    is ApiResult.Loading -> ApiResult.Loading
                }
            }
            is ApiResult.Error -> {
                Log.e(TAG, "Error en login: ${loginResult.message}")
                loginResult
            }
            is ApiResult.Loading -> loginResult
        }
    }
    
    /**
     * Registro de usuario
     * Equivale al fetch de /api/usuarios/registro del web
     */
    /**
     * Registro de usuario
     * Equivale al fetch de /api/usuarios/registro del web
     */
    suspend fun register(name: String, email: String, password: String): ApiResult<AuthResponse> {
        Log.d(TAG, "Iniciando registro para email: $email, name: $name")
        val request = RegisterRequest(name, email, password)
        Log.d(TAG, "Request de registro: $request")
        Log.d(TAG, "type_user en el request: ${request.typeUser}")
        
        // Paso 1: Hacer registro para obtener token
        val registerResult = safeApiCall {
            Log.d(TAG, "Realizando llamada a authService.register")
            authService.register(request)
        }
        
        return when (registerResult) {
            is ApiResult.Success -> {
                val registerResponse = registerResult.data
                Log.d(TAG, "Registro exitoso, respuesta inicial: $registerResponse")
                
                // Si el registro devuelve un token, obtener datos completos del usuario
                if (registerResponse.authToken != null) {
                    Log.d(TAG, "Token obtenido, obteniendo datos completos del usuario...")
                    
                    // Paso 2: Usar el token para obtener datos completos del usuario
                    val userInfoResult = safeApiCall {
                        authService.validateToken("Bearer ${registerResponse.authToken}")
                    }
                    
                    when (userInfoResult) {
                        is ApiResult.Success -> {
                            val userInfo = userInfoResult.data
                            Log.d(TAG, "Datos completos del usuario obtenidos: $userInfo")
                            Log.d(TAG, "type_user del usuario registrado: ${userInfo.typeUser}")
                            
                            // Crear AuthResponse con datos completos del usuario
                            val completeAuthResponse = AuthResponse(
                                authToken = registerResponse.authToken,
                                id = userInfo.id,
                                createdAt = userInfo.createdAt,
                                name = userInfo.name,
                                email = userInfo.email,
                                role = userInfo.role,
                                typeUser = userInfo.typeUser
                            )
                            Log.d(TAG, "AuthResponse completo creado: $completeAuthResponse")
                            ApiResult.Success(completeAuthResponse)
                        }
                        is ApiResult.Error -> {
                            Log.e(TAG, "Error al obtener datos del usuario registrado: ${userInfoResult.message}")
                            // Devolver el registro original aunque no tengamos datos completos
                            ApiResult.Success(registerResponse)
                        }
                        is ApiResult.Loading -> ApiResult.Loading
                    }
                } else {
                    Log.w(TAG, "No se obtuvo token en el registro")
                    ApiResult.Success(registerResponse)
                }
            }
            is ApiResult.Error -> {
                Log.e(TAG, "Error en registro: ${registerResult.message}")
                registerResult
            }
            is ApiResult.Loading -> registerResult
        }
    }
    
    /**
     * Logout
     */
    suspend fun logout(): ApiResult<Unit> {
        val token = preferencesManager.getAuthToken()
        return if (token != null) {
            val result = safeApiCall {
                authService.logout("Bearer $token")
            }
            // Limpiar sesión local independientemente del resultado del servidor
            preferencesManager.logout()
            ApiResult.Success(Unit)
        } else {
            preferencesManager.logout()
            ApiResult.Success(Unit)
        }
    }
    
    /**
     * Validar token de autenticación
     */
    suspend fun validateToken(): ApiResult<User> {
        val token = preferencesManager.getAuthToken()
        return if (token != null) {
            safeApiCall {
                authService.validateToken("Bearer $token")
            }.let { result ->
                when (result) {
                    is ApiResult.Success -> {
                        // result.data ya es User directamente
                        ApiResult.Success(result.data)
                    }
                    is ApiResult.Error -> result
                    is ApiResult.Loading -> result
                }
            }
        } else {
            ApiResult.Error("Token no encontrado")
        }
    }
    
    /**
     * Guardar sesión de usuario
     */
    fun saveUserSession(user: User, token: String? = null) {
        preferencesManager.saveUserSession(user, token)
    }
    
    /**
     * Verificar si el usuario está logueado
     */
    fun isUserLoggedIn(): Boolean {
        return preferencesManager.isUserLoggedIn()
    }
    
    /**
     * Obtener usuario actual
     */
    fun getCurrentUser(): User? {
        return preferencesManager.getLoggedInUser()
    }
    
    /**
     * Verificar si el usuario actual es administrador
     */
    fun isAdmin(): Boolean {
        return preferencesManager.isAdmin()
    }
    
    /**
     * Obtener token de autenticación
     */
    fun getAuthToken(): String? {
        return preferencesManager.getAuthToken()
    }
}
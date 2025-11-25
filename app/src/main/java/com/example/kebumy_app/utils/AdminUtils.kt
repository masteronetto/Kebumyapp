package com.example.kebumy_app.utils

import android.util.Log
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.models.LoginRequest
import com.example.kebumy_app.data.models.RegisterRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Utilidad para operaciones administrativas en masa
 */
object AdminUtils {
    
    private const val TAG = "AdminUtils"
    
    /**
     * Obtener token de administrador usando credenciales específicas
     */
    suspend fun getAdminToken(email: String = "admin@kebumy.com", password: String = "admin123"): String? {
        return withContext(Dispatchers.IO) {
            try {
                val loginRequest = LoginRequest(email = email, password = password)
                val result = safeApiCall { 
                    ApiClient.authService.login(loginRequest) 
                }
                
                when (result) {
                    is ApiResult.Success -> {
                        Log.d(TAG, "Token admin obtenido exitosamente")
                        result.data.authToken
                    }
                    is ApiResult.Error -> {
                        Log.e(TAG, "Error al obtener token admin: ${result.message}")
                        null
                    }
                    is ApiResult.Loading -> {
                        Log.d(TAG, "Obteniendo token admin...")
                        null
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción al obtener token admin: ${e.message}")
                null
            }
        }
    }
    
    /**
     * Eliminar todos los usuarios existentes (PELIGROSO - solo para limpieza)
     */
    suspend fun deleteAllUsers(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val adminToken = getAdminToken()
                if (adminToken == null) {
                    Log.e(TAG, "No se pudo obtener token de administrador")
                    return@withContext false
                }
                
                // Obtener todos los usuarios
                val usersResult = safeApiCall {
                    ApiClient.userService.getUsers("Bearer $adminToken")
                }
                
                when (usersResult) {
                    is ApiResult.Success -> {
                        val users = usersResult.data // Ahora es List<User> directamente
                        Log.i(TAG, "Encontrados ${users.size} usuarios para eliminar")
                        
                        var deletedCount = 0
                        users.forEach { user ->
                            try {
                                val deleteResult = safeApiCall {
                                    ApiClient.userService.deleteUser("Bearer $adminToken", user.id)
                                }
                                
                                when (deleteResult) {
                                    is ApiResult.Success -> {
                                        deletedCount++
                                        Log.i(TAG, "Usuario eliminado: ${user.name} (ID: ${user.id})")
                                    }
                                    is ApiResult.Error -> {
                                        Log.e(TAG, "Error al eliminar usuario ${user.name}: ${deleteResult.message}")
                                    }
                                    is ApiResult.Loading -> {
                                        Log.d(TAG, "Eliminando usuario ${user.name}...")
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Excepción al eliminar usuario ${user.name}: ${e.message}")
                            }
                        }
                        
                        Log.i(TAG, "Proceso completado. Eliminados $deletedCount de ${users.size} usuarios")
                        deletedCount == users.size
                    }
                    is ApiResult.Error -> {
                        Log.e(TAG, "Error al obtener usuarios: ${usersResult.message}")
                        false
                    }
                    is ApiResult.Loading -> {
                        Log.d(TAG, "Obteniendo usuarios...")
                        false
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción en deleteAllUsers: ${e.message}")
                false
            }
        }
    }
}
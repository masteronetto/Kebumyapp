package com.example.kebumy_app.data.models

import com.google.gson.annotations.SerializedName

/**
 * Modelo de datos para Usuario basado en Xano
 * Equivalente a la tabla 'user' en Xano y 'usuarios' en MySQL
 */
data class User(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("created_at")
    val createdAt: Long,
    
    @SerializedName("name")
    val name: String,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("password")
    val password: String? = null, // No se devuelve en respuestas por seguridad
    
    @SerializedName("account_id")
    val accountId: Int? = null,
    
    @SerializedName("role")
    val role: String, // Campo fijo de Xano (siempre "member")
    
    @SerializedName("type_user")
    val typeUser: String? = null, // Campo real para diferenciación: "user" o "admin"
    
    @SerializedName("password_reset")
    val passwordReset: PasswordReset? = null
)

data class PasswordReset(
    @SerializedName("token")
    val token: String? = null,
    
    @SerializedName("expiration")
    val expiration: Long? = null
)

/**
 * Modelo para login request
 */
data class LoginRequest(
    @SerializedName("email")
    val email: String,
    
    @SerializedName("password")
    val password: String
)

/**
 * Modelo para registro request
 */
data class RegisterRequest(
    @SerializedName("name")
    val name: String,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("password")
    val password: String,
    
    @SerializedName("type_user")
    val typeUser: String = "user" // "user" (cliente) o "admin" (administrador)
)

/**
 * Modelo para actualización de usuario desde admin
 */
data class UpdateUserRequest(
    @SerializedName("user_id")
    val userId: Int,
    
    @SerializedName("name")
    val name: String,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("password")
    val password: String,
    
    @SerializedName("type_user")
    val typeUser: String
)

/**
 * Modelo para eliminación de usuario desde admin
 */
data class DeleteUserRequest(
    @SerializedName("user_id")
    val userId: Int
)

/**
 * Respuesta básica de login de Xano (solo token y user_id)
 */
data class LoginResponse(
    @SerializedName("authToken")
    val authToken: String? = null,
    
    @SerializedName("user_id")
    val userId: Int = 0
)

/**
 * Modelo para crear usuario desde admin
 */
data class CreateUserRequest(
    @SerializedName("name")
    val name: String,
    
    @SerializedName("email")
    val email: String,
    
    @SerializedName("password")
    val password: String,
    
    @SerializedName("role")
    val role: String = "member", // "member" o "admin"
    
    @SerializedName("type_user")
    val typeUser: String = "user" // "user" (cliente) o "admin" (administrador)
)

/**
 * Respuesta de autenticación completa
 * Combinación de login response + datos del usuario
 */
data class AuthResponse(
    @SerializedName("authToken")
    val authToken: String? = null,
    
    @SerializedName("id")
    val id: Int = 0,
    
    @SerializedName("created_at")
    val createdAt: Long = 0,
    
    @SerializedName("name")
    val name: String? = null,
    
    @SerializedName("email")
    val email: String? = null,
    
    @SerializedName("role")
    val role: String? = null,
    
    @SerializedName("type_user")
    val typeUser: String? = null
) {
    // Propiedades de compatibilidad para el código existente
    val success: Boolean get() = true
    val user: User get() = User(
        id = id,
        createdAt = createdAt,
        name = name ?: "Usuario",
        email = email ?: "unknown@kebumy.com",
        role = role ?: "member",
        typeUser = typeUser ?: "user",
        accountId = null,
        password = null
    )
    val token: String? get() = authToken
    val message: String? get() = null
}
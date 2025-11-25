package com.example.kebumy_app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.kebumy_app.data.models.CartItem
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.data.models.User
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Manager para SharedPreferences
 * Equivalente al localStorage del proyecto web
 * Maneja autenticación, sesión y carrito ashddasd
 */
class PreferencesManager(context: Context) {
    
    companion object {
        private const val PREF_NAME = "kebumy_preferences"
        private const val KEY_USER_DATA = "user_data"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_CART_ITEMS = "cart_items"
        private const val KEY_CART_COUNT = "cart_count"
        private const val KEY_FIRST_TIME = "first_time"
        
        // Roles de usuario
        const val ROLE_USER = "user"
        const val ROLE_ADMIN = "admin"
    }
    
    private val preferences: SharedPreferences = 
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    
    // ========== AUTENTICACIÓN ==========
    
    /**
     * Guardar datos de usuario después del login
     * Equivale a localStorage.setItem('usuario', JSON.stringify(data.usuario))
     */
    fun saveUserSession(user: User, token: String? = null) {
        val roleToSave = user.typeUser ?: "user"
        
        // Debug logs
        android.util.Log.d("PreferencesManager", "Guardando usuario: $user")
        android.util.Log.d("PreferencesManager", "typeUser del usuario: ${user.typeUser}")
        android.util.Log.d("PreferencesManager", "Role que se guardará: $roleToSave")
        
        preferences.edit().apply {
            putString(KEY_USER_DATA, gson.toJson(user))
            putString(KEY_AUTH_TOKEN, token)
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_USER_ROLE, roleToSave) // Usar typeUser en lugar de role
            apply()
        }
    }
    
    /**
     * Obtener usuario logueado
     * Equivale a getLoggedInUser() del web
     */
    fun getLoggedInUser(): User? {
        val userData = preferences.getString(KEY_USER_DATA, null)
        return if (userData != null) {
            try {
                gson.fromJson(userData, User::class.java)
            } catch (e: Exception) {
                null
            }
        } else null
    }
    
    /**
     * Verificar si el usuario está logueado
     * Equivale a isUserLoggedIn() del web
     */
    fun isUserLoggedIn(): Boolean {
        return preferences.getBoolean(KEY_IS_LOGGED_IN, false) && getLoggedInUser() != null
    }
    
    /**
     * Verificar si el usuario es administrador
     * Equivale a isAdmin() del web
     */
    fun isAdmin(): Boolean {
        val userRole = getUserRole()
        val currentUser = getLoggedInUser()
        val typeUser = currentUser?.typeUser
        
        // Debug logs
        android.util.Log.d("PreferencesManager", "getUserRole(): $userRole")
        android.util.Log.d("PreferencesManager", "typeUser from user object: $typeUser")
        android.util.Log.d("PreferencesManager", "ROLE_ADMIN constant: $ROLE_ADMIN")
        
        // Comparación insensible a mayúsculas/minúsculas
        val isAdminResult = userRole?.lowercase() == ROLE_ADMIN.lowercase()
        android.util.Log.d("PreferencesManager", "Comparison result (case-insensitive): $isAdminResult")
        
        return isAdminResult
    }
    
    /**
     * Obtener rol del usuario
     */
    fun getUserRole(): String? {
        return preferences.getString(KEY_USER_ROLE, null)
    }
    
    /**
     * Obtener token de autenticación
     */
    fun getAuthToken(): String? {
        return preferences.getString(KEY_AUTH_TOKEN, null)
    }
    
    /**
     * Cerrar sesión - limpiar todas las preferencias
     * Equivale a logout() del web
     */
    fun logout() {
        preferences.edit().apply {
            remove(KEY_USER_DATA)
            remove(KEY_AUTH_TOKEN)
            remove(KEY_IS_LOGGED_IN)
            remove(KEY_USER_ROLE)
            clearCart() // También limpiar carrito
            apply()
        }
    }
    
    // ========== CARRITO ==========
    
    /**
     * Guardar items del carrito
     * Equivale al manejo de carrito en localStorage del web
     */
    fun saveCartItems(items: List<CartItem>) {
        preferences.edit().apply {
            putString(KEY_CART_ITEMS, gson.toJson(items))
            putInt(KEY_CART_COUNT, items.sumOf { it.quantity })
            apply()
        }
    }
    
    /**
     * Obtener items del carrito
     */
    fun getCartItems(): List<CartItem> {
        val cartData = preferences.getString(KEY_CART_ITEMS, null)
        return if (cartData != null) {
            try {
                val type = object : TypeToken<List<CartItem>>() {}.type
                gson.fromJson(cartData, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        } else emptyList()
    }
    
    /**
     * Agregar producto al carrito
     * Helper method para agregar directamente un Product
     */
    fun addProductToCart(product: Product, quantity: Int = 1, selectedOption: String? = null) {
        val cartItem = CartItem.fromProduct(product, quantity, selectedOption)
        addToCart(cartItem)
    }

    /**
     * Agregar item al carrito
     * Equivale a addToCart() del web
     */
    fun addToCart(item: CartItem) {
        val currentItems = getCartItems().toMutableList()
        
        // Buscar si el producto ya existe
        val existingIndex = currentItems.indexOfFirst { 
            it.productId == item.productId && it.selectedOption == item.selectedOption 
        }
        
        if (existingIndex != -1) {
            // Actualizar cantidad
            currentItems[existingIndex].quantity += item.quantity
        } else {
            // Agregar nuevo item
            currentItems.add(item)
        }
        
        saveCartItems(currentItems)
    }
    
    /**
     * Actualizar cantidad de item en carrito
     */
    fun updateCartItemQuantity(productId: Int, newQuantity: Int) {
        val currentItems = getCartItems().toMutableList()
        val index = currentItems.indexOfFirst { it.productId == productId }
        
        if (index != -1) {
            if (newQuantity <= 0) {
                currentItems.removeAt(index)
            } else {
                currentItems[index].quantity = newQuantity
            }
            saveCartItems(currentItems)
        }
    }
    
    /**
     * Remover item del carrito
     */
    fun removeFromCart(productId: Int) {
        val currentItems = getCartItems().toMutableList()
        currentItems.removeAll { it.productId == productId }
        saveCartItems(currentItems)
    }
    
    /**
     * Limpiar carrito
     */
    fun clearCart() {
        preferences.edit().apply {
            remove(KEY_CART_ITEMS)
            remove(KEY_CART_COUNT)
            apply()
        }
    }
    
    /**
     * Obtener contador de items en carrito
     */
    fun getCartCount(): Int {
        return preferences.getInt(KEY_CART_COUNT, 0)
    }
    
    /**
     * Calcular total del carrito
     */
    fun getCartTotal(): Int {
        return getCartItems().sumOf { it.getSubtotal() }
    }
    
    // ========== CONFIGURACIONES GENERALES ==========
    
    /**
     * Marcar que no es la primera vez usando la app
     */
    fun setFirstTimeDone() {
        preferences.edit().putBoolean(KEY_FIRST_TIME, false).apply()
    }
    
    /**
     * Verificar si es la primera vez usando la app
     */
    fun isFirstTime(): Boolean {
        return preferences.getBoolean(KEY_FIRST_TIME, true)
    }
}
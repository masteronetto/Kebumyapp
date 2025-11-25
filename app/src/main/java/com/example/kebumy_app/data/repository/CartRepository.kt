package com.example.kebumy_app.data.repository

import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.CartItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repository para manejo del carrito de compras local
 */
class CartRepository(private val preferencesManager: PreferencesManager) {
    
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()
    
    init {
        loadCartItems()
    }
    
    /**
     * Cargar items del carrito desde SharedPreferences
     */
    private fun loadCartItems() {
        val items = preferencesManager.getCartItems()
        _cartItems.value = items
    }
    
    /**
     * Obtener todos los items del carrito
     */
    fun getCartItems(): List<CartItem> {
        return _cartItems.value
    }
    
    /**
     * Agregar producto al carrito
     */
    fun addToCart(
        productId: Int,
        productName: String,
        productImage: String?,
        productPrice: Int,
        quantity: Int = 1,
        selectedOption: String? = null
    ) {
        val newItem = CartItem(
            productId = productId,
            productName = productName,
            productImage = productImage,
            productPrice = productPrice,
            quantity = quantity,
            selectedOption = selectedOption
        )
        
        preferencesManager.addToCart(newItem)
        loadCartItems() // Refrescar estado
    }
    
    /**
     * Actualizar cantidad de un producto
     */
    fun updateQuantity(productId: Int, newQuantity: Int) {
        if (newQuantity <= 0) {
            removeFromCart(productId)
            return
        }
        
        preferencesManager.updateCartItemQuantity(productId, newQuantity)
        loadCartItems() // Refrescar estado
    }
    
    /**
     * Remover producto del carrito
     */
    fun removeFromCart(productId: Int) {
        preferencesManager.removeFromCart(productId)
        loadCartItems() // Refrescar estado
    }
    
    /**
     * Limpiar todo el carrito
     */
    fun clearCart() {
        preferencesManager.clearCart()
        loadCartItems() // Refrescar estado
    }
    
    /**
     * Obtener cantidad total de items
     */
    fun getTotalItemCount(): Int {
        return _cartItems.value.sumOf { it.quantity }
    }
    
    /**
     * Obtener total del carrito
     */
    fun getTotalAmount(): Int {
        return _cartItems.value.sumOf { it.getSubtotal() }
    }
    
    /**
     * Verificar si un producto está en el carrito
     */
    fun isInCart(productId: Int): Boolean {
        return _cartItems.value.any { it.productId == productId }
    }
    
    /**
     * Obtener cantidad de un producto específico en el carrito
     */
    fun getProductQuantity(productId: Int): Int {
        return _cartItems.value.find { it.productId == productId }?.quantity ?: 0
    }
    
    /**
     * Obtener total de items en el carrito
     */
    fun getCartItemCount(): Int {
        return _cartItems.value.sumOf { it.quantity }
    }
}
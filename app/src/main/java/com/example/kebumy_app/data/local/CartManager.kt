package com.example.kebumy_app.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.kebumy_app.data.models.CartItem
import com.example.kebumy_app.data.models.Product
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Gestor del carrito de compras local
 * Maneja la persistencia del carrito en SharedPreferences
 */
class CartManager(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    
    companion object {
        private const val TAG = "CartManager"
        private const val PREFS_NAME = "cart_prefs"
        private const val KEY_CART_ITEMS = "cart_items"
    }
    
    /**
     * Obtiene todos los items del carrito
     */
    fun getCartItems(): List<CartItem> {
        val cartJson = prefs.getString(KEY_CART_ITEMS, null)
        
        val items = if (cartJson != null) {
            val type = object : TypeToken<List<CartItem>>() {}.type
            gson.fromJson<List<CartItem>>(cartJson, type) ?: emptyList()
        } else {
            emptyList<CartItem>()
        }
        
        return items
    }
    
    /**
     * Guarda los items del carrito
     */
    private fun saveCartItems(items: List<CartItem>) {
        val cartJson = gson.toJson(items)
        Log.d(TAG, "💾 JSON a guardar: $cartJson")
        
        val success = prefs.edit()
            .putString(KEY_CART_ITEMS, cartJson)
            .commit() 
    }
    
    /**
     * Agrega un producto al carrito
     */
    fun addToCart(product: Product, quantity: Int = 1, selectedOption: String? = null) {
        val currentItems = getCartItems().toMutableList()
        
        // Buscar si el producto ya existe con las mismas opciones
        val existingItem = currentItems.find { 
            it.productId == product.id && it.selectedOption == selectedOption 
        }
        
        if (existingItem != null) {
            existingItem.quantity += quantity
        } else {
            val newItem = CartItem.fromProduct(product, quantity, selectedOption)
            currentItems.add(newItem)
        }
        
        saveCartItems(currentItems)
    }

    /**
     * Remueve un item del carrito
     */
    fun removeFromCart(productId: Int, selectedOption: String? = null) {
        val currentItems = getCartItems().toMutableList()
        currentItems.removeAll { 
            it.productId == productId && it.selectedOption == selectedOption 
        }
        saveCartItems(currentItems)
    }
    
    /**
     * Actualiza la cantidad de un item
     */
    fun updateQuantity(productId: Int, newQuantity: Int, selectedOption: String? = null) {
        val currentItems = getCartItems().toMutableList()
        val item = currentItems.find { 
            it.productId == productId && it.selectedOption == selectedOption 
        }
        
        if (item != null) {
            if (newQuantity <= 0) {
                removeFromCart(productId, selectedOption)
            } else {
                item.quantity = newQuantity
                saveCartItems(currentItems)
            }
        }
    }
    
    /**
     * Obtiene la cantidad total de items en el carrito
     */
    fun getTotalItems(): Int {
        return getCartItems().sumOf { it.quantity }
    }
    
    /**
     * Obtiene el total del carrito
     */
    fun getTotalAmount(): Int {
        return getCartItems().sumOf { it.getSubtotal() }
    }
    
    /**
     * Verifica si el carrito está vacío
     */
    fun isEmpty(): Boolean {
        return getCartItems().isEmpty()
    }
    
    /**
     * Vacía el carrito
     */
    fun clearCart() {
        prefs.edit()
            .remove(KEY_CART_ITEMS)
            .apply()
    }
    
    /**
     * Obtiene la cantidad de un producto específico en el carrito
     */
    fun getProductQuantity(productId: Int, selectedOption: String? = null): Int {
        val item = getCartItems().find { 
            it.productId == productId && it.selectedOption == selectedOption 
        }
        return item?.quantity ?: 0
    }
}
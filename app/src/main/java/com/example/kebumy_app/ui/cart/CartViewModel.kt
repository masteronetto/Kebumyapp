package com.example.kebumy_app.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kebumy_app.data.models.CartItem
import com.example.kebumy_app.data.repository.CartRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel para el carrito de compras
 */
class CartViewModel(
    private val cartRepository: CartRepository
) : ViewModel() {
    
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()
    
    init {
        // Observar cambios en el repositorio
        viewModelScope.launch {
            cartRepository.cartItems.collect { items ->
                _cartItems.value = items
            }
        }
    }
    
    /**
     * Cargar items del carrito
     */
    fun loadCartItems() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val items = cartRepository.getCartItems()
                _cartItems.value = items
            } catch (e: Exception) {
                _message.value = "Error al cargar el carrito: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Actualizar cantidad de un producto
     */
    fun updateQuantity(productId: Int, newQuantity: Int) {
        viewModelScope.launch {
            try {
                cartRepository.updateQuantity(productId, newQuantity)
                if (newQuantity <= 0) {
                    _message.value = "Producto eliminado del carrito"
                } else {
                    _message.value = "Cantidad actualizada"
                }
            } catch (e: Exception) {
                _message.value = "Error al actualizar cantidad: ${e.message}"
            }
        }
    }
    
    /**
     * Remover producto del carrito
     */
    fun removeFromCart(productId: Int) {
        viewModelScope.launch {
            try {
                cartRepository.removeFromCart(productId)
                _message.value = "Producto eliminado del carrito"
            } catch (e: Exception) {
                _message.value = "Error al eliminar producto: ${e.message}"
            }
        }
    }
    
    /**
     * Limpiar todo el carrito
     */
    fun clearCart() {
        viewModelScope.launch {
            try {
                cartRepository.clearCart()
                _message.value = "Carrito limpiado"
            } catch (e: Exception) {
                _message.value = "Error al limpiar carrito: ${e.message}"
            }
        }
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
        viewModelScope.launch {
            try {
                cartRepository.addToCart(
                    productId = productId,
                    productName = productName,
                    productImage = productImage,
                    productPrice = productPrice,
                    quantity = quantity,
                    selectedOption = selectedOption
                )
                _message.value = "Producto agregado al carrito"
            } catch (e: Exception) {
                _message.value = "Error al agregar producto: ${e.message}"
            }
        }
    }
    
    /**
     * Obtener total del carrito
     */
    fun getTotalAmount(): Int {
        return cartRepository.getTotalAmount()
    }
    
    /**
     * Obtener cantidad total de items
     */
    fun getTotalItemCount(): Int {
        return cartRepository.getTotalItemCount()
    }
}
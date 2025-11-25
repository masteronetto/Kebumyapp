package com.example.kebumy_app.data.models

import com.google.gson.annotations.SerializedName

/**
 * Modelo para Item del Carrito
 * Representa un producto en el carrito con cantidad y opciones seleccionadas
 */
data class CartItem(
    @SerializedName("product_id")
    val productId: Int,
    
    @SerializedName("product_name")
    val productName: String,
    
    @SerializedName("product_price")
    val productPrice: Int,
    
    @SerializedName("product_image")
    val productImage: String? = null,
    
    @SerializedName("quantity")
    var quantity: Int,
    
    @SerializedName("selected_option")
    val selectedOption: String? = null, // Para productos personalizables
    
    @SerializedName("added_at")
    val addedAt: Long = System.currentTimeMillis()
) {
    
    /**
     * Calcular subtotal del item
     */
    fun getSubtotal(): Int {
        return productPrice * quantity
    }
    
    /**
     * Crear CartItem desde Product
     */
    companion object {
        fun fromProduct(product: Product, quantity: Int = 1, selectedOption: String? = null): CartItem {
            return CartItem(
                productId = product.id,
                productName = product.name,
                productPrice = product.price ?: 0,
                productImage = product.image,
                quantity = quantity,
                selectedOption = selectedOption
            )
        }
    }
}
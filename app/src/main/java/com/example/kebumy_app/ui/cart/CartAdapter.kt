package com.example.kebumy_app.ui.cart

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.CartItem
import com.example.kebumy_app.databinding.ItemCartBinding
import com.example.kebumy_app.utils.ImageUtils
import java.text.NumberFormat
import java.util.Locale

/**
 * Adapter para mostrar items del carrito con RecyclerView
 */
class CartAdapter(
    private val onQuantityChanged: (CartItem, Int) -> Unit,
    private val onRemoveItem: (CartItem) -> Unit
) : ListAdapter<CartItem, CartAdapter.CartViewHolder>(CartDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CartViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class CartViewHolder(
        private val binding: ItemCartBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        private val numberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
        
        fun bind(cartItem: CartItem) {
            binding.apply {
                // Información del producto
                textViewProductName.text = cartItem.productName
                textViewProductPrice.text = numberFormat.format(cartItem.productPrice)
                textViewQuantity.text = cartItem.quantity.toString()
                
                // Calcular y mostrar subtotal
                val subtotal = cartItem.getSubtotal()
                textViewSubtotal.text = numberFormat.format(subtotal)
                
                // Cargar imagen del producto de forma flexible
                ImageUtils.loadProductImage(
                    context = binding.root.context,
                    imageView = imageViewProduct,
                    productName = cartItem.productName,
                    imageUrl = null,  // El carrito no tiene URLs directas
                    placeholder = R.drawable.ic_image_placeholder
                )
                
                // Mostrar opción seleccionada si existe
                if (!cartItem.selectedOption.isNullOrBlank()) {
                    textViewSelectedOption.visibility = android.view.View.VISIBLE
                    textViewSelectedOption.text = "Opción: ${cartItem.selectedOption}"
                } else {
                    textViewSelectedOption.visibility = android.view.View.GONE
                }
                
                // Por ahora ocultamos el chip de personalizable hasta tener el campo correcto
                chipCustomizable.visibility = android.view.View.GONE
                
                // Botones de cantidad
                buttonDecrease.setOnClickListener {
                    val newQuantity = cartItem.quantity - 1
                    onQuantityChanged(cartItem, newQuantity)
                }
                
                buttonIncrease.setOnClickListener {
                    val newQuantity = cartItem.quantity + 1
                    onQuantityChanged(cartItem, newQuantity)
                }
                
                // Botón eliminar
                buttonRemove.setOnClickListener {
                    onRemoveItem(cartItem)
                }
                
                // Deshabilitar botón de disminuir si la cantidad es 1
                buttonDecrease.isEnabled = cartItem.quantity > 1
                buttonDecrease.alpha = if (cartItem.quantity > 1) 1.0f else 0.5f
            }
        }
    }
    
    /**
     * DiffUtil para optimizar la actualización del RecyclerView
     */
    private class CartDiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem.productId == newItem.productId
        }
        
        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem == newItem
        }
    }
}
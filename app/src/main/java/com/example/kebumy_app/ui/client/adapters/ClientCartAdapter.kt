package com.example.kebumy_app.ui.client.adapters

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.utils.ImageUtils
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.CartItem
import com.example.kebumy_app.databinding.ItemClientCartBinding
import java.text.NumberFormat
import java.util.Locale

class ClientCartAdapter(
    private val onQuantityChanged: (CartItem, Int) -> Unit,
    private val onRemoveItem: (CartItem) -> Unit,
    private val onSelectionChanged: (CartItem, Boolean) -> Unit
) : RecyclerView.Adapter<ClientCartAdapter.CartViewHolder>() {
    
    companion object {
        private const val TAG = "ClientCartAdapter"
    }
    
    private var cartItems = listOf<CartItem>()
    private var selectedItems = mutableSetOf<Int>() // IDs de productos seleccionados
    
    fun updateItems(newItems: List<CartItem>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = cartItems.size
            override fun getNewListSize() = newItems.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                cartItems[oldItemPosition].productId == newItems[newItemPosition].productId
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                cartItems[oldItemPosition] == newItems[newItemPosition]
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        cartItems = newItems
        selectedItems.clear()
        selectedItems.addAll(newItems.map { it.productId })
        diffResult.dispatchUpdatesTo(this)
    }
    
    fun getSelectedItems(): List<CartItem> {
        return cartItems.filter { selectedItems.contains(it.productId) }
    }
    
    fun selectAll() {
        selectedItems.clear()
        selectedItems.addAll(cartItems.map { it.productId })
        notifyItemRangeChanged(0, cartItems.size)
    }
    
    fun deselectAll() {
        selectedItems.clear()
        notifyItemRangeChanged(0, cartItems.size)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemClientCartBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CartViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(cartItems[position])
    }
    
    override fun getItemCount(): Int {
        return cartItems.size
    }
    
    inner class CartViewHolder(
        private val binding: ItemClientCartBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        private val numberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
        
        fun bind(cartItem: CartItem) {
            binding.apply {
                // Configurar checkbox de selección
                checkboxSelect.isChecked = selectedItems.contains(cartItem.productId)
                checkboxSelect.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedItems.add(cartItem.productId)
                    } else {
                        selectedItems.remove(cartItem.productId)
                    }
                    onSelectionChanged(cartItem, isChecked)
                }
                
                tvProductName.text = cartItem.productName
                tvProductPrice.text = numberFormat.format(cartItem.productPrice)
                tvQuantity.text = cartItem.quantity.toString()
                tvSubtotal.text = numberFormat.format(cartItem.getSubtotal())
                
                // Mostrar personalización si existe
                if (!cartItem.selectedOption.isNullOrEmpty()) {
                    tvCustomization.text = "Personalización: ${cartItem.selectedOption}"
                    tvCustomization.visibility = android.view.View.VISIBLE
                } else {
                    tvCustomization.visibility = android.view.View.GONE
                }
                
                // Cargar imagen del producto de forma flexible
                ImageUtils.loadProductImage(
                    context = binding.root.context,
                    imageView = ivProductImage,
                    productName = cartItem.productName,
                    imageUrl = null,  // El carrito no tiene URLs directas
                    placeholder = R.drawable.ic_image_placeholder
                )
                
                // Botón para disminuir cantidad
                btnDecrease.setOnClickListener {
                    val newQuantity = cartItem.quantity - 1
                    if (newQuantity > 0) {
                        onQuantityChanged(cartItem, newQuantity)
                    }
                }
                
                // Botón para aumentar cantidad
                btnIncrease.setOnClickListener {
                    val newQuantity = cartItem.quantity + 1
                    onQuantityChanged(cartItem, newQuantity)
                }
                
                // Botón para eliminar item
                btnRemove.setOnClickListener {
                    onRemoveItem(cartItem)
                }
            }
        }
    }
}
package com.example.kebumy_app.ui.catalog

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.databinding.ItemProductBinding
import com.example.kebumy_app.utils.ImageUtils
import java.text.NumberFormat
import java.util.Locale

/**
 * Adapter para mostrar productos en el catálogo con gestión completa de imágenes
 */
class ProductAdapter(
    private val onProductClick: (Product) -> Unit,
    private val onAddToCartClick: (Product) -> Unit
) : ListAdapter<Product, ProductAdapter.ProductViewHolder>(ProductDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class ProductViewHolder(
        private val binding: ItemProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        private val numberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
        
        fun bind(product: Product) {
            binding.apply {
                // Información básica del producto
                textViewProductName.text = product.name
                textViewProductDescription.text = product.shortDescription
                textViewProductPrice.text = numberFormat.format(product.price ?: 0)
                
                // Configurar imágenes - usar carrusel si hay múltiples imágenes
                val allImages = product.allImages
                if (allImages.size > 1) {
                    // Mostrar carrusel para múltiples imágenes
                    imageCarouselProduct.visibility = android.view.View.VISIBLE
                    imageViewProduct.visibility = android.view.View.GONE
                    imageCarouselProduct.setImages(allImages)
                    imageCarouselProduct.setOnImageClickListener { _, _ ->
                        onProductClick(product)
                    }
                } else {
                    // Mostrar imagen única
                    imageCarouselProduct.visibility = android.view.View.GONE
                    imageViewProduct.visibility = android.view.View.VISIBLE
                    
                    ImageUtils.loadProductImage(
                        context = binding.root.context,
                        imageView = imageViewProduct,
                        productName = product.name,
                        imageUrl = product.mainImage,
                        placeholder = com.example.kebumy_app.R.drawable.ic_image_placeholder
                    )
                }
                
                // Configurar disponibilidad usando availableStock
                val stock = product.availableStock ?: 0
                if (stock > 0) {
                    textViewStock.text = "Stock: $stock"
                    buttonAddToCart.isEnabled = true
                    buttonAddToCart.alpha = 1.0f
                } else {
                    textViewStock.text = "Sin stock"
                    buttonAddToCart.isEnabled = false
                    buttonAddToCart.alpha = 0.6f
                }
                
                // Configurar listeners
                root.setOnClickListener {
                    onProductClick(product)
                }
                
                buttonAddToCart.setOnClickListener {
                    if (stock > 0) {
                        onAddToCartClick(product)
                    }
                }
                
                // Configurar indicador de personalizable
                if (product.customizable.isNotBlank() && product.customizable != "No") {
                    chipCustomizable.visibility = android.view.View.VISIBLE
                    chipCustomizable.text = "Personalizable"
                } else {
                    chipCustomizable.visibility = android.view.View.GONE
                }
                
                // Configurar badge de categoría
                when (product.category.lowercase()) {
                    "para ti" -> {
                        chipCategory.visibility = android.view.View.VISIBLE
                        chipCategory.text = "Para Ti"
                        chipCategory.setChipBackgroundColorResource(android.R.color.holo_blue_light)
                    }
                    "para marcas" -> {
                        chipCategory.visibility = android.view.View.VISIBLE
                        chipCategory.text = "Para Marcas"
                        chipCategory.setChipBackgroundColorResource(android.R.color.holo_orange_light)
                    }
                    else -> {
                        chipCategory.visibility = android.view.View.GONE
                    }
                }
            }
        }
    }
    
    /**
     * DiffUtil para optimizar la actualización del RecyclerView
     */
    private class ProductDiffCallback : DiffUtil.ItemCallback<Product>() {
        override fun areItemsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem == newItem
        }
    }
}
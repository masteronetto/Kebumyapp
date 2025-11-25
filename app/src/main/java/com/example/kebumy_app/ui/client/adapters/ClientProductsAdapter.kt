package com.example.kebumy_app.ui.client.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.DiffUtil
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.databinding.ItemClientProductBinding
import com.example.kebumy_app.utils.ImageUtils
import java.text.NumberFormat
import java.util.Locale

class ClientProductsAdapter(
    private val onProductClick: (Product) -> Unit,
    private val onAddToCart: (Product) -> Unit
) : RecyclerView.Adapter<ClientProductsAdapter.ProductViewHolder>() {
    
    private var products = listOf<Product>()
    private val numberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
    
    fun updateProducts(newProducts: List<Product>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = products.size
            override fun getNewListSize() = newProducts.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return products[oldItemPosition].id == newProducts[newItemPosition].id
            }
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return products[oldItemPosition] == newProducts[newItemPosition]
            }
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        products = newProducts
        diffResult.dispatchUpdatesTo(this)
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemClientProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(products[position])
    }
    
    override fun getItemCount(): Int = products.size
    
    inner class ProductViewHolder(
        private val binding: ItemClientProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(product: Product) {
            binding.apply {
                // Información básica del producto
                root.findViewById<TextView>(R.id.tvProductName)?.text = product.name
                root.findViewById<TextView>(R.id.tvProductPrice)?.text = numberFormat.format(product.price ?: 0)
                
                // Categoría
                root.findViewById<TextView>(R.id.tvProductCategory)?.text = product.category
                
                // Cargar imagen del producto de forma flexible
                val imageView = root.findViewById<ImageView>(R.id.ivProductImage)
                if (imageView != null) {
                    ImageUtils.loadProductImage(
                        context = binding.root.context,
                        imageView = imageView,
                        productName = product.name,
                        imageUrl = product.mainImage,  // URL de Xano o nombre de archivo
                        placeholder = R.drawable.ic_image_placeholder
                    )
                }
                
                // Stock
                val tvStock = root.findViewById<TextView>(R.id.tvStock)
                tvStock?.text = "Stock: ${product.stockUnified}"
                
                // Configurar botón de agregar al carrito
                val buttonAddToCart = root.findViewById<com.google.android.material.button.MaterialButton>(R.id.btnAddToCart)
                buttonAddToCart?.let { button ->
                    button.isEnabled = product.stockUnified > 0
                    button.text = if (product.stockUnified > 0) "Agregar al carrito" else "Agotado"
                    
                    button.setOnClickListener {
                        if (product.stockUnified > 0) {
                            onAddToCart(product)
                        }
                    }
                }
                
                // Listeners
                root.setOnClickListener {
                    onProductClick(product)
                }
            }
        }
    }
}
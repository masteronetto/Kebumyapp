package com.example.kebumy_app.ui.admin.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.utils.ImageUtils
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.databinding.ItemAdminProductBinding

/**
 * Adapter para la lista de productos en la vista de administrador
 */

import androidx.recyclerview.widget.DiffUtil

class AdminProductsAdapter(
    private val onEditClick: (Product) -> Unit,
    private val onDeleteClick: (Product) -> Unit
) : RecyclerView.Adapter<AdminProductsAdapter.ProductViewHolder>() {

    private var products: List<Product> = emptyList()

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
        val binding = ItemAdminProductBinding.inflate(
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

    inner class ProductViewHolder(private val binding: ItemAdminProductBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product) {
            binding.apply {
                // Información básica
                tvProductName.text = product.name
                tvProductDescription.text = product.shortDescription
                tvProductCategory.text = product.category
                tvProductPrice.text = "$${product.price ?: 0}"
                tvProductStock.text = "Stock: ${product.stockUnified}"
                
                // Indicador de personalizable
                tvCustomizable.text = if (product.customizable == "Sí") "Personalizable" else "No personalizable"
                
                // Configurar imágenes - usar carrusel si hay múltiples imágenes
                val allImages = product.allImages
                if (allImages.size > 1) {
                    // Mostrar carrusel para múltiples imágenes (sin indicadores en vista de lista)
                    imageCarouselAdmin.visibility = android.view.View.VISIBLE
                    ivProductImage.visibility = android.view.View.GONE
                    imageCarouselAdmin.setImages(allImages)
                } else {
                    // Mostrar imagen única
                    imageCarouselAdmin.visibility = android.view.View.GONE
                    ivProductImage.visibility = android.view.View.VISIBLE
                    
                    ImageUtils.loadProductImage(
                        context = itemView.context,
                        imageView = ivProductImage,
                        productName = product.name,
                        imageUrl = product.mainImage,
                        placeholder = R.drawable.ic_image_placeholder
                    )
                }
                ImageUtils.loadProductImage(
                    context = itemView.context,
                    imageView = ivProductImage,
                    productName = product.name,
                    imageUrl = product.mainImage,  // URL de Xano o archivo
                    placeholder = R.drawable.ic_image_placeholder
                )

                // Estado del stock
                val stockColor = when {
                    product.stockUnified <= (product.minimumStock ?: 5) -> R.color.error
                    product.stockUnified <= ((product.minimumStock ?: 5) * 2) -> R.color.warning
                    else -> R.color.success
                }
                tvProductStock.setTextColor(itemView.context.getColor(stockColor))

                // Click listeners
                btnEdit.setOnClickListener { onEditClick(product) }
                btnDelete.setOnClickListener { onDeleteClick(product) }
                
                // Click en toda la card para editar
                root.setOnClickListener { onEditClick(product) }
            }
        }
    }
}
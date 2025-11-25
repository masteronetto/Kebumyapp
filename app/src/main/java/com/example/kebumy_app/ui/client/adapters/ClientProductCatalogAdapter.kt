package com.example.kebumy_app.ui.client.adapters

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.ui.components.carousel.ImageCarouselComponent
import com.example.kebumy_app.utils.ImageUtils
import java.text.NumberFormat
import java.util.Locale

class ClientProductCatalogAdapter(
    private val onAddToCart: (Product) -> Unit,
    private val onProductClick: (Product) -> Unit
) : RecyclerView.Adapter<ClientProductCatalogAdapter.ProductViewHolder>() {

    private var products: List<Product> = emptyList()

    fun updateProducts(newProducts: List<Product>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = products.size
            override fun getNewListSize() = newProducts.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                products[oldItemPosition].id == newProducts[newItemPosition].id
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                products[oldItemPosition] == newProducts[newItemPosition]
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        products = newProducts
        diffResult.dispatchUpdatesTo(this)
    }

    class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageProduct: ImageView = itemView.findViewById(R.id.imageProduct)
        val imageCarousel: ImageCarouselComponent = itemView.findViewById(R.id.imageCarousel)
        val textProductName: TextView = itemView.findViewById(R.id.textProductName)
        val textProductDescription: TextView = itemView.findViewById(R.id.textProductDescription)
        val textProductPrice: TextView = itemView.findViewById(R.id.textProductPrice)
        val textProductCategory: TextView = itemView.findViewById(R.id.textProductCategory)
        val buttonAddToCart: Button = itemView.findViewById(R.id.buttonAddToCart)
        val badgeCustomizable: TextView = itemView.findViewById(R.id.badgeCustomizable)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_client_product_catalog, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        
        holder.textProductName.text = product.name
        holder.textProductDescription.text = product.shortDescription
        holder.textProductCategory.text = "📁 ${product.category}"
        
        // Formatear precio (si no está disponible, mostrar precio base)
        val price = product.price ?: 15000.0 // Precio base por defecto
        val formatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
        holder.textProductPrice.text = formatter.format(price)
        
        // Mostrar badge de personalizable
        if (product.customizable == "Si") {
            holder.badgeCustomizable.visibility = View.VISIBLE
            holder.badgeCustomizable.text = "✨ Personalizable"
        } else {
            holder.badgeCustomizable.visibility = View.GONE
        }
        
        // Configurar imágenes - usar carrusel si hay múltiples imágenes
        val allImages = product.allImages
        if (allImages.size > 1) {
            // Mostrar carrusel para múltiples imágenes
            holder.imageCarousel.visibility = View.VISIBLE
            holder.imageProduct.visibility = View.GONE
            holder.imageCarousel.setImages(allImages)
            holder.imageCarousel.setOnImageClickListener { _, _ ->
                onProductClick(product)
            }
        } else {
            // Mostrar imagen única
            holder.imageCarousel.visibility = View.GONE
            holder.imageProduct.visibility = View.VISIBLE
            
            ImageUtils.loadProductImage(
                context = holder.itemView.context,
                imageView = holder.imageProduct,
                imageUrl = product.mainImage,
                productName = product.name,
                placeholder = R.drawable.placeholder_product
            )
        }
        
        // Click en el producto para ver detalles
        holder.itemView.setOnClickListener {
            Log.d("ClientCatalogAdapter", "📱 Click en producto: ${product.name}")
            onProductClick(product)
        }
        
        // Click en agregar al carrito
        holder.buttonAddToCart.setOnClickListener {
            Log.d("ClientCatalogAdapter", "🛒 Click en agregar al carrito: ${product.name}")
            onAddToCart(product)
        }
    }

    override fun getItemCount(): Int = products.size

    // Versión optimizada ya definida arriba con DiffUtil
}
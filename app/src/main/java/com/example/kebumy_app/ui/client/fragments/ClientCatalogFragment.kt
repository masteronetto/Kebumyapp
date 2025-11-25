package com.example.kebumy_app.ui.client.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.local.CartManager
import com.example.kebumy_app.data.repository.ProductRepository
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.ui.client.adapters.ClientProductCatalogAdapter
import com.example.kebumy_app.ui.client.ClientActivity
import com.example.kebumy_app.ui.components.carousel.ImageCarouselComponent
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class ClientCatalogFragment : Fragment() {
    
    private lateinit var recyclerViewProducts: RecyclerView
    private lateinit var textNoProducts: TextView
    private lateinit var shimmerCatalog: View
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var cartManager: CartManager
    private lateinit var productRepository: ProductRepository
    private lateinit var productAdapter: ClientProductCatalogAdapter
    
    private var allProducts: List<Product> = emptyList()
    private var currentCategory: String = "Todos"
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_client_catalog, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        initManagers()
        setupRecyclerView()
        loadProducts()
    }
    
    private fun initViews(view: View) {
        recyclerViewProducts = view.findViewById(R.id.recyclerViewProducts)
        textNoProducts = view.findViewById(R.id.textNoProducts)
        shimmerCatalog = view.findViewById(R.id.shimmer_catalog)
        setupCategoryFilters(view)
    }
    
    private fun setupCategoryFilters(view: View) {
        val chipAll = view.findViewById<Chip>(R.id.chipAll)
        val chipForYou = view.findViewById<Chip>(R.id.chipForYou)
        val chipForBrands = view.findViewById<Chip>(R.id.chipForBrands)
        val chipClothing = view.findViewById<Chip>(R.id.chipClothing)
        val chipAccesories = view.findViewById<Chip>(R.id.chipAccesories)
        val chipParties = view.findViewById<Chip>(R.id.chipParties)
        val chipPhotography = view.findViewById<Chip>(R.id.chipPhotography)
        
        chipAll?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterByCategory("Todos")
        }
        
        chipForYou?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterByCategory("Para ti")
        }
        
        chipForBrands?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterByCategory("Para marcas")
        }
        
        chipClothing?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterByCategory("Ropa")
        }
        
        chipAccesories?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterByCategory("Accesorios")
        }
        
        chipParties?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterByCategory("Fiestas")
        }
        
        chipPhotography?.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterByCategory("Fotografia")
        }
    }
    
    private fun filterByCategory(category: String) {
        currentCategory = category
        Log.d("ClientCatalogFragment", "📁 Filtrando por categoría: $category")
        
        val filteredProducts = if (category == "Todos") {
            allProducts
        } else {
            allProducts.filter { it.category?.equals(category, ignoreCase = true) == true }
        }
        
        Log.d("ClientCatalogFragment", "📊 Productos filtrados: ${filteredProducts.size} de ${allProducts.size}")
        
        if (filteredProducts.isNotEmpty()) {
            productAdapter.updateProducts(filteredProducts)
            recyclerViewProducts.visibility = View.VISIBLE
            textNoProducts.visibility = View.GONE
        } else {
            showNoProducts()
        }
    }
    
    private fun initManagers() {
        preferencesManager = PreferencesManager(requireContext())
        cartManager = CartManager(requireContext())
        productRepository = ProductRepository(requireContext(), preferencesManager)
    }
    
    private fun setupRecyclerView() {
        productAdapter = ClientProductCatalogAdapter(
            onAddToCart = { product ->
                addToCart(product)
            },
            onProductClick = { product ->
                showProductDetails(product)
            }
        )
        
        recyclerViewProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        recyclerViewProducts.adapter = productAdapter
    }
    
    private fun loadProducts() {
        shimmerCatalog.visibility = View.VISIBLE
        recyclerViewProducts.visibility = View.GONE
        textNoProducts.visibility = View.GONE
        lifecycleScope.launch {
            try {
                when (val result = productRepository.getAllProducts()) {
                    is ApiResult.Success -> {
                        allProducts = result.data
                        Log.d("ClientCatalogFragment", "✅ Productos cargados: ${allProducts.size}")
                        // Log categorías únicas para debug
                        val categories = allProducts.mapNotNull { it.category }.distinct()
                        Log.d("ClientCatalogFragment", "📁 Categorías encontradas: $categories")
                        // Log productos con imágenes adicionales
                        allProducts.forEach { product ->
                            Log.d("ClientCatalogFragment", "📸 ${product.name}:")
                            Log.d("ClientCatalogFragment", "   - Main: ${product.mainImage}")
                            Log.d("ClientCatalogFragment", "   - Additional: ${product.additionalImages}")
                            Log.d("ClientCatalogFragment", "   - Category: ${product.category}")
                            Log.d("ClientCatalogFragment", "   - Price: ${product.price}")
                        }
                        shimmerCatalog.visibility = View.GONE
                        if (allProducts.isNotEmpty()) {
                            filterByCategory(currentCategory)
                            recyclerViewProducts.visibility = View.VISIBLE
                        } else {
                            showNoProducts()
                        }
                    }
                    is ApiResult.Error -> {
                        shimmerCatalog.visibility = View.GONE
                        showError("Error al cargar productos: ${result.message}")
                        showNoProducts()
                    }
                    is ApiResult.Loading -> {
                        // El loading ya se maneja en el try-catch exterior
                    }
                }
            } catch (e: Exception) {
                shimmerCatalog.visibility = View.GONE
                Log.e("ClientCatalogFragment", "❌ Error cargando productos", e)
                showError("Error inesperado: ${e.message}")
                showNoProducts()
            }
        }
    }
    
    private fun addToCart(product: Product) {
        Log.d("ClientCatalogFragment", "🛒 Agregando al carrito: ${product.name}")
        try {
            cartManager.addToCart(product, 1)
            Log.d("ClientCatalogFragment", "✅ Producto agregado exitosamente al carrito")
            Toast.makeText(
                requireContext(),
                "✅ ${product.name} agregado al carrito",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Log.e("ClientCatalogFragment", "❌ Error agregando al carrito", e)
            Toast.makeText(
                requireContext(),
                "❌ Error al agregar ${product.name} al carrito",
                Toast.LENGTH_SHORT
            ).show()
        }
        
        // Opcionalmente, navegar al carrito
        // (activity as? ClientActivity)?.goToCart()
    }
    
    private fun showProductDetails(product: Product) {
        Log.d("ClientCatalogFragment", "📱 Mostrando detalles de: ${product.name}")
        
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_product_details, null)
        
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        
        // Referencias a las vistas
        val carouselImages = dialogView.findViewById<ImageCarouselComponent>(R.id.carouselProductImages)
        val textName = dialogView.findViewById<TextView>(R.id.textProductName)
        val textCategory = dialogView.findViewById<TextView>(R.id.textProductCategory)
        val textDescription = dialogView.findViewById<TextView>(R.id.textProductDescription)
        val textPrice = dialogView.findViewById<TextView>(R.id.textProductPrice)
        val textStock = dialogView.findViewById<TextView>(R.id.textProductStock)
        val layoutCustomizable = dialogView.findViewById<View>(R.id.layoutCustomizable)
        val textCustomizable = dialogView.findViewById<TextView>(R.id.textCustomizable)
        val btnClose = dialogView.findViewById<Button>(R.id.btnClose)
        val btnAddToCart = dialogView.findViewById<Button>(R.id.btnAddToCart)
        
        // Configurar carrusel con todas las imágenes usando allImages del producto
        val allImageUrls = product.allImages
        
        Log.d("ClientCatalogFragment", "📸 Total de imágenes: ${allImageUrls.size}")
        Log.d("ClientCatalogFragment", "   Main: ${product.mainImage}")
        Log.d("ClientCatalogFragment", "   AdditionalRaw: ${product.additionalImagesRaw}")
        Log.d("ClientCatalogFragment", "   Additional: ${product.additionalImages}")
        Log.d("ClientCatalogFragment", "   All: $allImageUrls")
        Log.d("ClientCatalogFragment", "   Stock: ${product.stockUnified}")
        
        // Cargar imágenes en el carrusel
        if (allImageUrls.isNotEmpty()) {
            carouselImages.setImages(allImageUrls)
        } else {
            // Si no hay imágenes, mostrar placeholder
            carouselImages.setImages(listOf(""))
        }
        
        // Configurar información del producto
        textName.text = product.name
        textCategory.text = product.category ?: "Sin categoría"
        textDescription.text = product.description ?: "Sin descripción"
        
        // Configurar precio
        val price = product.price ?: 15000
        val formatter = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("es", "CL"))
        textPrice?.text = formatter.format(price)
        
        // Configurar stock
        val stockValue = product.stockUnified
        Log.d("ClientCatalogFragment", "   📦 Stock value: $stockValue")
        
        val stockText = when {
            stockValue <= 0 -> "Sin stock"
            stockValue < 5 -> "$stockValue unidades (Pocas unidades)"
            else -> "$stockValue unidades disponibles"
        }
        textStock.text = stockText
        
        val stockColor = when {
            stockValue <= 0 -> R.color.error
            stockValue < 5 -> R.color.warning
            else -> R.color.success
        }
        textStock.setTextColor(requireContext().getColor(stockColor))
        
        // Configurar personalizable
        if (product.customizable?.equals("Sí", ignoreCase = true) == true) {
            layoutCustomizable.visibility = View.VISIBLE
            textCustomizable.text = "Producto personalizable"
        } else {
            layoutCustomizable.visibility = View.GONE
        }
        
        // Configurar botones
        btnClose.setOnClickListener {
            dialog.dismiss()
        }
        
        btnAddToCart.setOnClickListener {
            if (product.stockUnified > 0) {
                addToCart(product)
                dialog.dismiss()
            } else {
                Toast.makeText(
                    requireContext(),
                    "❌ Producto sin stock disponible",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        
        dialog.show()
    }
    
    private fun showNoProducts() {
        shimmerCatalog.visibility = View.GONE
        recyclerViewProducts.visibility = View.GONE
        textNoProducts.visibility = View.VISIBLE
    }
    
    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
}
package com.example.kebumy_app.ui.admin.fragments

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.kebumy_app.R
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.data.models.ProductRequest
import com.example.kebumy_app.data.repository.ProductRepository
import com.example.kebumy_app.databinding.FragmentAdminProductsBinding
import com.example.kebumy_app.databinding.DialogAddEditProductBinding
import com.example.kebumy_app.ui.admin.adapters.AdminProductsAdapter
import com.example.kebumy_app.ui.admin.adapters.SelectedImagesAdapter
import com.example.kebumy_app.ui.admin.adapters.AdditionalImagesUrlAdapter
import com.example.kebumy_app.utils.ImageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException

/**
 * Fragment de gestión de productos para administradores
 * Equivalente a productos_admin.html del proyecto web
 */
class AdminProductsFragment : Fragment() {
        // Job para controlar la recarga y evitar 'job was cancelled'
        private var loadProductsJob: Job? = null
    
    private var _binding: FragmentAdminProductsBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var productsAdapter: AdminProductsAdapter
    private lateinit var productRepository: ProductRepository
    private val products = mutableListOf<Product>()
    
    // Para manejo de imágenes múltiples
    private var selectedImageUri: Uri? = null
    private var selectedImageUris: MutableList<Uri> = mutableListOf()
    private var additionalImageUris: MutableList<Uri> = mutableListOf() // Para imágenes adicionales
    private var additionalImageUrls: MutableList<String> = mutableListOf() // Para URLs adicionales
    private var existingMainImageUrl: String? = null // URL de imagen principal existente
    private var keepExistingMainImage: Boolean = true // Flag para mantener imagen existente
    private var currentSelectedImagesAdapter: SelectedImagesAdapter? = null
    private var currentDialogBinding: DialogAddEditProductBinding? = null
    
    override fun onResume() {
        super.onResume()
        loadProducts()
    }
    
    // Launcher para permisos de almacenamiento
    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.all { it }
        if (granted) {
            Log.d("AdminProductsFragment", "✅ Permisos concedidos")
        } else {
            Log.w("AdminProductsFragment", "❌ Permisos denegados")
            Toast.makeText(requireContext(), "Permisos necesarios para seleccionar imágenes", Toast.LENGTH_LONG).show()
        }
    }
    
    // Launcher para múltiples imágenes
    private val multipleImagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        Log.d("AdminProductsFragment", "🖼️ Multiple picker result: ${result.resultCode}")
        if (result.resultCode == Activity.RESULT_OK) {
            val newImages = mutableListOf<Uri>()
            result.data?.let { data ->
                if (data.clipData != null) {
                    // Múltiples imágenes seleccionadas
                    val clipData = data.clipData!!
                    Log.d("AdminProductsFragment", "📱 Múltiples imágenes: ${clipData.itemCount}")
                    for (i in 0 until clipData.itemCount) {
                        val uri = clipData.getItemAt(i).uri
                        newImages.add(uri)
                        Log.d("AdminProductsFragment", "📷 URI $i: $uri")
                    }
                } else {
                    // Una sola imagen seleccionada
                    data.data?.let { uri ->
                        newImages.add(uri)
                        Log.d("AdminProductsFragment", "📷 URI única: $uri")
                    }
                }
            }
            Log.d("AdminProductsFragment", "📊 Total imágenes procesadas: ${newImages.size}")
            // Agregar las nuevas imágenes a las adicionales
            additionalImageUris.addAll(newImages)
            updateAdditionalImagesPreview()
        } else {
            Log.w("AdminProductsFragment", "❌ Picker cancelado o error: ${result.resultCode}")
        }
    }
    
    // Launcher para imagen única (imagen principal)
    private val singleImagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        Log.d("AdminProductsFragment", "🖼️ Single picker result: ${result.resultCode}")
        
        if (result.resultCode == Activity.RESULT_OK) {
            selectedImageUri = result.data?.data
            Log.d("AdminProductsFragment", "📷 URI seleccionada: $selectedImageUri")
            
            selectedImageUri?.let { uri ->
                selectedImageUris.clear()
                selectedImageUris.add(uri)
                Log.d("AdminProductsFragment", "📊 Lista actualizada: ${selectedImageUris.size} URIs")
                
                currentSelectedImagesAdapter?.clearImages()
                currentSelectedImagesAdapter?.addImage(uri)
                updateImagePreviewVisibility()
            }
        } else {
            Log.w("AdminProductsFragment", "❌ Single picker cancelado: ${result.resultCode}")
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminProductsBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        preferencesManager = PreferencesManager(requireContext())
        productRepository = ProductRepository(requireContext(), preferencesManager)
        
        setupViews()
        setupRecyclerView()
        loadProducts()
    }
    
    /**
     * Configurar vistas
     */
    private fun setupViews() {
        // Botón agregar producto
        binding.fabAddProduct.setOnClickListener {
            showAddEditProductDialog()
        }
        
        // Swipe refresh
        binding.swipeRefresh.setOnRefreshListener {
            loadProducts()
        }
        
        // Búsqueda
        binding.searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                searchProducts(query)
                return true
            }
            
            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    loadProducts()
                }
                return true
            }
        })
    }
    
    /**
     * Actualizar visibilidad del preview de imágenes
     */
    private fun updateImagePreviewVisibility() {
        currentDialogBinding?.let { dialogBinding ->
            Log.d("AdminProductsFragment", "📸 Actualizando visibilidad - URIs: ${selectedImageUris.size}")
            
            if (selectedImageUris.isNotEmpty()) {
                dialogBinding.recyclerSelectedImages.visibility = View.VISIBLE
                Log.d("AdminProductsFragment", "✅ Vista previa VISIBLE - ${selectedImageUris.size} imágenes")
                
                // Forzar actualización del adapter
                currentSelectedImagesAdapter?.notifyDataSetChanged()
            } else {
                dialogBinding.recyclerSelectedImages.visibility = View.GONE
                Log.d("AdminProductsFragment", "❌ Vista previa OCULTA - No hay imágenes")
            }
        }
    }
    
    /**
     * Configurar RecyclerView
     */
    private fun setupRecyclerView() {
        productsAdapter = AdminProductsAdapter(
            onEditClick = { product -> showAddEditProductDialog(product) },
            onDeleteClick = { product -> showDeleteConfirmation(product) }
        )
        
        binding.recyclerViewProducts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = productsAdapter
        }
    }
    
    /**
     * Cargar productos con precios
     */
    private fun loadProducts() {
        _binding?.let { binding ->
            binding.swipeRefresh.isRefreshing = true
        }

        // Cancelar job anterior si está activo
        loadProductsJob?.cancel()
        loadProductsJob = lifecycleScope.launch {
            try {
                // Cargar productos y precios en paralelo
                val productsDeferred = async { safeApiCall { ApiClient.ecommerceService.getProducts() } }
                val pricesDeferred = async { safeApiCall { ApiClient.ecommerceService.getPrices() } }

                val productsResult = productsDeferred.await()
                val pricesResult = pricesDeferred.await()

                if (productsResult is ApiResult.Success && pricesResult is ApiResult.Success) {
                    // Crear mapa de precios por producto_id
                    val priceMap = pricesResult.data.associateBy { it.productId }

                    // Combinar productos con sus precios
                    val productsWithPrices = productsResult.data.map { product ->
                        val price = priceMap[product.id]?.price
                        product.copy(price = price)
                    }

                    products.clear()
                    products.addAll(productsWithPrices)
                    productsAdapter.updateProducts(products)

                    // Mostrar/ocultar vista vacía
                    _binding?.let { binding ->
                        binding.emptyView.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
                        binding.recyclerViewProducts.visibility = if (products.isEmpty()) View.GONE else View.VISIBLE
                    }

                } else {
                    val errorMessage = when {
                        productsResult is ApiResult.Error -> "Error al cargar productos: ${productsResult.message}"
                        pricesResult is ApiResult.Error -> "Error al cargar precios: ${pricesResult.message}"
                        else -> "Error al cargar datos"
                    }
                    showError(errorMessage)
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    // Silenciar cancelaciones normales
                    Log.d("AdminProductsFragment", "Recarga cancelada por nueva solicitud")
                } else {
                    showError("Error al cargar productos: ${e.message}")
                }
            }
            // Verificar que binding no sea null antes de acceder
            _binding?.let { binding ->
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }
    
    /**
     * Buscar productos con precios
     */
    private fun searchProducts(query: String?) {
        if (query.isNullOrEmpty()) {
            loadProducts()
            return
        }
        
        lifecycleScope.launch {
            try {
                // Buscar productos y obtener precios
                val productsDeferred = async { safeApiCall { ApiClient.ecommerceService.getProducts(search = query) } }
                val pricesDeferred = async { safeApiCall { ApiClient.ecommerceService.getPrices() } }

                val productsResult = productsDeferred.await()
                val pricesResult = pricesDeferred.await()

                if (productsResult is ApiResult.Success && pricesResult is ApiResult.Success) {
                    // Crear mapa de precios por producto_id
                    val priceMap = pricesResult.data.associateBy { it.productId }

                    // Combinar productos encontrados con sus precios
                    val productsWithPrices = productsResult.data.map { product ->
                        val price = priceMap[product.id]?.price
                        product.copy(price = price)
                    }

                    products.clear()
                    products.addAll(productsWithPrices)
                    productsAdapter.updateProducts(products)

                } else {
                    val errorMessage = when {
                        productsResult is ApiResult.Error -> "Error al buscar productos: ${productsResult.message}"
                        pricesResult is ApiResult.Error -> "Error al cargar precios: ${pricesResult.message}"
                        else -> "Error al buscar productos"
                    }
                    showError(errorMessage)
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    Log.d("AdminProductsFragment", "Búsqueda cancelada por nueva solicitud")
                } else {
                    showError("Error al buscar productos: ${e.message}")
                }
            }
        }
    }
    
    /**
     * Mostrar diálogo para agregar/editar producto
     */
    private fun showAddEditProductDialog(product: Product? = null) {
        val dialogBinding = DialogAddEditProductBinding.inflate(layoutInflater)
        currentDialogBinding = dialogBinding
        // Limpiar datos previos
        selectedImageUri = null
        selectedImageUris.clear()
        additionalImageUris.clear()
        additionalImageUrls.clear()
        existingMainImageUrl = null
        keepExistingMainImage = true
        
        // Configurar RecyclerView para imágenes seleccionadas
        val selectedImagesAdapter = SelectedImagesAdapter(selectedImageUris) { position ->
            updateImagePreviewVisibility()
        }
        currentSelectedImagesAdapter = selectedImagesAdapter
        
        dialogBinding.recyclerSelectedImages.apply {
            adapter = selectedImagesAdapter
            layoutManager = androidx.recyclerview.widget.LinearLayoutManager(
                requireContext(), 
                androidx.recyclerview.widget.LinearLayoutManager.HORIZONTAL, 
                false
            )
        }
        
        // Llenar datos si es edición
        product?.let {
            dialogBinding.etProductName.setText(it.name)
            dialogBinding.etProductDescription.setText(it.shortDescription)
            dialogBinding.etProductPrice.setText(it.price?.toString() ?: "")
            
            // Cargar stock usando el campo unificado
            val stockToShow = it.stockUnified
            dialogBinding.etProductStock.setText(stockToShow.toString())
            Log.d("AdminProductsFragment", "📦 Stock cargado: $stockToShow (stock: ${it.stock}, stockValue: ${it.stockValue}, availableStock: ${it.availableStock})")
            
            // Configurar categoría
            val categories = resources.getStringArray(R.array.product_categories)
            val categoryIndex = categories.indexOf(it.category)
            if (categoryIndex != -1) {
                dialogBinding.spinnerCategory.setSelection(categoryIndex)
            }
            
            // Configurar customizable
            dialogBinding.switchCustomizable.isChecked = it.customizable == "Sí"
            
            // Cargar imagen principal existente
            val productMainImage = it.mainImage
            if (!productMainImage.isNullOrEmpty()) {
                existingMainImageUrl = productMainImage
                keepExistingMainImage = true
                showExistingMainImage(dialogBinding, productMainImage)
                Log.d("AdminProductsFragment", "🖼️ Imagen principal cargada: $productMainImage")
            }
            
            // Cargar imágenes adicionales existentes
            if (it.additionalImages.isNotEmpty()) {
                additionalImageUrls.addAll(it.additionalImages)
                updateAdditionalImagesPreview()
                Log.d("AdminProductsFragment", "🖼️ ${it.additionalImages.size} imágenes adicionales cargadas")
            }
        }
        
        // Configurar selección de imagen principal
        dialogBinding.btnSelectMainImage.setOnClickListener {
            if (checkAndRequestPermissions()) {
                val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                singleImagePickerLauncher.launch(intent)
            }
        }
        
        // Configurar URL de imagen principal
        dialogBinding.btnAddMainUrl.setOnClickListener {
            showUrlInputDialog(isMainImage = true)
        }
        
        // Configurar selección de múltiples imágenes adicionales
        dialogBinding.btnSelectMultipleImages.setOnClickListener {
            if (checkAndRequestPermissions()) {
                val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
                multipleImagePickerLauncher.launch(intent)
            }
        }
        
        // Configurar agregar URLs adicionales
        dialogBinding.btnAddUrl.setOnClickListener {
            showUrlInputDialog(isMainImage = false)
        }
        
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(if (product == null) "Agregar Producto" else "Editar Producto")
            .setView(dialogBinding.root)
            .setPositiveButton("Guardar") { _, _ ->
                saveProduct(dialogBinding, product, selectedImagesAdapter)
            }
            .setNegativeButton("Cancelar", null)
            .create()
        
        dialog.setOnDismissListener {
            currentDialogBinding = null
            currentSelectedImagesAdapter = null
        }
        
        dialog.show()
    }
    
    /**
     * Mostrar diálogo para ingresar URL de imagen
     */
    private fun showUrlInputDialog(isMainImage: Boolean) {
        val input = EditText(requireContext()).apply {
            hint = "https://ejemplo.com/imagen.jpg"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle(if (isMainImage) "URL de Imagen Principal" else "URL de Imagen Adicional")
            .setView(input)
            .setPositiveButton("Agregar") { _, _ ->
                val url = input.text.toString().trim()
                if (url.isNotEmpty() && (url.startsWith("http://") || url.startsWith("https://"))) {
                    if (isMainImage) {
                        // Establecer como imagen principal
                        // TODO: Implementar lógica para imagen principal desde URL
                        Toast.makeText(requireContext(), "Imagen principal desde URL agregada", Toast.LENGTH_SHORT).show()
                    } else {
                        // Agregar a imágenes adicionales
                        additionalImageUrls.add(url)
                        updateAdditionalImagesPreview()
                        Toast.makeText(requireContext(), "Imagen adicional agregada", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(requireContext(), "Por favor ingresa una URL válida", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    /**
     * Mostrar imagen principal existente con opción de eliminar
     */
    private fun showExistingMainImage(dialogBinding: DialogAddEditProductBinding, imageUrl: String) {
        dialogBinding.tvMainImagePreview.visibility = View.VISIBLE
        dialogBinding.tvMainImagePreview.text = "Imagen principal actual"
        
        dialogBinding.ivMainImagePreview.visibility = View.VISIBLE
        dialogBinding.btnRemoveMainImage.visibility = View.VISIBLE
        
        // Cargar imagen usando ImageLoader
        com.example.kebumy_app.utils.ImageLoader.loadImage(
            context = requireContext(),
            imageView = dialogBinding.ivMainImagePreview,
            source = imageUrl,
            placeholder = R.drawable.ic_launcher_background
        )
        
        // Configurar botón para eliminar imagen principal
        dialogBinding.btnRemoveMainImage.setOnClickListener {
            keepExistingMainImage = false
            existingMainImageUrl = null
            dialogBinding.tvMainImagePreview.visibility = View.GONE
            dialogBinding.ivMainImagePreview.visibility = View.GONE
            dialogBinding.btnRemoveMainImage.visibility = View.GONE
            Toast.makeText(requireContext(), "Imagen principal será eliminada al guardar", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * Verificar y solicitar permisos de almacenamiento
     */
    private fun checkAndRequestPermissions(): Boolean {
        val permissions = mutableListOf<String>()
        
        // Android 13+ (API 33+) usa permisos granulares
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_MEDIA_IMAGES) 
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else {
            // Android 12 y anteriores
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_EXTERNAL_STORAGE) 
                != PackageManager.PERMISSION_GRANTED) {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
        
        if (permissions.isNotEmpty()) {
            Log.d("AdminProductsFragment", "🔐 Solicitando permisos: $permissions")
            permissionsLauncher.launch(permissions.toTypedArray())
            return false
        }
        
        Log.d("AdminProductsFragment", "✅ Todos los permisos concedidos")
        return true
    }
    
    /**
     * Cargar imágenes adicionales existentes del producto
     */
    private fun loadExistingAdditionalImages(product: Product) {
        val existingImages = product.additionalImages
        if (existingImages.isNotEmpty()) {
            additionalImageUrls.addAll(existingImages)
            updateAdditionalImagesPreview()
        }
    }
    
    /**
     * Actualizar vista previa del carrusel de imágenes adicionales
     */
    private fun updateAdditionalImagesPreview() {
        currentDialogBinding?.let { dialogBinding ->
            val safeUris = additionalImageUris.filterNotNull()
            val safeUrls = additionalImageUrls.filterNotNull()
            val totalImages = safeUrls.size + safeUris.size

            Log.d("AdminProductsFragment", "🖼️ Actualizando preview adicionales - URLs: ${safeUrls.size}, URIs: ${safeUris.size}")

            if (totalImages > 0) {
                dialogBinding.tvAdditionalImagesPreview.visibility = View.VISIBLE
                dialogBinding.tvAdditionalImagesPreview.text = "Imágenes adicionales ($totalImages)"

                // Configurar RecyclerView para preview de URIs locales
                if (safeUris.isNotEmpty()) {
                    val previewAdapter = SelectedImagesAdapter(safeUris.toMutableList()) { position ->
                        if (position in safeUris.indices) {
                            additionalImageUris.remove(safeUris[position])
                            Log.d("AdminProductsFragment", "🗑️ Removiendo imagen local adicional en posición: $position")
                            updateAdditionalImagesPreview()
                        }
                    }

                    dialogBinding.recyclerAdditionalImagesPreview.visibility = View.VISIBLE
                    dialogBinding.recyclerAdditionalImagesPreview.adapter = previewAdapter
                    dialogBinding.recyclerAdditionalImagesPreview.layoutManager =
                        LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                } else {
                    dialogBinding.recyclerAdditionalImagesPreview.visibility = View.GONE
                }

                // Mostrar RecyclerView de URLs existentes usando el nuevo adaptador
                if (safeUrls.isNotEmpty()) {
                    val urlAdapter = com.example.kebumy_app.ui.admin.adapters.AdditionalImagesEditAdapter { imageUrl ->
                        additionalImageUrls.remove(imageUrl)
                        Log.d("AdminProductsFragment", "🗑️ URL removida: $imageUrl, quedan ${additionalImageUrls.size}")
                        updateAdditionalImagesPreview()
                    }

                    urlAdapter.updateImages(safeUrls)

                    dialogBinding.recyclerAdditionalImagesUrls.visibility = View.VISIBLE
                    dialogBinding.recyclerAdditionalImagesUrls.adapter = urlAdapter
                    dialogBinding.recyclerAdditionalImagesUrls.layoutManager =
                        LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                } else {
                    dialogBinding.recyclerAdditionalImagesUrls.visibility = View.GONE
                }
            } else {
                dialogBinding.tvAdditionalImagesPreview.visibility = View.GONE
                dialogBinding.recyclerAdditionalImagesPreview.visibility = View.GONE
                dialogBinding.recyclerAdditionalImagesUrls.visibility = View.GONE
            }
        }
    }
    
    /**
     * Guardar producto
     */
    private fun saveProduct(
        dialogBinding: DialogAddEditProductBinding, 
        existingProduct: Product?,
        selectedImagesAdapter: SelectedImagesAdapter
    ) {
        val name = dialogBinding.etProductName.text.toString().trim()
        val description = dialogBinding.etProductDescription.text.toString().trim()
        val priceText = dialogBinding.etProductPrice.text.toString().trim()
        val stockText = dialogBinding.etProductStock.text.toString().trim()
        val category = dialogBinding.spinnerCategory.selectedItem.toString()
        val customizable = if (dialogBinding.switchCustomizable.isChecked) "Sí" else "No"
        
        // Validaciones
        if (name.isEmpty() || description.isEmpty() || priceText.isEmpty() || stockText.isEmpty()) {
            Toast.makeText(requireContext(), "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show()
            return
        }
        
        val price = priceText.toIntOrNull()
        val stock = stockText.toIntOrNull()
        
        if (price == null || stock == null) {
            Toast.makeText(requireContext(), "Precio y stock deben ser números válidos", Toast.LENGTH_SHORT).show()
            return
        }
        
        lifecycleScope.launch {
            val token = preferencesManager.getAuthToken()
            if (token != null) {
                val result = if (existingProduct == null) {
                    // Crear nuevo producto
                    createNewProduct(name, description, category, price, customizable, stock)
                } else {
                    // Actualizar producto existente
                    updateExistingProduct(existingProduct, name, description, category, price, customizable, stock, token)
                }
                
                when (result) {
                    is ApiResult.Success -> {
                        Toast.makeText(requireContext(), "Producto guardado exitosamente", Toast.LENGTH_SHORT).show()
                        loadProducts()
                    }
                    is ApiResult.Error -> {
                        showError("Error al guardar: ${result.message}")
                    }
                    else -> { /* Loading */ }
                }
            } else {
                showError("Error de autenticación")
            }
        }
    }
    
    /**
     * Crear nuevo producto con imágenes adicionales
     */
    private suspend fun createNewProduct(
        name: String,
        description: String,
        category: String,
        price: Int,
        customizable: String,
        stock: Int
    ): ApiResult<Product> {
        val primaryImageUri = selectedImageUri ?: selectedImageUris.firstOrNull()
        
        // Preparar lista de imágenes adicionales (solo URLs válidas)
        val validAdditionalImages = mutableListOf<String>()
        validAdditionalImages.addAll(additionalImageUrls.filter { it.startsWith("http") })
        
        // Advertir sobre imágenes locales que no se pueden subir aún
        if (additionalImageUris.isNotEmpty()) {
            Log.w("AdminProductsFragment", "Se ignoraron ${additionalImageUris.size} imágenes locales en nuevo producto. Implementar subida de archivos.")
        }
        
        // Crear el producto completo incluyendo imágenes adicionales válidas
        val result = productRepository.createCompleteProductWithAdditionalImages(
            name = name,
            description = description,
            category = category,
            price = price.toDouble(),
            customizable = (customizable == "Sí"),
            imageUri = primaryImageUri,
            stock = stock,
            additionalImages = validAdditionalImages
        )
        
        return result
    }
    
    /**
     * Agregar imágenes adicionales al producto en la columna additional_images
     */
    private suspend fun addAdditionalImagesToProduct(productId: Int) {
        try {
            val token = preferencesManager.getAuthToken() ?: return
            val allAdditionalImages = mutableListOf<String>()
            
            // Subir imágenes desde URIs (simplificado - usar URLs directas por ahora)
            for (uri in additionalImageUris) {
                // Por ahora agregar las URIs como strings
                // TODO: Implementar subida real a Xano
                allAdditionalImages.add(uri.toString())
            }
            
            // Agregar URLs directas
            allAdditionalImages.addAll(additionalImageUrls)
            
            // Actualizar el producto con las imágenes adicionales
            if (allAdditionalImages.isNotEmpty()) {
                updateProductAdditionalImages(productId, allAdditionalImages, token)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            requireActivity().runOnUiThread {
                Toast.makeText(requireContext(), "Error al subir imágenes adicionales", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * Actualizar la columna additional_images del producto en Xano
     * Usa una petición PUT separada solo para additional_images
     */
    private suspend fun updateProductAdditionalImages(
        productId: Int, 
        additionalImages: List<String>, 
        token: String
    ) {
        try {
            Log.i("AdminProductsFragment", "Actualizando imágenes adicionales del producto $productId")
            Log.i("AdminProductsFragment", "Imágenes a procesar: $additionalImages")
            
            // Crear un request específico con product_id y additional_images
            val additionalImagesRequest = mapOf(
                "product_id" to productId,
                "additional_images" to additionalImages
            )
            
            val result = safeApiCall {
                ApiClient.ecommerceService.updateProductField("Bearer $token", additionalImagesRequest)
            }
            
            when (result) {
                is ApiResult.Success -> {
                    Log.i("AdminProductsFragment", "Imágenes adicionales actualizadas exitosamente")
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Imágenes adicionales configuradas correctamente", Toast.LENGTH_SHORT).show()
                    }
                }
                is ApiResult.Error -> {
                    Log.e("AdminProductsFragment", "Error actualizando imágenes adicionales: ${result.message}")
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Producto actualizado, pero error en imágenes adicionales", Toast.LENGTH_LONG).show()
                    }
                }
                else -> {}
            }
        } catch (e: Exception) {
            Log.e("AdminProductsFragment", "Excepción actualizando imágenes adicionales: ${e.message}")
            requireActivity().runOnUiThread {
                Toast.makeText(requireContext(), "Error procesando imágenes adicionales", Toast.LENGTH_SHORT).show()
            }
            e.printStackTrace()
        }
    }
    
    /**
     * Actualizar producto existente con lógica mejorada e imágenes adicionales
     */
    private suspend fun updateExistingProduct(
        existingProduct: Product,
        name: String,
        description: String,
        category: String,
        price: Int,
        customizable: String,
        stock: Int,
        token: String
    ): ApiResult<Product> {
        val primaryImageUri = selectedImageUri ?: selectedImageUris.firstOrNull()
        
        return try {
            // Preparar lista de imágenes adicionales (solo URLs válidas, no URIs locales)
            val validAdditionalImages = mutableListOf<String>()
            
            // Solo agregar URLs de imágenes adicionales (no URIs locales)
            validAdditionalImages.addAll(additionalImageUrls.filter { it.startsWith("http") })
            
            // ✅ Detectar si hay imágenes adicionales nuevas para subir
            val hasLocalAdditionalImages = additionalImageUris.isNotEmpty()
            if (hasLocalAdditionalImages) {
                Log.d("AdminProductsFragment", "✅ ${additionalImageUris.size} imágenes adicionales nuevas para subir")
            }
            
            // SEPARAR ACTUALIZACIÓN: primero campos básicos, luego additional_images
            
            // 1. Actualizar campos básicos del producto (sin additional_images)
            val basicProductRequest = ProductRequest(
                productId = existingProduct.id,  // ✅ Agregar product_id para actualizaciones
                name = name,
                shortDescription = description,
                category = category,
                customizable = customizable,
                stock = stock,
                // Si no se seleccionó nueva imagen, reenviar la original
                mainImage = if (primaryImageUri == null) existingProduct.mainImageRaw else null,
                // NO enviar additional_images en esta petición
                additionalImages = null
            )
            
            Log.d("AdminProductsFragment", "📝 Actualizando producto - Nueva main?: ${primaryImageUri != null}, Nuevas additional?: ${hasLocalAdditionalImages}")
            
            // DECISIÓN: Usar método especial si hay additional_images nuevas (con o sin nueva main_image)
            val updateResult = if (hasLocalAdditionalImages) {
                Log.d("AdminProductsFragment", "🖼️ Usando método de upload secuencial para additional_images")
                
                val imageManager = ImageManager(requireContext())
                try {
                    imageManager.updateProductWithAdditionalImages(
                        productId = existingProduct.id,
                        productRequest = basicProductRequest,
                        mainImageUri = primaryImageUri, // Puede ser null
                        additionalImageUris = additionalImageUris,
                        existingMainImageObject = if (primaryImageUri == null) existingProduct.mainImageRaw else null,
                        existingAdditionalImages = existingProduct.additionalImages,
                        authToken = token
                    )
                } catch (e: Exception) {
                    Log.e("AdminProductsFragment", "❌ Error: ${e.message}")
                    Toast.makeText(requireContext(), "Error al subir imágenes: ${e.message}", Toast.LENGTH_LONG).show()
                    ApiResult.Error("Error: ${e.message}")
                }
            } else if (primaryImageUri != null) {
                Log.d("AdminProductsFragment", "🖼️ Detectada nueva imagen: $primaryImageUri")
                
                // Primero verificar que la imagen se puede procesar
                val imageManager = ImageManager(requireContext())
                val validationError = imageManager.validateImageForUpload(primaryImageUri)
                
                if (validationError != null) {
                    Log.e("AdminProductsFragment", "❌ Imagen inválida: $validationError")
                    Toast.makeText(requireContext(), "Error con la imagen: $validationError", Toast.LENGTH_LONG).show()
                    // Actualizar sin imagen - GET→PUT con objeto completo
                    val currentImageObject = existingProduct.mainImageRaw
                    updateProductWithoutImage(existingProduct.id, basicProductRequest, currentImageObject, token)
                } else {
                    try {
                        Log.d("AdminProductsFragment", "✅ Imagen válida, procesando...")
                        val imageResult = imageManager.updateProductWithImage(
                            existingProduct.id, basicProductRequest, primaryImageUri, token
                        )
                        
                        // Si el resultado es Error (imagen no se pudo procesar), usar JSON
                        if (imageResult is ApiResult.Error) {
                            Log.e("AdminProductsFragment", "❌ Error procesando imagen: ${imageResult.message}")
                            Toast.makeText(requireContext(), "Error al procesar imagen, actualizando sin ella", Toast.LENGTH_SHORT).show()
                            // Actualizar sin imagen - GET→PUT con objeto completo
                            val currentImageObject = existingProduct.mainImageRaw
                            updateProductWithoutImage(existingProduct.id, basicProductRequest, currentImageObject, token)
                        } else {
                            Log.d("AdminProductsFragment", "✅ MULTIPART enviado exitosamente")
                            imageResult
                        }
                    } catch (e: Exception) {
                        Log.e("AdminProductsFragment", "❌ Excepción procesando imagen: ${e.message}")
                        Toast.makeText(requireContext(), "Error al procesar imagen, actualizando sin ella", Toast.LENGTH_SHORT).show()
                        // Si falla la actualización con imagen, actualizar sin imagen - GET→PUT con objeto completo
                        val currentImageObject = existingProduct.mainImageRaw
                        updateProductWithoutImage(existingProduct.id, basicProductRequest, currentImageObject, token)
                    }
                }
            } else {
                Log.d("AdminProductsFragment", "📄 Sin nueva imagen - GET→PUT con objeto completo")
                // Actualizar sin cambiar imagen principal - GET→PUT con objeto completo
                val currentImageObject = existingProduct.mainImageRaw
                updateProductWithoutImage(existingProduct.id, basicProductRequest, currentImageObject, token)
            }
            
            // 2. Si hay imágenes adicionales y la actualización básica fue exitosa, actualizar additional_images
            if (updateResult is ApiResult.Success && validAdditionalImages.isNotEmpty()) {
                try {
                    updateProductAdditionalImages(existingProduct.id, validAdditionalImages, token)
                } catch (e: Exception) {
                    Log.e("AdminProductsFragment", "Error actualizando imágenes adicionales: ${e.message}")
                    // No fallar toda la operación si solo las imágenes adicionales fallan
                }
            }
            
            // Si la actualización básica fue exitosa y el precio cambió, actualizar el precio en la tabla price
            if (updateResult is ApiResult.Success) {
                // Buscar el priceId asociado a este producto
                val pricesResult = productRepository.getAllPricesForAdmin() // Debe implementarse si no existe
                if (pricesResult is ApiResult.Success) {
                    val priceObj = pricesResult.data.find { it.productId == existingProduct.id }
                    if (priceObj != null && priceObj.price != price) {
                        // Actualizar el precio solo si cambió
                        val priceUpdateResult = productRepository.updatePriceForProduct(priceObj.id, existingProduct.id, price.toDouble())
                        if (priceUpdateResult is ApiResult.Error) {
                            Log.e("AdminProductsFragment", "Error actualizando precio: ${priceUpdateResult.message}")
                            requireActivity().runOnUiThread {
                                Toast.makeText(requireContext(), "Producto actualizado, pero error al actualizar precio", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            }
            updateResult
        } catch (e: Exception) {
            ApiResult.Error("Error al actualizar producto: ${e.message}")
        }
    }
    
    /**
     * Actualizar producto sin imagen nueva - Lógica GET→PUT
     * Reenvía el objeto main_image completo del producto existente (con path, name, type, etc.)
     */
    private suspend fun updateProductWithoutImage(
        productId: Int,
        productRequest: ProductRequest,
        existingMainImageObject: Any?,
        token: String
    ): ApiResult<Product> {
        return try {
            Log.d("AdminProductsFragment", "🔄 GET→PUT: Actualizando producto ID: $productId SIN cambiar imagen")
            Log.d("AdminProductsFragment", "📝 Datos: name=${productRequest.name}, category=${productRequest.category}")
            Log.d("AdminProductsFragment", "🖼️ Objeto main_image existente: $existingMainImageObject")
            
            // Crear mapa con todos los campos del producto + product_id
            val requestBody = mutableMapOf<String, Any>(
                "product_id" to productId,
                "name" to productRequest.name,
                "short_description" to productRequest.shortDescription,
                "category" to productRequest.category,
                "customizable" to productRequest.customizable
            )
            
            // Agregar stock si existe
            productRequest.stock?.let { requestBody["stock"] = it }
            
            // CLAVE: Reenviar el objeto main_image completo del GET original
            // Si existingMainImageObject es null o vacío, Xano lo manejará apropiadamente
            existingMainImageObject?.let { requestBody["main_image"] = it }
            
            Log.d("AdminProductsFragment", "📋 Enviando JSON con main_image objeto: ${requestBody["main_image"]}")
            
            // Usar endpoint JSON (sin multipart) - lógica GET→PUT pura
            safeApiCall {
                ApiClient.ecommerceService.updateProduct(
                    token = "Bearer $token",
                    product = ProductRequest(
                        productId = productId,
                        name = productRequest.name,
                        shortDescription = productRequest.shortDescription,
                        category = productRequest.category,
                        customizable = productRequest.customizable,
                        stock = productRequest.stock,
                        mainImage = existingMainImageObject // Objeto completo de Xano
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("AdminProductsFragment", "❌ Error en GET→PUT: ${e.message}", e)
            ApiResult.Error("Error al actualizar producto: ${e.message}")
        }
    }
    
    /**
     * Mostrar confirmación de eliminación
     */
    private fun showDeleteConfirmation(product: Product) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar Producto")
            .setMessage("¿Estás seguro de que quieres eliminar '${product.name}'?")
            .setPositiveButton("Eliminar") { _, _ ->
                deleteProduct(product)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    /**
     * Eliminar producto
     */
    private fun deleteProduct(product: Product) {
        lifecycleScope.launch {
            val token = preferencesManager.getAuthToken()
            if (token != null) {
                when (val result = safeApiCall {
                    ApiClient.ecommerceService.deleteProduct("Bearer $token", product.id)
                }) {
                    is ApiResult.Success -> {
                        Toast.makeText(requireContext(), "Producto eliminado", Toast.LENGTH_SHORT).show()
                        loadProducts()
                    }
                    is ApiResult.Error -> {
                        showError(result.message)
                    }
                    else -> { /* Loading */ }
                }
            }
        }
    }
    
    /**
     * Mostrar error
     */
    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
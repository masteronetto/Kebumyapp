package com.example.kebumy_app.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.LocalProductData
import com.example.kebumy_app.data.local.PreferencesManager
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.example.kebumy_app.data.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/**
 * Repository para manejo de productos con soporte completo para imágenes
 */
class ProductRepository(
    private val context: Context,
    private val preferencesManager: PreferencesManager
) {


    /**
     * Actualizar precio de un producto existente
     */
    suspend fun updatePriceForProduct(priceId: Int, productId: Int, newPrice: Double): ApiResult<Price> {
        val token = preferencesManager.getAuthToken()
        return if (!token.isNullOrEmpty()) {
            try {
                val priceData = Price(
                    id = priceId,
                    createdAt = System.currentTimeMillis() / 1000,
                    price = newPrice.toInt(),
                    productId = productId
                )
                safeApiCall {
                    ecommerceService.updatePrice("Bearer $token", priceId, priceData)
                }.let { result ->
                    when (result) {
                        is ApiResult.Success -> ApiResult.Success(result.data)
                        else -> result as ApiResult<Price>
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error al actualizar precio para producto $productId", e)
                ApiResult.Error("Error al actualizar precio: ${e.message}")
            }
        } else {
            ApiResult.Error("Token de autenticación no encontrado")
        }
    }

    /**
     * Obtener todos los precios (para uso de admin)
     */
    suspend fun getAllPricesForAdmin(): ApiResult<List<Price>> {
        val token = preferencesManager.getAuthToken()
        return if (!token.isNullOrEmpty()) {
            try {
                safeApiCall {
                    ecommerceService.getPrices()
                }.let { result ->
                    when (result) {
                        is ApiResult.Success -> ApiResult.Success(result.data)
                        else -> result as ApiResult<List<Price>>
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error al obtener precios", e)
                ApiResult.Error("Error al obtener precios: ${e.message}")
            }
        } else {
            ApiResult.Error("Token de autenticación no encontrado")
        }
    }
    
    private val ecommerceService = ApiClient.ecommerceService
    
    companion object {
        private const val TAG = "ProductRepository"
    }
    
    /**
     * Obtener todos los productos con fallback local
     */
    suspend fun getAllProducts(): ApiResult<List<Product>> {
        return try {
            Log.d(TAG, "📡 Intentando cargar productos desde Xano...")
            val result = safeApiCall(maxRetries = 2) {
                ecommerceService.getProducts()
            }
            
            when (result) {
                is ApiResult.Success -> {
                    Log.d(TAG, "✅ Productos cargados desde Xano: ${result.data.size}")
                    try {
                        val products = result.data
                        val processedProducts = products.map { product ->
                            processProductImages(product)
                        }
                        enrichProductsWithPrices(processedProducts)
                    } catch (e: Exception) {
                        Log.w(TAG, "⚠️ Error procesando productos de Xano, usando fallback local", e)
                        ApiResult.Success(LocalProductData.getStaticProducts())
                    }
                }
                is ApiResult.Error -> {
                    Log.w(TAG, "⚠️ Error conectando a Xano: ${result.message}. Usando datos locales.")
                    ApiResult.Success(LocalProductData.getStaticProducts())
                }
                // Para exhaustividad del when
                else -> {
                    Log.w(TAG, "⚠️ Estado inesperado, usando datos locales.")
                    ApiResult.Success(LocalProductData.getStaticProducts())
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "⚠️ Error inesperado, usando datos locales", e)
            ApiResult.Success(LocalProductData.getStaticProducts())
        }
    }
    
    /**
     * Obtener productos por categoría
     */
    suspend fun getProductsByCategory(category: String): ApiResult<List<Product>> {
        return safeApiCall {
            ecommerceService.getProducts(category = category)
        }.let { result ->
            when (result) {
                is ApiResult.Success -> {
                    try {
                        // La respuesta del API es directamente List<Product>
                        val products = result.data
                        val processedProducts = products.map { product ->
                            processProductImages(product)
                        }
                        ApiResult.Success(processedProducts)
                    } catch (e: Exception) {
                        ApiResult.Error("Error al procesar productos: ${e.message}")
                    }
                }
                else -> result as ApiResult<List<Product>>
            }
        }
    }
    
    /**
     * Buscar productos
     */
    suspend fun searchProducts(query: String): ApiResult<List<Product>> {
        return safeApiCall {
            ecommerceService.getProducts(search = query)
        }.let { result ->
            when (result) {
                is ApiResult.Success -> {
                    try {
                        // La respuesta del API es directamente List<Product>
                        val products = result.data
                        val processedProducts = products.map { product ->
                            processProductImages(product)
                        }
                        // Obtener precios para productos encontrados
                        enrichProductsWithPrices(processedProducts)
                    } catch (e: Exception) {
                        ApiResult.Error("Error al procesar productos: ${e.message}")
                    }
                }
                else -> result as ApiResult<List<Product>>
            }
        }
    }
    
    /**
     * Obtener producto por ID
     */
    suspend fun getProductById(id: Int): ApiResult<Product> {
        return safeApiCall {
            ecommerceService.getProduct(id)
        }.let { result ->
            when (result) {
                is ApiResult.Success -> {
                    val processedProduct = processProductImages(result.data)
                    ApiResult.Success(processedProduct)
                }
                else -> result
            }
        }
    }
    
    /**
     * Crear producto completo con imagen y precio
     * Este método maneja:
     * 1. Creación del producto en tabla 'product'
     * 2. Upload de imagen a Xano (si se proporciona)
     * 3. Creación automática del precio en tabla 'price'
     */
    suspend fun createCompleteProduct(
        name: String,
        description: String,
        category: String,
        price: Double,
        customizable: Boolean,
        imageUri: Uri? = null,
        stock: Int = 10
    ): ApiResult<Product> {
        val token = preferencesManager.getAuthToken()
        return if (!token.isNullOrEmpty()) {
            try {
                // Paso 1: Crear el producto
                val productResult = when {
                    imageUri != null -> {
                        createProductWithImageUpload(name, description, category, customizable, imageUri, token)
                    }
                    else -> {
                        val request = ProductRequest(
                            name = name,
                            shortDescription = description,
                            category = category,
                            customizable = if (customizable) "Sí" else "No"
                        )
                        createProduct(request, token)
                    }
                }
                
                when (productResult) {
                    is ApiResult.Success -> {
                        val createdProduct = productResult.data
                        
                        // Paso 2: Crear el precio asociado
                        val priceResult = createPriceForProduct(createdProduct.id, price, token)
                        
                        when (priceResult) {
                            is ApiResult.Success -> {
                                // Paso 3: Retornar producto enriquecido con precio
                                ApiResult.Success(createdProduct)
                            }
                            is ApiResult.Error -> {
                                // Si falla la creación del precio, devolver producto con precio por defecto
                                Log.w(TAG, "No se pudo crear precio para producto ${createdProduct.id}: ${priceResult.message}")
                                ApiResult.Success(createdProduct)
                            }
                            else -> ApiResult.Success(createdProduct)
                        }
                    }
                    else -> productResult
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error al crear producto completo", e)
                ApiResult.Error("Error al crear producto: ${e.message}")
            }
        } else {
            ApiResult.Error("Token de autenticación no encontrado")
        }
    }

    /**
     * Crear producto completo con imagen y precio e imágenes adicionales
     */
    suspend fun createCompleteProductWithAdditionalImages(
        name: String,
        description: String,
        category: String,
        price: Double,
        customizable: Boolean,
        imageUri: Uri? = null,
        stock: Int = 10,
        additionalImages: List<String> = emptyList()
    ): ApiResult<Product> {
        val token = preferencesManager.getAuthToken()
        return if (!token.isNullOrEmpty()) {
            try {
                // Paso 1: Crear el producto con imágenes adicionales
                val productResult = when {
                    imageUri != null -> {
                        createProductWithImageAndAdditional(name, description, category, customizable, imageUri, additionalImages, token)
                    }
                    else -> {
                        val request = ProductRequest(
                            name = name,
                            shortDescription = description,
                            category = category,
                            customizable = if (customizable) "Sí" else "No",
                            additionalImages = if (additionalImages.isNotEmpty()) additionalImages else null
                        )
                        createProduct(request, token)
                    }
                }
                
                when (productResult) {
                    is ApiResult.Success -> {
                        val createdProduct = productResult.data
                        
                        // Paso 2: Crear el precio asociado
                        val priceResult = createPriceForProduct(createdProduct.id, price, token)
                        
                        when (priceResult) {
                            is ApiResult.Success -> {
                                // Paso 3: Retornar producto enriquecido con precio
                                val enrichedProduct = Product(
                                    id = createdProduct.id,
                                    createdAt = createdProduct.createdAt,
                                    name = createdProduct.name,
                                    shortDescription = createdProduct.shortDescription,
                                    category = createdProduct.category,
                                    customizable = createdProduct.customizable,
                                    mainImageRaw = createdProduct.mainImageRaw,
                                    additionalImagesRaw = if (additionalImages.isNotEmpty()) {
                                        // Convertir List<String> a JsonArray
                                        val jsonArray = JsonArray()
                                        additionalImages.forEach { url ->
                                            val imageObj = JsonObject()
                                            imageObj.addProperty("url", url)
                                            imageObj.addProperty("access", "public")
                                            imageObj.addProperty("type", "image")
                                            jsonArray.add(imageObj)
                                        }
                                        jsonArray
                                    } else null,
                                    price = price.toInt(),
                                    availableStock = stock,
                                    minimumStock = 5
                                )
                                ApiResult.Success(enrichedProduct)
                            }
                            is ApiResult.Error -> {
                                // Si falla la creación del precio, devolver producto con precio por defecto
                                Log.w(TAG, "No se pudo crear precio para producto ${createdProduct.id}: ${priceResult.message}")
                                ApiResult.Success(createdProduct)
                            }
                            else -> ApiResult.Success(createdProduct)
                        }
                    }
                    else -> productResult
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error al crear producto completo con imágenes adicionales", e)
                ApiResult.Error("Error al crear producto: ${e.message}")
            }
        } else {
            ApiResult.Error("Token de autenticación no encontrado")
        }
    }

    /**
     * Crear producto con imagen principal e imágenes adicionales
     */
    private suspend fun createProductWithImageAndAdditional(
        name: String,
        description: String,
        category: String,
        customizable: Boolean,
        imageUri: Uri,
        additionalImages: List<String>,
        token: String
    ): ApiResult<Product> {
        return try {
            // Usar ImageManager para subir la imagen principal
            val imageManager = com.example.kebumy_app.utils.ImageManager(context)
            val productRequest = ProductRequest(
                name = name,
                shortDescription = description,
                category = category,
                customizable = if (customizable) "Sí" else "No",
                additionalImages = if (additionalImages.isNotEmpty()) additionalImages else null
            )
            
            imageManager.createProductWithImage(productRequest, imageUri, token)
        } catch (e: Exception) {
            Log.e(TAG, "Error al crear producto con imagen e imágenes adicionales", e)
            ApiResult.Error("Error al crear producto: ${e.message}")
        }
    }

    /**
     * Crear producto con imagen desde archivo local o URL
     */
    suspend fun createProductWithImage(
        name: String,
        description: String,
        category: String,
        customizable: Boolean,
        imageFile: File? = null,
        imageUrl: String? = null
    ): ApiResult<Product> {
        val token = preferencesManager.getAuthToken()
        return if (token != null) {
            if (imageFile != null) {
                // Subir imagen como archivo
                createProductWithFileUpload(name, description, category, customizable, imageFile, token)
            } else {
                // Crear producto con URL de imagen
                val request = ProductRequest(
                    name = name,
                    shortDescription = description,
                    category = category,
                    customizable = if (customizable) "Sí" else "No",
                    mainImage = processImageUrl(imageUrl)
                )
                createProduct(request, token)
            }
        } else {
            ApiResult.Error("Token de autenticación no encontrado")
        }
    }
    
    /**
     * Crear producto básico
     */
    private suspend fun createProduct(product: ProductRequest, token: String): ApiResult<Product> {
        return safeApiCall {
            ecommerceService.createProduct("Bearer $token", product)
        }.let { result ->
            when (result) {
                is ApiResult.Success -> {
                    val processedProduct = processProductImages(result.data)
                    ApiResult.Success(processedProduct)
                }
                else -> result
            }
        }
    }
    
    /**
     * Crear producto con subida de archivo
     */
    private suspend fun createProductWithFileUpload(
        name: String,
        description: String,
        category: String,
        customizable: Boolean,
        imageFile: File,
        token: String
    ): ApiResult<Product> {
        return try {
            // Preparar partes del multipart
            val requestBody = imageFile.asRequestBody("image/*".toMediaTypeOrNull())
            val imagePart = MultipartBody.Part.createFormData("main_image", imageFile.name, requestBody)
            
            val namePart = name.toRequestBody("text/plain".toMediaTypeOrNull())
            val descriptionPart = description.toRequestBody("text/plain".toMediaTypeOrNull())
            val categoryPart = category.toRequestBody("text/plain".toMediaTypeOrNull())
            val stockPart = "0".toRequestBody("text/plain".toMediaTypeOrNull())
            val customizablePart = (if (customizable) "Sí" else "No").toRequestBody("text/plain".toMediaTypeOrNull())
            
            safeApiCall {
                ecommerceService.createProductWithImage(
                    token = "Bearer $token",
                    main_image = imagePart,
                    name = namePart,
                    short_description = descriptionPart,
                    category = categoryPart,
                    stock = stockPart,
                    customizable = customizablePart
                )
            }.let { result ->
                when (result) {
                    is ApiResult.Success -> {
                        val processedProduct = processProductImages(result.data)
                        ApiResult.Success(processedProduct)
                    }
                    else -> result
                }
            }
        } catch (e: Exception) {
            ApiResult.Error("Error al subir imagen: ${e.message}")
        }
    }
    
    /**
     * Eliminar producto
     */
    suspend fun deleteProduct(id: Int): ApiResult<Unit> {
        val token = preferencesManager.getAuthToken()
        return if (token != null) {
            safeApiCall {
                ecommerceService.deleteProduct("Bearer $token", id)
            }.let { result ->
                when (result) {
                    is ApiResult.Success -> ApiResult.Success(Unit)
                    else -> result as ApiResult<Unit>
                }
            }
        } else {
            ApiResult.Error("Token de autenticación no encontrado")
        }
    }

    /**
     * Crear precio para un producto específico
     */
    private suspend fun createPriceForProduct(
        productId: Int,
        price: Double,
        token: String
    ): ApiResult<Price> {
        return try {
            val priceData = Price(
                id = 0, // Se asignará automáticamente
                createdAt = System.currentTimeMillis() / 1000, // Unix timestamp
                price = price.toInt(),
                productId = productId
            )
            
            safeApiCall {
                ecommerceService.createPrice("Bearer $token", priceData)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al crear precio para producto $productId", e)
            ApiResult.Error("Error al crear precio: ${e.message}")
        }
    }

    /**
     * Crear producto con imagen desde Uri (galería, cámara, etc.)
     */
    private suspend fun createProductWithImageUpload(
        name: String,
        description: String,
        category: String,
        customizable: Boolean,
        imageUri: Uri,
        token: String
    ): ApiResult<Product> {
        return try {
            // Crear archivo temporal desde Uri
            val imageFile = createImageFileFromUri(imageUri)
            if (imageFile != null) {
                createProductWithFileUpload(name, description, category, customizable, imageFile, token)
            } else {
                // Si falla el upload, crear producto sin imagen
                Log.w(TAG, "No se pudo procesar la imagen, creando producto sin imagen")
                val request = ProductRequest(
                    name = name,
                    shortDescription = description,
                    category = category,
                    customizable = if (customizable) "Sí" else "No"
                )
                createProduct(request, token)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al crear producto con imagen", e)
            ApiResult.Error("Error al crear producto con imagen: ${e.message}")
        }
    }
    
    /**
     * Procesar URLs de imágenes en un producto
     */
    private fun processProductImages(product: Product): Product {
        val mainImageUrl = product.mainImage
        return product.copy(
            mainImageRaw = if (mainImageUrl != null) processImageUrl(mainImageUrl) else null,
            additionalImagesRaw = product.additionalImagesRaw // Preserve additional images!
        )
    }
    
    /**
     * Procesar URL de imagen para asegurar formato correcto
     */
    private fun processImageUrl(imageUrl: String?): String? {
        if (imageUrl.isNullOrBlank()) return null
        
        // Log para debug
        Log.d(TAG, "🔍 Procesando URL de imagen: '$imageUrl'")
        
        return when {
            // URL completa, devolver tal como está
            imageUrl.startsWith("http://") || imageUrl.startsWith("https://") -> {
                Log.d(TAG, "✅ URL completa detectada: $imageUrl")
                imageUrl
            }
            
            // URL relativa que comienza con protocolo implícito
            imageUrl.startsWith("//") -> {
                val processedUrl = "https:$imageUrl"
                Log.d(TAG, "✅ URL con protocolo implícito: $imageUrl -> $processedUrl")
                processedUrl
            }
            
            // URL relativa del servidor Xano (debe empezar con /)
            imageUrl.startsWith("/") -> {
                val processedUrl = "https://x8ki-letl-twmt.n7.xano.io$imageUrl"
                Log.d(TAG, "✅ URL relativa de Xano: $imageUrl -> $processedUrl")
                processedUrl
            }
            
            // Verificar si parece ser un archivo de imagen válido
            imageUrl.matches(Regex(".*\\.(jpg|jpeg|png|gif|webp|bmp|svg)$", RegexOption.IGNORE_CASE)) -> {
                // Es un nombre de archivo de imagen, NO procesarlo como URL de Xano
                Log.d(TAG, "📁 Detectado nombre de archivo de imagen: $imageUrl (no se procesa como URL)")
                null // Devolver null para que use el mapeo local
            }
            
            // Verificar si contiene extensiones de imagen en el medio (ej: "imagen.jpg?params")
            imageUrl.contains(Regex("\\.(jpg|jpeg|png|gif|webp|bmp|svg)", RegexOption.IGNORE_CASE)) -> {
                val processedUrl = "https://x8ki-letl-twmt.n7.xano.io/$imageUrl"
                Log.d(TAG, "✅ Archivo de imagen como URL relativa: $imageUrl -> $processedUrl")
                processedUrl
            }
            
            // Si no parece ser una URL válida, no procesarlo
            else -> {
                Log.d(TAG, "❌ String no parece ser URL válida: '$imageUrl' - usando mapeo local")
                null // Devolver null para que use el sistema de mapeo local
            }
        }
    }
    
    /**
     * Validar si una imagen existe y es accesible
     */
    suspend fun validateImageUrl(url: String): Boolean {
        return try {
            val processedUrl = processImageUrl(url)
            if (processedUrl != null) {
                // Validar formato básico
                processedUrl.contains("image") || 
                processedUrl.endsWith(".jpg") || 
                processedUrl.endsWith(".jpeg") || 
                processedUrl.endsWith(".png") || 
                processedUrl.endsWith(".gif") ||
                processedUrl.endsWith(".webp")
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Enriquecer productos con precios obtenidos de la tabla price
     */
    private suspend fun enrichProductsWithPrices(products: List<Product>): ApiResult<List<Product>> {
        return try {
            // Obtener todos los precios disponibles
            val pricesResult = safeApiCall {
                ecommerceService.getPrices()
            }
            
            when (pricesResult) {
                is ApiResult.Success -> {
                    val prices = pricesResult.data
                    val priceMap = prices.associateBy { it.productId }
                    
                    // Enriquecer cada producto con su precio
                    val enrichedProducts = products.map { product ->
                        val productPrice = priceMap[product.id]
                        // Crear nueva instancia con precio actualizado
                        Product(
                            id = product.id,
                            createdAt = product.createdAt,
                            name = product.name,
                            shortDescription = product.shortDescription,
                            category = product.category,
                            customizable = product.customizable,
                            mainImageRaw = product.mainImageRaw,
                            additionalImagesRaw = product.additionalImagesRaw, // Preserve additional images!
                            stockValue = product.stockValue, // Preserve stock!
                            price = productPrice?.price?.toInt() ?: generateFallbackPrice(product),
                            availableStock = product.availableStock,
                            minimumStock = product.minimumStock
                        )
                    }
                    
                    ApiResult.Success(enrichedProducts)
                }
                is ApiResult.Error -> {
                    // Si falla la obtención de precios, usar precios por defecto
                    val productsWithDefaultPrices = products.map { product ->
                        Product(
                            id = product.id,
                            createdAt = product.createdAt,
                            name = product.name,
                            shortDescription = product.shortDescription,
                            category = product.category,
                            customizable = product.customizable,
                            mainImageRaw = product.mainImageRaw,
                            additionalImagesRaw = product.additionalImagesRaw, // Preserve additional images!
                            stockValue = product.stockValue, // Preserve stock!
                            price = generateFallbackPrice(product),
                            availableStock = product.availableStock,
                            minimumStock = product.minimumStock
                        )
                    }
                    ApiResult.Success(productsWithDefaultPrices)
                }
                else -> {
                    // Loading state, devolver productos sin precios por ahora
                    ApiResult.Success(products)
                }
            }
        } catch (e: Exception) {
            // En caso de error, usar precios por defecto
            val productsWithDefaultPrices = products.map { product ->
                Product(
                    id = product.id,
                    createdAt = product.createdAt,
                    name = product.name,
                    shortDescription = product.shortDescription,
                    category = product.category,
                    customizable = product.customizable,
                    mainImageRaw = product.mainImageRaw,
                    additionalImagesRaw = product.additionalImagesRaw, // Preserve additional images!
                    stockValue = product.stockValue, // Preserve stock!
                    price = generateFallbackPrice(product),
                    availableStock = product.availableStock,
                    minimumStock = product.minimumStock
                )
            }
            ApiResult.Success(productsWithDefaultPrices)
        }
    }
    
    /**
     * Generar precio por defecto basado en categoría del producto
     */
    private fun generateFallbackPrice(product: Product): Int {
        return when (product.category.lowercase()) {
            "ropa" -> 25000
            "accesorios" -> 15000
            "fiestas" -> 35000
            "oficina" -> 20000
            "fotografia" -> 18000
            "test" -> 10000
            else -> 20000
        }
    }

    /**
     * Obtener todas las categorías disponibles
     */
    fun getCategories(): List<String> {
        return listOf(
            "para_ti",
            "para_marcas",
            "accesorios",
            "ropa",
            "hogar",
            "tecnologia"
        )
    }

    /**
     * Crear archivo temporal desde URI para upload a Xano
     */
    private suspend fun createImageFileFromUri(imageUri: Uri): File? = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val inputStream = contentResolver.openInputStream(imageUri)
            
            if (inputStream != null) {
                // Crear archivo temporal
                val fileName = "product_${System.currentTimeMillis()}.jpg"
                val tempFile = File(context.cacheDir, fileName)
                
                // Copiar datos del URI al archivo
                tempFile.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
                
                inputStream.close()
                tempFile
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al crear archivo desde URI", e)
            null
        }
    }
}
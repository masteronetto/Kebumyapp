package com.example.kebumy_app.utils

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.URLUtil
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.data.models.ProductRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import java.util.*

/**
 * Gestor completo de imágenes para Kebumy
 * Maneja carga desde URLs, galería local, cámara y base de datos
 */
class ImageManager(private val context: Context) {
    
    companion object {
        private const val TAG = "ImageManager"
        private const val MAX_IMAGE_SIZE = 1024 * 1024 // 1MB
        private const val JPEG_QUALITY = 85
        
        // Tipos de origen de imagen
        enum class ImageSource {
            URL, GALLERY, CAMERA, DATABASE
        }
        
        // Resultado de carga de imagen
        data class ImageResult(
            val success: Boolean,
            val uri: Uri? = null,
            val bitmap: Bitmap? = null,
            val filePath: String? = null,
            val error: String? = null,
            val source: ImageSource
        )
    }
    
    private var tempPhotoUri: Uri? = null
    
    /**
     * Verifica permisos necesarios para cámara
     */
    fun hasCameraPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            context, 
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Verifica permisos para galería
     */
    fun hasGalleryPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Crea intent para seleccionar imagen de galería
     */
    fun createGalleryIntent(): Intent {
        val intent = Intent()
        intent.action = Intent.ACTION_PICK
        intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*")
        return intent
    }
    
    /**
     * Crea intent para tomar foto con cámara
     */
    fun createCameraIntent(): Intent? {
        return try {
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            
            // Crear archivo temporal para la foto
            val photoFile = createTempImageFile()
            tempPhotoUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            
            intent.putExtra(MediaStore.EXTRA_OUTPUT, tempPhotoUri)
            intent
        } catch (e: Exception) {
            Log.e(TAG, "Error creating camera intent", e)
            null
        }
    }
    
    /**
     * Procesa resultado de selección de galería
     */
    suspend fun processGalleryResult(data: Intent?): ImageResult {
        return withContext(Dispatchers.IO) {
            try {
                val uri = data?.data
                if (uri != null) {
                    val bitmap = loadAndCompressImage(uri)
                    if (bitmap != null) {
                        val savedFile = saveBitmapToCache(bitmap, "gallery_${System.currentTimeMillis()}")
                        ImageResult(
                            success = true,
                            uri = Uri.fromFile(savedFile),
                            bitmap = bitmap,
                            filePath = savedFile.absolutePath,
                            source = ImageSource.GALLERY
                        )
                    } else {
                        ImageResult(
                            success = false,
                            error = "No se pudo cargar la imagen",
                            source = ImageSource.GALLERY
                        )
                    }
                } else {
                    ImageResult(
                        success = false,
                        error = "No se seleccionó ninguna imagen",
                        source = ImageSource.GALLERY
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing gallery result", e)
                ImageResult(
                    success = false,
                    error = "Error al procesar imagen: ${e.message}",
                    source = ImageSource.GALLERY
                )
            }
        }
    }
    
    /**
     * Procesa resultado de cámara
     */
    suspend fun processCameraResult(): ImageResult {
        return withContext(Dispatchers.IO) {
            try {
                tempPhotoUri?.let { uri ->
                    val bitmap = loadAndCompressImage(uri)
                    if (bitmap != null) {
                        val savedFile = saveBitmapToCache(bitmap, "camera_${System.currentTimeMillis()}")
                        ImageResult(
                            success = true,
                            uri = Uri.fromFile(savedFile),
                            bitmap = bitmap,
                            filePath = savedFile.absolutePath,
                            source = ImageSource.CAMERA
                        )
                    } else {
                        ImageResult(
                            success = false,
                            error = "No se pudo procesar la foto",
                            source = ImageSource.CAMERA
                        )
                    }
                } ?: ImageResult(
                    success = false,
                    error = "No se capturó ninguna foto",
                    source = ImageSource.CAMERA
                )
            } catch (e: Exception) {
                Log.e(TAG, "Error processing camera result", e)
                ImageResult(
                    success = false,
                    error = "Error al procesar foto: ${e.message}",
                    source = ImageSource.CAMERA
                )
            }
        }
    }
    
    /**
     * Carga imagen desde URL
     */
    suspend fun loadImageFromUrl(url: String): ImageResult {
        return withContext(Dispatchers.IO) {
            try {
                if (!URLUtil.isValidUrl(url)) {
                    return@withContext ImageResult(
                        success = false,
                        error = "URL no válida",
                        source = ImageSource.URL
                    )
                }
                
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.doInput = true
                connection.connect()
                
                val inputStream = connection.inputStream
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()
                
                if (bitmap != null) {
                    val compressedBitmap = compressBitmap(bitmap)
                    val savedFile = saveBitmapToCache(compressedBitmap, "url_${System.currentTimeMillis()}")
                    
                    ImageResult(
                        success = true,
                        uri = Uri.fromFile(savedFile),
                        bitmap = compressedBitmap,
                        filePath = savedFile.absolutePath,
                        source = ImageSource.URL
                    )
                } else {
                    ImageResult(
                        success = false,
                        error = "No se pudo decodificar la imagen",
                        source = ImageSource.URL
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading image from URL", e)
                ImageResult(
                    success = false,
                    error = "Error al cargar imagen: ${e.message}",
                    source = ImageSource.URL
                )
            }
        }
    }
    
    /**
     * Procesa múltiples URLs de imágenes
     */
    suspend fun loadImagesFromUrls(urls: List<String>): List<ImageResult> {
        return withContext(Dispatchers.IO) {
            urls.map { url ->
                loadImageFromUrl(url)
            }
        }
    }
    
    /**
     * Carga y comprime imagen desde URI
     */
    private fun loadAndCompressImage(uri: Uri): Bitmap? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()
            
            if (originalBitmap != null) {
                compressBitmap(originalBitmap)
            } else null
        } catch (e: Exception) {
            Log.e(TAG, "Error loading image from URI", e)
            null
        }
    }
    
    /**
     * Comprime bitmap para optimizar tamaño
     */
    private fun compressBitmap(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        
        // Calcular nuevo tamaño si es necesario
        if (width > 1024 || height > 1024) {
            val ratio = Math.min(1024.0 / width, 1024.0 / height)
            val newWidth = (width * ratio).toInt()
            val newHeight = (height * ratio).toInt()
            
            return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
        }
        
        return bitmap
    }
    
    /**
     * Guarda bitmap en caché interno
     */
    private fun saveBitmapToCache(bitmap: Bitmap, filename: String): File {
        val cacheDir = File(context.cacheDir, "images")
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
        
        val file = File(cacheDir, "$filename.jpg")
        val outputStream = FileOutputStream(file)
        
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)
        outputStream.flush()
        outputStream.close()
        
        return file
    }
    
    /**
     * Crea archivo temporal para fotos
     */
    private fun createTempImageFile(): File {
        val timestamp = System.currentTimeMillis().toString()
        val imageFileName = "IMG_$timestamp"
        val storageDir = File(context.cacheDir, "temp_images")
        
        if (!storageDir.exists()) {
            storageDir.mkdirs()
        }
        
        return File(storageDir, "$imageFileName.jpg")
    }
    
    /**
     * Obtiene nombre del archivo desde URI
     */
    fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val columnIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex != -1) {
                        result = it.getString(columnIndex)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != -1) {
                result = result?.substring(cut!! + 1)
            }
        }
        return result
    }
    
    /**
     * Valida si la URL es una imagen válida
     */
    fun isValidImageUrl(url: String): Boolean {
        if (!URLUtil.isValidUrl(url)) return false
        
        val imageExtensions = listOf("jpg", "jpeg", "png", "gif", "bmp", "webp")
        val extension = url.substringAfterLast('.', "").lowercase()
        
        return imageExtensions.contains(extension) || url.contains("image") || url.contains("img")
    }
    
    /**
     * Limpia caché de imágenes temporales
     */
    fun clearTempCache() {
        try {
            val tempDir = File(context.cacheDir, "temp_images")
            val imageDir = File(context.cacheDir, "images")
            
            tempDir.deleteRecursively()
            imageDir.deleteRecursively()
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing temp cache", e)
        }
    }
    
    // ========== FUNCIONES PARA SUBIDA A XANO ==========
    
    /**
     * Crear producto con imagen en Xano
     */
    suspend fun createProductWithImage(
        productRequest: ProductRequest,
        imageUri: Uri,
        authToken: String
    ): ApiResult<Product> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "📤 Creando producto con imagen usando metodología GET->PUT")
            
            // PASO 1: Subir imagen primero para obtener objeto completo
            val imageObjectResult = uploadImageAndGetObject(imageUri, authToken)
            
            when (imageObjectResult) {
                is ApiResult.Success -> {
                    val imageObject = imageObjectResult.data
                    Log.d(TAG, "✅ Imagen subida exitosamente: ${imageObject["url"]}")
                    
                    // PASO 2: Crear producto con objeto de imagen completo
                    val completeProductRequest = productRequest.copy(
                        mainImage = imageObject  // Usar el objeto completo, no solo la URL
                    )
                    
                    Log.d(TAG, "📡 Creando producto con objeto de imagen...")
                    val result = safeApiCall {
                        ApiClient.ecommerceService.createProduct(
                            token = "Bearer $authToken",
                            product = completeProductRequest
                        )
                    }
                    
                    when (result) {
                        is ApiResult.Success -> {
                            Log.d(TAG, "✅ Producto creado exitosamente con ID: ${result.data.id}")
                        }
                        is ApiResult.Error -> {
                            Log.e(TAG, "❌ Error creando producto: ${result.message}")
                        }
                        else -> {}
                    }
                    
                    result
                }
                is ApiResult.Error -> {
                    Log.e(TAG, "❌ Error subiendo imagen: ${imageObjectResult.message}")
                    ApiResult.Error("Error al subir imagen: ${imageObjectResult.message}")
                }
                else -> ApiResult.Error("Error desconocido al subir imagen")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Excepción: ${e.message}", e)
            ApiResult.Error("Error al crear producto con imagen: ${e.message}")
        }
    }

    /**
     * Subir imagen individual a Xano y obtener objeto completo con URL
     * Retorna objeto Map con: access, path, name, type, size, mime, meta, url
     */
    suspend fun uploadImageAndGetObject(
        imageUri: Uri,
        authToken: String
    ): ApiResult<Map<String, Any>> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "📤 Subiendo imagen individual: $imageUri")
            
            // Procesar y comprimir imagen
            val processedImage = processImageForUpload(imageUri)
            if (processedImage == null) {
                Log.e(TAG, "❌ Error: No se pudo procesar la imagen")
                return@withContext ApiResult.Error("Error al procesar la imagen")
            }
            
            // Crear archivo temporal
            val imageFile = createImageFileFromBitmap(processedImage)
            if (imageFile == null) {
                Log.e(TAG, "❌ Error: No se pudo crear archivo temporal")
                return@withContext ApiResult.Error("Error al crear archivo temporal")
            }
            
            Log.d(TAG, "✅ Archivo creado: ${imageFile.length() / 1024}KB")
            
            try {
                // Preparar multipart
                val requestFile = imageFile.asRequestBody("image/*".toMediaTypeOrNull())
                val imagePart = MultipartBody.Part.createFormData(
                    "image",
                    imageFile.name,
                    requestFile
                )
                
                Log.d(TAG, "📡 Enviando imagen a endpoint /upload/image...")
                
                // Subir a Xano
                val result = safeApiCall {
                    ApiClient.ecommerceService.uploadImage(
                        token = "Bearer $authToken",
                        image = imagePart
                    )
                }
                
                when (result) {
                    is ApiResult.Success -> {
                        Log.d(TAG, "✅ Imagen subida exitosamente")
                        Log.d(TAG, "🔗 URL: ${result.data["url"]}")
                    }
                    is ApiResult.Error -> Log.e(TAG, "❌ Error: ${result.message}")
                    else -> Log.w(TAG, "⚠️ Resultado desconocido")
                }
                
                result
            } finally {
                val deleted = imageFile.delete()
                Log.d(TAG, "🗑️ Archivo temporal ${if (deleted) "eliminado" else "no eliminado"}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Excepción en uploadImageAndGetObject: ${e.message}", e)
            ApiResult.Error("Error al subir imagen: ${e.message}")
        }
    }

    /**
     * Actualizar producto con imágenes adicionales en Xano
     * 1. Sube cada imagen nueva al endpoint /upload/image
     * 2. Obtiene los objetos completos con URLs
     * 3. Actualiza el producto con JSON (main_image objeto + additional_images array)
     */
    suspend fun updateProductWithAdditionalImages(
        productId: Int,
        productRequest: ProductRequest,
        mainImageUri: Uri?,
        additionalImageUris: List<Uri>,
        existingMainImageObject: Any?,
        existingAdditionalImages: List<Any?>?,
        authToken: String
    ): ApiResult<Product> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "🚀 Iniciando actualización con imágenes adicionales")
            Log.d(TAG, "📊 URIs nuevas: ${additionalImageUris.size}")
            Log.d(TAG, "📊 Imágenes existentes: ${existingAdditionalImages?.size ?: 0}")
            
            // PASO 1: Subir imagen principal si es nueva
            var mainImageObject: Any? = existingMainImageObject
            
            if (mainImageUri != null) {
                Log.d(TAG, "📤 Subiendo nueva imagen principal...")
                val uploadResult = uploadImageAndGetObject(mainImageUri, authToken)
                
                if (uploadResult is ApiResult.Success) {
                    mainImageObject = uploadResult.data
                    Log.d(TAG, "✅ Imagen principal subida: ${uploadResult.data["url"]}")
                } else if (uploadResult is ApiResult.Error) {
                    Log.e(TAG, "❌ Error subiendo imagen principal: ${uploadResult.message}")
                    return@withContext ApiResult.Error("Error al subir imagen principal: ${uploadResult.message}")
                }
            }
            
            // PASO 2: Subir imágenes adicionales nuevas
            val newAdditionalImageObjects = mutableListOf<Map<String, Any>>()
            
            for ((index, uri) in additionalImageUris.withIndex()) {
                try {
                    Log.d(TAG, "📤 Subiendo imagen adicional ${index + 1}/${additionalImageUris.size}...")
                    val uploadResult = uploadImageAndGetObject(uri, authToken)
                    
                    if (uploadResult is ApiResult.Success) {
                        newAdditionalImageObjects.add(uploadResult.data)
                        Log.d(TAG, "✅ Imagen ${index + 1} subida: ${uploadResult.data["url"]}")
                    } else if (uploadResult is ApiResult.Error) {
                        Log.e(TAG, "⚠️ Error subiendo imagen ${index + 1}: ${uploadResult.message}")
                        // Continuar con las demás imágenes
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "⚠️ Excepción subiendo imagen ${index + 1}: ${e.message}")
                }
            }
            
            Log.d(TAG, "📊 Imágenes adicionales subidas exitosamente: ${newAdditionalImageObjects.size}/${additionalImageUris.size}")
            
            // PASO 3: Combinar imágenes existentes + nuevas
            val allAdditionalImages = mutableListOf<Any?>()
            existingAdditionalImages?.let { allAdditionalImages.addAll(it) }
            allAdditionalImages.addAll(newAdditionalImageObjects)
            
            Log.d(TAG, "📊 Total additional_images: ${allAdditionalImages.size}")
            
            // PASO 4: Actualizar producto con JSON (GET→PUT con objetos completos)
            Log.d(TAG, "📝 Actualizando producto con JSON...")
            
            val updateRequest = ProductRequest(
                productId = productId,
                name = productRequest.name,
                shortDescription = productRequest.shortDescription,
                category = productRequest.category,
                customizable = productRequest.customizable,
                stock = productRequest.stock,
                mainImage = mainImageObject,
                additionalImages = if (allAdditionalImages.isNotEmpty()) allAdditionalImages else null
            )
            
            val result = safeApiCall {
                ApiClient.ecommerceService.updateProduct(
                    token = "Bearer $authToken",
                    product = updateRequest
                )
            }
            
            when (result) {
                is ApiResult.Success -> {
                    Log.d(TAG, "✅ Producto actualizado exitosamente")
                    Log.d(TAG, "📊 Additional images en respuesta: ${result.data.additionalImages?.size ?: 0}")
                }
                is ApiResult.Error -> Log.e(TAG, "❌ Error: ${result.message}")
                else -> Log.w(TAG, "⚠️ Resultado desconocido")
            }
            
            result
        } catch (e: Exception) {
            Log.e(TAG, "❌ Excepción en updateProductWithAdditionalImages: ${e.message}", e)
            ApiResult.Error("Error al actualizar producto con imágenes: ${e.message}")
        }
    }

    /**
     * Actualizar producto con imagen principal en Xano
     */
    suspend fun updateProductWithImage(
        productId: Int,
        productRequest: ProductRequest,
        imageUri: Uri,
        authToken: String
    ): ApiResult<Product> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "🚀 Iniciando actualización de producto $productId con imagen")
            Log.d(TAG, "📸 URI de imagen: $imageUri")
            
            // Procesar y comprimir imagen
            val processedImage = processImageForUpload(imageUri)
            if (processedImage == null) {
                Log.e(TAG, "❌ Error: processImageForUpload retornó null")
                return@withContext ApiResult.Error("Error al procesar la imagen - no se pudo cargar desde la URI")
            }
            
            Log.d(TAG, "✅ Imagen procesada: ${processedImage.width}x${processedImage.height}")

            // Crear archivo temporal
            val imageFile = createImageFileFromBitmap(processedImage)
            if (imageFile == null) {
                Log.e(TAG, "❌ Error: createImageFileFromBitmap retornó null")
                return@withContext ApiResult.Error("Error al crear archivo temporal de imagen")
            }
            
            Log.d(TAG, "✅ Archivo temporal creado: ${imageFile.absolutePath} (${imageFile.length() / 1024}KB)")

            try {
                // Preparar multipart para Xano
                val imagePart = prepareImagePart(imageFile)
                val productParts = prepareProductParts(productRequest)
                
                // Agregar product_id como RequestBody
                val productIdBody = productId.toString().toRequestBody("text/plain".toMediaType())
                
                Log.d(TAG, "📤 Enviando request MULTIPART a Xano...")
                Log.d(TAG, "📋 Campos: ${productParts.keys}")
                Log.d(TAG, "🆔 Product ID: $productId")

                // Llamar al API de Xano para actualizar producto con imagen
                val result = safeApiCall {
                    ApiClient.ecommerceService.updateProductWithImage(
                        token = "Bearer $authToken",
                        productId = productIdBody,
                        main_image = imagePart,
                        additional_images = null, // No enviar additional_images en este método
                        name = productParts["name"]!!,
                        short_description = productParts["short_description"]!!,
                        category = productParts["category"]!!,
                        stock = productParts["stock"]!!,
                        customizable = productParts["customizable"]!!
                    )
                }
                
                when (result) {
                    is ApiResult.Success -> Log.d(TAG, "✅ Actualización con imagen exitosa")
                    is ApiResult.Error -> Log.e(TAG, "❌ Error del servidor: ${result.message}")
                    else -> Log.w(TAG, "⚠️ Resultado desconocido")
                }

                result
            } finally {
                // Limpiar archivo temporal
                val deleted = imageFile.delete()
                Log.d(TAG, "🗑️ Archivo temporal ${if (deleted) "eliminado" else "no eliminado"}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Excepción en updateProductWithImage: ${e.message}", e)
            ApiResult.Error("Error al actualizar producto con imagen: ${e.message}")
        }
    }

    /**
     * Procesar imagen para subida: comprimir y optimizar
     * Soporta URIs de Google Photos, galería local, y otros content providers
     */
    private fun processImageForUpload(uri: Uri): Bitmap? {
        return try {
            Log.d(TAG, "📸 Procesando imagen para subida: $uri")
            Log.d(TAG, "📋 Esquema URI: ${uri.scheme}, Autoridad: ${uri.authority}")
            
            var bitmap: Bitmap? = null
            
            // Método 1: Intentar cargar directamente desde ContentResolver
            try {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    // Usar options para detectar el tamaño primero
                    val options = BitmapFactory.Options().apply {
                        inJustDecodeBounds = true
                    }
                    BitmapFactory.decodeStream(inputStream, null, options)
                    Log.d(TAG, "📏 Dimensiones originales: ${options.outWidth}x${options.outHeight}")
                }
                
                // Ahora cargar el bitmap real
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    bitmap = BitmapFactory.decodeStream(inputStream)
                    Log.d(TAG, if (bitmap != null) "✅ Bitmap cargado exitosamente" else "❌ Bitmap es null")
                }
            } catch (e: Exception) {
                Log.w(TAG, "⚠️ Método 1 falló, intentando método alternativo: ${e.message}")
            }
            
            // Método 2: Si falla, intentar con MediaStore (para Google Photos)
            if (bitmap == null && uri.scheme == "content") {
                try {
                    Log.d(TAG, "🔄 Intentando cargar desde MediaStore...")
                    bitmap = MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                    Log.d(TAG, if (bitmap != null) "✅ Bitmap cargado desde MediaStore" else "❌ MediaStore falló")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Método 2 falló: ${e.message}")
                }
            }
            
            // Si finalmente tenemos un bitmap, procesarlo
            if (bitmap != null) {
                Log.d(TAG, "🎨 Procesando bitmap final...")
                
                // Corregir orientación EXIF
                bitmap = correctImageOrientation(bitmap!!, uri)
                
                // Redimensionar y comprimir
                val processedBitmap = compressBitmap(bitmap!!)
                Log.d(TAG, "✅ Bitmap procesado: ${processedBitmap.width}x${processedBitmap.height}")
                processedBitmap
            } else {
                Log.e(TAG, "❌ No se pudo obtener bitmap de ninguna manera")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error crítico procesando imagen: ${e.message}", e)
            null
        }
    }

    /**
     * Corregir orientación de imagen basada en EXIF
     */
    private fun correctImageOrientation(bitmap: Bitmap, uri: Uri): Bitmap {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            inputStream?.use {
                val exif = ExifInterface(it)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )

                val matrix = Matrix()
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                }

                if (matrix.isIdentity) {
                    bitmap
                } else {
                    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                }
            } ?: bitmap
        } catch (e: Exception) {
            Log.e(TAG, "Error correcting image orientation", e)
            bitmap
        }
    }

    /**
     * Crear archivo desde bitmap para subida
     */
    private fun createImageFileFromBitmap(bitmap: Bitmap): File? {
        return try {
            // Validar que el bitmap tenga dimensiones válidas
            if (bitmap.width <= 0 || bitmap.height <= 0) {
                Log.e(TAG, "❌ Bitmap inválido: dimensiones ${bitmap.width}x${bitmap.height}")
                return null
            }
            
            val fileName = "upload_image_${UUID.randomUUID()}.jpg"
            val tempFile = File(context.cacheDir, fileName)

            FileOutputStream(tempFile).use { outputStream ->
                val compressed = bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)
                if (!compressed) {
                    Log.e(TAG, "❌ Error al comprimir bitmap")
                    return null
                }
            }
            
            // Validar que el archivo generado sea válido (al menos 1KB)
            if (tempFile.length() < 1024) {
                Log.e(TAG, "❌ Archivo generado demasiado pequeño: ${tempFile.length()} bytes")
                tempFile.delete()
                return null
            }
            
            Log.d(TAG, "✅ Archivo temporal creado: ${tempFile.length() / 1024}KB")
            tempFile
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error creating image file from bitmap: ${e.message}", e)
            null
        }
    }

    /**
     * Preparar parte de imagen para multipart
     */
    private fun prepareImagePart(imageFile: File): MultipartBody.Part {
        val requestFile = imageFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("main_image", imageFile.name, requestFile)
    }

    /**
     * Preparar partes del producto para multipart request
     * IMPORTANTE: NO incluir additional_images aquí, debe ir en PATCH JSON separado
     */
    private fun prepareProductParts(productRequest: ProductRequest): Map<String, RequestBody> {
        val parts = mutableMapOf(
            "name" to productRequest.name.toRequestBody("text/plain".toMediaTypeOrNull()),
            "short_description" to productRequest.shortDescription.toRequestBody("text/plain".toMediaTypeOrNull()),
            "category" to productRequest.category.toRequestBody("text/plain".toMediaTypeOrNull()),
            "stock" to (productRequest.stock?.toString() ?: "0").toRequestBody("text/plain".toMediaTypeOrNull()),
            "customizable" to productRequest.customizable.toRequestBody("text/plain".toMediaTypeOrNull())
        )
        
        // NOTA: additional_images NO va en multipart, se actualiza por separado vía JSON PATCH
        // porque Xano lo espera como tipo 'json', no como 'blob'
        
        return parts
    }

    /**
     * Validar imagen antes de subir
     * Soporta URIs de Google Photos y otros content providers
     */
    fun validateImageForUpload(uri: Uri): String? {
        try {
            Log.d(TAG, "🔍 Validando imagen: $uri")
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(uri)
            
            Log.d(TAG, "📋 MIME Type detectado: $mimeType")

            // Para URIs de content providers (Google Photos, etc.), el MIME type puede ser null
            // En ese caso, intentamos verificar que al menos podamos abrir el stream
            if (mimeType != null) {
                // Verificar tipo MIME si está disponible
                val allowedTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp", "image/*")
                val isValidMime = allowedTypes.any { 
                    mimeType.equals(it, ignoreCase = true) || mimeType.startsWith("image/")
                }
                
                if (!isValidMime) {
                    Log.w(TAG, "❌ MIME type no permitido: $mimeType")
                    return "Formato de imagen no permitido. Use JPG, PNG o WebP (detectado: $mimeType)"
                }
                Log.d(TAG, "✅ MIME type válido")
            } else {
                Log.w(TAG, "⚠️ MIME type null - asumiendo que es imagen (común en Google Photos)")
            }

            // Verificar que podemos abrir el stream y leer el tamaño
            try {
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    val availableBytes = try {
                        inputStream.available()
                    } catch (e: Exception) {
                        Log.w(TAG, "⚠️ No se pudo obtener tamaño exacto: ${e.message}")
                        // Si no podemos obtener el tamaño, asumimos que está bien
                        -1
                    }
                    
                    if (availableBytes > 0 && availableBytes > MAX_IMAGE_SIZE * 10) { // 10MB límite máximo
                        Log.w(TAG, "❌ Imagen demasiado grande: ${availableBytes / 1024 / 1024}MB")
                        return "La imagen es demasiado grande. Máximo 10MB"
                    }
                    
                    Log.d(TAG, "✅ Tamaño aceptable: ${if (availableBytes > 0) "${availableBytes / 1024}KB" else "desconocido"}")
                } ?: run {
                    Log.e(TAG, "❌ No se pudo abrir stream de imagen")
                    return "No se puede acceder a la imagen. Intente con otra imagen."
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Error abriendo stream: ${e.message}")
                return "Error al acceder a la imagen: ${e.message}"
            }

            Log.d(TAG, "✅ Validación exitosa")
            return null // Sin errores
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error crítico en validación: ${e.message}", e)
            return "Error al validar la imagen: ${e.message}"
        }
    }
}
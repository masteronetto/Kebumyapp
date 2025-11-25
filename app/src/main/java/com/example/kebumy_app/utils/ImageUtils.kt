package com.example.kebumy_app.utils

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.util.Log
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.kebumy_app.R

object ImageUtils {
    private const val TAG = "ImageUtils"

    // Mapeo de productos a sus imágenes reales en assets
    private val PRODUCT_IMAGE_MAP = mapOf(
        // Productos Xano -> Imágenes Assets disponibles
        "test product" to "images/imagen producto 1.webp",
        "polera simple" to "images/Polera.png",
        "polera kebumy" to "images/Polera2.png.jpg",
        "pack stickers" to "images/sticker.png",
        "polera premium" to "images/Polera3.webp",
        "poleron kebumy" to "images/Poleron.png",
        "kit cumpleanos" to "images/KitCumpleaños.png",
        "polaroid personalizable" to "images/Polaroid.png",
        "mini calendario" to "images/miniCalendario.png",
        "etiqueta cuero" to "images/etiquetaCuero.png",
        "test product updated" to "images/imagen producto 2.webp",
        "libretas a5" to "images/imagen producto 3.webp",
        
        // Mapeos alternativos por palabras clave
        "polera" to "images/Polera.png",
        "poleron" to "images/Poleron.png",
        "stickers" to "images/sticker.png",
        "sticker" to "images/Sticker3.png",
        "cumpleanos" to "images/KitCumpleaños.png",
        "cumpleaños" to "images/KitCumpleaños.png",
        "calendario" to "images/miniCalendario.png",
        "polaroid" to "images/Polaroid.png",
        "etiqueta" to "images/etiquetaCuero.png",
        "cuero" to "images/etiquetaCuero.png",
        "libretas" to "images/imagen producto 3.webp",
        "libreta" to "images/imagen producto 3.webp",
        "tarjeta" to "images/TarjetaPresentacion2.jpeg",
        "presentacion" to "images/tarjetaPresentacionAgradecimiento.png"
    )

    /**
     * Cargar imagen de producto con múltiples estrategias de fallback
     */
    fun loadProductImage(
        context: Context,
        imageView: ImageView,
        imageUrl: String?,
        productName: String? = null,
        placeholder: Int = R.drawable.ic_launcher_foreground
    ) {
        try {
            Log.d(TAG, "🖼️ CARGANDO IMAGEN - Producto: '$productName', URL: '$imageUrl'")
            
            when {
                // 1. URL válida de internet
                !imageUrl.isNullOrBlank() && (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) -> {
                    Log.d(TAG, "📡 MÉTODO 1: Cargando desde URL completa: $imageUrl")
                    loadFromUrl(context, imageView, imageUrl, placeholder)
                }
                
                // 2. URL relativa de Xano
                !imageUrl.isNullOrBlank() && imageUrl.startsWith("/") -> {
                    val fullUrl = "https://x8ki-letl-twmt.n7.xano.io$imageUrl"
                    Log.d(TAG, "📡 MÉTODO 2: Cargando URL de Xano: $fullUrl")
                    loadFromUrl(context, imageView, fullUrl, placeholder)
                }
                
                // 3. Solo nombre de archivo - buscar en assets
                !imageUrl.isNullOrBlank() && !imageUrl.contains("/") -> {
                    val assetPath = "images/$imageUrl"
                    Log.d(TAG, "📁 MÉTODO 3: Cargando desde assets por filename: $assetPath")
                    if (!loadFromAssets(context, imageView, assetPath, placeholder)) {
                        // Si falla, intentar con el nombre del producto
                        Log.d(TAG, "📁 MÉTODO 3B: Filename falló, intentando con nombre de producto: $productName")
                        fallbackToProductMapping(context, imageView, productName, placeholder)
                    }
                }
                
                // 4. Sin URL - usar mapeo por nombre de producto
                !productName.isNullOrBlank() -> {
                    Log.d(TAG, "📁 MÉTODO 4: Usando solo nombre de producto: $productName")
                    fallbackToProductMapping(context, imageView, productName, placeholder)
                }
                
                // 5. Fallback final - placeholder
                else -> {
                    Log.d(TAG, "❌ MÉTODO 5: No hay fuente de imagen disponible, usando placeholder")
                    imageView.setImageResource(placeholder)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error cargando imagen - Producto: '$productName', URL: '$imageUrl' - ${e.message}", e)
            imageView.setImageResource(placeholder)
        }
    }

    /**
     * Método auxiliar para el fallback por nombre de producto
     */
    private fun fallbackToProductMapping(context: Context, imageView: ImageView, productName: String?, placeholder: Int) {
        val assetPath = getAssetImagePath(productName)
        if (assetPath != null) {
            Log.d(TAG, "📁 Mapeo encontrado: '$productName' -> $assetPath")
            if (!loadFromAssets(context, imageView, assetPath, placeholder)) {
                Log.w(TAG, "❌ Asset mapeado no se pudo cargar: $assetPath")
                imageView.setImageResource(placeholder)
            }
        } else {
            Log.d(TAG, "❌ No se encontró mapeo de asset para: '$productName'")
            imageView.setImageResource(placeholder)
        }
    }

    /**
     * Cargar imagen desde URL con Glide
     */
    private fun loadFromUrl(context: Context, imageView: ImageView, url: String, placeholder: Int) {
        Log.d(TAG, "🌐 Iniciando carga con Glide para URL: $url")
        
        Glide.with(context)
            .load(url)
            .placeholder(placeholder)
            .error(placeholder)
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>?,
                    isFirstResource: Boolean
                ): Boolean {
                    Log.e(TAG, "❌ Glide falló para URL: $url", e)
                    return false // Permite que Glide maneje el error
                }

                override fun onResourceReady(
                    resource: Drawable?,
                    model: Any?,
                    target: Target<Drawable>?,
                    dataSource: DataSource?,
                    isFirstResource: Boolean
                ): Boolean {
                    Log.d(TAG, "✅ Glide cargó exitosamente URL: $url (Fuente: $dataSource)")
                    return false // Permite que Glide asigne la imagen
                }
            })
            .into(imageView)
    }

    private fun getAssetImagePath(productName: String?): String? {
        if (productName.isNullOrEmpty()) return null
        
        val normalizedName = productName.lowercase().trim()
        PRODUCT_IMAGE_MAP[normalizedName]?.let { return it }
        
        return findPartialMatch(normalizedName)
    }

    private fun findPartialMatch(productName: String): String? {
        for ((key, assetPath) in PRODUCT_IMAGE_MAP) {
            if (productName.contains(key) || key.contains(productName)) {
                Log.d(TAG, "Partial match found: '$productName' matched with '$key' -> $assetPath")
                return assetPath
            }
        }
        
        // Fallbacks usando las imágenes reales disponibles
        return when {
            productName.contains("poleron") -> "images/Poleron.png"
            productName.contains("polera") -> "images/Polera.png"
            productName.contains("sticker") -> "images/sticker.png"
            productName.contains("calendario") -> "images/miniCalendario.png"
            productName.contains("polaroid") -> "images/Polaroid.png"
            productName.contains("cumpleanos") || productName.contains("cumpleaños") -> "images/KitCumpleaños.png"
            productName.contains("etiqueta") -> "images/etiquetaCuero.png"
            productName.contains("cuero") -> "images/etiquetaCuero.png"
            productName.contains("libretas") || productName.contains("libreta") -> "images/imagen producto 3.webp"
            productName.contains("tarjeta") -> "images/TarjetaPresentacion2.jpeg"
            else -> "images/imagen producto 1.webp" // Imagen por defecto
        }
    }

    private fun loadFromAssets(
        context: Context,
        imageView: ImageView,
        assetPath: String,
        placeholder: Int
    ): Boolean {
        return try {
            Log.d(TAG, "📁 [ASSETS] Iniciando carga desde: $assetPath")
            
            // Listar archivos disponibles para debugging
            try {
                val directory = if (assetPath.contains("/")) {
                    assetPath.substringBeforeLast("/")
                } else {
                    ""
                }
                
                if (directory.isNotEmpty()) {
                    val files = context.assets.list(directory)?.toList() ?: emptyList()
                    Log.d(TAG, "📁 [ASSETS] Archivos en '$directory': ${files.joinToString(", ")}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "⚠️ [ASSETS] No se pudo listar directorio", e)
            }
            
            val inputStream = context.assets.open(assetPath)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            
            if (bitmap != null) {
                Log.d(TAG, "✅ [ASSETS] Bitmap creado exitosamente. Tamaño: ${bitmap.width}x${bitmap.height}")
                imageView.setImageBitmap(bitmap)
                true
            } else {
                Log.w(TAG, "❌ [ASSETS] BitmapFactory devolvió null para: $assetPath")
                imageView.setImageResource(placeholder)
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ [ASSETS] Error cargando imagen '$assetPath': ${e.message}", e)
            imageView.setImageResource(placeholder)
            false
        }
    }

    fun loadImageFromAnySource(
        context: Context,
        imageView: ImageView,
        imageSource: String?,
        placeholder: Int = R.drawable.ic_image_placeholder
    ) {
        try {
            Log.d(TAG, "🖼️ LOADING ANY SOURCE - Source: '$imageSource'")
            
            when {
                // 1. URI local (content:// or file://)
                !imageSource.isNullOrBlank() && (imageSource.startsWith("content://") || imageSource.startsWith("file://")) -> {
                    Log.d(TAG, "📁 MÉTODO LOCAL: Cargando URI local: $imageSource")
                    loadFromLocalUri(context, imageView, imageSource, placeholder)
                }
                
                // 2. URL completa (http/https)
                !imageSource.isNullOrBlank() && (imageSource.startsWith("http://") || imageSource.startsWith("https://")) -> {
                    Log.d(TAG, "📡 MÉTODO URL: Cargando desde URL: $imageSource")
                    loadFromUrl(context, imageView, imageSource, placeholder)
                }
                
                // 3. Ruta relativa de Xano (/)
                !imageSource.isNullOrBlank() && imageSource.startsWith("/") -> {
                    val fullUrl = "https://x8ki-letl-twmt.n7.xano.io$imageSource"
                    Log.d(TAG, "📡 MÉTODO XANO: Cargando URL de Xano: $fullUrl")
                    loadFromUrl(context, imageView, fullUrl, placeholder)
                }
                
                // 4. Solo nombre de archivo - buscar en assets
                !imageSource.isNullOrBlank() -> {
                    Log.d(TAG, "📁 MÉTODO ASSET: Buscando en assets: $imageSource")
                    val assetPath = if (imageSource.startsWith("images/")) imageSource else "images/$imageSource"
                    if (!loadFromAssets(context, imageView, assetPath, placeholder)) {
                        Log.w(TAG, "❌ Asset no encontrado: $assetPath")
                        imageView.setImageResource(placeholder)
                    }
                }
                
                // 5. Fallback - placeholder
                else -> {
                    Log.d(TAG, "❌ FALLBACK: Usando placeholder")
                    imageView.setImageResource(placeholder)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error en loadImageFromAnySource: ${e.message}", e)
            imageView.setImageResource(placeholder)
        }
    }

    /**
     * Cargar imagen desde URI local usando Glide
     */
    private fun loadFromLocalUri(context: Context, imageView: ImageView, uri: String, placeholder: Int) {
        Log.d(TAG, "🌐 Cargando URI local con Glide: $uri")
        
        Glide.with(context)
            .load(uri)
            .placeholder(placeholder)
            .error(placeholder)
            .diskCacheStrategy(DiskCacheStrategy.NONE) // No cachear URIs locales
            .skipMemoryCache(true) // No usar cache de memoria
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>?,
                    isFirstResource: Boolean
                ): Boolean {
                    Log.e(TAG, "❌ Glide falló para URI local: $uri", e)
                    return false
                }

                override fun onResourceReady(
                    resource: Drawable?,
                    model: Any?,
                    target: Target<Drawable>?,
                    dataSource: DataSource?,
                    isFirstResource: Boolean
                ): Boolean {
                    Log.d(TAG, "✅ URI local cargada exitosamente: $uri")
                    return false
                }
            })
            .into(imageView)
    }

    // Función de debug para verificar mapeo
    fun debugProductImageMapping(productName: String): String {
        val assetPath = getAssetImagePath(productName)
        return "Producto: '$productName' -> Imagen: ${assetPath ?: "No encontrada"}"
    }

    // Función para obtener todas las imágenes disponibles
    fun getAvailableImageMappings(): Map<String, String> {
        return PRODUCT_IMAGE_MAP.toMap()
    }
}

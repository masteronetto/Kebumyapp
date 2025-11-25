package com.example.kebumy_app.data.models

import com.google.gson.annotations.SerializedName
import com.google.gson.JsonElement

/**
 * Modelo de datos para Producto basado en Xano
 * Equivalente a la tabla 'product' en Xano y 'productos' en MySQL
 * Incluye manejo inteligente de imágenes
 */
data class Product(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("created_at")
    val createdAt: Long,
    
    @SerializedName("name")
    val name: String,
    
    @SerializedName("short_description")
    val shortDescription: String,
    
    @SerializedName("category")
    val category: String,
    
    @SerializedName("customizable")
    val customizable: String, // "Sí" o "No"
    
    @SerializedName("main_image")
    val mainImageRaw: Any? = null, // Puede ser String, Object de Xano, etc.
    
    @SerializedName("additional_images")
    val additionalImagesRaw: JsonElement? = null, // Array de objetos de imagen de Xano (usar JsonElement para que Gson lo deserialice correctamente)
    
    @SerializedName("stock")
    val stock: Int? = null, // Campo stock directo de Xano
    @SerializedName("stockValue")
    val stockValue: Int? = null,
    
    // Campos adicionales que se obtienen de otras tablas
    @SerializedName("price")
    val price: Int? = null,

    @SerializedName("available_stock")
    val availableStock: Int? = null,

    @SerializedName("minimum_stock")
    val minimumStock: Int? = null
)

{
    init {
        // Log para debugging de additional_images
        android.util.Log.d("Product", "🏗️ Product INIT para: $name")
        android.util.Log.d("Product", "   additionalImagesRaw en init: $additionalImagesRaw")
        android.util.Log.d("Product", "   additionalImagesRaw is null: ${additionalImagesRaw == null}")
        if (additionalImagesRaw != null) {
            android.util.Log.d("Product", "   additionalImagesRaw type: ${additionalImagesRaw::class.java}")
            android.util.Log.d("Product", "   additionalImagesRaw isJsonArray: ${additionalImagesRaw.isJsonArray}")
        }
    }

    // Siempre usar el valor correcto de stock, sin importar el nombre del campo
    val stockUnified: Int
        get() = this.stock ?: this.stockValue ?: this.availableStock ?: 0

    // Convertir main_image a URL de imagen de forma flexible
    val mainImage: String? 
        get() = when {
            mainImageRaw == null -> null
            
            // Si es un string directo (URL completa)
            mainImageRaw is String -> {
                if (mainImageRaw.isBlank()) null else mainImageRaw
            }
            
            // Si es objeto de Xano con estructura compleja
            mainImageRaw is Map<*, *> -> {
                val imageMap = mainImageRaw as? Map<String, Any>
                
                // Prioridad 1: usar 'url' si existe (URL completa de Xano)
                val url = imageMap?.get("url") as? String
                if (!url.isNullOrBlank()) {
                    url
                } else {
                    // Prioridad 2: usar 'path' si existe
                    val path = imageMap?.get("path") as? String
                    if (!path.isNullOrBlank()) {
                        // Si path no es URL completa, construir URL de Xano
                        if (path.startsWith("http")) path 
                        else "https://x8ki-letl-twmt.n7.xano.io$path"
                    } else {
                        // Prioridad 3: usar 'name' si existe (para archivos locales)
                        val name = imageMap?.get("name") as? String
                        if (!name.isNullOrBlank()) name else null
                    }
                }
            }
            
            // Cualquier otro tipo, intentar convertir a string
            else -> {
                val stringValue = mainImageRaw.toString()
                if (stringValue.isNotBlank() && stringValue != "null") stringValue else null
            }
        }
    
    /**
     * Mapear nombre de producto a imagen de asset correspondiente
     */
    private fun getAssetImageByProductName(productName: String): String {
        val lowerName = productName.lowercase()
        return when {
            // Mapeo específico basado en nombres exactos
            lowerName.contains("polera") && lowerName.contains("diseños") -> "images/Polera.png"
            lowerName.contains("poleron") && !lowerName.contains("kebumy") -> "images/Poleron.png"
            lowerName.contains("libreta") -> "images/Agenda.png"
            lowerName.contains("sticker") && lowerName.contains("personalizado") -> "images/sticker.png"
            lowerName.contains("fotografia") && lowerName.contains("polaroid") -> "images/Polaroid.png"
            lowerName.contains("calendario") -> "images/miniCalendario.png"
            lowerName.contains("polera") && lowerName.contains("empresa") -> "images/PolerasMarca.png"
            lowerName.contains("tarjeta") && lowerName.contains("presentacion") -> "images/tarjetaPresentacionAgradecimiento.png"
            lowerName.contains("etiqueta") && lowerName.contains("ropa") -> "images/etiquetaCuero.png"
            lowerName.contains("sticker") && lowerName.contains("marca") -> "images/sticker.png"
            lowerName.contains("kit") && lowerName.contains("cumpleanos") -> "images/KitCumpleaños.png"
            
            // Mapeo por nombres específicos de la BD actual
            lowerName.contains("test product") -> "images/Polera.png"
            lowerName.contains("polera simple") -> "images/Polera2.png.jpg"
            lowerName.contains("polera kebumy") -> "images/Polera3.webp"
            lowerName.contains("pack stickers") -> "images/stickers2.jpg"
            lowerName.contains("polera premium") -> "images/Polera.png"
            lowerName.contains("poleron kebumy") -> "images/Poleron2.jpg"
            lowerName.contains("polaroid personalizable") -> "images/polaroid2.avif"
            lowerName.contains("mini calendario") -> "images/miniCalendario.png"
            lowerName.contains("etiqueta cuero") -> "images/etiquetaCuero.png"
            
            // Fallbacks por categoría
            lowerName.contains("polera") -> "images/Polera.png"
            lowerName.contains("poleron") -> "images/Poleron.png"
            lowerName.contains("sticker") -> "images/sticker.png"
            lowerName.contains("polaroid") -> "images/Polaroid.png"
            lowerName.contains("calendario") -> "images/miniCalendario.png"
            lowerName.contains("etiqueta") -> "images/etiquetaCuero.png"
            
            else -> "images/Polera.png" // Imagen por defecto
        }
    }
    
    /**
     * Obtener lista de todas las imágenes (principal + adicionales)
     */
    val allImages: List<String>
        get() {
            val imageList = mutableListOf<String>()
            
            // Agregar imagen principal
            mainImage?.let { imageList.add(it) }
            
            // Agregar imágenes adicionales
            additionalImages.forEach { imageList.add(it) }
            
            // Si no hay imágenes, usar imagen por defecto basada en el nombre del producto
            if (imageList.isEmpty()) {
                imageList.add(getAssetImageByProductName(name))
            }
            
            return imageList
        }
    
    /**
     * Verificar si el producto tiene imágenes adicionales reales de la base de datos
     */
    val hasRealAdditionalImages: Boolean
        get() = additionalImagesRaw != null && additionalImagesRaw.isJsonArray && additionalImagesRaw.asJsonArray.size() > 0
    
    /**
     * Obtener el número total de imágenes (principal + adicionales)
     */
    val imageCount: Int
        get() = allImages.size
    
    /**
     * Información de debug sobre las imágenes del producto
     */
    fun getImageDebugInfo(): String {
        return buildString {
            appendLine("=== DEBUG INFO PARA: $name ===")
            appendLine("Imagen principal: ${mainImage ?: "None"}")
            appendLine("Tiene imágenes adicionales en BD: $hasRealAdditionalImages")
            appendLine("Imágenes adicionales raw: $additionalImagesRaw")
            appendLine("Imágenes adicionales procesadas: $additionalImages")
            appendLine("Total de imágenes: $imageCount")
            appendLine("Todas las imágenes: $allImages")
        }
    }
    
    /**
     * Obtener imágenes adicionales de forma flexible
     * Prioriza las imágenes reales de la BD sobre las generadas automáticamente
     */
    val additionalImages: List<String>
        get() {
            android.util.Log.d("Product", "🔍 additionalImages getter para: $name")
            android.util.Log.d("Product", "   additionalImagesRaw: $additionalImagesRaw")
            
            return when {
                // Prioridad 1: Imágenes reales de la base de datos
                additionalImagesRaw != null && additionalImagesRaw.isJsonArray -> {
                    val jsonArray = additionalImagesRaw.asJsonArray
                    android.util.Log.d("Product", "   📋 Procesando ${jsonArray.size()} imágenes raw...")
                    
                    val processed = jsonArray.mapNotNull { element ->
                        if (!element.isJsonObject) return@mapNotNull null
                        
                        val imageObj = element.asJsonObject
                        val url = imageObj.get("url")?.asString
                        val path = imageObj.get("path")?.asString
                        val name = imageObj.get("name")?.asString
                        
                        android.util.Log.d("Product", "      📦 Object - url: $url, path: $path, name: $name")
                        
                        when {
                            !url.isNullOrBlank() -> {
                                android.util.Log.d("Product", "      ✅ Using URL: $url")
                                url
                            }
                            !path.isNullOrBlank() -> {
                                val fullPath = if (path.startsWith("http")) path 
                                else "https://x8ki-letl-twmt.n7.xano.io$path"
                                android.util.Log.d("Product", "      ✅ Using path: $fullPath")
                                fullPath
                            }
                            !name.isNullOrBlank() -> {
                                val fullUrl = "https://x8ki-letl-twmt.n7.xano.io/uploads/$name"
                                android.util.Log.d("Product", "      ✅ Using name: $fullUrl")
                                fullUrl
                            }
                            else -> {
                                android.util.Log.d("Product", "      ❌ No valid URL/path/name")
                                null
                            }
                        }
                    }
                    android.util.Log.d("Product", "   ✅ Processed ${processed.size} images: $processed")
                    processed
                }
                
                // Fallback: Imágenes de ejemplo para productos sin imágenes adicionales
                else -> {
                    android.util.Log.d("Product", "   🎨 Generating sample images...")
                    generateSampleAdditionalImages()
                }
            }
        }
    
    /**
     * Generar imágenes adicionales de ejemplo basadas en el tipo de producto
     * Solo para productos específicos donde tenemos múltiples imágenes de ejemplo
     */
    private fun generateSampleAdditionalImages(): List<String> {
        val lowerName = name.lowercase()
        return when {
            // Solo generar imágenes adicionales para productos específicos
            lowerName.contains("polera") && (lowerName.contains("kebumy") || lowerName.contains("premium")) -> listOf(
                "images/Polera2.png.jpg",
                "images/Polera3.webp"
            )
            lowerName.contains("poleron") && lowerName.contains("kebumy") -> listOf(
                "images/Poleron2.jpg"
            )
            lowerName.contains("pack") && lowerName.contains("sticker") -> listOf(
                "images/stickers2.jpg"
            )
            lowerName.contains("polaroid") && lowerName.contains("personalizable") -> listOf(
                "images/polaroid2.avif"
            )
            // Para el resto de productos, no generar imágenes adicionales automáticamente
            // Esto incentiva el uso de la nueva columna de BD
            else -> emptyList()
        }
    }
    
    // Getter para imagen que usa el sistema inteligente de detección
    val image: String? get() = mainImage
    
    val description: String get() = shortDescription  

}

/**
 * Modelo para crear/actualizar producto
 */
data class ProductRequest(
    @SerializedName("product_id")
    val productId: Int? = null, // Renombrado de 'id' a 'productId' para claridad
    
    @SerializedName("name")
    val name: String,
    
    @SerializedName("short_description")
    val shortDescription: String,
    
    @SerializedName("category")
    val category: String,
    
    @SerializedName("customizable")
    val customizable: String,
    
    @SerializedName("stock")
    val stock: Int? = null,
    
    @SerializedName("main_image")
    val mainImage: Any? = null, // Puede ser String (URL) o Map (objeto Xano con path, name, etc.)
    
    @SerializedName("additional_images")
    val additionalImages: List<Any?>? = null // Puede ser List<String> (URLs) o List<Map> (objetos Xano)
)

/**
 * Modelo para Precio basado en Xano
 */
data class Price(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("created_at")
    val createdAt: Long,
    
    @SerializedName("price")
    val price: Int,
    
    @SerializedName("product_id")
    val productId: Int
)
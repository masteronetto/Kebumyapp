package com.example.kebumy_app.data.local

import com.example.kebumy_app.data.models.Product

/**
 * Datos de productos locales como fallback cuando falle la conexión
 */
object LocalProductData {
    
    fun getStaticProducts(): List<Product> = listOf(
        Product(
            id = 1,
            createdAt = System.currentTimeMillis(),
            name = "Polera Simple",
            shortDescription = "Polera básica de alta calidad",
            category = "Ropa",
            customizable = "No",
            mainImageRaw = "images/Polera.png",
            price = 15990,
            availableStock = 10,
            minimumStock = 2
        ),
        Product(
            id = 2,
            createdAt = System.currentTimeMillis(),
            name = "Poleron Kebumy",
            shortDescription = "Poleron cómodo para el invierno",
            category = "Ropa",
            customizable = "Sí",
            mainImageRaw = "images/Poleron.png",
            price = 25990,
            availableStock = 5,
            minimumStock = 1
        ),
        Product(
            id = 3,
            createdAt = System.currentTimeMillis(),
            name = "Pack Stickers",
            shortDescription = "Set de stickers adhesivos Kebumy",
            category = "Accesorios",
            customizable = "No",
            mainImageRaw = "images/sticker.png",
            price = 5990,
            availableStock = 20,
            minimumStock = 5
        ),
        Product(
            id = 4,
            createdAt = System.currentTimeMillis(),
            name = "Kit Cumpleaños",
            shortDescription = "Kit completo para celebrar cumpleaños",
            category = "Fiestas",
            customizable = "No",
            mainImageRaw = "images/KitCumpleaños.png",
            price = 12990,
            availableStock = 8,
            minimumStock = 2
        ),
        Product(
            id = 5,
            createdAt = System.currentTimeMillis(),
            name = "Polaroid Personalizable",
            shortDescription = "Marco polaroid para fotos especiales",
            category = "Fotografía",
            customizable = "Sí",
            mainImageRaw = "images/Polaroid.png",
            price = 8990,
            availableStock = 15,
            minimumStock = 3
        ),
        Product(
            id = 6,
            createdAt = System.currentTimeMillis(),
            name = "Mini Calendario",
            shortDescription = "Calendario de escritorio personalizable",
            category = "Oficina",
            customizable = "Sí",
            mainImageRaw = "images/miniCalendario.png",
            price = 7990,
            availableStock = 12,
            minimumStock = 2
        ),
        Product(
            id = 7,
            createdAt = System.currentTimeMillis(),
            name = "Etiqueta Cuero",
            shortDescription = "Etiqueta de cuero premium",
            category = "Accesorios",
            customizable = "Sí",
            mainImageRaw = "images/etiquetaCuero.png",
            price = 3990,
            availableStock = 25,
            minimumStock = 5
        )
    )
    
    fun getStaticProductById(id: Int): Product? {
        return getStaticProducts().find { it.id == id }
    }
}
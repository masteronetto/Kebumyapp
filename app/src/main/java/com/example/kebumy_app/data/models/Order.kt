package com.example.kebumy_app.data.models

import com.google.gson.annotations.SerializedName

/**
 * Modelo de datos para Orden basado en Xano
 * Equivalente a la tabla 'order' en Xano y 'ordenes' en MySQL
 */
data class Order(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("created_at")
    val createdAt: Long,
    
    @SerializedName("order_date")
    val orderDate: String, // Formato de fecha
    
    @SerializedName("status")
    val status: String, // "pending", "confirmed", "processing", "shipped", "delivered", "cancelled"
    
    @SerializedName("shipping_total")
    val shippingTotal: Int,
    
    @SerializedName("purchase_total")
    val purchaseTotal: Int,
    
    @SerializedName("user_id")
    val userId: Int,
    
    // Campos adicionales para el sistema de pagos
    @SerializedName("payment_method")
    val paymentMethod: String? = null, // "paypal", "webpay", "credit_card", etc.
    
    @SerializedName("payment_status")
    val paymentStatus: String? = null, // "pending", "paid", "failed", "refunded"
    
    @SerializedName("payment_transaction_id")
    val paymentTransactionId: String? = null,
    
    @SerializedName("delivery_address")
    val deliveryAddress: String? = null,
    
    @SerializedName("delivery_phone")
    val deliveryPhone: String? = null,
    
    @SerializedName("notes")
    val notes: String? = null,
    
    // Campos adicionales para la respuesta completa
    @SerializedName("user_name")
    val userName: String? = null,
    
    @SerializedName("user_email")
    val userEmail: String? = null,
    
    @SerializedName("total_final")
    val totalFinal: Int? = null,
    
    @SerializedName("order_details")
    val orderDetails: List<OrderDetail>? = null
)

/**
 * Modelo para crear orden con información de pago
 */
data class CreateOrderRequest(
    @SerializedName("user_id")
    val userId: Int,
    
    @SerializedName("order_date")
    val orderDate: String,
    
    @SerializedName("status")
    val status: String = "pending",
    
    @SerializedName("shipping_total")
    val shippingTotal: Int,
    
    @SerializedName("purchase_total")
    val purchaseTotal: Int,
    
    // Campos de pago
    @SerializedName("payment_method")
    val paymentMethod: String,
    
    @SerializedName("payment_status")
    val paymentStatus: String = "pending",
    
    @SerializedName("delivery_address")
    val deliveryAddress: String,
    
    @SerializedName("delivery_phone")
    val deliveryPhone: String,
    
    @SerializedName("notes")
    val notes: String? = null
)

/**
 * Modelo de datos para Detalle de Orden basado en Xano
 * Equivalente a la tabla 'order_detail' en Xano y 'detalle_orden' en MySQL
 */
data class OrderDetail(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("created_at")
    val createdAt: Long,
    
    @SerializedName("selected_option")
    val selectedOption: String,
    
    @SerializedName("quantity")
    val quantity: Int,
    
    @SerializedName("unit_price")
    val unitPrice: Int,
    
    @SerializedName("order_id")
    val orderId: Int,
    
    @SerializedName("product_id")
    val productId: Int,
    
    // Campos adicionales para la respuesta completa
    @SerializedName("product_name")
    val productName: String? = null,
    
    @SerializedName("product_image")
    val productImage: String? = null
)

/**
 * Modelo para crear detalle de orden
 */
data class CreateOrderDetailRequest(
    @SerializedName("product_id")
    val productId: Int,
    
    @SerializedName("selected_option")
    val selectedOption: String,
    
    @SerializedName("quantity")
    val quantity: Int,
    
    @SerializedName("unit_price")
    val unitPrice: Int
)

/**
 * Estados de orden disponibles
 */
enum class OrderStatus(val value: String) {
    PENDIENTE("pending"),
    EN_PROCESO("processing"), 
    ENTREGADO("delivered"),
    RECHAZADO("rejected");
    
    companion object {
        fun fromString(value: String): OrderStatus {
            return values().find { it.value.equals(value, ignoreCase = true) } ?: PENDIENTE
        }
    }
}
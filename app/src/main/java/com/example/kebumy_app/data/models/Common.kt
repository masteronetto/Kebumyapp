package com.example.kebumy_app.data.models

import com.google.gson.annotations.SerializedName

/**
 * Respuesta genérica de la API
 */
data class ApiResponse<T>(
    @SerializedName("success")
    val success: Boolean,
    
    @SerializedName("message")
    val message: String? = null,
    
    @SerializedName("data")
    val data: T? = null,
    
    @SerializedName("error")
    val error: String? = null
)

/**
 * Respuesta para listas
 */
data class ListResponse<T>(
    @SerializedName("items")
    val items: List<T>,
    
    @SerializedName("total")
    val total: Int? = null,
    
    @SerializedName("page")
    val page: Int? = null,
    
    @SerializedName("page_size")
    val pageSize: Int? = null
)

/**
 * Modelo para estadísticas del dashboard admin
 */
data class DashboardStats(
    @SerializedName("total_users")
    val totalUsers: Int,
    
    @SerializedName("total_products")
    val totalProducts: Int,
    
    @SerializedName("total_orders")
    val totalOrders: Int,
    
    @SerializedName("pending_orders")
    val pendingOrders: Int,
    
    @SerializedName("total_revenue")
    val totalRevenue: Int,
    
    @SerializedName("recent_orders")
    val recentOrders: List<Order>? = null
)

/**
 * Categorías de productos disponibles
 */
enum class ProductCategory(val value: String, val displayName: String) {
    PARA_TI("Para ti", "Para ti"),
    PARA_MARCAS("Para marcas", "Para marcas");
    
    companion object {
        fun fromString(value: String): ProductCategory {
            return values().find { it.value == value } ?: PARA_TI
        }
        
        fun getAll(): List<ProductCategory> = values().toList()
    }
}

/**
 * Modelo para eventos de usuario
 */
data class UserEvent(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("user_id")
    val userId: Int,
    
    @SerializedName("event_type")
    val eventType: String,
    
    @SerializedName("description")
    val description: String? = null,
    
    @SerializedName("created_at")
    val createdAt: String,
    
    @SerializedName("data")
    val data: Map<String, Any>? = null
)

/**
 * Modelo para eventos de cuenta (admin)
 */
data class AccountEvent(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("user_id")
    val userId: Int,
    
    @SerializedName("user_name")
    val userName: String? = null,
    
    @SerializedName("event_type")
    val eventType: String,
    
    @SerializedName("description")
    val description: String? = null,
    
    @SerializedName("ip_address")
    val ipAddress: String? = null,
    
    @SerializedName("created_at")
    val createdAt: String,
    
    @SerializedName("data")
    val data: Map<String, Any>? = null
)
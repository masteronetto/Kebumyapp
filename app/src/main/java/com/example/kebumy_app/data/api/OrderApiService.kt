package com.example.kebumy_app.data.api

import com.example.kebumy_app.data.models.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Interface para APIs de órdenes y usuarios
 * Continuación del E-commerce API Service
 */
interface OrderApiService {
    
    // ========== ÓRDENES ==========
    
    /**
     * Obtener órdenes recientes (Admin)
     */
    @GET("order")
    suspend fun getRecentOrders(
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 10
    ): Response<List<Order>>
    
    /**
     * Obtener órdenes de un usuario
     */
    @GET("order")
    suspend fun getUserOrders(
        @Header("Authorization") token: String,
        @Query("user_id") userId: Int
    ): Response<List<Order>>
    
    /**
     * Crear orden
     */
    @POST("order")
    suspend fun createOrder(
        @Header("Authorization") token: String,
        @Body order: CreateOrderRequest
    ): Response<Order>
    
    /**
     * Actualizar estado de orden (Admin)
     */
    @PATCH("order/{id}")
    suspend fun updateOrderStatus(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int,
        @Body status: Map<String, String>
    ): Response<Order>
    
    /**
     * Obtener detalles de orden
     */
    @GET("order/{id}")
    suspend fun getOrderDetails(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int
    ): Response<Order>
    
    /**
     * Obtener todas las órdenes (Admin)
     */
    @GET("order")
    suspend fun getAllOrders(
        @Header("Authorization") token: String,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<List<Order>>
}
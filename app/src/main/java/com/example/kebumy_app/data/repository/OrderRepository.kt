package com.example.kebumy_app.data.repository

import android.content.Context
import android.util.Log
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Repository para gestionar las órdenes desde Xano
 */
class OrderRepository(
    private val context: Context,
    private val preferencesManager: PreferencesManager
) {
    
    private val orderService = ApiClient.orderService
    private val ecommerceService = ApiClient.ecommerceService
    
    // Cache para órdenes y productos
    private val ordersCache = ConcurrentHashMap<Int, List<Order>>()
    private val productCache = ConcurrentHashMap<Int, Product>()
    private var lastCacheTime: Long = 0
    private val cacheValidityTime = 30_000L // 30 segundos
    
    // Control de rate limiting
    private var lastApiCallTime: Long = 0
    private val minDelayBetweenCalls = 200L // 200ms entre llamadas
    
    companion object {
        private const val TAG = "OrderRepository"
    }
    
    /**
     * Controlar la velocidad de las llamadas API
     */
    private suspend fun throttleApiCall() {
        val currentTime = System.currentTimeMillis()
        val timeSinceLastCall = currentTime - lastApiCallTime
        
        if (timeSinceLastCall < minDelayBetweenCalls) {
            val delayNeeded = minDelayBetweenCalls - timeSinceLastCall
            Log.d(TAG, "⏳ Esperando ${delayNeeded}ms para evitar rate limiting")
            delay(delayNeeded)
        }
        
        lastApiCallTime = System.currentTimeMillis()
    }
    
    /**
     * Verificar si el cache es válido
     */
    private fun isCacheValid(): Boolean {
        return System.currentTimeMillis() - lastCacheTime < cacheValidityTime
    }
    
    /**
     * Obtener las órdenes del usuario actual con caché y throttling
     */
    suspend fun getUserOrders(): Result<List<Order>> {
        val startTime = System.currentTimeMillis()
        return try {
            val token = preferencesManager.getAuthToken()
            val currentUser = preferencesManager.getLoggedInUser()
            if (token.isNullOrEmpty() || currentUser == null) {
                return Result.failure(Exception("Usuario no autenticado"))
            }
            val cachedOrders = ordersCache[currentUser.id]
            if (cachedOrders != null && isCacheValid()) {
                Log.d(TAG, "📦 Devolviendo órdenes desde caché: ${cachedOrders.size} órdenes")
                Log.d(TAG, "⏱️ Tiempo total getUserOrders (cache): ${System.currentTimeMillis() - startTime} ms")
                return Result.success(cachedOrders)
            }
            Log.d(TAG, "Obteniendo órdenes para usuario: ${currentUser.id}")
            throttleApiCall()
            val response = orderService.getUserOrders(
                token = "Bearer $token",
                userId = currentUser.id
            )
            if (response.isSuccessful) {
                val orders: List<Order> = response.body() ?: emptyList()
                // Obtener detalles de cada orden en paralelo
                val ordersWithDetails = kotlinx.coroutines.coroutineScope {
                    orders.map { order ->
                        async {
                            throttleApiCall()
                            val detailsResponse = ecommerceService.getOrderDetails("Bearer $token", order.id)
                            val details = if (detailsResponse.isSuccessful) {
                                detailsResponse.body() ?: emptyList()
                            } else emptyList()
                            order.copy(orderDetails = details)
                        }
                    }.map { it.await() }
                }
                ordersCache[currentUser.id] = ordersWithDetails
                lastCacheTime = System.currentTimeMillis()
                Log.d(TAG, "✅ Órdenes guardadas en caché para usuario ${currentUser.id}")
                Log.d(TAG, "⏱️ Tiempo total getUserOrders (API): ${System.currentTimeMillis() - startTime} ms")
                Result.success(ordersWithDetails)
            } else {
                if (response.code() == 429) {
                    Log.w(TAG, "⚠️ Rate limit alcanzado. Devolviendo datos en caché si están disponibles.")
                    val cachedOrders = ordersCache[currentUser.id]
                    if (cachedOrders != null) {
                        Log.d(TAG, "📦 Devolviendo órdenes en caché debido a rate limiting")
                        Log.d(TAG, "⏱️ Tiempo total getUserOrders (rate limit cache): ${System.currentTimeMillis() - startTime} ms")
                        return Result.success(cachedOrders)
                    }
                }
                val errorMessage = "Error al obtener órdenes: ${response.message()}"
                Log.e(TAG, errorMessage)
                Result.failure(Exception(errorMessage))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Excepción al obtener órdenes", e)
            val currentUser = preferencesManager.getLoggedInUser()
            if (currentUser != null) {
                val cachedOrders = ordersCache[currentUser.id]
                if (cachedOrders != null) {
                    Log.d(TAG, "📦 Devolviendo órdenes en caché debido a excepción")
                    Log.d(TAG, "⏱️ Tiempo total getUserOrders (exception cache): ${System.currentTimeMillis() - startTime} ms")
                    return Result.success(cachedOrders)
                }
            }
            Result.failure(e)
        }
    }
    
    /**
     * Limpiar caché de órdenes
     */
    fun clearOrdersCache() {
        ordersCache.clear()
        productCache.clear()
        lastCacheTime = 0
        Log.d(TAG, "🗑️ Caché de órdenes limpiado")
    }
    
    /**
     * Limpiar caché de un usuario específico
     */
    fun clearUserOrdersCache(userId: Int) {
        ordersCache.remove(userId)
        Log.d(TAG, "🗑️ Caché de órdenes limpiado para usuario $userId")
    }
    
    /**
     * Obtener todas las órdenes (para admin) con throttling
     */
    suspend fun getAllOrders(): Result<List<Order>> {
        return try {
            val token = preferencesManager.getAuthToken()
            
            if (token.isNullOrEmpty()) {
                return Result.failure(Exception("Token no disponible"))
            }
            
            Log.d(TAG, "Obteniendo todas las órdenes (admin)")
            
            // Aplicar throttling
            throttleApiCall()
            
            val response = orderService.getAllOrders("Bearer $token")
            
            if (response.isSuccessful) {
                val orders: List<Order> = response.body() ?: emptyList()
                Log.d(TAG, "Todas las órdenes obtenidas: ${orders.size} órdenes")
                Result.success(orders)
            } else {
                if (response.code() == 429) {
                    Log.w(TAG, "⚠️ Rate limit alcanzado al obtener todas las órdenes")
                }
                val errorMessage = "Error al obtener todas las órdenes: ${response.message()}"
                Log.e(TAG, errorMessage)
                Result.failure(Exception(errorMessage))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Excepción al obtener todas las órdenes", e)
            Result.failure(e)
        }
    }

    /**
     * Obtener una orden por su ID con throttling
     */
    suspend fun getOrderById(orderId: Int): Result<Order> {
        return try {
            val token = preferencesManager.getAuthToken()
            
            if (token.isNullOrEmpty()) {
                return Result.failure(Exception("Token no disponible"))
            }
            
            Log.d(TAG, "Obteniendo orden por ID: $orderId")
            
            // Aplicar throttling
            throttleApiCall()
            
            val response = orderService.getOrderDetails("Bearer $token", orderId)
            
            if (response.isSuccessful) {
                val order: Order? = response.body()
                if (order != null) {
                    Log.d(TAG, "Orden obtenida por ID: ${order.id}")
                    Result.success(order)
                } else {
                    Result.failure(Exception("Orden no encontrada"))
                }
            } else {
                if (response.code() == 429) {
                    Log.w(TAG, "⚠️ Rate limit alcanzado al obtener orden $orderId")
                }
                val errorMessage = "Error al obtener orden: ${response.message()}"
                Log.e(TAG, errorMessage)
                Result.failure(Exception(errorMessage))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Excepción al obtener orden", e)
            Result.failure(e)
        }
    }

    /**
     * Crear nueva orden con items del carrito
     */
    suspend fun createOrder(
        orderRequest: CreateOrderRequest,
        cartItems: List<CartItem>
    ): ApiResult<Order> = withContext(Dispatchers.IO) {
        val token = preferencesManager.getAuthToken()

        // Log para depuración
        Log.d(TAG, "🚚 Enviando orden - Dirección: '${orderRequest.deliveryAddress}', Teléfono: '${orderRequest.deliveryPhone}'")

        if (!token.isNullOrEmpty()) {
            try {
                // Aplicar throttling
                throttleApiCall()

                // Paso 1: Crear la orden principal
                val orderResult = safeApiCall {
                    orderService.createOrder("Bearer $token", orderRequest)
                }

                when (orderResult) {
                    is ApiResult.Success -> {
                        val createdOrder = orderResult.data

                        // Paso 2: Crear los detalles de la orden (order_detail)
                        createOrderDetails(createdOrder.id, cartItems, token)

                        // Paso 3: Limpiar caché para forzar actualización
                        val currentUser = preferencesManager.getLoggedInUser()
                        currentUser?.let {
                            clearUserOrdersCache(it.id)
                            Log.d(TAG, "🗑️ Caché limpiado después de crear orden ${createdOrder.id}")
                        }

                        ApiResult.Success(createdOrder)
                    }
                    is ApiResult.Error -> {
                        Log.e(TAG, "Error al crear orden: ${orderResult.message}")
                        orderResult
                    }
                    else -> {
                        ApiResult.Error("Error desconocido al crear orden")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción al crear orden", e)
                ApiResult.Error("Error al crear orden: ${e.message}")
            }
        } else {
            ApiResult.Error("Token de autenticación no encontrado")
        }
    }
    
    /**
     * Crear detalles de la orden (items individuales) con throttling
     */
    private suspend fun createOrderDetails(
        orderId: Int,
        cartItems: List<CartItem>,
        token: String
    ) {
        cartItems.forEach { item ->
            try {
                // Aplicar throttling antes de cada detalle
                throttleApiCall()
                
                val orderDetail = CreateOrderDetailRequest(
                    productId = item.productId,
                    selectedOption = "default", // Por ahora sin opciones de personalización
                    quantity = item.quantity,
                    unitPrice = item.productPrice
                )
                
                val detailResult = safeApiCall {
                    ecommerceService.createOrderDetail("Bearer $token", orderDetail)
                }
                
                when (detailResult) {
                    is ApiResult.Error -> {
                        Log.w(TAG, "Error al crear detalle de orden para producto ${item.productId}: ${detailResult.message}")
                    }
                    else -> {
                        Log.d(TAG, "Detalle de orden creado para producto ${item.productId}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción al crear detalle de orden para producto ${item.productId}", e)
            }
        }
    }
    
    /**
     * Actualizar el estado de una orden (para admin)
     */
    suspend fun updateOrderStatus(orderId: Int, newStatus: String): Result<Boolean> {
        return try {
            val token = preferencesManager.getAuthToken()
            
            if (token.isNullOrEmpty()) {
                return Result.failure(Exception("Token no disponible"))
            }
            
            Log.d(TAG, "Actualizando estado de orden $orderId a: $newStatus")
            
            val statusMap = mapOf("status" to newStatus)
            val response = orderService.updateOrderStatus("Bearer $token", orderId, statusMap)
            
            if (response.isSuccessful) {
                Log.d(TAG, "Estado de orden actualizado exitosamente")
                Result.success(true)
            } else {
                val errorMessage = "Error al actualizar estado: ${response.message()}"
                Log.e(TAG, errorMessage)
                Result.failure(Exception(errorMessage))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Excepción al actualizar estado de orden", e)
            Result.failure(e)
        }
    }
}
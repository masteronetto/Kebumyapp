package com.example.kebumy_app.data.api

import com.example.kebumy_app.data.models.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Interface para APIs de autenticación de Xano
 * Grupo: Authentication API Group #311000
 */
interface AuthApiService {
    
    /**
     * Login de usuario
     */
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>
    
    /**
     * Registro de usuario
     */
    @POST("auth/signup")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>
    
    /**
     * Logout (si es necesario)
     */
    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") token: String): Response<ApiResponse<Unit>>
    
    /**
     * Validar token
     */
    @GET("auth/me")
    suspend fun validateToken(@Header("Authorization") token: String): Response<User>
}

/**
 * Interface para APIs de E-commerce de Xano
 * Grupo: Kebumy E-commerce API Group #311003 (30 endpoints)
 */
interface EcommerceApiService {
        /**
         * Actualizar precio de producto
         */
        @PUT("price/{id}")
        suspend fun updatePrice(
            @Header("Authorization") token: String,
            @Path("id") priceId: Int,
            @Body price: Price
        ): Response<Price>
    
    // ========== PRODUCTOS ==========
    
    /**
     * Obtener todos los productos
     * Xano puede devolver directamente una lista o una estructura envolvente
     */
    @GET("product")
    suspend fun getProducts(
        @Query("category") category: String? = null,
        @Query("search") search: String? = null
    ): Response<List<Product>>
    
    /**
     * Obtener producto por ID
     */
    @GET("product/{id}")
    suspend fun getProduct(@Path("id") id: Int): Response<Product>
    
    /**
     * Crear producto (Admin)
     */
    @POST("product")
    suspend fun createProduct(
        @Header("Authorization") token: String,
        @Body product: ProductRequest
    ): Response<Product>
    
    /**
     * Crear producto con imagen (Admin)
     */
    @Multipart
    @POST("product")
    suspend fun createProductWithImage(
        @Header("Authorization") token: String,
        @Part main_image: MultipartBody.Part,
        @Part("name") name: RequestBody,
        @Part("short_description") short_description: RequestBody,
        @Part("category") category: RequestBody,
        @Part("stock") stock: RequestBody,
        @Part("customizable") customizable: RequestBody
    ): Response<Product>
    
    /**
     * Actualizar producto (Admin) - Usando PUT
     */
    @PUT("product/update")
    suspend fun updateProduct(
        @Header("Authorization") token: String,
        @Body product: ProductRequest
    ): Response<Product>

    /**
     * Actualizar producto con imagen (Admin) - Usando PUT con multipart
     * Solo para cuando se está subiendo una NUEVA imagen o imágenes adicionales
     */
    @Multipart
    @PUT("product/update")
    suspend fun updateProductWithImage(
        @Header("Authorization") token: String,
        @Part("product_id") productId: RequestBody,
        @Part main_image: MultipartBody.Part?,
        @Part additional_images: List<MultipartBody.Part>?,
        @Part("name") name: RequestBody?,
        @Part("short_description") short_description: RequestBody?,
        @Part("category") category: RequestBody?,
        @Part("stock") stock: RequestBody?,
        @Part("customizable") customizable: RequestBody?
    ): Response<Product>

    /**
     * Subir imagen individual y obtener objeto con URL
     * Retorna objeto Xano con: {access, path, name, type, size, mime, meta, url}
     */
    @Multipart
    @POST("upload/image")
    suspend fun uploadImage(
        @Header("Authorization") token: String,
        @Part image: MultipartBody.Part
    ): Response<Map<String, Any>>

    /**
     * Actualizar campo específico de producto (para additional_images)
     */
    @PUT("product/update")
    suspend fun updateProductField(
        @Header("Authorization") token: String,
        @Body fields: Map<String, @JvmSuppressWildcards Any>
    ): Response<Product>

    /**
     * Eliminar producto (Admin)
     */
    @DELETE("product/{id}")
    suspend fun deleteProduct(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<ApiResponse<Unit>>
    
    // ========== PRECIOS ==========
    
    /**
     * Obtener todos los precios
     */
    @GET("price")
    suspend fun getPrices(): Response<List<Price>>
    
    /**
     * Obtener precio por ID
     */
    @GET("price/{id}")
    suspend fun getPriceById(@Path("id") priceId: Int): Response<Price>
    
    /**
     * Crear precio para producto
     */
    @POST("price")
    suspend fun createPrice(
        @Header("Authorization") token: String,
        @Body price: Price
    ): Response<Price>
    
    // ========== ÓRDENES ==========
    
    /**
     * Obtener órdenes de un usuario
     */
    @GET("order")
    suspend fun getUserOrders(
        @Header("Authorization") token: String,
        @Query("user_id") userId: Int
    ): Response<ListResponse<Order>>
    
    /**
     * Crear orden
     */
    @POST("order")
    suspend fun createOrder(
        @Header("Authorization") token: String,
        @Body order: CreateOrderRequest
    ): Response<Order>
    
    /**
     * Crear detalle de orden
     */
    @POST("order_detail")
    suspend fun createOrderDetail(
        @Header("Authorization") token: String,
        @Body orderDetail: CreateOrderDetailRequest
    ): Response<OrderDetail>
    
    /**
     * Obtener detalles de una orden específica
     */
    @GET("order_detail")
    suspend fun getOrderDetails(
        @Header("Authorization") token: String,
        @Query("order_id") orderId: Int
    ): Response<List<OrderDetail>>
    
    /**
     * Obtener detalles de orden por ID
     */
    @GET("orders/{id}")
    suspend fun getOrderById(
        @Header("Authorization") token: String,
        @Path("id") orderId: Int
    ): Response<Order>
    
    /**
     * Obtener todas las órdenes (Admin)
     */
    @GET("orders")
    suspend fun getAllOrders(
        @Header("Authorization") token: String,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ListResponse<Order>>
}

/**
 * Interface para APIs de Usuarios de Xano
 * Usando endpoints reales proporcionados
 */
interface UserApiService {
    
    /**
     * Obtener información del usuario actual autenticado
     * Endpoint real: /auth/me
     */
    @GET("auth/me")
    suspend fun getCurrentUser(
        @Header("Authorization") token: String
    ): Response<User>
    
    /**
     * Obtener eventos del usuario actual
     * Endpoint real: /logs/user/my_events
     */
    @GET("logs/user/my_events")
    suspend fun getUserEvents(
        @Header("Authorization") token: String
    ): Response<List<UserEvent>>
    
    /**
     * Obtener eventos de cuenta para admin
     * Endpoint real: /logs/admin/account_events
     */
    @GET("logs/admin/account_events")
    suspend fun getAccountEvents(
        @Header("Authorization") token: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<List<AccountEvent>>
    
    /**
     * Obtener todos los usuarios usando endpoint personalizado de admin
     */
    @GET("admin_users")
    suspend fun getAllUsers(
        @Header("Authorization") token: String
    ): Response<List<User>>

    /**
     * Crear nuevo usuario desde admin
     */
    @POST("admin_add_user")
    suspend fun createUserFromAdmin(
        @Header("Authorization") token: String,
        @Body user: CreateUserRequest
    ): Response<User>

    @GET("user/join_account")  // Endpoint alternativo
    suspend fun getUsers(
        @Header("Authorization") token: String,
        @Query("search") search: String? = null
    ): Response<List<User>>    @GET("user")
    suspend fun getUsersAdmin(
        @Header("Authorization") token: String,
        @Query("admin") admin: Boolean = true
    ): Response<List<User>>
    
    /**
     * Obtener usuario por ID
     */
    @GET("users/{id}")
    suspend fun getUser(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): Response<User>
    
    /**
     * Crear usuario (Admin)
     */
    @POST("users")
    suspend fun createUser(
        @Header("Authorization") token: String,
        @Body user: RegisterRequest
    ): Response<User>
    
    /**
     * Actualizar usuario desde admin
     */
    @PUT("admin_update_user")
    suspend fun updateUser(
        @Header("Authorization") token: String,
        @Body updateRequest: UpdateUserRequest
    ): Response<User>
    
    /**
     * Eliminar usuario desde admin
     */
    @DELETE("admin_delete_user")
    suspend fun deleteUser(
        @Header("Authorization") token: String,
        @Query("user_id") userId: Int
    ): Response<Unit>
    
    /**
     * Bloquear/desbloquear usuario (Admin)
     */
    @PUT("users/{id}/status")
    suspend fun toggleUserStatus(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body status: Map<String, String>
    ): Response<User>
}

/**
 * Interface para APIs de estadísticas
 */
interface StatsApiService {
    
    /**
     * Obtener estadísticas del dashboard (Admin)
     */
    @GET("stats/dashboard")
    suspend fun getDashboardStats(
        @Header("Authorization") token: String
    ): Response<DashboardStats>
    
    /**
     * Obtener total de usuarios
     */
    @GET("stats/users")
    suspend fun getUsersStats(
        @Header("Authorization") token: String
    ): Response<Map<String, Int>>
    
    /**
     * Obtener estadísticas de productos
     */
    @GET("stats/products")
    suspend fun getProductsStats(
        @Header("Authorization") token: String
    ): Response<Map<String, Int>>
}
# 🛠️ Ejemplos de Uso - API Kebumy

> **Guía práctica con ejemplos de implementación de los endpoints**

---

## 🔐 **AUTENTICACIÓN**

### **Registro de Usuario**
```kotlin
// En RegisterActivity.kt
private suspend fun registerUser() {
    val result = authRepository.register(
        name = binding.etName.text.toString(),
        email = binding.etEmail.text.toString(),
        password = binding.etPassword.text.toString()
    )
    
    when (result) {
        is ApiResult.Success -> {
            val authResponse = result.data
            if (authResponse.success && authResponse.user != null) {
                // Guardar sesión
                authRepository.saveUserSession(authResponse.user, authResponse.token)
                // Navegar según rol
                navigateToMain(authResponse.user.role)
            }
        }
        is ApiResult.Error -> {
            showError(result.message)
        }
    }
}
```

### **Login de Usuario**
```kotlin
// En LoginActivity.kt
private suspend fun loginUser() {
    val result = authRepository.login(
        email = binding.etEmail.text.toString(),
        password = binding.etPassword.text.toString()
    )
    
    when (result) {
        is ApiResult.Success -> {
            val authResponse = result.data
            // Guardar token en SharedPreferences
            preferencesManager.saveAuthToken(authResponse.token)
            preferencesManager.saveUser(authResponse.user)
            
            // Redirigir según rol
            when (authResponse.user?.role) {
                "admin" -> startActivity(Intent(this, AdminActivity::class.java))
                "client" -> startActivity(Intent(this, ClientActivity::class.java))
            }
        }
        is ApiResult.Error -> {
            Log.e("Login", "Error: ${result.message}")
            showErrorMessage(result.message)
        }
    }
}
```

---

## 🛍️ **GESTIÓN DE PRODUCTOS**

### **Listar Productos**
```kotlin
// En AdminProductsFragment.kt
private suspend fun loadProducts() {
    binding.progressBar.visibility = View.VISIBLE
    
    when (val result = safeApiCall { ApiClient.ecommerceService.getProducts() }) {
        is ApiResult.Success -> {
            val products = result.data.items ?: emptyList()
            productsAdapter.updateProducts(products)
            binding.progressBar.visibility = View.GONE
        }
        is ApiResult.Error -> {
            binding.progressBar.visibility = View.GONE
            showError("Error al cargar productos: ${result.message}")
        }
    }
}
```

### **Crear Producto con Imagen**
```kotlin
// En ImageManager.kt
suspend fun createProductWithImage(
    name: String,
    description: String,
    price: Double,
    category: String,
    stock: Int,
    customizable: Boolean,
    imageUri: Uri,
    authToken: String
): ApiResult<Product> = withContext(Dispatchers.IO) {
    try {
        // Procesar imagen
        val processedBitmap = processImageForUpload(imageUri, context)
        val imageFile = createTempFileFromBitmap(processedBitmap, context)
        
        // Crear partes multipart
        val imagePart = MultipartBody.Part.createFormData(
            "image",
            "product_${System.currentTimeMillis()}.jpg",
            imageFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
        )
        
        val namePart = name.toRequestBody("text/plain".toMediaTypeOrNull())
        val descriptionPart = description.toRequestBody("text/plain".toMediaTypeOrNull())
        val pricePart = price.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val categoryPart = category.toRequestBody("text/plain".toMediaTypeOrNull())
        val stockPart = stock.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val customizablePart = customizable.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        
        // Llamada API
        val result = safeApiCall {
            ApiClient.ecommerceService.createProductWithImage(
                token = "Bearer $authToken",
                image = imagePart,
                name = namePart,
                description = descriptionPart,
                price = pricePart,
                category = categoryPart,
                stock = stockPart,
                customizable = customizablePart
            )
        }
        
        result
    } catch (e: Exception) {
        ApiResult.Error("Error al crear producto: ${e.message}")
    }
}
```

### **Actualizar Producto**
```kotlin
// En AdminProductsFragment.kt
private suspend fun updateProduct(product: Product) {
    val token = preferencesManager.getAuthToken() ?: return
    
    when (val result = safeApiCall {
        ApiClient.ecommerceService.updateProduct(
            token = "Bearer $token",
            id = product.id,
            product = ProductRequest(
                name = product.name,
                description = product.description,
                price = product.price,
                category = product.category,
                stock = product.stock,
                customizable = product.customizable
            )
        )
    }) {
        is ApiResult.Success -> {
            showSuccess("Producto actualizado correctamente")
            loadProducts() // Recargar lista
        }
        is ApiResult.Error -> {
            showError("Error al actualizar: ${result.message}")
        }
    }
}
```

---

## 📦 **GESTIÓN DE ÓRDENES**

### **Crear Orden desde Carrito**
```kotlin
// En ClientCartFragment.kt
private suspend fun createOrder() {
    val cartItems = cartManager.getCartItems()
    val user = preferencesManager.getUser() ?: return
    val token = preferencesManager.getAuthToken() ?: return
    
    val orderItems = cartItems.map { cartItem ->
        OrderDetailRequest(
            product_id = cartItem.product.id,
            quantity = cartItem.quantity,
            price = cartItem.product.price,
            customization = cartItem.customization
        )
    }
    
    val createOrderRequest = CreateOrderRequest(
        user_id = user.id,
        items = orderItems,
        total = cartItems.sumOf { it.product.price * it.quantity }
    )
    
    when (val result = safeApiCall { 
        ApiClient.orderService.createOrder(
            token = "Bearer $token",
            order = createOrderRequest
        )
    }) {
        is ApiResult.Success -> {
            cartManager.clearCart()
            showSuccess("Orden creada exitosamente")
            // Navegar a órdenes o confirmación
        }
        is ApiResult.Error -> {
            showError("Error al crear orden: ${result.message}")
        }
    }
}
```

### **Listar Órdenes (Admin)**
```kotlin
// En AdminOrdersFragment.kt
private suspend fun loadRecentOrders() {
    val token = preferencesManager.getAuthToken() ?: return
    
    when (val result = safeApiCall { 
        ApiClient.orderService.getRecentOrders(
            token = "Bearer $token",
            limit = 20
        )
    }) {
        is ApiResult.Success -> {
            val orders = result.data.items ?: emptyList()
            ordersAdapter.updateOrders(orders)
            updateDashboardStats(orders)
        }
        is ApiResult.Error -> {
            showError("Error al cargar órdenes: ${result.message}")
        }
    }
}
```

### **Actualizar Estado de Orden**
```kotlin
// En AdminOrdersFragment.kt
private suspend fun updateOrderStatus(orderId: Int, newStatus: String) {
    val token = preferencesManager.getAuthToken() ?: return
    
    when (val result = safeApiCall {
        ApiClient.orderService.updateOrderStatus(
            token = "Bearer $token",
            orderId = orderId,
            status = mapOf("status" to newStatus)
        )
    }) {
        is ApiResult.Success -> {
            showSuccess("Estado actualizado a: ${newStatus}")
            loadRecentOrders() // Recargar lista
        }
        is ApiResult.Error -> {
            showError("Error al actualizar estado: ${result.message}")
        }
    }
}
```

---

## 👥 **GESTIÓN DE USUARIOS**

### **Listar Usuarios (Admin)**
```kotlin
// En AdminUsersFragment.kt
private suspend fun loadUsers() {
    val token = preferencesManager.getAuthToken() ?: return
    
    when (val result = safeApiCall { 
        ApiClient.userService.getUsers(
            token = "Bearer $token",
            search = binding.etSearch.text.toString().ifEmpty { null }
        )
    }) {
        is ApiResult.Success -> {
            val users = result.data.items ?: emptyList()
            usersAdapter.updateUsers(users)
            binding.tvTotalUsers.text = "Total: ${users.size}"
        }
        is ApiResult.Error -> {
            showError("Error al cargar usuarios: ${result.message}")
        }
    }
}
```

### **Cambiar Estado de Usuario**
```kotlin
// En AdminUsersFragment.kt
private suspend fun toggleUserStatus(user: User) {
    val token = preferencesManager.getAuthToken() ?: return
    val newStatus = if (user.status == "active") "inactive" else "active"
    
    when (val result = safeApiCall {
        ApiClient.userService.toggleUserStatus(
            token = "Bearer $token",
            id = user.id,
            status = mapOf("status" to newStatus)
        )
    }) {
        is ApiResult.Success -> {
            showSuccess("Usuario ${if (newStatus == "active") "activado" else "desactivado"}")
            loadUsers() // Recargar lista
        }
        is ApiResult.Error -> {
            showError("Error al cambiar estado: ${result.message}")
        }
    }
}
```

---

## 📊 **ESTADÍSTICAS Y DASHBOARD**

### **Cargar Dashboard Admin**
```kotlin
// En AdminDashboardFragment.kt
private suspend fun loadDashboardStats() {
    val token = preferencesManager.getAuthToken() ?: return
    
    lifecycleScope.launch {
        binding.progressBar.visibility = View.VISIBLE
        
        try {
            // Cargar múltiples estadísticas en paralelo
            val statsDeferred = async { 
                safeApiCall { ApiClient.statsService.getDashboardStats("Bearer $token") }
            }
            val usersDeferred = async { 
                safeApiCall { ApiClient.userService.getUsers("Bearer $token") }
            }
            val ordersDeferred = async { 
                safeApiCall { ApiClient.orderService.getRecentOrders("Bearer $token", 10) }
            }
            
            // Esperar resultados
            val statsResult = statsDeferred.await()
            val usersResult = usersDeferred.await()
            val ordersResult = ordersDeferred.await()
            
            // Procesar resultados
            when (statsResult) {
                is ApiResult.Success -> {
                    updateStatsDisplay(statsResult.data)
                }
                is ApiResult.Error -> {
                    showError("Error al cargar estadísticas")
                }
            }
            
            when (usersResult) {
                is ApiResult.Success -> {
                    binding.tvTotalUsers.text = "${usersResult.data.items?.size ?: 0}"
                }
            }
            
            when (ordersResult) {
                is ApiResult.Success -> {
                    setupRecentOrdersList(ordersResult.data.items ?: emptyList())
                }
            }
            
        } finally {
            binding.progressBar.visibility = View.GONE
        }
    }
}
```

---

## 🔧 **UTILIDADES Y HELPERS**

### **Interceptor de Autenticación**
```kotlin
class AuthInterceptor(private val preferencesManager: PreferencesManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = preferencesManager.getAuthToken()
        
        val newRequest = if (token != null && !request.url.encodedPath.contains("/auth/")) {
            request.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            request
        }
        
        return chain.proceed(newRequest)
    }
}
```

### **Manejo de Errores Global**
```kotlin
fun handleApiError(error: ApiResult.Error, context: Context) {
    when (error.code) {
        401 -> {
            // Token expirado, redirigir a login
            PreferencesManager(context).clearAuthData()
            val intent = Intent(context, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            context.startActivity(intent)
        }
        403 -> {
            Toast.makeText(context, "Acceso denegado", Toast.LENGTH_SHORT).show()
        }
        404 -> {
            Toast.makeText(context, "Recurso no encontrado", Toast.LENGTH_SHORT).show()
        }
        500 -> {
            Toast.makeText(context, "Error del servidor", Toast.LENGTH_SHORT).show()
        }
        else -> {
            Toast.makeText(context, error.message, Toast.LENGTH_SHORT).show()
        }
    }
}
```

### **Validación de Formularios**
```kotlin
fun validateProductForm(
    name: String,
    description: String,
    price: String,
    stock: String
): Pair<Boolean, String?> {
    return when {
        name.isBlank() -> false to "El nombre es requerido"
        description.isBlank() -> false to "La descripción es requerida"
        price.isBlank() -> false to "El precio es requerido"
        price.toDoubleOrNull() == null -> false to "Precio inválido"
        price.toDouble() <= 0 -> false to "El precio debe ser mayor a 0"
        stock.isBlank() -> false to "El stock es requerido"
        stock.toIntOrNull() == null -> false to "Stock inválido"
        stock.toInt() < 0 -> false to "El stock no puede ser negativo"
        else -> true to null
    }
}
```

---

## 📱 **TESTING**

### **Test de Endpoint**
```kotlin
@Test
fun `test login successful`() = runTest {
    // Arrange
    val mockResponse = AuthResponse(
        success = true,
        message = "Login exitoso",
        user = User(1, "Test User", "test@test.com", "client"),
        token = "mock-jwt-token"
    )
    
    coEvery { authApiService.login(any()) } returns Response.success(mockResponse)
    
    // Act
    val result = authRepository.login("test@test.com", "password")
    
    // Assert
    assertTrue(result is ApiResult.Success)
    assertEquals(mockResponse, (result as ApiResult.Success).data)
}
```

---

*Ejemplos de uso actualizados - Noviembre 2025*
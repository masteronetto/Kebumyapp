# 📱 Documentación de API - Kebumy Android App

> **Aplicación Android E-commerce para Kebumy**  
> **Fecha**: Noviembre 2025  
> **Backend**: Xano  
> **Arquitectura**: Kotlin + Retrofit + ViewBinding

---

## 🔗 **URLs Base de Xano**

| Grupo API | Base URL | Descripción |
|-----------|----------|-------------|
| **Authentication** | `https://x8ki-letl-twmt.n7.xano.io/api:RCmljNgo/` | Autenticación y manejo de sesiones |
| **E-commerce** | `https://x8ki-letl-twmt.n7.xano.io/api:SqCPXNfl/` | Productos, órdenes, inventario |
| **Users & Accounts** | `https://x8ki-letl-twmt.n7.xano.io/api:AAyeSx3m/` | Gestión de usuarios |
| **Logs** | `https://x8ki-letl-twmt.n7.xano.io/api:qdwO6073/` | Auditoría y logs del sistema |

---

## 🔐 **AUTENTICACIÓN (AuthApiService)**

### **Base URL**: `api:RCmljNgo`

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `POST` | `/auth/login` | Iniciar sesión de usuario | `LoginRequest` | `AuthResponse` |
| `POST` | `/auth/signup` | Registrar nuevo usuario | `RegisterRequest` | `AuthResponse` |
| `GET` | `/auth/me` | Validar token y obtener usuario actual | Header: `Authorization` | `ApiResponse<User>` |
| `POST` | `/auth/logout` | Cerrar sesión | Header: `Authorization` | `ApiResponse<Unit>` |

### **Endpoints Adicionales Disponibles**:
- `GET` `/1_start_here_demo_page` - Página demo
- `POST` `/demo-agent/conversation` - Conversación con agente demo
- `POST` `/message/send_welcome_email` - Envío de email de bienvenida
- `POST` `/reset/magic-link-login` - Login con enlace mágico
- `POST` `/reset/request-reset-link` - Solicitar enlace de reset
- `POST` `/reset/update_password` - Actualizar contraseña

### **Modelos de Datos**:

```kotlin
data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

data class AuthResponse(
    val success: Boolean,
    val message: String?,
    val user: User?,
    val token: String?
)
```

---

## 🛍️ **E-COMMERCE (EcommerceApiService)**

### **Base URL**: `api:SqCPXNfl`

### **🏷️ PRODUCTOS**

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/product` | Obtener todos los productos | `category?`, `search?` | `ListResponse<Product>` |
| `GET` | `/product/{id}` | Obtener producto por ID | `id: Int` | `Product` |
| `POST` | `/product` | Crear nuevo producto (Admin) | `ProductRequest` + Auth | `Product` |
| `POST` | `/product` | Crear producto con imagen (Admin) | `MultipartBody` + Auth | `Product` |
| `PUT` | `/product/{id}` | Actualizar producto (Admin) | `id`, `ProductRequest` + Auth | `Product` |
| `PUT` | `/product/{id}` | Actualizar producto con imagen (Admin) | `id`, `MultipartBody` + Auth | `Product` |
| `DELETE` | `/product/{id}` | Eliminar producto (Admin) | `id: Int` + Auth | `ApiResponse<Unit>` |

### **💰 PRECIOS**

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/price` | Obtener precios | - | `ListResponse<Price>` |
| `GET` | `/price/{id}` | Obtener precio por ID | `id: Int` | `Price` |
| `POST` | `/price` | Crear precio (Admin) | `PriceRequest` + Auth | `Price` |
| `PUT` | `/price/{id}` | Actualizar precio (Admin) | `id`, `PriceRequest` + Auth | `Price` |
| `DELETE` | `/price/{id}` | Eliminar precio (Admin) | `id: Int` + Auth | `ApiResponse<Unit>` |

### **📦 INVENTARIO**

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/inventory` | Obtener inventario | - | `ListResponse<Inventory>` |
| `GET` | `/inventory/{id}` | Obtener inventario por ID | `id: Int` | `Inventory` |
| `POST` | `/inventory` | Crear inventario (Admin) | `InventoryRequest` + Auth | `Inventory` |
| `PUT` | `/inventory/{id}` | Actualizar inventario (Admin) | `id`, `InventoryRequest` + Auth | `Inventory` |
| `DELETE` | `/inventory/{id}` | Eliminar inventario (Admin) | `id: Int` + Auth | `ApiResponse<Unit>` |

### **📊 AUDITORÍA**

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/audit_log` | Obtener logs de auditoría | - | `ListResponse<AuditLog>` |
| `GET` | `/audit_log/{id}` | Obtener log específico | `id: Int` | `AuditLog` |
| `POST` | `/audit_log` | Crear log de auditoría | `AuditLogRequest` | `AuditLog` |
| `PUT` | `/audit_log/{id}` | Actualizar log | `id`, `AuditLogRequest` | `AuditLog` |
| `DELETE` | `/audit_log/{id}` | Eliminar log | `id: Int` | `ApiResponse<Unit>` |

---

## 📦 **ÓRDENES (OrderApiService)**

### **Base URL**: `api:SqCPXNfl`

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/order` | Obtener órdenes | `limit?`, `user_id?` + Auth | `ListResponse<Order>` |
| `GET` | `/order/{id}` | Obtener orden por ID | `id: Int` + Auth | `Order` |
| `POST` | `/order` | Crear nueva orden | `CreateOrderRequest` + Auth | `Order` |
| `PUT` | `/order/{id}` | Actualizar orden (Admin) | `id`, `UpdateOrderRequest` + Auth | `Order` |
| `DELETE` | `/order/{id}` | Eliminar orden (Admin) | `id: Int` + Auth | `ApiResponse<Unit>` |

### **📋 DETALLES DE ORDEN**

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/order_detail` | Obtener detalles de órdenes | - | `ListResponse<OrderDetail>` |
| `GET` | `/order_detail/{id}` | Obtener detalle por ID | `id: Int` | `OrderDetail` |
| `POST` | `/order_detail` | Crear detalle de orden | `OrderDetailRequest` | `OrderDetail` |
| `PUT` | `/order_detail/{id}` | Actualizar detalle | `id`, `OrderDetailRequest` | `OrderDetail` |
| `DELETE` | `/order_detail/{id}` | Eliminar detalle | `id: Int` | `ApiResponse<Unit>` |

---

## 👥 **USUARIOS (UserApiService)**

### **Base URL**: `api:AAyeSx3m`

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/account` | Obtener todos los usuarios (Admin) | `search?` + Auth | `ListResponse<User>` |
| `GET` | `/account/{id}` | Obtener usuario por ID | `id: Int` + Auth | `User` |
| `GET` | `/account/details` | Obtener detalles de la cuenta | Auth | `User` |
| `GET` | `/account/my_team_members` | Obtener miembros del equipo | Auth | `ListResponse<User>` |
| `POST` | `/account` | Crear usuario (Admin) | `RegisterRequest` + Auth | `User` |
| `PUT` | `/account/{id}` | Actualizar usuario | `id`, `RegisterRequest` + Auth | `User` |
| `DELETE` | `/account/{id}` | Eliminar usuario (Admin) | `id: Int` + Auth | `ApiResponse<Unit>` |

### **🔧 GESTIÓN DE USUARIOS**

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/admin/user_role` | Obtener roles de usuario | Auth | `ListResponse<Role>` |
| `POST` | `/user/edit_profile` | Editar perfil de usuario | `ProfileRequest` + Auth | `User` |
| `POST` | `/user/join_account` | Unirse a cuenta | `JoinRequest` + Auth | `ApiResponse<Unit>` |

---

## 📊 **LOGS Y AUDITORÍA**

### **Base URL**: `api:qdwO6073`

| Método | Endpoint | Descripción | Parámetros | Respuesta |
|--------|----------|-------------|------------|-----------|
| `GET` | `/logs/admin/account_events` | Eventos de cuenta (Admin) | Auth | `ListResponse<LogEvent>` |
| `GET` | `/logs/user/my_events` | Eventos del usuario actual | Auth | `ListResponse<LogEvent>` |

---

## 🗂️ **MODELOS DE DATOS PRINCIPALES**

### **📱 User**
```kotlin
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val role: String, // "admin" | "client"
    val status: String?, // "active" | "inactive"
    val created_at: String?,
    val updated_at: String?
)
```

### **🛍️ Product**
```kotlin
data class Product(
    val id: Int,
    val name: String,
    val description: String,
    val price: Double,
    val category: String,
    val stock: Int,
    val customizable: Boolean,
    val image_url: String?,
    val created_at: String?,
    val updated_at: String?
)
```

### **📦 Order**
```kotlin
data class Order(
    val id: Int,
    val user_id: Int,
    val status: String, // "pending" | "processing" | "shipped" | "delivered" | "rejected"
    val total: Double,
    val items: List<OrderDetail>,
    val created_at: String?,
    val updated_at: String?
)
```

### **📋 OrderDetail**
```kotlin
data class OrderDetail(
    val id: Int,
    val order_id: Int,
    val product_id: Int,
    val quantity: Int,
    val price: Double,
    val subtotal: Double,
    val customization: String?
)
```

---

## 🔧 **CONFIGURACIÓN RETROFIT**

### **Cliente HTTP**
```kotlin
object ApiClient {
    private const val AUTH_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:RCmljNgo/"
    private const val ECOMMERCE_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:SqCPXNfl/"
    private const val USERS_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:AAyeSx3m/"
    private const val LOGS_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:qdwO6073/"
    
    val authService: AuthApiService
    val ecommerceService: EcommerceApiService
    val orderService: OrderApiService
    val userService: UserApiService
    val statsService: StatsApiService
}
```

### **Manejo de Errores**
```kotlin
sealed class ApiResult<out T> {
    data class Success<out T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
    object Loading : ApiResult<Nothing>()
}

suspend fun <T> safeApiCall(apiCall: suspend () -> Response<T>): ApiResult<T>
```

---

## 🎯 **AUTENTICACIÓN Y HEADERS**

### **Headers Requeridos**
```kotlin
@Header("Authorization") token: String  // Para endpoints autenticados
@Header("Content-Type") contentType: String = "application/json"
```

### **Formato del Token**
```
Authorization: Bearer <jwt-token>
```

---

## 📝 **NOTAS DE IMPLEMENTACIÓN**

### **🖼️ Subida de Imágenes**
- **Endpoint**: `POST /product` (Multipart)
- **Formato**: `MultipartBody.Part`
- **Compresión**: Automática con `ImageManager`
- **Validación**: JPEG/PNG, máx 5MB

### **🛒 Carrito de Compras**
- **Almacenamiento**: `SharedPreferences` local
- **Sincronización**: Al crear orden
- **Persistencia**: Entre sesiones

### **🔄 Estados de Orden**
- `pending` - Pendiente
- `processing` - Procesando  
- `shipped` - Enviado
- `delivered` - Entregado
- `rejected` - Rechazado

### **👤 Roles de Usuario**
- `admin` - Administrador (acceso completo)
- `client` - Cliente (acceso limitado)

---

## 🚀 **PRÓXIMAS FUNCIONALIDADES**

- [ ] Notificaciones push
- [ ] Pagos integrados
- [ ] Chat en tiempo real
- [ ] Sincronización offline
- [ ] Analytics avanzados

---

*Documentación generada el 4 de Noviembre, 2025*  
*Versión de la App: 1.0.0*  
*Backend: Xano API*
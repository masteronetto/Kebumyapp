# Documentación de Componentes Clave de la App Kebumy

## 1. Retrofit

**¿Qué es?**  
Retrofit es una librería de Android para consumir APIs REST de forma sencilla y segura, convirtiendo respuestas JSON en objetos Kotlin/Java.

**¿Para qué se usa en la app?**  
Se utiliza para todas las comunicaciones con el backend (Xano): login, registro, productos, precios, órdenes, imágenes, etc.

**¿Dónde está implementado?**
- Interfaces de API:  
  - `app/src/main/java/com/example/kebumy_app/data/api/ApiService.kt`  
    Aquí se definen los endpoints con anotaciones como `@GET`, `@POST`, `@PUT`, `@DELETE`.
- Cliente de Retrofit:  
  - `app/src/main/java/com/example/kebumy_app/data/api/ApiClient.kt`  
    Aquí se configura la instancia de Retrofit y se crean los servicios.

**¿Cómo se usa?**
1. Se define una interfaz con métodos anotados:
   ```kotlin
   interface ApiService {
       @POST("auth/login")
       suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

       @GET("product")
       suspend fun getProducts(): Response<List<Product>>
       // ...otros endpoints
   }
   ```
2. Se crea una instancia de Retrofit:
   ```kotlin
   object ApiClient {
       private val retrofit = Retrofit.Builder()
           .baseUrl("https://api.tu-backend.com/")
           .addConverterFactory(GsonConverterFactory.create())
           .build()

       val apiService: ApiService = retrofit.create(ApiService::class.java)
   }
   ```
3. Se usa en los repositorios para hacer llamadas a la API:
   ```kotlin
   val response = ApiClient.apiService.getProducts()
   if (response.isSuccessful) {
       val products = response.body()
   }
   ```

**Dependencias necesarias:**
```kotlin
implementation("com.squareup.retrofit2:retrofit:2.9.0")
implementation("com.squareup.retrofit2:converter-gson:2.9.0")
```

---

## 2. SharedPreferences (PreferencesManager)

**¿Qué es?**  
SharedPreferences es un sistema de almacenamiento clave-valor persistente en Android, ideal para guardar configuraciones, datos de usuario o información pequeña.

**¿Para qué se usa en la app?**  
Se utiliza para guardar información del usuario autenticado, token de sesión, preferencias y datos del carrito.

**¿Dónde está implementado?**
- `app/src/main/java/com/example/kebumy_app/data/local/PreferencesManager.kt`  
  Clase que centraliza el acceso y gestión de SharedPreferences.
- `app/src/main/java/com/example/kebumy_app/data/local/CartManager.kt`  
  Maneja la persistencia del carrito usando SharedPreferences.

**¿Cómo se usa?**
1. Se instancia el manager:
   ```kotlin
   val preferencesManager = PreferencesManager(context)
   ```
2. Guardar datos:
   ```kotlin
   preferencesManager.saveAuthToken(token)
   preferencesManager.saveLoggedInUser(user)
   ```
3. Leer datos:
   ```kotlin
   val token = preferencesManager.getAuthToken()
   val user = preferencesManager.getLoggedInUser()
   ```

**Dependencias necesarias:**
- No requiere dependencias externas, es parte del SDK de Android.

---

## 3. RecyclerView

**¿Qué es?**  
RecyclerView es un widget de Android para mostrar listas o grids de datos de forma eficiente y personalizable.

**¿Para qué se usa en la app?**  
Se utiliza para mostrar productos, órdenes, usuarios, imágenes y otros elementos en listas o grids.

**¿Dónde está implementado?**
- Adaptadores:
  - `app/src/main/java/com/example/kebumy_app/ui/cart/CartAdapter.kt` (carrito)
  - `app/src/main/java/com/example/kebumy_app/ui/admin/adapters/ProductsAdapter.kt` (productos admin)
  - `app/src/main/java/com/example/kebumy_app/ui/components/carousel/ImageCarouselAdapter.kt` (carrusel de imágenes)
  - ...otros adapters para imágenes, usuarios, órdenes, etc.
- Layouts:
  - Varios archivos en `app/src/main/res/layout/` contienen `<androidx.recyclerview.widget.RecyclerView ... />` para mostrar las listas.

**¿Cómo se usa?**
1. Se define un Adapter:
   ```kotlin
   class CartAdapter : ListAdapter<CartItem, CartAdapter.CartViewHolder>(CartDiffCallback()) {
       // ...implementación de ViewHolder y métodos
   }
   ```
2. Se asigna el Adapter y LayoutManager en el Fragment o Activity:
   ```kotlin
   recyclerView.adapter = cartAdapter
   recyclerView.layoutManager = LinearLayoutManager(context)
   ```
3. Se actualizan los datos llamando a `submitList()` o métodos similares.

**Dependencias necesarias:**
```kotlin
implementation("androidx.recyclerview:recyclerview:1.2.1")
```

---

## 4. ViewBinding

**¿Qué es?**  
ViewBinding es una característica de Android que genera automáticamente clases de enlace para cada archivo de layout XML, permitiendo acceder de forma segura y directa a las vistas sin necesidad de usar `findViewById`.

**¿Para qué se usa en la app?**  
Se utiliza para acceder a los elementos de la interfaz de usuario (botones, textos, listas, etc.) de manera segura y eficiente en Activities, Fragments y Adapters.

**¿Dónde está implementado?**
- En cada Activity y Fragment, por ejemplo:
  - `app/src/main/java/com/example/kebumy_app/ui/payment/PaymentActivity.kt`
  - `app/src/main/java/com/example/kebumy_app/ui/admin/AdminProductsFragment.kt`
  - ...y otros componentes de UI.
- Se genera una clase de binding por cada layout, por ejemplo:
  - `ActivityPaymentBinding` para `activity_payment.xml`
  - `FragmentAdminProductsBinding` para `fragment_admin_products.xml`

**¿Cómo se usa?**
1. Se habilita en el archivo `build.gradle` del módulo `app`:
   ```kotlin
   android {
       ...
       viewBinding {
           enabled = true
       }
   }
   ```
2. Se infla el binding en el Activity o Fragment:
   ```kotlin
   private lateinit var binding: ActivityPaymentBinding

   override fun onCreate(savedInstanceState: Bundle?) {
       super.onCreate(savedInstanceState)
       binding = ActivityPaymentBinding.inflate(layoutInflater)
       setContentView(binding.root)
       binding.btnProcessPayment.setOnClickListener { ... }
   }
   ```
3. En Fragments:
   ```kotlin
   private var _binding: FragmentAdminProductsBinding? = null
   private val binding get() = _binding!!

   override fun onCreateView(...): View? {
       _binding = FragmentAdminProductsBinding.inflate(inflater, container, false)
       return binding.root
   }
   override fun onDestroyView() {
       super.onDestroyView()
       _binding = null
   }
   ```

**Ventajas:**
- Elimina errores de tipo en tiempo de compilación.
- Acceso directo y seguro a las vistas.
- No requiere casting ni uso de IDs manuales.

**Dependencias necesarias:**
- No requiere dependencias externas, solo habilitarlo en el `build.gradle` del módulo.

---

## 5. Estructura de Carpetas y Componentes Principales

**¿Cómo está organizada la app?**  
La app sigue una estructura modular, separando datos, lógica y presentación:

- `app/src/main/java/com/example/kebumy_app/data/`  
  Lógica de acceso a datos, modelos, repositorios y servicios API.
  - `api/`  
    Interfaces y cliente de Retrofit para comunicación con el backend.
  - `local/`  
    Manejo de almacenamiento local (SharedPreferences, carrito, preferencias).
  - `models/`  
    Clases de datos (Product, User, Order, etc.).
  - `repository/`  
    Lógica de negocio y acceso a datos remotos/locales.
- `app/src/main/java/com/example/kebumy_app/ui/`  
  Lógica de presentación: Activities, Fragments, Adapters y componentes visuales.
  - `admin/`  
    Pantallas y lógica para administración (productos, usuarios, órdenes).
  - `client/`  
    Pantallas para usuarios finales (catálogo, carrito, pedidos).
  - `components/`  
    Componentes reutilizables (carrusel de imágenes, diálogos, etc.).
  - `payment/`  
    Lógica y UI para el flujo de pago.
- `app/src/main/res/layout/`  
  Archivos XML de layouts para cada pantalla, fragmento y diálogo.

---

## 6. Principales Funciones y Lógica de la App

- **Autenticación:**
  - Login, registro y logout usando endpoints de Retrofit (`ApiService.kt`).
  - Persistencia de sesión y usuario con `PreferencesManager`.
- **Gestión de productos:**
  - Listado, búsqueda, creación, edición y eliminación de productos (admin y cliente).
  - Uso de `ProductsAdapter` y `RecyclerView` para mostrar productos.
- **Carrito de compras:**
  - Manejo del carrito con `CartManager` (SharedPreferences).
  - Visualización y edición del carrito con `CartAdapter` y `RecyclerView`.
- **Órdenes:**
  - Creación y consulta de órdenes usando `OrderRepository` y endpoints de API.
  - Visualización de órdenes en listas (admin y cliente).
- **Pagos:**
  - Integración simulada con Stripe y otros métodos en `PaymentActivity`.
  - Validación de datos y creación de órdenes tras el pago.
- **Imágenes:**
  - Subida y previsualización de imágenes de productos.
  - Uso de adaptadores como `ImageCarouselAdapter` y layouts con `RecyclerView`.

---

## 7. Dependencias Clave

**¿Qué librerías externas se usan?**
- **Retrofit**: Comunicación con APIs REST.
- **Gson**: Conversión JSON-objeto.
- **RecyclerView**: Listas y grids eficientes.
- **Material Components**: Componentes visuales modernos.
- **Kotlin Coroutines**: Manejo de operaciones asíncronas.
- **Glide/Picasso**: Carga y visualización de imágenes.
- **Stripe SDK**: (Simulado) para pagos con tarjeta.

**¿Dónde se declaran?**
- En `app/build.gradle.kts`:
  ```kotlin
  implementation("com.squareup.retrofit2:retrofit:2.9.0")
  implementation("com.squareup.retrofit2:converter-gson:2.9.0")
  implementation("androidx.recyclerview:recyclerview:1.2.1")
  implementation("com.google.android.material:material:1.4.0")
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.5.2")
  implementation("com.github.bumptech.glide:glide:4.12.0")
  // ...otras según necesidad
  ```

---

## 8. Uso de la API (Backend Xano)

**¿Cómo interactúa la app con el backend?**
- Todas las operaciones de datos (productos, usuarios, órdenes, precios, imágenes) se hacen vía endpoints REST definidos en `ApiService.kt`.
- Los repositorios (`ProductRepository`, `OrderRepository`, etc.) encapsulan la lógica de acceso y transformación de datos.
- Las respuestas de la API se procesan y muestran en la UI usando los adapters y layouts mencionados.

**Ubicación de la lógica de API:**
- `app/src/main/java/com/example/kebumy_app/data/api/ApiService.kt` (endpoints)
- `app/src/main/java/com/example/kebumy_app/data/repository/` (lógica de negocio y acceso a datos)

---

## 9. Otros Componentes y Utilidades

- **Adapters personalizados:**
  - Ubicación: `app/src/main/java/com/example/kebumy_app/ui/admin/adapters/`, `ui/components/`, etc.
  - Ejemplo: `AdditionalImagesEditAdapter`, `SelectedImagesAdapter`.
- **Gestión de imágenes:**
  - Utilidades para cargar, mostrar y eliminar imágenes de productos.
- **ViewModels y LiveData:**
  - (Si se usan) para separar lógica de UI y datos.
- **Utilidades varias:**
  - Clases helper para manejo de fechas, validaciones, etc., en `utils/`.

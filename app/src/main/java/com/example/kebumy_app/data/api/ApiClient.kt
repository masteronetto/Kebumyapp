package com.example.kebumy_app.data.api

import android.util.Log
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente Retrofit para APIs de Xano
 * URLs base de los endpoints proporcionados:
 * - Authentication: https://x8ki-letl-twmt.n7.xano.io/api:RCmljNgo
 * - Event Logs: https://x8ki-letl-twmt.n7.xano.io/api:qdwO6073  
 * - Kebumy E-commerce: https://x8ki-letl-twmt.n7.xano.io/api:SqCPXNfl
 * - Members & Accounts: https://x8ki-letl-twmt.n7.xano.io/api:AAyeSx3m
 */
object ApiClient {
    
    // URLs base de Xano
    private const val AUTH_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:RCmljNgo/"
    private const val ECOMMERCE_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:SqCPXNfl/"
    private const val USERS_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:RCmljNgo/"
    private const val LOGS_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:qdwO6073/"
    private const val MEMBERS_BASE_URL = "https://x8ki-letl-twmt.n7.xano.io/api:AAyeSx3m/"
    
    // URL del backend para Stripe (cambiar por tu servidor real)
    private const val STRIPE_BACKEND_URL = "https://tu-backend-stripe.com/api/"
    
    /**
     * Configuración de OkHttp con logging, rate limiting e interceptores
     */
    private val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .addInterceptor(RateLimitInterceptor()) // Rate limiting interceptor
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Accept", "application/json")
                    .addHeader("User-Agent", "Kebumy-Android-App")
                    .build()
                chain.proceed(request)
            }
            // Timeouts más largos para evitar cancelaciones
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .callTimeout(120, TimeUnit.SECONDS)
            // Retry automático
            .retryOnConnectionFailure(true)
            .build()
    }
    
    /**
     * Configuración de Gson para parsing
     */
    private val gson = GsonBuilder()
        .setLenient()
        .setDateFormat("yyyy-MM-dd HH:mm:ss")
        .create()
    
    /**
     * Cliente Retrofit para Authentication APIs
     */
    private val authRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(AUTH_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
    
    /**
     * Cliente Retrofit para E-commerce APIs
     */
    private val ecommerceRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(ECOMMERCE_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
    
    /**
     * Cliente Retrofit para Users APIs - usando Members & Accounts
     */
    private val usersRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(MEMBERS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
    
    /**
     * Cliente Retrofit para Event Logs APIs
     */
    private val logsRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(LOGS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
    
    /**
     * Cliente Retrofit para Members & Accounts APIs
     */
    private val membersRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(MEMBERS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
    
    /**
     * Cliente Retrofit para Stripe Payment APIs
     */
    private val stripeRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(STRIPE_BACKEND_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
    
    // ========== SERVICIOS API ==========
    
    /**
     * Servicio de autenticación
     */
    val authService: AuthApiService by lazy {
        authRetrofit.create(AuthApiService::class.java)
    }
    
    /**
     * Servicio de e-commerce (productos, precios, inventario)
     */
    val ecommerceService: EcommerceApiService by lazy {
        ecommerceRetrofit.create(EcommerceApiService::class.java)
    }
    
    /**
     * Servicio de órdenes
     */
    val orderService: OrderApiService by lazy {
        ecommerceRetrofit.create(OrderApiService::class.java)
    }
    
    /**
     * Servicio de usuarios - Usando API de members para admin_users
     */
    val userService: UserApiService by lazy {
        usersRetrofit.create(UserApiService::class.java)
    }
    
    /**
     * Servicio de estadísticas
     */
    val statsService: StatsApiService by lazy {
        ecommerceRetrofit.create(StatsApiService::class.java)
    }
    
    /**
     * Servicio de pagos con Stripe
     */
    val stripeService: StripePaymentService by lazy {
        stripeRetrofit.create(StripePaymentService::class.java)
    }
}

/**
 * Resultado de operación con manejo de errores
 */
sealed class ApiResult<out T> {
    data class Success<out T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
    object Loading : ApiResult<Nothing>()
}

/**
 * Extensión para manejo seguro de respuestas de Retrofit con retry automático
 */
suspend fun <T> safeApiCall(
    maxRetries: Int = 3,
    apiCall: suspend () -> retrofit2.Response<T>
): ApiResult<T> {
    repeat(maxRetries) { attempt ->
        try {
            Log.d("ApiClient", "🌐 Intento ${attempt + 1}/$maxRetries - Ejecutando llamada API...")
            val response = apiCall()
            Log.d("ApiClient", "📡 Respuesta recibida - Código: ${response.code()}")
            
            if (response.isSuccessful) {
                response.body()?.let { body ->
                    Log.d("ApiClient", "✅ Respuesta exitosa con datos")
                    return ApiResult.Success(body)
                } ?: run {
                    // Para operaciones DELETE y algunas PUT, el servidor puede devolver null como éxito
                    Log.d("ApiClient", "✅ Respuesta exitosa sin contenido (típico en DELETE)")
                    @Suppress("UNCHECKED_CAST")
                    return ApiResult.Success(Unit as T)
                }
            } else {
                val errorMessage = "Error del servidor: ${response.message()} (${response.code()})"
                Log.e("ApiClient", "❌ $errorMessage")
                return ApiResult.Error(
                    message = errorMessage,
                    code = response.code()
                )
            }
        } catch (e: Exception) {
            val isLastAttempt = attempt == maxRetries - 1
            val errorMessage = when (e) {
                is kotlinx.coroutines.CancellationException -> {
                    "Operación cancelada - posible timeout"
                }
                is java.net.UnknownHostException -> "Sin conexión a internet o servidor no disponible"
                is java.net.SocketTimeoutException -> "Timeout de conexión - servidor muy lento"
                is java.net.ConnectException -> "No se puede conectar al servidor"
                is javax.net.ssl.SSLException -> "Error de certificado SSL"
                else -> "Error de conexión: ${e.message}"
            }
            
            Log.w("ApiClient", "⚠️ Intento ${attempt + 1}/$maxRetries falló: $errorMessage", e)
            
            if (isLastAttempt) {
                Log.e("ApiClient", "❌ Todos los intentos fallaron: $errorMessage")
                return ApiResult.Error(errorMessage)
            } else {
                // Esperar un poco antes del siguiente intento
                kotlinx.coroutines.delay(1000L * (attempt + 1))
            }
        }
    }
    
    return ApiResult.Error("Error inesperado en retry")
}
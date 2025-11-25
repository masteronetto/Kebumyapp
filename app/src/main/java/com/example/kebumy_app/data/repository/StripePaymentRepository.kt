package com.example.kebumy_app.data.repository

import android.content.Context
import android.util.Log
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.*
import com.stripe.android.*
import com.stripe.android.model.*
import com.stripe.android.payments.paymentlauncher.*
import com.example.kebumy_app.utils.StripeConfig

/**
 * Repository para manejar pagos con Stripe
 */
class StripePaymentRepository(
    private val context: Context,
    private val preferencesManager: PreferencesManager
) {
    
    private val stripeService = ApiClient.stripeService
    private var stripe: Stripe? = null
    
    companion object {
        private const val TAG = "StripePaymentRepository"
    }
    
    /**
     * Inicializar Stripe con la clave pública
     */
    fun initializeStripe() {
        try {
            val publishableKey = StripeConfig.getPublishableKey()
            
            if (publishableKey.isNotBlank() && publishableKey != "pk_test_..." && publishableKey != "pk_live_...") {
                stripe = Stripe(context, publishableKey)
                Log.d(TAG, "Stripe inicializado correctamente")
            } else {
                Log.w(TAG, "Clave de Stripe no configurada correctamente")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error al inicializar Stripe", e)
        }
    }
    
    /**
     * Crear un Payment Intent en el servidor
     */
    suspend fun createPaymentIntent(
        amount: Double,
        currency: String = "usd",
        description: String? = null,
        customerEmail: String? = null,
        orderMetadata: Map<String, String> = emptyMap()
    ): ApiResult<PaymentIntentResponse> {
        return try {
            val token = preferencesManager.getAuthToken()
            if (token.isNullOrEmpty()) {
                return ApiResult.Error("Token de autenticación no encontrado")
            }
            
            // Convertir amount a centavos
            val amountInCents = (amount * 100).toLong()
            
            val request = CreatePaymentIntentRequest(
                amount = amountInCents,
                currency = currency,
                description = description,
                customerEmail = customerEmail,
                metadata = orderMetadata
            )
            
            Log.d(TAG, "Creando Payment Intent para $amount $currency")
            
            safeApiCall {
                stripeService.createPaymentIntent("Bearer $token", request)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error al crear Payment Intent", e)
            ApiResult.Error("Error al crear Payment Intent: ${e.message}")
        }
    }
    
    /**
     * Confirmar un pago después de que se complete
     */
    suspend fun confirmPayment(
        paymentIntentId: String,
        paymentMethodId: String? = null,
        orderId: Int? = null
    ): ApiResult<PaymentConfirmationResponse> {
        return try {
            val token = preferencesManager.getAuthToken()
            if (token.isNullOrEmpty()) {
                return ApiResult.Error("Token de autenticación no encontrado")
            }
            
            val request = ConfirmPaymentRequest(
                paymentIntentId = paymentIntentId,
                paymentMethodId = paymentMethodId,
                orderId = orderId
            )
            
            Log.d(TAG, "Confirmando pago: $paymentIntentId")
            
            safeApiCall {
                stripeService.confirmPayment("Bearer $token", request)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error al confirmar pago", e)
            ApiResult.Error("Error al confirmar pago: ${e.message}")
        }
    }
    
    /**
     * Crear un Payment Method con datos de tarjeta (SIMULADO para desarrollo)
     */
    suspend fun createPaymentMethod(
        cardNumber: String,
        expiryMonth: Int,
        expiryYear: Int,
        cvc: String,
        holderName: String? = null
    ): ApiResult<PaymentMethodSimulated> {
        return try {
            // SIMULACIÓN: En desarrollo usamos datos de prueba
            Log.d(TAG, "Creando Payment Method simulado")
            
            // Validar datos básicos
            val validation = validateCardData(cardNumber, expiryMonth, expiryYear, cvc)
            if (!validation.isValid) {
                return ApiResult.Error("Datos de tarjeta inválidos: ${validation.errorMessage}")
            }
            
            // Simular creación exitosa
            kotlinx.coroutines.delay(1000)
            
            val simulatedPaymentMethod = PaymentMethodSimulated(
                id = "pm_simulated_${System.currentTimeMillis()}",
                cardBrand = validation.cardBrand ?: "visa",
                last4 = cardNumber.takeLast(4),
                holderName = holderName
            )
            
            Log.d(TAG, "Payment Method simulado creado: ${simulatedPaymentMethod.id}")
            ApiResult.Success(simulatedPaymentMethod)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error al crear Payment Method simulado", e)
            ApiResult.Error("Error al crear método de pago: ${e.message}")
        }
    }
    
    /**
     * Validar datos de tarjeta (SIMULADO para desarrollo)
     */
    fun validateCardData(
        cardNumber: String,
        expiryMonth: Int,
        expiryYear: Int,
        cvc: String
    ): CardValidationResult {
        return try {
            // Validación básica simulada
            val cleanCardNumber = cardNumber.replace(" ", "").replace("-", "")
            
            val isCardValid = cleanCardNumber.length in 13..19 && cleanCardNumber.all { it.isDigit() }
            val isExpiryValid = expiryMonth in 1..12 && expiryYear >= java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            val isCvcValid = cvc.length in 3..4 && cvc.all { it.isDigit() }
            
            // Determinar marca de tarjeta básica
            val cardBrand = when {
                cleanCardNumber.startsWith("4") -> "Visa"
                cleanCardNumber.startsWith("5") -> "Mastercard"
                cleanCardNumber.startsWith("3") -> "American Express"
                else -> "Desconocida"
            }
            
            CardValidationResult(
                isValid = isCardValid && isExpiryValid && isCvcValid,
                cardNumberValid = isCardValid,
                expiryValid = isExpiryValid,
                cvcValid = isCvcValid,
                cardBrand = cardBrand,
                errorMessage = if (!(isCardValid && isExpiryValid && isCvcValid)) {
                    "Verifica los datos de la tarjeta"
                } else null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error al validar datos de tarjeta", e)
            CardValidationResult(
                isValid = false, 
                errorMessage = "Error al validar tarjeta: ${e.message}"
            )
        }
    }
    
    /**
     * Obtener el estado de un pago
     */
    suspend fun getPaymentStatus(paymentIntentId: String): ApiResult<PaymentConfirmationResponse> {
        return try {
            val token = preferencesManager.getAuthToken()
            if (token.isNullOrEmpty()) {
                return ApiResult.Error("Token de autenticación no encontrado")
            }
            
            safeApiCall {
                stripeService.getPaymentStatus("Bearer $token", paymentIntentId)
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error al obtener estado de pago", e)
            ApiResult.Error("Error al obtener estado de pago: ${e.message}")
        }
    }
}

/**
 * Resultado de validación de tarjeta
 */
data class CardValidationResult(
    val isValid: Boolean,
    val cardNumberValid: Boolean = false,
    val expiryValid: Boolean = false,
    val cvcValid: Boolean = false,
    val cardBrand: String? = null,
    val errorMessage: String? = null
)

/**
 * Payment Method simulado para desarrollo
 */
data class PaymentMethodSimulated(
    val id: String,
    val cardBrand: String,
    val last4: String,
    val holderName: String? = null
)
package com.example.kebumy_app.data.models

import com.google.gson.annotations.SerializedName

/**
 * Request para crear un Payment Intent en Stripe
 */
data class CreatePaymentIntentRequest(
    @SerializedName("amount")
    val amount: Long, // Cantidad en centavos (ej: 2000 = $20.00)
    
    @SerializedName("currency")
    val currency: String = "usd", // Moneda (usd, eur, clp, etc.)
    
    @SerializedName("metadata")
    val metadata: Map<String, String> = emptyMap(), // Datos adicionales
    
    @SerializedName("customer_email")
    val customerEmail: String? = null,
    
    @SerializedName("description")
    val description: String? = null
)

/**
 * Response del servidor con el client_secret del Payment Intent
 */
data class PaymentIntentResponse(
    @SerializedName("client_secret")
    val clientSecret: String,
    
    @SerializedName("payment_intent_id")
    val paymentIntentId: String,
    
    @SerializedName("amount")
    val amount: Long,
    
    @SerializedName("currency")
    val currency: String,
    
    @SerializedName("status")
    val status: String,
    
    @SerializedName("created")
    val created: Long? = null
)

/**
 * Request para confirmar un pago
 */
data class ConfirmPaymentRequest(
    @SerializedName("payment_intent_id")
    val paymentIntentId: String,
    
    @SerializedName("payment_method_id")
    val paymentMethodId: String? = null,
    
    @SerializedName("order_id")
    val orderId: Int? = null,
    
    @SerializedName("customer_details")
    val customerDetails: Map<String, Any>? = null
)

/**
 * Response de confirmación de pago
 */
data class PaymentConfirmationResponse(
    @SerializedName("payment_intent_id")
    val paymentIntentId: String,
    
    @SerializedName("status")
    val status: String, // succeeded, failed, requires_action, etc.
    
    @SerializedName("amount_received")
    val amountReceived: Long? = null,
    
    @SerializedName("currency")
    val currency: String? = null,
    
    @SerializedName("payment_method")
    val paymentMethod: PaymentMethodInfo? = null,
    
    @SerializedName("error")
    val error: StripeError? = null,
    
    @SerializedName("created_order_id")
    val createdOrderId: Int? = null
)

/**
 * Información del método de pago usado
 */
data class PaymentMethodInfo(
    @SerializedName("id")
    val id: String,
    
    @SerializedName("type")
    val type: String,
    
    @SerializedName("card")
    val card: CardInfo? = null
)

/**
 * Información de la tarjeta (si aplica)
 */
data class CardInfo(
    @SerializedName("brand")
    val brand: String,
    
    @SerializedName("last4")
    val last4: String,
    
    @SerializedName("exp_month")
    val expMonth: Int,
    
    @SerializedName("exp_year")
    val expYear: Int
)

/**
 * Error de Stripe
 */
data class StripeError(
    @SerializedName("type")
    val type: String,
    
    @SerializedName("code")
    val code: String? = null,
    
    @SerializedName("message")
    val message: String,
    
    @SerializedName("param")
    val param: String? = null
)
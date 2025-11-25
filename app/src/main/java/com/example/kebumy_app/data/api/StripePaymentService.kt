package com.example.kebumy_app.data.api

import com.example.kebumy_app.data.models.CreatePaymentIntentRequest
import com.example.kebumy_app.data.models.PaymentIntentResponse
import com.example.kebumy_app.data.models.ConfirmPaymentRequest
import com.example.kebumy_app.data.models.PaymentConfirmationResponse
import retrofit2.Response
import retrofit2.http.*

/**
 * Servicio API para manejar pagos con Stripe
 */
interface StripePaymentService {
    
    /**
     * Crear un Payment Intent en el servidor
     */
    @POST("payments/create-intent")
    suspend fun createPaymentIntent(
        @Header("Authorization") token: String,
        @Body request: CreatePaymentIntentRequest
    ): Response<PaymentIntentResponse>
    
    /**
     * Confirmar el pago después de que el usuario complete la transacción
     */
    @POST("payments/confirm")
    suspend fun confirmPayment(
        @Header("Authorization") token: String,
        @Body request: ConfirmPaymentRequest
    ): Response<PaymentConfirmationResponse>
    
    /**
     * Obtener el estado de un pago
     */
    @GET("payments/{paymentIntentId}/status")
    suspend fun getPaymentStatus(
        @Header("Authorization") token: String,
        @Path("paymentIntentId") paymentIntentId: String
    ): Response<PaymentConfirmationResponse>
}
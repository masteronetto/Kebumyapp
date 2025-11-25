package com.example.kebumy_app.utils

/**
 * Configuración de Stripe para la aplicación
 */
object StripeConfig {
    
    // Test Keys (Usar solo en desarrollo)
    const val STRIPE_PUBLISHABLE_KEY_TEST = "pk_test_..." // Agregar tu clave pública de test
    
    // Production Keys (Usar solo en producción)
    const val STRIPE_PUBLISHABLE_KEY_PROD = "pk_live_..." // Agregar tu clave pública de producción
    
    // Determinar si estamos en modo debug
    private const val IS_DEBUG = true // Cambiar a false en producción
    
    /**
     * Obtiene la clave pública apropiada según el entorno
     */
    fun getPublishableKey(): String {
        return if (IS_DEBUG) {
            STRIPE_PUBLISHABLE_KEY_TEST
        } else {
            STRIPE_PUBLISHABLE_KEY_PROD
        }
    }
    
    /**
     * URLs del servidor backend para crear Payment Intents
     */
    object ServerUrls {
        const val BASE_URL = "https://tu-servidor-backend.com/api/"
        const val CREATE_PAYMENT_INTENT = "payments/create-intent"
        const val CONFIRM_PAYMENT = "payments/confirm"
    }
    
    /**
     * Configuración de tipos de pago soportados
     */
    object PaymentMethods {
        const val CARD = "card"
        const val GOOGLE_PAY = "google_pay"
        const val SEPA_DEBIT = "sepa_debit"
    }
    
    /**
     * Configuración de monedas soportadas
     */
    object Currencies {
        const val USD = "usd"
        const val EUR = "eur"
        const val CLP = "clp" // Peso chileno
    }
}
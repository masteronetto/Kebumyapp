package com.example.kebumy_app.utils

import android.util.Patterns

/**
 * Utilidades para validación de formularios
 * Equivalente a las validaciones de los archivos JS del proyecto web
 */
object ValidationUtils {
    
    /**
     * Validar email
     */
    fun isValidEmail(email: String): Boolean {
        return email.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }
    
    /**
     * Validar password
     */
    fun isValidPassword(password: String): Boolean {
        return password.length >= 6
    }
    
    /**
     * Validar que las contraseñas coincidan
     */
    fun doPasswordsMatch(password: String, confirmPassword: String): Boolean {
        return password == confirmPassword
    }
    
    /**
     * Validar nombre
     */
    fun isValidName(name: String): Boolean {
        return name.isNotEmpty() && name.length >= 2
    }
    
    /**
     * Validar cantidad
     */
    fun isValidQuantity(quantity: String): Boolean {
        return try {
            val qty = quantity.toInt()
            qty > 0
        } catch (e: NumberFormatException) {
            false
        }
    }
    
    /**
     * Validar precio
     */
    fun isValidPrice(price: String): Boolean {
        return try {
            val priceValue = price.toDouble()
            priceValue > 0
        } catch (e: NumberFormatException) {
            false
        }
    }
}
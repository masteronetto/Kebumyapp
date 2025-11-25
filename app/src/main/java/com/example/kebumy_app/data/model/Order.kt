package com.example.kebumy_app.data.model

data class Order(
    val id: String,
    val date: String,
    val status: String,
    val total: Double,
    val items: Int,
    val trackingNumber: String? = null
) {
    fun getStatusColor(): String {
        return when (status.lowercase()) {
            "entregado" -> "#4CAF50"
            "en camino" -> "#2196F3"
            "procesando" -> "#FF9800"
            "cancelado" -> "#F44336"
            else -> "#757575"
        }
    }
    
    fun getStatusIcon(): String {
        return when (status.lowercase()) {
            "entregado" -> "✅"
            "en camino" -> "🚚"
            "procesando" -> "⏳"
            "cancelado" -> "❌"
            else -> "📦"
        }
    }
}
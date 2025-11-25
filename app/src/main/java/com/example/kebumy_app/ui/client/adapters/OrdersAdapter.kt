package com.example.kebumy_app.ui.client.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.model.Order
import com.google.android.material.card.MaterialCardView
import java.text.NumberFormat
import java.util.*

class OrdersAdapter(
    private val orders: List<Order>,
    private val onOrderClick: (Order) -> Unit
) : RecyclerView.Adapter<OrdersAdapter.OrderViewHolder>() {

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))

    class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val cardView: MaterialCardView = itemView.findViewById(R.id.cardOrder)
        val textOrderNumber: TextView = itemView.findViewById(R.id.textOrderNumber)
        val textOrderDate: TextView = itemView.findViewById(R.id.textOrderDate)
        val textOrderStatus: TextView = itemView.findViewById(R.id.textOrderStatus)
        val textOrderTotal: TextView = itemView.findViewById(R.id.textOrderTotal)
        val textOrderItems: TextView = itemView.findViewById(R.id.textOrderItems)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]
        
        with(holder) {
            textOrderNumber.text = "Pedido #${order.id}"
            textOrderDate.text = formatDate(order.date)
            textOrderStatus.text = "${order.getStatusIcon()} ${order.status}"
            textOrderTotal.text = currencyFormat.format(order.total)
            textOrderItems.text = "${order.items} artículo${if (order.items > 1) "s" else ""}"
            
            // Configurar color del estado
            val statusColor = android.graphics.Color.parseColor(order.getStatusColor())
            textOrderStatus.setTextColor(statusColor)
            
            cardView.setOnClickListener {
                onOrderClick(order)
            }
        }
    }

    override fun getItemCount() = orders.size
    
    private fun formatDate(dateString: String): String {
        // Formatear fecha de forma simple
        // TODO: Implementar formateo de fecha más sofisticado si es necesario
        return dateString
    }
}
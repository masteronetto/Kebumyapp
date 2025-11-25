package com.example.kebumy_app.ui.admin.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.Order
import com.example.kebumy_app.databinding.ItemAdminOrderBinding

/**
 * Adapter para la lista de órdenes en la vista de administrador
 */
class AdminOrdersAdapter(
    private var orders: List<Order>,
    private val onAcceptClick: (Order) -> Unit,
    private val onRejectClick: (Order) -> Unit,
    private val onMarkDeliveredClick: (Order) -> Unit,
    private val onViewDetailsClick: (Order) -> Unit
) : RecyclerView.Adapter<AdminOrdersAdapter.OrderViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemAdminOrderBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(orders[position])
    }

    override fun getItemCount(): Int = orders.size

    /**
     * Actualizar lista de órdenes (para filtros)
     */
    fun updateOrders(newOrders: List<Order>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = orders.size
            override fun getNewListSize() = newOrders.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                orders[oldItemPosition].id == newOrders[newItemPosition].id
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int) =
                orders[oldItemPosition] == newOrders[newItemPosition]
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        orders = newOrders
        diffResult.dispatchUpdatesTo(this)
    }

    inner class OrderViewHolder(private val binding: ItemAdminOrderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(order: Order) {
            binding.apply {
                // Información básica
                tvOrderId.text = "Orden #${order.id}"
                tvCustomerName.text = order.userName ?: "Cliente desconocido"
                tvCustomerEmail.text = order.userEmail ?: ""
                tvOrderDate.text = order.orderDate
                tvOrderStatus.text = order.status
                
                // Totales
                tvPurchaseTotal.text = "$${order.purchaseTotal}"
                tvShippingTotal.text = "$${order.shippingTotal}"
                val finalTotal = order.totalFinal ?: (order.purchaseTotal + order.shippingTotal)
                tvFinalTotal.text = "$${finalTotal}"
                
                // Color del estado (normalizar a lowercase para comparar)
                val statusLower = order.status.lowercase()
                val statusColor = when (statusLower) {
                    "pendiente", "pending" -> R.color.warning
                    "en proceso", "processing" -> R.color.info
                    "entregado", "delivered" -> R.color.success
                    "rechazado", "rejected" -> R.color.error
                    else -> R.color.text_secondary
                }
                tvOrderStatus.setTextColor(ContextCompat.getColor(itemView.context, statusColor))
                
                // Color de fondo de la card según estado
                val cardColor = when (statusLower) {
                    "pendiente", "pending" -> R.color.warning_light
                    "en proceso", "processing" -> R.color.info_light
                    "entregado", "delivered" -> R.color.success_light
                    "rechazado", "rejected" -> R.color.error_light
                    else -> R.color.surface
                }
                root.setCardBackgroundColor(ContextCompat.getColor(itemView.context, cardColor))
                
                // Configurar botones según el estado
                configureButtons(order)
                
                // Click en toda la card para ver detalles
                root.setOnClickListener { onViewDetailsClick(order) }
            }
        }
        
        private fun configureButtons(order: Order) {
            binding.apply {
                val statusLower = order.status.lowercase()
                when (statusLower) {
                    "pendiente", "pending" -> {
                        // Mostrar botones de aceptar y rechazar
                        btnAccept.visibility = View.VISIBLE
                        btnReject.visibility = View.VISIBLE
                        btnMarkDelivered.visibility = View.GONE
                        
                        btnAccept.setOnClickListener { onAcceptClick(order) }
                        btnReject.setOnClickListener { onRejectClick(order) }
                    }
                    "en proceso", "processing" -> {
                        // Mostrar solo botón de marcar como entregado
                        btnAccept.visibility = View.GONE
                        btnReject.visibility = View.GONE
                        btnMarkDelivered.visibility = View.VISIBLE
                        
                        btnMarkDelivered.setOnClickListener { onMarkDeliveredClick(order) }
                    }
                    "entregado", "delivered", "rechazado", "rejected" -> {
                        // No mostrar botones de acción
                        btnAccept.visibility = View.GONE
                        btnReject.visibility = View.GONE
                        btnMarkDelivered.visibility = View.GONE
                    }
                }
                
                // Botón de detalles siempre visible
                btnViewDetails.setOnClickListener { onViewDetailsClick(order) }
            }
        }
    }
}
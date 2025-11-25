package com.example.kebumy_app.ui.client.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.Order
import com.example.kebumy_app.databinding.ItemClientOrderBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ClientOrdersAdapter(
    private val onOrderClick: ((Order) -> Unit)? = null
) : RecyclerView.Adapter<ClientOrdersAdapter.OrderViewHolder>() {
    
    private var orders = listOf<Order>()
    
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
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemClientOrderBinding.inflate(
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
    
    inner class OrderViewHolder(
        private val binding: ItemClientOrderBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        private val numberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
        private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        
        fun bind(order: Order) {
            binding.apply {
                tvOrderId.text = "#${order.id}"
                tvOrderDate.text = dateFormat.format(Date(order.createdAt))
                tvOrderTotal.text = numberFormat.format(order.totalFinal ?: order.purchaseTotal)
                tvOrderStatus.text = order.status
                
                // Configurar color del estado
                val statusColor = when (order.status.lowercase()) {
                    "pendiente" -> R.color.warning
                    "confirmado", "pagado" -> R.color.success
                    "enviado" -> R.color.info
                    "cancelado", "rechazado" -> R.color.error
                    else -> R.color.text_secondary
                }
                
                tvOrderStatus.setTextColor(binding.root.context.getColor(statusColor))
                
                // Mostrar información de los productos
                val itemCount = order.orderDetails?.size ?: 0
                val firstProduct = order.orderDetails?.firstOrNull()
                
                if (itemCount > 0 && firstProduct != null) {
                    if (itemCount == 1) {
                        // Mostrar producto único con cantidad si es mayor a 1
                        val quantity = firstProduct.quantity ?: 1
                        tvOrderItems.text = if (quantity > 1) {
                            "${firstProduct.productName ?: "Producto"} (x${quantity})"
                        } else {
                            firstProduct.productName ?: "Producto"
                        }
                    } else {
                        // Mostrar primer producto con cantidad y cantidad de productos adicionales
                        val quantity = firstProduct.quantity ?: 1
                        val firstProductText = if (quantity > 1) {
                            "${firstProduct.productName ?: "Producto"} (x${quantity})"
                        } else {
                            firstProduct.productName ?: "Producto"
                        }
                        tvOrderItems.text = "$firstProductText y ${itemCount - 1} más"
                    }
                } else {
                    tvOrderItems.text = "Sin detalles"
                }
                
                // Configurar click listener
                root.setOnClickListener {
                    onOrderClick?.invoke(order)
                }
            }
        }
    }
}
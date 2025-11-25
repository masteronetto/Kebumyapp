package com.example.kebumy_app.ui.client.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.Order
import com.example.kebumy_app.data.repository.OrderRepository
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.ui.client.adapters.ClientOrdersAdapter
import com.google.android.material.progressindicator.CircularProgressIndicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ClientOrdersFragment : Fragment() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var ordersAdapter: ClientOrdersAdapter
    private lateinit var progressIndicator: CircularProgressIndicator
    private lateinit var shimmerOrders: View
    private lateinit var orderRepository: OrderRepository
    private lateinit var preferencesManager: PreferencesManager
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_client_orders, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        initRepository()
        setupRecyclerView()
        loadOrders()
    }
    
    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.recyclerViewOrders)
        progressIndicator = view.findViewById(R.id.progressIndicator)
        shimmerOrders = view.findViewById(R.id.shimmer_orders)
    }
    
    private fun initRepository() {
        preferencesManager = PreferencesManager(requireContext())
        orderRepository = OrderRepository(requireContext(), preferencesManager)
    }
    
    private fun setupRecyclerView() {
        ordersAdapter = ClientOrdersAdapter { order ->
            // Manejar click en pedido (ver detalles)
            showOrderDetails(order)
        }
        
        recyclerView.apply {
            adapter = ordersAdapter
            layoutManager = LinearLayoutManager(context)
        }
    }
    
    private fun loadOrders() {
        shimmerOrders.visibility = View.VISIBLE
        recyclerView.visibility = View.GONE
        progressIndicator.visibility = View.GONE
        viewLifecycleOwner.lifecycleScope.launch {
            val startTime = System.currentTimeMillis()
            try {
                val result = orderRepository.getUserOrders()
                shimmerOrders.visibility = View.GONE
                progressIndicator.visibility = View.GONE
                if (!isAdded) return@launch
                result.onSuccess { ordersList ->
                    val enrichedOrders = enrichOrdersWithCurrentUserData(ordersList)
                    ordersAdapter.updateOrders(enrichedOrders)
                    android.util.Log.d("ClientOrdersFragment", "⏱️ Tiempo total loadOrders: ${System.currentTimeMillis() - startTime} ms")
                    if (ordersList.isEmpty()) {
                        showEmptyState()
                    } else {
                        recyclerView.visibility = View.VISIBLE
                    }
                }.onFailure { error ->
                    showError("Error al cargar pedidos: ${error.message}")
                }
            } catch (e: CancellationException) {
                shimmerOrders.visibility = View.GONE
                progressIndicator.visibility = View.GONE
                // Log opcional: Log.d("ClientOrdersFragment", "Carga de pedidos cancelada")
            } catch (e: Exception) {
                shimmerOrders.visibility = View.GONE
                progressIndicator.visibility = View.GONE
                if (!isAdded) return@launch
                showError("Error inesperado: ${e.message}")
            }
        }
    }
    
    /**
     * Forzar recarga de pedidos limpiando caché
     */
    fun refreshOrders() {
        orderRepository.clearOrdersCache()
        loadOrders()
    }
    
    private fun showOrderDetails(order: Order) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_order_details, null)
        
        // Referencias a las vistas
        val tvOrderId = dialogView.findViewById<TextView>(R.id.tv_order_id)
        val tvCustomerName = dialogView.findViewById<TextView>(R.id.tv_customer_name)
        val tvCustomerEmail = dialogView.findViewById<TextView>(R.id.tv_customer_email)
        val tvOrderDate = dialogView.findViewById<TextView>(R.id.tv_order_date)
        val tvOrderStatus = dialogView.findViewById<TextView>(R.id.tv_order_status)
        val tvShippingTotal = dialogView.findViewById<TextView>(R.id.tv_shipping_total)
        val tvPurchaseTotal = dialogView.findViewById<TextView>(R.id.tv_purchase_total)
        val tvTotalFinal = dialogView.findViewById<TextView>(R.id.tv_total_final)
        val tvDeliveryAddress = dialogView.findViewById<TextView>(R.id.tv_delivery_address)
        val tvDeliveryPhone = dialogView.findViewById<TextView>(R.id.tv_delivery_phone)
        val tvOrderNotes = dialogView.findViewById<TextView>(R.id.tv_order_notes)
        
        // Configurar datos
        tvOrderId.text = "Orden #${order.id}"
        tvCustomerName.text = order.userName ?: "Usuario"
        tvCustomerEmail.text = order.userEmail ?: "No disponible"
        tvOrderDate.text = order.orderDate
        
        // Estado con formato y color
        val statusText = when (order.status.lowercase()) {
            "pending" -> "⏳ Pendiente"
            "processing" -> "🔄 En proceso"
            "delivered" -> "✅ Entregado"
            "rejected" -> "❌ Rechazado"
            else -> order.status
        }
        tvOrderStatus.text = statusText
        
        val statusColor = when (order.status.lowercase()) {
            "pending" -> R.color.warning
            "processing" -> R.color.info
            "delivered" -> R.color.success
            "rejected" -> R.color.error
            else -> R.color.text_secondary
        }
        tvOrderStatus.setTextColor(ContextCompat.getColor(requireContext(), statusColor))
        
        // Totales
        tvShippingTotal.text = "$${order.shippingTotal}"
        tvPurchaseTotal.text = "$${order.purchaseTotal}"
        val finalTotal = order.totalFinal ?: (order.purchaseTotal + order.shippingTotal)
        tvTotalFinal.text = "$${finalTotal}"
        
        // Información de entrega
        tvDeliveryAddress.text = order.deliveryAddress ?: "No especificada"
        tvDeliveryPhone.text = order.deliveryPhone ?: "No especificado"
        
        // Notas
        tvOrderNotes.text = order.notes?.takeIf { it.isNotBlank() } ?: "Sin notas adicionales"
        
        // Mostrar diálogo
        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Cerrar", null)
            .create()
            .show()
    }
    
    private fun showEmptyState() {
        shimmerOrders.visibility = View.GONE
        recyclerView.visibility = View.GONE
        Toast.makeText(context, "No tienes pedidos realizados", Toast.LENGTH_SHORT).show()
    }
    
    /**
     * Enriquecer órdenes con datos del usuario actual
     */
    private fun enrichOrdersWithCurrentUserData(orders: List<Order>): List<Order> {
        val currentUser = preferencesManager.getLoggedInUser()
        
        if (currentUser == null) {
            return orders
        }
        
        // Actualizar cada orden con los datos del usuario actual
        return orders.map { order ->
            order.copy(
                userName = currentUser.name,
                userEmail = currentUser.email
            )
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}
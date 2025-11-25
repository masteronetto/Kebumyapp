package com.example.kebumy_app.ui.admin.fragments

import android.os.Bundle
import android.util.Log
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
import com.example.kebumy_app.R
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.Order
import com.example.kebumy_app.data.models.OrderStatus
import com.example.kebumy_app.data.models.User
import com.example.kebumy_app.data.models.AccountEvent
import com.example.kebumy_app.data.repository.OrderRepository
import com.example.kebumy_app.databinding.FragmentAdminOrdersBinding
import com.example.kebumy_app.ui.admin.adapters.AdminOrdersAdapter
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

/**
 * Fragment de gestión de órdenes para administradores
 * Equivalente a la gestión de órdenes en vista_administrador.html del proyecto web
 */
class AdminOrdersFragment : Fragment() {
        // Job references for managing concurrent coroutines
        private var loadOrdersJob: Job? = null
        private var updateOrderStatusJob: Job? = null
    
    private var _binding: FragmentAdminOrdersBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var orderRepository: OrderRepository
    private lateinit var ordersAdapter: AdminOrdersAdapter
    private val orders = mutableListOf<Order>()
    private val allOrders = mutableListOf<Order>() // Lista completa sin filtrar
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        preferencesManager = PreferencesManager(requireContext())
        orderRepository = OrderRepository(requireContext(), preferencesManager)
        
        setupViews()
        setupRecyclerView()
        loadOrders()
    }
    
    /**
     * Configurar vistas
     */
    private fun setupViews() {
        // Swipe refresh
        binding.swipeRefresh.setOnRefreshListener {
            loadOrders()
        }
        
        // Filtros de estado
        binding.chipAll.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterOrders("all")
        }
        
        binding.chipPending.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterOrders("pending")
        }
        
        binding.chipInProcess.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterOrders("processing")
        }
        
        binding.chipDelivered.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterOrders("delivered")
        }
        
        binding.chipRejected.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) filterOrders("rejected")
        }
    }
    
    /**
     * Configurar RecyclerView
     */
    private fun setupRecyclerView() {
        ordersAdapter = AdminOrdersAdapter(
            orders = orders,
            onAcceptClick = { order -> updateOrderStatus(order, OrderStatus.EN_PROCESO) },
            onRejectClick = { order -> showRejectConfirmation(order) },
            onMarkDeliveredClick = { order -> updateOrderStatus(order, OrderStatus.ENTREGADO) },
            onViewDetailsClick = { order -> showOrderDetails(order) }
        )
        
        binding.recyclerViewOrders.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = ordersAdapter
        }
    }
    
    /**
     * Cargar órdenes
     */
    private fun loadOrders() {
        binding.swipeRefresh.isRefreshing = true

        // Cancel previous job if running
        loadOrdersJob?.cancel()
        loadOrdersJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = orderRepository.getAllOrders()

                result.fold(
                    onSuccess = { ordersList ->
                        orders.clear()
                        orders.addAll(ordersList)
                        allOrders.clear()
                        allOrders.addAll(ordersList)

                        // Enriquecer órdenes con datos del usuario y esperar a que termine
                        enrichOrdersWithUserData()

                        // Solo después de enriquecer, actualizar UI
                        binding.emptyView.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
                        binding.recyclerViewOrders.visibility = if (orders.isEmpty()) View.GONE else View.VISIBLE
                        updateCounters()
                        ordersAdapter.updateOrders(orders)
                    },
                    onFailure = { exception ->
                        showError("Error al cargar órdenes: ${exception.message}")
                    }
                )
            } catch (e: Exception) {
                showError("Error al cargar órdenes: ${e.message}")
            } finally {
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }
    
    /**
     * Filtrar órdenes por estado
     */
    private fun filterOrders(status: String) {
        val filteredOrders = if (status == "all") {
            allOrders
        } else {
            allOrders.filter { it.status.equals(status, ignoreCase = true) }
        }
        ordersAdapter.updateOrders(filteredOrders)
    }
    
    /**
     * Actualizar contadores
     */
    private fun updateCounters() {
        val allCount = orders.size
        val pendingCount = orders.count { it.status.equals("pending", ignoreCase = true) }
        val inProcessCount = orders.count { it.status.equals("processing", ignoreCase = true) }
        val deliveredCount = orders.count { it.status.equals("delivered", ignoreCase = true) }
        val rejectedCount = orders.count { it.status.equals("rejected", ignoreCase = true) }
        
        binding.chipAll.text = "Todos ($allCount)"
        binding.chipPending.text = "Pendientes ($pendingCount)"
        binding.chipInProcess.text = "En proceso ($inProcessCount)"
        binding.chipDelivered.text = "Entregados ($deliveredCount)"
        binding.chipRejected.text = "Rechazados ($rejectedCount)"
    }
    
    /**
     * Actualizar estado de orden
     */
    private fun updateOrderStatus(order: Order, status: OrderStatus) {
        // Cancel previous update job if running
        updateOrderStatusJob?.cancel()
        updateOrderStatusJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val result = orderRepository.updateOrderStatus(order.id, status.value)

                result.fold(
                    onSuccess = {
                        Toast.makeText(requireContext(), "Estado actualizado exitosamente", Toast.LENGTH_SHORT).show()
                        loadOrders() // Recargar después de actualizar
                    },
                    onFailure = { exception ->
                        showError("Error al actualizar estado: ${exception.message}")
                    }
                )
            } catch (e: Exception) {
                showError("Error al actualizar orden: ${e.message}")
            }
        }
    }
    
    /**
     * Mostrar confirmación de rechazo
     */
    private fun showRejectConfirmation(order: Order) {
        AlertDialog.Builder(requireContext())
            .setTitle("Rechazar Orden")
            .setMessage("¿Estás seguro que deseas rechazar la orden #${order.id}?")
            .setPositiveButton("Sí") { _, _ ->
                updateOrderStatus(order, OrderStatus.RECHAZADO)
            }
            .setNegativeButton("No", null)
            .show()
    }
    
    /**
     * Mostrar detalles de la orden con diseño mejorado
     */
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
        val cardDeliveryInfo = dialogView.findViewById<View>(R.id.card_delivery_info)
        val cardNotes = dialogView.findViewById<View>(R.id.card_notes)
        
        // Llenar datos
        tvOrderId.text = "Orden #${order.id}"
        tvCustomerName.text = order.userName ?: "Cliente #${order.userId}"
        tvCustomerEmail.text = order.userEmail ?: "No disponible"
        tvOrderDate.text = order.orderDate
        tvOrderStatus.text = order.status
        
        // Configurar color del estado
        val statusColor = when (order.status) {
            "pending" -> ContextCompat.getColor(requireContext(), R.color.status_pending)
            "confirmed", "processing" -> ContextCompat.getColor(requireContext(), R.color.status_processing)
            "delivered" -> ContextCompat.getColor(requireContext(), R.color.status_delivered)
            "cancelled" -> ContextCompat.getColor(requireContext(), R.color.status_rejected)
            else -> ContextCompat.getColor(requireContext(), R.color.text_secondary)
        }
        tvOrderStatus.setTextColor(statusColor)
        
        tvShippingTotal.text = "$${order.shippingTotal}"
        tvPurchaseTotal.text = "$${order.purchaseTotal}"
        tvTotalFinal.text = "$${order.shippingTotal + order.purchaseTotal}"
        
        tvDeliveryAddress.text = order.deliveryAddress ?: "No especificada"
        tvDeliveryPhone.text = order.deliveryPhone ?: "No especificado"
        tvOrderNotes.text = order.notes ?: "Sin notas"
        
        // Mostrar/ocultar secciones según disponibilidad
        if (order.deliveryAddress.isNullOrEmpty() && order.deliveryPhone.isNullOrEmpty()) {
            cardDeliveryInfo.visibility = View.GONE
        }
        
        if (order.notes.isNullOrEmpty()) {
            cardNotes.visibility = View.GONE
        }
        
        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Cerrar", null)
            .show()
    }
    
    /**
     * Enriquece las órdenes con datos del usuario usando el endpoint admin_users
     */
    private suspend fun enrichOrdersWithUserData() {
        val token = preferencesManager.getAuthToken()
        if (token == null) {
            Log.w("AdminOrdersFragment", "Token no disponible")
            return
        }
        
        try {
            Log.d("AdminOrdersFragment", "🔍 Obteniendo todos los usuarios desde admin_users")
            
            // Obtener todos los usuarios desde el endpoint personalizado admin_users
            when (val usersResult = safeApiCall { 
                ApiClient.userService.getAllUsers("Bearer $token") 
            }) {
                is ApiResult.Success -> {
                    val allUsers = usersResult.data
                    Log.d("AdminOrdersFragment", "✅ Usuarios obtenidos: ${allUsers.size} usuarios")
                    
                    // Mapear usuarios por ID para fácil acceso
                    val userMap = mutableMapOf<Int, User>()
                    allUsers.forEach { user ->
                        userMap[user.id] = user
                        Log.d("AdminOrdersFragment", "👤 Usuario mapeado: ID=${user.id}, Nombre=${user.name}")
                    }
                    
                    // Actualizar órdenes con información del usuario
                    orders.forEach { order ->
                        val user = userMap[order.userId]
                        if (user != null) {
                            // Crear nuevo objeto Order con datos del usuario
                            val updatedOrder = order.copy(
                                userName = user.name,
                                userEmail = user.email
                            )
                            // Reemplazar la orden en la lista
                            val index = orders.indexOf(order)
                            if (index != -1) {
                                orders[index] = updatedOrder
                            }
                            Log.d("AdminOrdersFragment", "✅ Orden ${order.id} actualizada con usuario: ${user.name}")
                        } else {
                            Log.w("AdminOrdersFragment", "⚠️ Usuario no encontrado para order.userId=${order.userId}")
                        }
                    }
                    
                    // Notificar al adapter
                    ordersAdapter.notifyDataSetChanged()
                    return
                }
                is ApiResult.Error -> {
                    Log.w("AdminOrdersFragment", "❌ Error obteniendo usuarios: ${usersResult.message}")
                }
                else -> {
                    Log.d("AdminOrdersFragment", "🔄 Cargando usuarios...")
                }
            }
            
            Log.d("AdminOrdersFragment", "📝 No se pudieron obtener datos de usuario")
            
        } catch (e: Exception) {
            Log.w("AdminOrdersFragment", "Error al cargar usuarios: ${e.message}")
            Log.d("AdminOrdersFragment", "📝 Manteniendo datos originales de órdenes")
        }
    }
    
    /**
     * Extraer datos de usuario desde eventos de cuenta
     */
    private fun extractUserDataFromEvents(events: List<AccountEvent>) {
        val userMap = mutableMapOf<Int, Pair<String, String>>()
        
        // Extraer usuarios únicos de los eventos
        events.filter { it.userName != null }
            .distinctBy { it.userId }
            .forEach { event ->
                userMap[event.userId] = Pair(
                    event.userName ?: "Usuario ${event.userId}",
                    "usuario${event.userId}@kebumy.com"
                )
            }
        
        if (userMap.isNotEmpty()) {
            Log.d("AdminOrdersFragment", "📊 Usuarios extraídos de eventos: ${userMap.size}")
            // Agregar nombres de fallback para usuarios no encontrados
            addFallbackNames(userMap)
        } else {
            Log.d("AdminOrdersFragment", "📝 Sin datos de usuario en eventos, manteniendo datos originales")
        }
    }
    
    /**
     * Agregar nombres de usuarios reales al mapa (NO agregar fallbacks ficticios)
     */
    private fun addFallbackNames(userMap: MutableMap<Int, Pair<String, String>>) {
        // NO agregar usuarios ficticios - solo trabajar con datos reales
        Log.d("AdminOrdersFragment", "✨ Usando solo datos reales de usuario: ${userMap.size} usuarios mapeados")
        
        // Notificar al adapter que se actualizaron los datos
        ordersAdapter.notifyDataSetChanged()
    }
    
    /**
     * Mostrar mensaje de error
     */
    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        // Cancel jobs to avoid leaks and cancellation errors
        loadOrdersJob?.cancel()
        updateOrderStatusJob?.cancel()
        _binding = null
    }
}
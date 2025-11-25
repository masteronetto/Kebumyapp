package com.example.kebumy_app.ui.admin.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.kebumy_app.R
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.databinding.FragmentAdminDashboardBinding
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/**
 * Fragment del Dashboard del Administrador
 * Equivalente al dashboard en vista_administrador.html
 */
class AdminDashboardFragment : Fragment() {
    
    private var _binding: FragmentAdminDashboardBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var preferencesManager: PreferencesManager
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        preferencesManager = PreferencesManager(requireContext())
        
        setupViews()
        loadDashboardData()
    }
    
    /**
     * Configurar vistas
     */
    private fun setupViews() {
        // Configurar swipe refresh
        binding.swipeRefresh.setOnRefreshListener {
            loadDashboardData()
        }
    }
    
    /**
     * Cargar datos del dashboard
     */
    private fun loadDashboardData() {
        _binding?.swipeRefresh?.isRefreshing = true
        
        lifecycleScope.launch {
            try {
                val token = preferencesManager.getAuthToken()
                if (token != null) {
                    // Cargar datos desde diferentes endpoints y calcular estadísticas
                    val productsDeferred = async { 
                        safeApiCall { ApiClient.ecommerceService.getProducts() }
                    }
                    val ordersDeferred = async { 
                        safeApiCall { ApiClient.orderService.getAllOrders("Bearer $token") }
                    }
                    val usersDeferred = async { 
                        safeApiCall { ApiClient.userService.getAllUsers("Bearer $token") }
                    }
                    
                    val productsResult = productsDeferred.await()
                    val ordersResult = ordersDeferred.await()
                    val usersResult = usersDeferred.await()
                    
                    // Verificar que el binding aún existe antes de actualizar UI
                    _binding?.let { binding ->
                        // Procesar productos
                        when (productsResult) {
                            is ApiResult.Success -> {
                                binding.tvTotalProducts.text = productsResult.data.size.toString()
                            }
                            is ApiResult.Error -> {
                                binding.tvTotalProducts.text = "0"
                            }
                            else -> {
                                binding.tvTotalProducts.text = "0"
                            }
                        }
                        
                        // Procesar órdenes
                        when (ordersResult) {
                            is ApiResult.Success -> {
                                val orders = ordersResult.data
                                binding.tvTotalOrders.text = orders.size.toString()
                                
                                // Contar órdenes pendientes
                                val pendingOrders = orders.count { 
                                    it.status.equals("pending", ignoreCase = true) || 
                                    it.status.equals("pendiente", ignoreCase = true) 
                                }
                                binding.tvPendingOrders.text = pendingOrders.toString()
                                
                                // Calcular ingresos totales (purchase_total + shipping_total)
                                val totalRevenue = orders.sumOf { it.purchaseTotal + it.shippingTotal }
                                binding.tvTotalRevenue.text = "$$totalRevenue"
                            }
                            is ApiResult.Error -> {
                                binding.tvTotalOrders.text = "0"
                                binding.tvPendingOrders.text = "0"
                                binding.tvTotalRevenue.text = "$0"
                            }
                            else -> {
                                binding.tvTotalOrders.text = "0"
                                binding.tvPendingOrders.text = "0"
                                binding.tvTotalRevenue.text = "$0"
                            }
                        }
                        
                        // Procesar usuarios
                        when (usersResult) {
                            is ApiResult.Success -> {
                                binding.tvTotalUsers.text = usersResult.data.size.toString()
                            }
                            is ApiResult.Error -> {
                                binding.tvTotalUsers.text = "0"
                            }
                            else -> {
                                binding.tvTotalUsers.text = "0"
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                // Solo mostrar error si el fragmento aún está activo
                if (_binding != null) {
                    showError("Error al cargar datos: ${e.message}")
                }
            } finally {
                _binding?.swipeRefresh?.isRefreshing = false
            }
        }
    }
    
    /**
     * Mostrar error
     */
    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
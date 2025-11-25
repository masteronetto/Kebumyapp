package com.example.kebumy_app.ui.client.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.kebumy_app.R
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.repository.OrderRepository
import com.example.kebumy_app.ui.auth.LoginActivity
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class ClientProfileFragment : Fragment() {
    
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var orderRepository: OrderRepository
    private lateinit var textUserName: TextView
    private lateinit var textUserEmail: TextView
    private lateinit var textOrdersCount: TextView
        // private lateinit var buttonLogout: MaterialButton
    
    // Opciones del menú
    private lateinit var layoutEditProfile: LinearLayout
    private lateinit var layoutAddresses: LinearLayout
    private lateinit var layoutPaymentMethods: LinearLayout
    private lateinit var layoutNotifications: LinearLayout
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_client_profile, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        preferencesManager = PreferencesManager(requireContext())
        orderRepository = OrderRepository(requireContext(), preferencesManager)
        initViews(view)
        setupClickListeners()
        loadUserInfo()
        loadOrdersCount()
    }
    
    private fun initViews(view: View) {
        textUserName = view.findViewById(R.id.textUserName)
        textUserEmail = view.findViewById(R.id.textUserEmail)
        textOrdersCount = view.findViewById(R.id.textOrdersCount)
        
        // Opciones del menú
        layoutEditProfile = view.findViewById(R.id.layoutEditProfile)
        layoutAddresses = view.findViewById(R.id.layoutAddresses)
        layoutPaymentMethods = view.findViewById(R.id.layoutPaymentMethods)
        layoutNotifications = view.findViewById(R.id.layoutNotifications)
    }
    
    private fun setupClickListeners() {
        
        layoutEditProfile.setOnClickListener {
            Toast.makeText(context, "Próximamente: Editar perfil", Toast.LENGTH_SHORT).show()
        }
        
        layoutAddresses.setOnClickListener {
            Toast.makeText(context, "Próximamente: Gestión de direcciones", Toast.LENGTH_SHORT).show()
        }
        
        layoutPaymentMethods.setOnClickListener {
            Toast.makeText(context, "Próximamente: Métodos de pago", Toast.LENGTH_SHORT).show()
        }
        
        layoutNotifications.setOnClickListener {
            Toast.makeText(context, "Próximamente: Configuración de notificaciones", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun loadUserInfo() {
        // Cargar información del usuario desde preferences de forma segura
        try {
            val user = preferencesManager.getLoggedInUser()
            val userEmail = user?.email ?: "usuario@email.com"
            val userName = user?.name ?: "Usuario"
            
            textUserName.text = userName
            textUserEmail.text = userEmail
        } catch (e: Exception) {
            // Valores por defecto si hay error
            textUserName.text = "Usuario"
            textUserEmail.text = "usuario@email.com"
        }
    }
    
    private fun loadOrdersCount() {
        lifecycleScope.launch {
            val startTime = System.currentTimeMillis()
            try {
                val result = orderRepository.getUserOrders()
                result.onSuccess { orders ->
                    textOrdersCount.text = orders.size.toString()
                    android.util.Log.d("ClientProfileFragment", "⏱️ Tiempo total loadOrdersCount: ${System.currentTimeMillis() - startTime} ms")
                }.onFailure { error ->
                    // En caso de error, mostrar 0
                    textOrdersCount.text = "0"
                }
            } catch (e: Exception) {
                // En caso de excepción, mostrar 0
                textOrdersCount.text = "0"
            }
        }
    }
    
    private fun performLogout() {
        // Limpiar datos del usuario
        preferencesManager.logout()
        
        // Redirigir al login
        val intent = Intent(requireContext(), LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        requireActivity().finish()
    }
}
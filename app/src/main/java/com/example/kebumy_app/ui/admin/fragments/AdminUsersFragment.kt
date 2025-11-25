package com.example.kebumy_app.ui.admin.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.kebumy_app.R
import com.example.kebumy_app.data.api.ApiClient
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.api.safeApiCall
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.RegisterRequest
import com.example.kebumy_app.data.models.CreateUserRequest
import com.example.kebumy_app.data.models.UpdateUserRequest
import com.example.kebumy_app.data.models.DeleteUserRequest
import com.example.kebumy_app.data.models.User
import com.example.kebumy_app.data.models.AccountEvent
import com.example.kebumy_app.databinding.FragmentAdminUsersBinding
import com.example.kebumy_app.databinding.DialogAddEditUserBinding
import com.example.kebumy_app.ui.admin.adapters.AdminUsersAdapter
import com.example.kebumy_app.utils.ValidationUtils
import kotlinx.coroutines.launch

/**
 * Fragment de gestión de usuarios para administradores
 * Equivalente a usuarios.html y agregar_usuario_admin.html del proyecto web
 */
class AdminUsersFragment : Fragment() {
    
    companion object {
        private const val TAG = "AdminUsersFragment"
    }
    
    private var _binding: FragmentAdminUsersBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var usersAdapter: AdminUsersAdapter
    private val users = mutableListOf<User>()
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdminUsersBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        preferencesManager = PreferencesManager(requireContext())
        
        setupViews()
        setupRecyclerView()
        loadUsers()
    }
    
    /**
     * Configurar vistas
     */
    private fun setupViews() {
        // Botón agregar usuario
        binding.fabAddUser.setOnClickListener {
            showAddEditUserDialog()
        }
        
        // Swipe refresh
        binding.swipeRefresh.setOnRefreshListener {
            loadUsers()
        }
        
        // Búsqueda
        binding.searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                searchUsers(query)
                return true
            }
            
            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText.isNullOrEmpty()) {
                    loadUsers()
                }
                return true
            }
        })
    }
    
    /**
     * Configurar RecyclerView
     */
    private fun setupRecyclerView() {
        usersAdapter = AdminUsersAdapter(
            onEditClick = { user -> showAddEditUserDialog(user) },
            onDeleteClick = { user -> showDeleteConfirmation(user) },
            onToggleStatusClick = { user -> toggleUserStatus(user) }
        )
        
        binding.recyclerViewUsers.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = usersAdapter
        }
    }
    
    /**
     * Cargar usuarios
     */
    private fun loadUsers() {
        binding.swipeRefresh.isRefreshing = true
        
        lifecycleScope.launch {
            val token = preferencesManager.getAuthToken()
            if (token != null) {
                Log.d(TAG, "Cargando usuarios con token: ${token.take(20)}...")
                
                // Usar el nuevo endpoint personalizado de admin
                when (val result = safeApiCall { ApiClient.userService.getAllUsers("Bearer $token") }) {
                    is ApiResult.Success -> {
                        val usersList = result.data as? List<User>
                        if (usersList != null && usersList.isNotEmpty()) {
                            Log.d(TAG, "✅ Usuarios obtenidos exitosamente: ${usersList.size} usuarios")
                                usersAdapter.updateUsers(usersList)
                            updateUserCount()
                            
                            // Mostrar lista
                            binding.emptyView.visibility = View.GONE
                            binding.recyclerViewUsers.visibility = View.VISIBLE
                        } else {
                            Log.w(TAG, "⚠️ Lista de usuarios vacía")
                            showEmptyState("No hay usuarios registrados")
                        }
                    }
                    is ApiResult.Error -> {
                        Log.e(TAG, "❌ Error al cargar usuarios: ${result.message}")
                        showEmptyState("Error al cargar usuarios: ${result.message}")
                    }
                    else -> {
                        Log.e(TAG, "❌ Error desconocido al cargar usuarios")
                        showEmptyState("Error desconocido al cargar usuarios")
                    }
                }
            } else {
                Log.e(TAG, "Token de autenticación no disponible")
                showError("Token de autenticación no disponible")
            }
            binding.swipeRefresh.isRefreshing = false
        }
    }
    
    /**
     * Buscar usuarios
     */
    private fun searchUsers(query: String?) {
        if (query.isNullOrEmpty()) {
            loadUsers()
            return
        }
        
        lifecycleScope.launch {
            val token = preferencesManager.getAuthToken()
            if (token != null) {
                when (val result = safeApiCall { 
                    ApiClient.userService.getUsers("Bearer $token", search = query) 
                }) {
                    is ApiResult.Success -> {
                        users.clear()
                        users.addAll(result.data) // Ahora es List<User> directamente
                        usersAdapter.notifyDataSetChanged()
                    }
                    is ApiResult.Error -> {
                        showError(result.message)
                    }
                    else -> { /* Loading */ }
                }
            }
        }
    }
    
    /**
     * Mostrar diálogo para agregar/editar usuario
     */
    private fun showAddEditUserDialog(user: User? = null) {
        val dialogBinding = DialogAddEditUserBinding.inflate(layoutInflater)
        
        // Llenar datos si es edición
        user?.let {
            dialogBinding.etUserName.setText(it.name)
            dialogBinding.etUserEmail.setText(it.email)
            
            // Configurar rol
            val roles = resources.getStringArray(R.array.user_roles)
            val roleIndex = when (it.role) {
                "administrador" -> 1
                else -> 0 // usuario
            }
            dialogBinding.spinnerRole.setSelection(roleIndex)
        }
        
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(if (user == null) "Agregar Usuario" else "Editar Usuario")
            .setView(dialogBinding.root)
            .setPositiveButton("Guardar") { _, _ ->
                saveUser(dialogBinding, user)
            }
            .setNegativeButton("Cancelar", null)
            .create()
        
        dialog.show()
    }
    
    /**
     * Guardar usuario
     */
    private fun saveUser(dialogBinding: DialogAddEditUserBinding, existingUser: User?) {
        val name = dialogBinding.etUserName.text.toString().trim()
        val email = dialogBinding.etUserEmail.text.toString().trim()
        val password = dialogBinding.etUserPassword.text.toString().trim()
        val roleSpanish = when (dialogBinding.spinnerRole.selectedItemPosition) {
            1 -> "administrador"
            else -> "usuario"
        }
        
        // Mapear valores en español a inglés para consistencia
        val typeUser = when (roleSpanish) {
            "administrador" -> "admin"
            else -> "user"
        }
        
        // Validaciones
        if (name.isEmpty() || email.isEmpty()) {
            Toast.makeText(requireContext(), "Nombre y email son obligatorios", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (!ValidationUtils.isValidEmail(email)) {
            Toast.makeText(requireContext(), "Email no válido", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (existingUser == null && password.isEmpty()) {
            Toast.makeText(requireContext(), "La contraseña es obligatoria para nuevos usuarios", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (password.isNotEmpty() && !ValidationUtils.isValidPassword(password)) {
            Toast.makeText(requireContext(), "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
            return
        }
        
        lifecycleScope.launch {
            val token = preferencesManager.getAuthToken()
            if (token != null) {
                val userRequest = CreateUserRequest(
                    name = name,
                    email = email,
                    password = password.ifEmpty { "123456" }, // Password temporal si no se especifica
                    role = if (typeUser == "admin") "admin" else "member",
                    typeUser = typeUser // Ahora usa "user" o "admin" en lugar de "usuario" o "administrador"
                )
                
                val result = if (existingUser == null) {
                    // Crear nuevo usuario
                    safeApiCall {
                        ApiClient.userService.createUserFromAdmin("Bearer $token", userRequest)
                    }
                } else {
                    // Actualizar usuario existente - usar UpdateUserRequest
                    val updateRequest = UpdateUserRequest(
                        userId = existingUser.id,
                        name = userRequest.name,
                        email = userRequest.email,
                        password = userRequest.password,
                        typeUser = userRequest.typeUser // Usar el valor mapeado
                    )
                    safeApiCall {
                        ApiClient.userService.updateUser("Bearer $token", updateRequest)
                    }
                }
                
                when (result) {
                    is ApiResult.Success -> {
                        Toast.makeText(requireContext(), "Usuario guardado exitosamente", Toast.LENGTH_SHORT).show()
                        loadUsers()
                    }
                    is ApiResult.Error -> {
                        showError(result.message)
                    }
                    else -> { /* Loading */ }
                }
            }
        }
    }
    
    /**
     * Mostrar confirmación de eliminación
     */
    private fun showDeleteConfirmation(user: User) {
        AlertDialog.Builder(requireContext())
            .setTitle("Eliminar Usuario")
            .setMessage("¿Estás seguro de que quieres eliminar a '${user.name}'?")
            .setPositiveButton("Eliminar") { _, _ ->
                deleteUser(user)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    /**
     * Eliminar usuario
     */
    private fun deleteUser(user: User) {
        lifecycleScope.launch {
            val token = preferencesManager.getAuthToken()
            if (token != null) {
                when (val result = safeApiCall {
                    ApiClient.userService.deleteUser("Bearer $token", user.id)
                }) {
                    is ApiResult.Success -> {
                        Toast.makeText(requireContext(), "Usuario eliminado", Toast.LENGTH_SHORT).show()
                        loadUsers()
                    }
                    is ApiResult.Error -> {
                        showError(result.message)
                    }
                    else -> { /* Loading */ }
                }
            }
        }
    }
    
    /**
     * Cambiar estado del usuario (bloquear/desbloquear)
     */
    private fun toggleUserStatus(user: User) {
        lifecycleScope.launch {
            val token = preferencesManager.getAuthToken()
            if (token != null) {
                val newStatus = if (user.role == "bloqueado") "usuario" else "bloqueado"
                val statusMap = mapOf("status" to newStatus)
                
                when (val result = safeApiCall {
                    ApiClient.userService.toggleUserStatus("Bearer $token", user.id, statusMap)
                }) {
                    is ApiResult.Success -> {
                        val action = if (newStatus == "bloqueado") "bloqueado" else "desbloqueado"
                        Toast.makeText(requireContext(), "Usuario $action", Toast.LENGTH_SHORT).show()
                        loadUsers()
                    }
                    is ApiResult.Error -> {
                        showError(result.message)
                    }
                    else -> { /* Loading */ }
                }
            }
        }
    }
    
    /**
     * Actualizar contador de usuarios
     */
    private fun updateUserCount() {
        // Si hay un TextView para mostrar el contador, actualizarlo aquí
        // Por ejemplo: binding.tvUserCount?.text = "Total: ${users.size} usuarios"
    }
    
    /**
     * Mostrar error
     */
    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
    
    /**
     * Mostrar estado vacío con mensaje
     */
    private fun showEmptyState(message: String) {
        users.clear()
        usersAdapter.notifyDataSetChanged()
        
        // Mostrar vista vacía
        binding.emptyView.visibility = View.VISIBLE
        binding.recyclerViewUsers.visibility = View.GONE
        
        updateUserCount()
        showError(message)
    }
    

    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
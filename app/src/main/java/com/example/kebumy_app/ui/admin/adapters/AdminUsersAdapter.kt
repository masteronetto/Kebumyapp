package com.example.kebumy_app.ui.admin.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.models.User
import com.example.kebumy_app.databinding.ItemAdminUserBinding

/**
 * Adapter para la lista de usuarios en la vista de administrador
 */

import androidx.recyclerview.widget.DiffUtil

class AdminUsersAdapter(
    private val onEditClick: (User) -> Unit,
    private val onDeleteClick: (User) -> Unit,
    private val onToggleStatusClick: (User) -> Unit
) : RecyclerView.Adapter<AdminUsersAdapter.UserViewHolder>() {

    private var users: List<User> = emptyList()

    fun updateUsers(newUsers: List<User>) {
        val diffCallback = object : DiffUtil.Callback() {
            override fun getOldListSize() = users.size
            override fun getNewListSize() = newUsers.size
            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return users[oldItemPosition].id == newUsers[newItemPosition].id
            }
            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                return users[oldItemPosition] == newUsers[newItemPosition]
            }
        }
        val diffResult = DiffUtil.calculateDiff(diffCallback)
        users = newUsers
        diffResult.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemAdminUserBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(users[position])
    }

    override fun getItemCount(): Int = users.size

    inner class UserViewHolder(private val binding: ItemAdminUserBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(user: User) {
            binding.apply {
                // Información básica
                tvUserName.text = user.name
                tvUserEmail.text = user.email
                
                // Rol del usuario - usar typeUser en lugar de role
                tvUserRole.text = when (user.typeUser) {
                    "admin" -> "Administrador"
                    "user" -> "Usuario"
                    "bloqueado" -> "Bloqueado"
                    else -> "Usuario"
                }
                
                // Color del rol
                val roleColor = when (user.typeUser) {
                    "admin" -> R.color.primary
                    "bloqueado" -> R.color.error
                    else -> R.color.success
                }
                tvUserRole.setTextColor(ContextCompat.getColor(itemView.context, roleColor))
                
                // Fecha de creación
                tvUserCreated.text = "Registrado: ${formatDate(user.createdAt)}"
                
                // Estado visual de la card según el rol
                val cardColor = when (user.role) {
                    "bloqueado" -> R.color.error_light
                    else -> R.color.surface
                }
                root.setCardBackgroundColor(ContextCompat.getColor(itemView.context, cardColor))
                
                // Botón de toggle status
                btnToggleStatus.text = if (user.role == "bloqueado") "Desbloquear" else "Bloquear"
                val toggleColor = if (user.role == "bloqueado") R.color.success else R.color.warning
                btnToggleStatus.setTextColor(ContextCompat.getColor(itemView.context, toggleColor))
                
                // Click listeners
                btnEdit.setOnClickListener { onEditClick(user) }
                btnDelete.setOnClickListener { onDeleteClick(user) }
                btnToggleStatus.setOnClickListener { onToggleStatusClick(user) }
                
                // Click en toda la card para editar
                root.setOnClickListener { onEditClick(user) }
            }
        }
        
        private fun formatDate(timestamp: Long): String {
            return try {
                val date = java.util.Date(timestamp * 1000) // Convertir de segundos a milisegundos
                val format = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                format.format(date)
            } catch (e: Exception) {
                "Fecha desconocida"
            }
        }
    }
}
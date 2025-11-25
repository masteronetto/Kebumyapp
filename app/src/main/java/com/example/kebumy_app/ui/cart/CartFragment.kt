package com.example.kebumy_app.ui.cart

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.kebumy_app.R
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.CartItem
import com.example.kebumy_app.data.repository.CartRepository
import com.example.kebumy_app.databinding.FragmentCartBinding
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Fragment del carrito de compras con RecyclerView
 */
class CartFragment : Fragment() {
    
    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: CartViewModel
    private lateinit var cartAdapter: CartAdapter
    
    private val numberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Crear dependencias manualmente
        val preferencesManager = PreferencesManager(requireContext())
        val cartRepository = CartRepository(preferencesManager)
        val viewModelFactory = CartViewModelFactory(cartRepository)
        viewModel = ViewModelProvider(this, viewModelFactory)[CartViewModel::class.java]
        
        setupUI()
        setupRecyclerView()
        setupObservers()
        
        // Cargar items del carrito
        viewModel.loadCartItems()
    }
    
    private fun setupUI() {
        binding.apply {
            // Configurar toolbar
            toolbar.title = "Mi Carrito"
            
            // Configurar botón de checkout
            buttonCheckout.setOnClickListener {
                proceedToCheckout()
            }
            
            // Configurar botón limpiar carrito
            buttonClearCart.setOnClickListener {
                showClearCartDialog()
            }
        }
    }
    
    private fun setupRecyclerView() {
        cartAdapter = CartAdapter(
            onQuantityChanged = { cartItem, newQuantity ->
                viewModel.updateQuantity(cartItem.productId, newQuantity)
            },
            onRemoveItem = { cartItem ->
                viewModel.removeFromCart(cartItem.productId)
            }
        )
        
        binding.recyclerViewCart.apply {
            adapter = cartAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }
    
    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Observar items del carrito
            viewModel.cartItems.collect { items ->
                cartAdapter.submitList(items)
                updateCartSummary(items)
                updateEmptyState(items.isEmpty())
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            // Observar estado de carga
            viewModel.isLoading.collect { isLoading ->
                binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            // Observar mensajes
            viewModel.message.collect { message ->
                if (message.isNotBlank()) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun updateCartSummary(items: List<CartItem>) {
        val subtotal = items.sumOf { it.getSubtotal() }
        val itemCount = items.sumOf { it.quantity }
        
        binding.apply {
            textViewItemCount.text = "$itemCount items"
            textViewSubtotal.text = numberFormat.format(subtotal)
            
            // Calcular envío (simulado)
            val shipping = if (subtotal > 50000) 0 else 5000
            textViewShipping.text = if (shipping == 0) "Gratis" else numberFormat.format(shipping)
            
            // Calcular total
            val total = subtotal + shipping
            textViewTotal.text = numberFormat.format(total)
            
            // Habilitar/deshabilitar checkout
            buttonCheckout.isEnabled = items.isNotEmpty()
            buttonCheckout.alpha = if (items.isNotEmpty()) 1.0f else 0.6f
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        binding.apply {
            if (isEmpty) {
                recyclerViewCart.visibility = View.GONE
                layoutCartSummary.visibility = View.GONE
                layoutEmptyCart.visibility = View.VISIBLE
            } else {
                recyclerViewCart.visibility = View.VISIBLE
                layoutCartSummary.visibility = View.VISIBLE
                layoutEmptyCart.visibility = View.GONE
            }
        }
    }
    
    private fun showClearCartDialog() {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Limpiar carrito")
            .setMessage("¿Estás seguro de que quieres eliminar todos los productos del carrito?")
            .setPositiveButton("Sí") { _, _ ->
                viewModel.clearCart()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
    
    private fun proceedToCheckout() {
        // TODO: Implementar navegación al checkout
        Toast.makeText(
            requireContext(),
            "Procediendo al checkout...",
            Toast.LENGTH_SHORT
        ).show()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
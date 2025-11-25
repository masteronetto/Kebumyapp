package com.example.kebumy_app.ui.client.fragments

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.local.CartManager
import com.example.kebumy_app.data.models.CartItem
import com.example.kebumy_app.ui.client.adapters.ClientCartAdapter
import com.example.kebumy_app.ui.client.ClientActivity
import com.example.kebumy_app.ui.client.fragments.ClientCatalogFragment
import com.example.kebumy_app.ui.payment.PaymentActivity
import java.text.NumberFormat
import java.util.Locale

class ClientCartFragment : Fragment() {
    
    companion object {
        private const val TAG = "ClientCartFragment"
    }
    
    private lateinit var recyclerViewCart: RecyclerView
    private lateinit var textEmptyCart: TextView
    private lateinit var textTotalAmount: TextView
    private lateinit var textTotalItems: TextView
    private lateinit var buttonCheckout: Button
    private lateinit var buttonBrowseCatalog: Button
    private lateinit var buttonClearCart: Button
    private lateinit var layoutCartContent: LinearLayout
    private lateinit var layoutEmpty: LinearLayout
    private lateinit var preferencesManager: PreferencesManager
    private lateinit var cartManager: CartManager
    private lateinit var cartAdapter: ClientCartAdapter
    
    private val numberFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_client_cart, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        initManagers()
        setupRecyclerView()
        setupListeners()
        loadCartItems()
    }
    
    override fun onResume() {
        super.onResume()
        loadCartItems()
    }
    
    private fun initViews(view: View) {
        recyclerViewCart = view.findViewById(R.id.recyclerViewCart)
        textEmptyCart = view.findViewById(R.id.textEmptyCart)
        textTotalAmount = view.findViewById(R.id.textTotalAmount)
        textTotalItems = view.findViewById(R.id.textTotalItems)
        buttonCheckout = view.findViewById(R.id.buttonCheckout)
        buttonBrowseCatalog = view.findViewById(R.id.buttonBrowseCatalog)
        buttonClearCart = view.findViewById(R.id.btnClearCart)
        layoutCartContent = view.findViewById(R.id.layoutCartContent)
        layoutEmpty = view.findViewById(R.id.layoutEmpty)
    }
    
    private fun initManagers() {
        preferencesManager = PreferencesManager(requireContext())
        cartManager = CartManager(requireContext())
    }
    
    private fun setupRecyclerView() {
        cartAdapter = ClientCartAdapter(
            onQuantityChanged = { cartItem, newQuantity ->
                cartManager.updateQuantity(cartItem.productId, newQuantity, cartItem.selectedOption)
                loadCartItems()
                Toast.makeText(
                    requireContext(),
                    "✅ Cantidad actualizada",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onRemoveItem = { cartItem ->
                cartManager.removeFromCart(cartItem.productId, cartItem.selectedOption)
                loadCartItems()
                Toast.makeText(
                    requireContext(),
                    "🗑️ ${cartItem.productName} eliminado del carrito",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onSelectionChanged = { cartItem, isSelected ->
                updateSelectedTotals()
            }
        )
        
        recyclerViewCart.layoutManager = LinearLayoutManager(requireContext())
        recyclerViewCart.adapter = cartAdapter
    }
    
    private fun setupListeners() {
        buttonCheckout.setOnClickListener {
            val selectedItems = cartAdapter.getSelectedItems()
            if (selectedItems.isEmpty()) {
                Toast.makeText(
                    requireContext(),
                    "❌ Selecciona al menos un producto",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                proceedToCheckout()
            }
        }
        
        buttonBrowseCatalog.setOnClickListener {
            // Usar el método de la actividad para actualizar la bottom navigation
            (activity as? ClientActivity)?.goToCatalog()
        }
        
        buttonClearCart.setOnClickListener {
            if (!cartManager.isEmpty()) {
                cartManager.clearCart()
                loadCartItems()
                Toast.makeText(
                    requireContext(),
                    "🗑️ Carrito vacío",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    private fun loadCartItems() {
        val cartItems = cartManager.getCartItems()
        
        if (cartItems.isEmpty()) {
            showEmptyCart()
        } else {
            showCartWithItems(cartItems)
        }
        
        updateTotals(cartItems)
    }
    
    private fun showEmptyCart() {
        // Ocultar contenido del carrito
        layoutCartContent.visibility = View.GONE
        
        // Mostrar estado vacío
        layoutEmpty.visibility = View.VISIBLE
        
        // Deshabilitar botón checkout
        buttonCheckout.isEnabled = false
        buttonCheckout.alpha = 0.5f
    }
    
    private fun showCartWithItems(cartItems: List<CartItem>) {
        // Ocultar estado vacío
        layoutEmpty.visibility = View.GONE
        
        // Mostrar contenido del carrito
        layoutCartContent.visibility = View.VISIBLE
        recyclerViewCart.visibility = View.VISIBLE
        
        cartAdapter.updateItems(cartItems)
        
        // Actualizar totales de seleccionados
        updateSelectedTotals()
    }
    
    private fun updateTotals(cartItems: List<CartItem>) {
        val totalItems = cartItems.sumOf { it.quantity }
        val totalAmount = cartItems.sumOf { it.getSubtotal() }
        
        textTotalItems.text = "Total items: $totalItems"
        textTotalAmount.text = numberFormat.format(totalAmount)
    }
    
    private fun updateSelectedTotals() {
        val selectedItems = cartAdapter.getSelectedItems()
        val totalSelectedItems = selectedItems.sumOf { it.quantity }
        val totalSelectedAmount = selectedItems.sumOf { it.getSubtotal() }
        
        textTotalItems.text = "Seleccionados: $totalSelectedItems"
        textTotalAmount.text = numberFormat.format(totalSelectedAmount)
        
        // Habilitar/deshabilitar checkout según selección
        buttonCheckout.isEnabled = selectedItems.isNotEmpty()
        buttonCheckout.alpha = if (selectedItems.isNotEmpty()) 1.0f else 0.5f
    }
    
    private fun proceedToCheckout() {
        val selectedItems = cartAdapter.getSelectedItems()
        
        if (selectedItems.isEmpty()) {
            Toast.makeText(
                requireContext(),
                "❌ Selecciona al menos un producto para continuar",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        
        // Calcular total de productos seleccionados
        val totalAmount = selectedItems.sumOf { it.productPrice * it.quantity }
        
        // Abrir actividad de pago con productos seleccionados
        val intent = Intent(requireContext(), PaymentActivity::class.java)
        intent.putExtra(PaymentActivity.EXTRA_TOTAL_AMOUNT, totalAmount)
        intent.putExtra("selected_products_count", selectedItems.size)
        startActivity(intent)
    }
}
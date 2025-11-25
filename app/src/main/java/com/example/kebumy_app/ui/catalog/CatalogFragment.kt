package com.example.kebumy_app.ui.catalog

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kebumy_app.R
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.local.PreferencesManager
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.data.models.ProductCategory
import com.example.kebumy_app.data.repository.ProductRepository
import com.example.kebumy_app.databinding.FragmentCatalogBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

/**
 * Fragment del catálogo de productos con búsqueda, filtros y gestión completa de imágenes
 */
class CatalogFragment : Fragment() {
    
    private var _binding: FragmentCatalogBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: CatalogViewModel
    private lateinit var productAdapter: ProductAdapter
    
    private var selectedCategory: String? = null
    private var currentSearchQuery: String = ""
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCatalogBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Crear dependencias manualmente
        val preferencesManager = PreferencesManager(requireContext())
        val productRepository = ProductRepository(requireContext(), preferencesManager)
        val viewModelFactory = CatalogViewModelFactory(productRepository)
        viewModel = ViewModelProvider(this, viewModelFactory)[CatalogViewModel::class.java]
        
        setupUI()
        setupRecyclerView()
        setupObservers()
        setupSearch()
        setupCategoryChips()
        
        // Cargar productos iniciales
        viewModel.loadProducts()
    }
    
    private fun setupUI() {
        binding.apply {
            // Configurar toolbar
            toolbar.title = "Catálogo"
            
            // Configurar botón de actualizar
            swipeRefreshLayout.setOnRefreshListener {
                refreshProducts()
            }
            
            // Configurar colores del SwipeRefreshLayout
            swipeRefreshLayout.setColorSchemeResources(
                R.color.primary,
                R.color.secondary,
                R.color.tertiary
            )
        }
    }
    
    private fun setupRecyclerView() {
        productAdapter = ProductAdapter(
            onProductClick = { product ->
                // Navegar al detalle del producto
                navigateToProductDetail(product.id)
            },
            onAddToCartClick = { product ->
                // Agregar al carrito
                addToCart(product)
            }
        )
        
        binding.recyclerViewProducts.apply {
            adapter = productAdapter
            layoutManager = GridLayoutManager(requireContext(), 2)
            
            // Configurar scroll infinito si es necesario
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    super.onScrolled(recyclerView, dx, dy)
                    
                    val layoutManager = recyclerView.layoutManager as GridLayoutManager
                    val totalItemCount = layoutManager.itemCount
                    val lastVisibleItem = layoutManager.findLastVisibleItemPosition()
                    
                    // Cargar más productos cuando estemos cerca del final
                    if (totalItemCount <= (lastVisibleItem + 5)) {
                        // Implementar paginación si es necesario
                        // viewModel.loadMoreProducts()
                    }
                }
            })
        }
    }
    
    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            // Observar productos
            viewModel.products.collect { result ->
                binding.swipeRefreshLayout.isRefreshing = false
                
                when (result) {
                    is ApiResult.Loading -> {
                        showLoading(true)
                    }
                    is ApiResult.Success -> {
                        showLoading(false)
                        productAdapter.submitList(result.data)
                        updateEmptyState(result.data.isEmpty())
                    }
                    is ApiResult.Error -> {
                        showLoading(false)
                        showError(result.message)
                        updateEmptyState(true)
                    }
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            // Observar estado de carga
            viewModel.isLoading.collect { isLoading ->
                if (!binding.swipeRefreshLayout.isRefreshing) {
                    showLoading(isLoading)
                }
            }
        }
    }
    
    private fun setupSearch() {
        binding.editTextSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                if (query != currentSearchQuery) {
                    currentSearchQuery = query
                    searchProducts(query)
                }
            }
        })
        
        // Limpiar búsqueda
        binding.buttonClearSearch.setOnClickListener {
            binding.editTextSearch.text?.clear()
        }
    }
    
    private fun setupCategoryChips() {
        binding.chipGroupCategories.removeAllViews()
        
        // Chip "Todos"
        val allChip = Chip(requireContext()).apply {
            text = "Todos"
            isCheckable = true
            isChecked = true
            setOnClickListener {
                if (isChecked) {
                    selectedCategory = null
                    uncheckOtherChips(this)
                    filterByCategory(null)
                }
            }
        }
        binding.chipGroupCategories.addView(allChip)
        
        // Chips de categorías
        ProductCategory.getAll().forEach { category ->
            val chip = Chip(requireContext()).apply {
                text = category.displayName
                isCheckable = true
                setOnClickListener {
                    if (isChecked) {
                        selectedCategory = category.value
                        uncheckOtherChips(this)
                        filterByCategory(category.value)
                    }
                }
            }
            binding.chipGroupCategories.addView(chip)
        }
    }
    
    private fun uncheckOtherChips(selectedChip: Chip) {
        for (i in 0 until binding.chipGroupCategories.childCount) {
            val chip = binding.chipGroupCategories.getChildAt(i) as Chip
            if (chip != selectedChip) {
                chip.isChecked = false
            }
        }
    }
    
    private fun searchProducts(query: String) {
        if (query.isBlank()) {
            // Si no hay búsqueda, aplicar filtro de categoría actual
            filterByCategory(selectedCategory)
        } else {
            viewModel.searchProducts(query)
        }
    }
    
    private fun filterByCategory(category: String?) {
        if (category == null) {
            viewModel.loadProducts()
        } else {
            viewModel.getProductsByCategory(category)
        }
    }
    
    private fun refreshProducts() {
        currentSearchQuery = ""
        selectedCategory = null
        binding.editTextSearch.text?.clear()
        
        // Resetear chips
        for (i in 0 until binding.chipGroupCategories.childCount) {
            val chip = binding.chipGroupCategories.getChildAt(i) as Chip
            chip.isChecked = i == 0 // Solo el primer chip (Todos) queda marcado
        }
        
        viewModel.loadProducts()
    }
    
    private fun showLoading(show: Boolean) {
        binding.apply {
            progressBar.visibility = if (show) View.VISIBLE else View.GONE
            recyclerViewProducts.visibility = if (show) View.GONE else View.VISIBLE
        }
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        binding.apply {
            textViewEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
            recyclerViewProducts.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }
    }
    
    private fun showError(message: String) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
    }
    
    private fun navigateToProductDetail(productId: Int) {
        // TODO: Implementar navegación al detalle del producto
        Toast.makeText(requireContext(), "Navegando a producto $productId", Toast.LENGTH_SHORT).show()
    }
    
    private fun addToCart(product: Product) {
        viewLifecycleOwner.lifecycleScope.launch {
            // TODO: Implementar lógica para agregar al carrito
            Toast.makeText(
                requireContext(),
                "${product.name} agregado al carrito",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
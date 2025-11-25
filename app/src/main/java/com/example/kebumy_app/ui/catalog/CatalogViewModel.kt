package com.example.kebumy_app.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kebumy_app.data.api.ApiResult
import com.example.kebumy_app.data.models.Product
import com.example.kebumy_app.data.repository.ProductRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel para el catálogo de productos
 */
class CatalogViewModel(
    private val productRepository: ProductRepository
) : ViewModel() {
    
    private val _products = MutableStateFlow<ApiResult<List<Product>>>(ApiResult.Loading)
    val products: StateFlow<ApiResult<List<Product>>> = _products.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private var searchJob: Job? = null
    private var lastSearchQuery: String = ""
    
    /**
     * Cargar todos los productos
     */
    fun loadProducts() {
        viewModelScope.launch {
            _isLoading.value = true
            _products.value = ApiResult.Loading
            
            try {
                val result = productRepository.getAllProducts()
                _products.value = result
            } catch (e: Exception) {
                _products.value = ApiResult.Error("Error al cargar productos: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Obtener productos por categoría
     */
    fun getProductsByCategory(category: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _products.value = ApiResult.Loading
            
            try {
                val result = productRepository.getProductsByCategory(category)
                _products.value = result
            } catch (e: Exception) {
                _products.value = ApiResult.Error("Error al cargar productos de la categoría: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Buscar productos con debounce para evitar demasiadas llamadas
     */
    fun searchProducts(query: String) {
        // Cancelar búsqueda anterior
        searchJob?.cancel()
        
        if (query.isBlank()) {
            loadProducts()
            return
        }
        
        // Evitar buscar la misma query
        if (query == lastSearchQuery) {
            return
        }
        
        lastSearchQuery = query
        
        searchJob = viewModelScope.launch {
            // Debounce de 300ms
            delay(300)
            
            _isLoading.value = true
            _products.value = ApiResult.Loading
            
            try {
                val result = productRepository.searchProducts(query)
                _products.value = result
            } catch (e: Exception) {
                _products.value = ApiResult.Error("Error en la búsqueda: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * Recargar productos manualmente
     */
    fun refreshProducts() {
        lastSearchQuery = ""
        loadProducts()
    }
    
    /**
     * Limpiar el estado de búsqueda
     */
    fun clearSearch() {
        searchJob?.cancel()
        lastSearchQuery = ""
        loadProducts()
    }
    
    override fun onCleared() {
        super.onCleared()
        searchJob?.cancel()
    }
}
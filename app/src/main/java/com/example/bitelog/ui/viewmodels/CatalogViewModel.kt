package com.example.bitelog.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.db.entities.Product
import com.example.bitelog.data.db.relations.RecentProduct
import com.example.bitelog.data.repository.BiteLogRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CatalogViewModel(private val repository: BiteLogRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Product>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) repository.getAllProducts()
            else repository.searchProducts(query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentProducts: StateFlow<List<RecentProduct>> = repository.getRecentProducts(8)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun createProduct(product: Product): Long = repository.insertProduct(product)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveProduct(product: Product) {
        viewModelScope.launch {
            if (product.id == 0L) {
                repository.insertProduct(product)
            } else {
                repository.updateProduct(product)
            }
        }
    }

    fun archiveProduct(product: Product) {
        viewModelScope.launch { repository.archiveProduct(product.id) }
    }

    fun restoreProduct(product: Product) {
        viewModelScope.launch { repository.restoreProduct(product.id) }
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return CatalogViewModel(repository) as T
        }
    }
}

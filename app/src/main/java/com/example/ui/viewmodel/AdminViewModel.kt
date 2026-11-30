package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ImageEncoder
import com.example.data.model.Category
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.StoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminAnalytics(
    val totalSales: Double = 0.0,
    val totalOrders: Int = 0,
    val totalProducts: Int = 0,
    val totalCustomers: Int = 0,
    val pendingOrders: Int = 0,
    val recentOrders: List<Order> = emptyList(),
    val bestSellingProducts: List<Product> = emptyList()
)

class AdminViewModel(
    private val repository: StoreRepository
) : ViewModel() {

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private fun <T> Flow<T>.toAdminUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val allCategoriesState: StateFlow<UiState<List<Category>>> =
        repository.observeAllCategories().toAdminUiState("Failed to load categories")

    val allProductsState: StateFlow<UiState<List<Product>>> =
        repository.observeAllProducts().toAdminUiState("Failed to load products")

    val allOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeAllOrders().toAdminUiState("Failed to load orders")

    val allCustomersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeAllCustomers().toAdminUiState("Failed to load customers")

    val analytics: StateFlow<AdminAnalytics> = combine(
        allOrdersState,
        allProductsState,
        allCustomersState
    ) { ordersUi, productsUi, customersUi ->
        val orders = (ordersUi as? UiState.Success)?.data ?: emptyList()
        val products = (productsUi as? UiState.Success)?.data ?: emptyList()
        val customers = (customersUi as? UiState.Success)?.data ?: emptyList()

        val validRevenueOrders = orders.filter { it.statusEnum != OrderStatus.Cancelled }
        AdminAnalytics(
            totalSales = validRevenueOrders.sumOf { it.totalAmount },
            totalOrders = orders.size,
            totalProducts = products.size,
            totalCustomers = customers.size,
            pendingOrders = orders.count { it.statusEnum == OrderStatus.Pending },
            recentOrders = orders.take(6),
            bestSellingProducts = products.sortedByDescending { it.soldCount }.take(5)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminAnalytics())

    fun clearMessage() {
        _adminMessage.value = null
    }

    fun encodePickedImages(
        context: Context,
        uris: List<Uri>,
        currentCount: Int,
        onEncoded: (List<String>) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val maxRemaining = (5 - currentCount).coerceAtLeast(0)
            val results = mutableListOf<String>()
            for (uri in uris.take(maxRemaining)) {
                ImageEncoder.encodeUriToDataUri(context, uri).fold(
                    onSuccess = { results.add(it) },
                    onFailure = { _adminMessage.value = it.localizedMessage ?: "Failed to process image" }
                )
            }
            _isSaving.value = false
            if (results.isNotEmpty()) {
                onEncoded(results)
            }
        }
    }

    fun bootstrapCategories() {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.bootstrapStarterCategories()
            _isSaving.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Starter categories created" },
                onFailure = { it.localizedMessage ?: "Failed to create starter categories" }
            )
        }
    }

    fun saveCategory(
        categoryId: String?,
        name: String,
        description: String?,
        displayOrder: Long,
        active: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveCategory(categoryId, name, description, displayOrder, active)
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _adminMessage.value = if (categoryId == null) "Category added" else "Category updated"
                    onDone()
                },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Failed to save category" }
            )
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deleteCategory(categoryId)
            _isSaving.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Category deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete category" }
            )
        }
    }

    fun saveProduct(
        productId: String?,
        name: String,
        description: String,
        category: Category,
        regularPrice: Double,
        salePrice: Double?,
        images: List<String>,
        sizes: List<String>,
        colors: List<String>,
        stock: Long,
        featured: Boolean,
        bestSeller: Boolean,
        published: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.saveProduct(
                productId = productId,
                name = name,
                description = description,
                category = category,
                regularPrice = regularPrice,
                salePrice = salePrice,
                images = images,
                sizes = sizes,
                colors = colors,
                stock = stock,
                featured = featured,
                bestSeller = bestSeller,
                published = published
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _adminMessage.value = if (productId == null) "Product saved" else "Product updated"
                    onDone()
                },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Failed to save product" }
            )
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.deleteProduct(productId)
            _isSaving.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Product deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete product" }
            )
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = repository.updateOrderStatus(orderId, status)
            _isSaving.value = false
            _adminMessage.value = res.fold(
                onSuccess = { "Order marked ${status.label}" },
                onFailure = { it.localizedMessage ?: "Failed to update order status" }
            )
        }
    }
}

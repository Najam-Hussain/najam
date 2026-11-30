package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.StoreRepository
import com.google.firebase.auth.FirebaseUser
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

enum class PriceFilter(val label: String) {
    ALL("All Prices"),
    UNDER_2500("Under Rs. 2,500"),
    MID_2500_4500("Rs. 2,500 – 4,500"),
    ABOVE_4500("Rs. 4,500+")
}

enum class ProductSort(val label: String) {
    NEWEST("New Arrivals"),
    PRICE_ASC("Price: Low to High"),
    PRICE_DESC("Price: High to Low"),
    BEST_SELLING("Best Selling")
}

class StoreViewModel(
    private val repository: StoreRepository,
    private val currentUserId: String,
    firebaseUser: FirebaseUser?
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _priceFilter = MutableStateFlow(PriceFilter.ALL)
    val priceFilter: StateFlow<PriceFilter> = _priceFilter.asStateFlow()

    private val _sortOrder = MutableStateFlow(ProductSort.NEWEST)
    val sortOrder: StateFlow<ProductSort> = _sortOrder.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            if (firebaseUser != null) {
                repository.ensureUserProfile(firebaseUser)
                _isAdmin.value = repository.checkIsAdmin(firebaseUser)
            }
        }
    }

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val categoriesState: StateFlow<UiState<List<Category>>> =
        repository.observeActiveCategories()
            .toUiState("StoreVM", "Failed to load categories")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observePublishedProducts()
            .toUiState("StoreVM", "Failed to load products")

    val cartState: StateFlow<UiState<List<CartItem>>> =
        repository.observeCart(currentUserId)
            .toUiState("StoreVM", "Failed to load shopping bag")

    val wishlistState: StateFlow<UiState<List<WishlistItem>>> =
        repository.observeWishlist(currentUserId)
            .toUiState("StoreVM", "Failed to load wishlist")

    val userOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeUserOrders(currentUserId)
            .toUiState("StoreVM", "Failed to load your orders")

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("StoreVM", "Failed to load profile")

    val filteredProducts: StateFlow<List<Product>> = combine(
        productsState,
        searchQuery,
        selectedCategoryId,
        priceFilter,
        sortOrder
    ) { prodState, query, catId, priceF, sort ->
        val products = (prodState as? UiState.Success)?.data ?: emptyList()
        val q = query.trim().lowercase()
        val filtered = products.filter { p ->
            val matchesSearch = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.categoryName.lowercase().contains(q) ||
                p.description.lowercase().contains(q)
            val matchesCat = catId == null || p.categoryId == catId
            val price = p.effectivePrice
            val matchesPrice = when (priceF) {
                PriceFilter.ALL -> true
                PriceFilter.UNDER_2500 -> price < 2500.0
                PriceFilter.MID_2500_4500 -> price in 2500.0..4500.0
                PriceFilter.ABOVE_4500 -> price > 4500.0
            }
            matchesSearch && matchesCat && matchesPrice
        }
        when (sort) {
            ProductSort.NEWEST -> filtered
            ProductSort.PRICE_ASC -> filtered.sortedBy { it.effectivePrice }
            ProductSort.PRICE_DESC -> filtered.sortedByDescending { it.effectivePrice }
            ProductSort.BEST_SELLING -> filtered.sortedByDescending { it.soldCount }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun setPriceFilter(filter: PriceFilter) {
        _priceFilter.value = filter
    }

    fun setSortOrder(sort: ProductSort) {
        _sortOrder.value = sort
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedCategoryId.value = null
        _priceFilter.value = PriceFilter.ALL
        _sortOrder.value = ProductSort.NEWEST
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun addToCart(product: Product, size: String, color: String, quantity: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addToCart(product, size, color, quantity)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "${product.name} ($size) added to bag" },
                onFailure = { it.localizedMessage ?: "Could not add to bag" }
            )
        }
    }

    fun updateCartQuantity(item: CartItem, newQty: Long, liveStock: Long) {
        viewModelScope.launch {
            val res = repository.updateCartQuantity(item.id, newQty, liveStock)
            res.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to update bag"
            }
        }
    }

    fun removeFromCart(cartItemId: String) {
        viewModelScope.launch {
            val res = repository.removeFromCart(cartItemId)
            res.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to remove item"
            }
        }
    }

    fun toggleWishlist(product: Product, currentlySaved: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleWishlist(product, currentlySaved)
            _actionMessage.value = res.fold(
                onSuccess = { if (currentlySaved) "Removed from saved items" else "Saved to wishlist" },
                onFailure = { it.localizedMessage ?: "Failed to update wishlist" }
            )
        }
    }

    fun placeOrder(
        cartItems: List<CartItem>,
        customerName: String,
        phone: String,
        email: String?,
        city: String,
        deliveryAddress: String,
        notes: String?,
        deliveryFee: Double,
        onOrderPlaced: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.placeCodOrderAtomic(
                cartItems = cartItems,
                customerName = customerName,
                phone = phone,
                email = email,
                city = city,
                deliveryAddress = deliveryAddress,
                notes = notes,
                deliveryFee = deliveryFee
            )
            _isBusy.value = false
            res.fold(
                onSuccess = { orderId -> onOrderPlaced(orderId) },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Order could not be placed" }
            )
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelPendingOrder(orderId)
            _isBusy.value = false
            _actionMessage.value = res.fold(
                onSuccess = { "Order cancelled" },
                onFailure = { it.localizedMessage ?: "Failed to cancel order" }
            )
        }
    }

    fun submitContact(
        name: String,
        email: String,
        phone: String?,
        subject: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitContactMessage(name, email, phone, subject, message)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _actionMessage.value = "Message sent to Najam Support"
                    onSuccess()
                },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Failed to send message" }
            )
        }
    }
}

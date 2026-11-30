package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String? = null,
    val displayOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val regularPrice: Double = 0.0,
    val salePrice: Double? = null,
    val images: List<String> = emptyList(),
    val sizes: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val stock: Long = 0L,
    val featured: Boolean = false,
    val bestSeller: Boolean = false,
    val published: Boolean = true,
    val soldCount: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectivePrice: Double
        get() = if (salePrice != null && salePrice > 0.0 && salePrice < regularPrice) salePrice else regularPrice

    val hasDiscount: Boolean
        get() = salePrice != null && salePrice > 0.0 && salePrice < regularPrice

    val discountPercent: Int
        get() = if (hasDiscount && regularPrice > 0.0) {
            (((regularPrice - effectivePrice) / regularPrice) * 100.0).toInt().coerceIn(1, 99)
        } else 0

    val inStock: Boolean
        get() = stock > 0L

    val primaryImage: String
        get() = images.firstOrNull().orEmpty()
}

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val size: String = "",
    val color: String = "",
    val unitPrice: Double = 0.0,
    val quantity: Long = 1L,
    val lineTotal: Double = 0.0
)

enum class OrderStatus(val label: String) {
    Pending("Pending"),
    Confirmed("Confirmed"),
    Processing("Processing"),
    Shipped("Shipped"),
    Delivered("Delivered"),
    Cancelled("Cancelled");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: Pending
    }
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val phone: String = "",
    val email: String? = null,
    val city: String = "",
    val deliveryAddress: String = "",
    val notes: String? = null,
    val paymentMethod: String = "COD",
    val status: String = OrderStatus.Pending.name,
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: OrderStatus
        get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val address: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val unitPrice: Double = 0.0,
    val regularPrice: Double = 0.0,
    val size: String = "",
    val color: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lineTotal: Double
        get() = unitPrice * quantity
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val productImage: String = "",
    val regularPrice: Double = 0.0,
    val salePrice: Double? = null,
    val categoryName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val effectivePrice: Double
        get() = if (salePrice != null && salePrice > 0.0 && salePrice < regularPrice) salePrice else regularPrice
}

@Keep
@IgnoreExtraProperties
data class ContactMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String? = null,
    val subject: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun formatPkr(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
    }
    return "Rs. ${formatter.format(amount.toLong())}"
}

package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing store data.")
        }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String? = auth.currentUser?.uid
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun checkIsAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        if (user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            false
        }
    }

    // --- REALTIME STREAMS ---

    fun observeActiveCategories(): Flow<List<Category>> = flow {
        val uid = requireUserId()
        val path = "categories"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Category> { it.displayOrder }.thenBy { it.name })
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllCategories(): Flow<List<Category>> = flow {
        val uid = requireUserId()
        val path = "categories"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Category> { it.displayOrder }.thenBy { it.name })
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePublishedProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        val path = "products"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeUserOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllCustomers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/wishlist"
        emitAll(
            db.collection("users").document(userId).collection("wishlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    // --- USER PROFILE & CART & WISHLIST ---

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Najam Shopper").take(100)
            val safeEmail = (user.email?.takeIf { it.isNotBlank() } ?: "shopper@najam.local").take(150)
            val safePhoto = user.photoUrl?.toString()?.take(500)

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) updates["photoUrl"] = safePhoto
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addToCart(
        product: Product,
        size: String,
        color: String,
        quantity: Long
    ): Result<Unit> {
        var path = "users/unknown/cart"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "Invalid product" }
            require(product.inStock) { "This item is currently out of stock" }
            require(size.isNotBlank() && size.length <= 20) { "Please select a valid size" }
            require(color.isNotBlank() && color.length <= 40) { "Please select a valid color" }
            require(quantity in 1..product.stock.coerceAtMost(99)) {
                "Only ${product.stock} left in stock"
            }

            val cleanSize = size.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val cleanColor = color.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val cartItemId = "${product.id}_${cleanSize}_${cleanColor}".take(120)
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            path = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                val currentQty = existing.getLong("quantity") ?: 1L
                val newQty = (currentQty + quantity).coerceAtMost(product.stock).coerceAtMost(99L)
                docRef.update(
                    mapOf(
                        "productName" to product.name.take(120),
                        "productImage" to product.primaryImage,
                        "unitPrice" to product.effectivePrice,
                        "regularPrice" to product.regularPrice,
                        "size" to size.take(20),
                        "color" to color.take(40),
                        "quantity" to newQty,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to product.id,
                        "productName" to product.name.take(120),
                        "productImage" to product.primaryImage,
                        "unitPrice" to product.effectivePrice,
                        "regularPrice" to product.regularPrice,
                        "size" to size.take(20),
                        "color" to color.take(40),
                        "quantity" to quantity,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, newQuantity: Long, maxStock: Long): Result<Unit> {
        var path = "users/unknown/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            require(cartItemId.isNotBlank()) { "Invalid cart item" }
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            path = docRef.path
            if (newQuantity <= 0L) {
                docRef.delete().await()
            } else {
                val clamped = newQuantity.coerceAtMost(maxStock.coerceAtLeast(1L)).coerceAtMost(99L)
                docRef.update(
                    mapOf(
                        "quantity" to clamped,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(cartItemId: String): Result<Unit> {
        var path = "users/unknown/cart/$cartItemId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cart").document(cartItemId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(product: Product, currentlySaved: Boolean): Result<Unit> {
        var path = "users/unknown/wishlist/${product.id}"
        return try {
            val uid = requireUserId()
            require(product.id.isNotBlank()) { "Invalid product ID" }
            val docRef = db.collection("users").document(uid).collection("wishlist").document(product.id)
            path = docRef.path
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "productId" to product.id,
                    "productName" to product.name.take(120),
                    "productImage" to product.primaryImage,
                    "regularPrice" to product.regularPrice,
                    "salePrice" to product.salePrice,
                    "categoryName" to product.categoryName.ifBlank { "Apparel" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ATOMIC COD CHECKOUT WITH STOCK VALIDATION ---

    suspend fun placeCodOrderAtomic(
        cartItems: List<CartItem>,
        customerName: String,
        phone: String,
        email: String?,
        city: String,
        deliveryAddress: String,
        notes: String?,
        deliveryFee: Double
    ): Result<String> {
        val orderDocRef = db.collection("orders").document()
        val path = orderDocRef.path
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "Your shopping bag is empty" }
            val cleanName = customerName.trim()
            val cleanPhone = phone.trim()
            val cleanCity = city.trim()
            val cleanAddress = deliveryAddress.trim()
            val cleanEmail = email?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            require(cleanName.length in 2..100) { "Full name must be between 2 and 100 characters" }
            require(cleanPhone.length in 7..25) { "Enter a valid phone number" }
            require(cleanCity.length in 2..80) { "Enter a valid delivery city" }
            require(cleanAddress.length in 5..300) { "Enter a complete delivery address" }

            // Group cart items by productId so multiple sizes/colors of same product decrement total stock safely
            val groupedByProduct = cartItems.groupBy { it.productId }
            val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            val orderNumber = "NJM-$dateStamp-${Random.nextInt(1000, 9999)}"

            db.runTransaction { transaction ->
                // Phase 1: ALL reads first
                val productSnapshots = groupedByProduct.keys.associateWith { prodId ->
                    val prodRef = db.collection("products").document(prodId)
                    prodRef to transaction.get(prodRef)
                }

                val orderItems = mutableListOf<Map<String, Any>>()
                var computedSubtotal = 0.0

                // Validate stock & build authoritative line items
                for ((prodId, lines) in groupedByProduct) {
                    val (_, snap) = productSnapshots.getValue(prodId)
                    if (!snap.exists()) {
                        throw IllegalStateException("One or more items in your bag are no longer available.")
                    }
                    val published = snap.getBoolean("published") ?: false
                    if (!published) {
                        throw IllegalStateException("${snap.getString("name") ?: "Product"} is currently unavailable.")
                    }
                    val currentStock = snap.getLong("stock") ?: 0L
                    val requestedQty = lines.sumOf { it.quantity }
                    val prodName = snap.getString("name") ?: "Apparel Item"
                    if (requestedQty <= 0L || currentStock < requestedQty) {
                        throw IllegalStateException(
                            "Insufficient stock for $prodName. Only $currentStock left."
                        )
                    }

                    val regularPrice = snap.getDouble("regularPrice") ?: 0.0
                    val salePrice = snap.getDouble("salePrice")
                    val liveUnitPrice = if (salePrice != null && salePrice > 0.0 && salePrice < regularPrice) {
                        salePrice
                    } else {
                        regularPrice
                    }

                    for (line in lines) {
                        val lineTotal = liveUnitPrice * line.quantity
                        computedSubtotal += lineTotal
                        orderItems.add(
                            mapOf(
                                "productId" to prodId,
                                "productName" to prodName.take(120),
                                "productImage" to line.productImage,
                                "size" to line.size,
                                "color" to line.color,
                                "unitPrice" to liveUnitPrice,
                                "quantity" to line.quantity,
                                "lineTotal" to lineTotal
                            )
                        )
                    }
                }

                // Phase 2: ALL writes after reads
                for ((prodId, lines) in groupedByProduct) {
                    val (prodRef, snap) = productSnapshots.getValue(prodId)
                    val currentStock = snap.getLong("stock") ?: 0L
                    val currentSold = snap.getLong("soldCount") ?: 0L
                    val requestedQty = lines.sumOf { it.quantity }
                    transaction.update(
                        prodRef,
                        mapOf(
                            "stock" to (currentStock - requestedQty),
                            "soldCount" to (currentSold + requestedQty),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val finalDeliveryFee = if (computedSubtotal >= 5000.0) 0.0 else deliveryFee
                val finalTotal = computedSubtotal + finalDeliveryFee

                val orderPayload = mapOf(
                    "userId" to uid,
                    "orderNumber" to orderNumber,
                    "customerName" to cleanName,
                    "phone" to cleanPhone,
                    "email" to cleanEmail,
                    "city" to cleanCity,
                    "deliveryAddress" to cleanAddress,
                    "notes" to cleanNotes,
                    "paymentMethod" to "COD",
                    "status" to OrderStatus.Pending.name,
                    "items" to orderItems,
                    "subtotal" to computedSubtotal,
                    "deliveryFee" to finalDeliveryFee,
                    "totalAmount" to finalTotal,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                transaction.set(orderDocRef, orderPayload)
            }.await()

            // Clear user's cart & save address defaults for future checkouts
            val batch = db.batch()
            for (item in cartItems) {
                if (item.id.isNotBlank()) {
                    batch.delete(
                        db.collection("users").document(uid).collection("cart").document(item.id)
                    )
                }
            }
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "phone" to cleanPhone,
                    "city" to cleanCity,
                    "address" to cleanAddress,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(orderDocRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelPendingOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Invalid order ID" }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.Cancelled.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitContactMessage(
        name: String,
        email: String,
        phone: String?,
        subject: String,
        message: String
    ): Result<Unit> {
        val docRef = db.collection("contact_messages").document()
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanEmail = email.trim()
            val cleanSubject = subject.trim()
            val cleanMessage = message.trim()
            val cleanPhone = phone?.trim()?.takeIf { it.isNotEmpty() }?.take(25)
            require(cleanName.length in 2..100) { "Name must be 2-100 characters" }
            require(cleanEmail.length in 3..150) { "Enter a valid email" }
            require(cleanSubject.length in 2..120) { "Subject must be 2-120 characters" }
            require(cleanMessage.length in 5..2000) { "Message must be at least 5 characters" }

            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "email" to cleanEmail,
                "phone" to cleanPhone,
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS ---

    suspend fun saveCategory(
        categoryId: String?,
        name: String,
        description: String?,
        displayOrder: Long,
        active: Boolean
    ): Result<Unit> {
        val cleanName = name.trim()
        val slug = cleanName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "category" }
            .take(60)
        val docRef = if (categoryId.isNullOrBlank()) {
            db.collection("categories").document()
        } else {
            db.collection("categories").document(categoryId)
        }
        return try {
            requireUserId()
            require(cleanName.length in 1..60) { "Category name must be 1-60 characters" }
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            val safeOrder = displayOrder.coerceIn(0L, 1000L)

            if (categoryId.isNullOrBlank()) {
                val payload = mapOf(
                    "name" to cleanName,
                    "slug" to slug,
                    "description" to cleanDesc,
                    "displayOrder" to safeOrder,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "slug" to slug,
                    "displayOrder" to safeOrder,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["description"] = cleanDesc ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            require(categoryId.isNotBlank()) { "Invalid category ID" }
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun bootstrapStarterCategories(): Result<Unit> {
        return try {
            requireUserId()
            val starters = listOf(
                Triple("T-Shirts", "Essential heavyweight cotton tees", 1L),
                Triple("Oversized T-Shirts", "Boxy drop-shoulder silhouettes", 2L),
                Triple("Hoodies", "480gsm brushed fleece hoodies", 3L),
                Triple("Sweatshirts", "Structured crewneck pullovers", 4L),
                Triple("Outerwear", "Utility jackets and overshirts", 5L)
            )
            val batch = db.batch()
            for ((name, desc, order) in starters) {
                val slug = name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-')
                val docRef = db.collection("categories").document("cat_$slug")
                batch.set(
                    docRef,
                    mapOf(
                        "name" to name,
                        "slug" to slug,
                        "description" to desc,
                        "displayOrder" to order,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "categories")
            Result.failure(e)
        }
    }

    suspend fun saveProduct(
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
        published: Boolean
    ): Result<Unit> {
        val docRef = if (productId.isNullOrBlank()) {
            db.collection("products").document()
        } else {
            db.collection("products").document(productId)
        }
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanDesc = description.trim()
            require(cleanName.length in 2..120) { "Product name must be 2-120 characters" }
            require(cleanDesc.length <= 2000) { "Description must be under 2000 characters" }
            require(category.id.isNotBlank()) { "Please select a category" }
            require(regularPrice > 0.0 && regularPrice <= 10_000_000.0) { "Enter a valid regular price" }
            if (salePrice != null) {
                require(salePrice >= 0.0 && salePrice <= regularPrice) {
                    "Sale price cannot exceed regular price"
                }
            }
            val validImages = images.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
            require(validImages.isNotEmpty()) { "Add at least 1 product image" }
            val validSizes = sizes.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)
            require(validSizes.isNotEmpty()) { "Select at least 1 size" }
            val validColors = colors.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(12)
            require(validColors.isNotEmpty()) { "Add at least 1 color" }
            require(stock in 0L..1_000_000L) { "Stock must be between 0 and 1,000,000" }

            if (productId.isNullOrBlank()) {
                val payload = mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "categoryId" to category.id,
                    "categoryName" to category.name.take(80),
                    "regularPrice" to regularPrice,
                    "salePrice" to salePrice,
                    "images" to validImages,
                    "sizes" to validSizes,
                    "colors" to validColors,
                    "stock" to stock,
                    "featured" to featured,
                    "bestSeller" to bestSeller,
                    "published" to published,
                    "soldCount" to 0L,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "categoryId" to category.id,
                    "categoryName" to category.name.take(80),
                    "regularPrice" to regularPrice,
                    "images" to validImages,
                    "sizes" to validSizes,
                    "colors" to validColors,
                    "stock" to stock,
                    "featured" to featured,
                    "bestSeller" to bestSeller,
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updates["salePrice"] = salePrice ?: FieldValue.delete()
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Invalid product ID" }
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Invalid order ID" }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

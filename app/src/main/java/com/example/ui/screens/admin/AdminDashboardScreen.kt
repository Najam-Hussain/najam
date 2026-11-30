package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Category
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.data.model.formatPkr
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.ProductImage
import com.example.ui.theme.AshGrey
import com.example.ui.theme.MistGrey
import com.example.ui.theme.SaleCrimson
import com.example.ui.theme.StockEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.AdminAnalytics
import com.example.ui.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    onBackToStore: () -> Unit
) {
    val analytics by adminViewModel.analytics.collectAsStateWithLifecycle()
    val categoriesState by adminViewModel.allCategoriesState.collectAsStateWithLifecycle()
    val productsState by adminViewModel.allProductsState.collectAsStateWithLifecycle()
    val ordersState by adminViewModel.allOrdersState.collectAsStateWithLifecycle()
    val adminMessage by adminViewModel.adminMessage.collectAsStateWithLifecycle()
    val isSaving by adminViewModel.isSaving.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }

    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductEditor by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(adminMessage) {
        val msg = adminMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            adminViewModel.clearMessage()
        }
    }

    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()

    if (showProductEditor) {
        AdminProductEditorScreen(
            existingProduct = editingProduct,
            categories = categories,
            isSaving = isSaving,
            onPickImages = { context, uris, currentCount, onEncoded ->
                adminViewModel.encodePickedImages(context, uris, currentCount, onEncoded)
            },
            onSave = { name, desc, cat, regPrice, salePrice, images, sizes, colors, stock, featured, bestSeller, published ->
                adminViewModel.saveProduct(
                    productId = editingProduct?.id,
                    name = name,
                    description = desc,
                    category = cat,
                    regularPrice = regPrice,
                    salePrice = salePrice,
                    images = images,
                    sizes = sizes,
                    colors = colors,
                    stock = stock,
                    featured = featured,
                    bestSeller = bestSeller,
                    published = published,
                    onDone = {
                        showProductEditor = false
                        editingProduct = null
                    }
                )
            },
            onBootstrapCategories = { adminViewModel.bootstrapCategories() },
            onCancel = {
                showProductEditor = false
                editingProduct = null
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("NAJAM ADMIN STUDIO", style = MaterialTheme.typography.titleLarge)
                        Text("Live Store Control", style = MaterialTheme.typography.labelSmall, color = AshGrey)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackToStore,
                        modifier = Modifier.testTag("admin_back_store_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Store")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 1 || selectedTab == 2) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 1) {
                            editingProduct = null
                            showProductEditor = true
                        } else {
                            editingCategory = null
                            showCategoryDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag(if (selectedTab == 1) "admin_add_product_fab" else "admin_add_category_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = if (selectedTab == 1) "Add Product" else "Add Category")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val tabs = listOf("Analytics", "Products", "Categories", "Orders")
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("admin_tab_${title.lowercase()}")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            ) {
                when (selectedTab) {
                    0 -> AdminAnalyticsTab(analytics = analytics)
                    1 -> AdminProductsTab(
                        productsState = productsState,
                        onAddProduct = {
                            editingProduct = null
                            showProductEditor = true
                        },
                        onEditProduct = { product ->
                            editingProduct = product
                            showProductEditor = true
                        },
                        onDeleteProduct = { productToDelete = it }
                    )
                    2 -> AdminCategoriesTab(
                        categoriesState = categoriesState,
                        isSaving = isSaving,
                        onBootstrapStarter = { adminViewModel.bootstrapCategories() },
                        onAddCategory = {
                            editingCategory = null
                            showCategoryDialog = true
                        },
                        onEditCategory = {
                            editingCategory = it
                            showCategoryDialog = true
                        },
                        onDeleteCategory = { categoryToDelete = it }
                    )
                    3 -> AdminOrdersTab(
                        ordersState = ordersState,
                        onUpdateStatus = { orderId, status ->
                            adminViewModel.updateOrderStatus(orderId, status)
                        }
                    )
                }
            }
        }
    }

    if (showCategoryDialog) {
        CategoryDialog(
            existing = editingCategory,
            isSaving = isSaving,
            onDismiss = { showCategoryDialog = false; editingCategory = null },
            onSave = { name, desc, order, active ->
                adminViewModel.saveCategory(
                    categoryId = editingCategory?.id,
                    name = name,
                    description = desc,
                    displayOrder = order,
                    active = active,
                    onDone = {
                        showCategoryDialog = false
                        editingCategory = null
                    }
                )
            }
        )
    }

    productToDelete?.let { prod ->
        AlertDialog(
            onDismissRequest = { productToDelete = null },
            title = { Text("Delete Product?") },
            text = { Text("Remove '${prod.name}' permanently from the storefront?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        adminViewModel.deleteProduct(prod.id)
                        productToDelete = null
                    }
                ) {
                    Text("DELETE", color = SaleCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { productToDelete = null }) { Text("Cancel") }
            }
        )
    }

    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Delete Category?") },
            text = { Text("Remove '${cat.name}'? Existing products keep their category name until edited.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        adminViewModel.deleteCategory(cat.id)
                        categoryToDelete = null
                    }
                ) {
                    Text("DELETE", color = SaleCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminAnalyticsTab(analytics: AdminAnalytics) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("STORE OVERVIEW", style = MaterialTheme.typography.titleLarge)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("TOTAL SALES", formatPkr(analytics.totalSales), Icons.AutoMirrored.Filled.TrendingUp, Modifier.weight(1f))
                    MetricCard("TOTAL ORDERS", analytics.totalOrders.toString(), Icons.AutoMirrored.Filled.ReceiptLong, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricCard("PRODUCTS", analytics.totalProducts.toString(), Icons.Filled.Inventory2, Modifier.weight(1f))
                    MetricCard("CUSTOMERS", analytics.totalCustomers.toString(), Icons.Filled.People, Modifier.weight(1f))
                }
                MetricCard(
                    title = "PENDING ORDERS REQUIRING ACTION",
                    value = analytics.pendingOrders.toString(),
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                    modifier = Modifier.fillMaxWidth(),
                    highlightWarning = analytics.pendingOrders > 0
                )
            }
        }

        item { Text("RECENT ORDERS", style = MaterialTheme.typography.titleLarge) }
        if (analytics.recentOrders.isEmpty()) {
            item { Text("No orders placed yet.", color = AshGrey) }
        } else {
            items(analytics.recentOrders, key = { it.id }) { order ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${order.orderNumber} · ${order.customerName}", style = MaterialTheme.typography.titleMedium)
                            Text("${order.city} · ${order.items.sumOf { it.quantity }} items", style = MaterialTheme.typography.bodyMedium, color = AshGrey)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatPkr(order.totalAmount), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            OrderStatusBadge(order.statusEnum)
                        }
                    }
                }
            }
        }

        item { Text("BEST-SELLING PRODUCTS", style = MaterialTheme.typography.titleLarge) }
        if (analytics.bestSellingProducts.isEmpty()) {
            item { Text("No products added yet.", color = AshGrey) }
        } else {
            items(analytics.bestSellingProducts, key = { it.id }) { prod ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProductImage(
                            imageSource = prod.primaryImage,
                            contentDescription = prod.name,
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, style = MaterialTheme.typography.titleMedium)
                            Text("${prod.soldCount} sold · ${prod.stock} in stock", style = MaterialTheme.typography.bodyMedium, color = AshGrey)
                        }
                        Text(formatPkr(prod.effectivePrice), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlightWarning: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (highlightWarning) WarningAmber else MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = if (highlightWarning) WarningAmber else AshGrey, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelSmall, color = AshGrey)
            }
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun AdminProductsTab(
    productsState: UiState<List<Product>>,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    when (productsState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) { Text(productsState.message, color = SaleCrimson) }
        is UiState.Success -> {
            val products = productsState.data
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("PRODUCTS (${products.size})", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = onAddProduct, shape = RoundedCornerShape(8.dp), modifier = Modifier.testTag("admin_add_product_button")) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("NEW PRODUCT")
                        }
                    }
                }
                if (products.isEmpty()) {
                    item {
                        Text(
                            "No products yet. Tap 'NEW PRODUCT' to publish your first Najam garment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshGrey
                        )
                    }
                } else {
                    items(products, key = { it.id }) { prod ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProductImage(
                                    imageSource = prod.primaryImage,
                                    contentDescription = prod.name,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${prod.categoryName} · ${formatPkr(prod.effectivePrice)} · Stock: ${prod.stock}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MistGrey
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            color = if (prod.published) StockEmerald.copy(alpha = 0.16f) else AshGrey.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = if (prod.published) "PUBLISHED" else "DRAFT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (prod.published) StockEmerald else MistGrey,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (prod.featured) {
                                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(4.dp)) {
                                                Text("FEATURED", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                }
                                Column {
                                    IconButton(
                                        onClick = { onEditProduct(prod) },
                                        modifier = Modifier.testTag("admin_edit_product_${prod.id}")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit product")
                                    }
                                    IconButton(
                                        onClick = { onDeleteProduct(prod) },
                                        modifier = Modifier.testTag("admin_delete_product_${prod.id}")
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete product", tint = SaleCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCategoriesTab(
    categoriesState: UiState<List<Category>>,
    isSaving: Boolean,
    onBootstrapStarter: () -> Unit,
    onAddCategory: () -> Unit,
    onEditCategory: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit
) {
    when (categoriesState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) { Text(categoriesState.message, color = SaleCrimson) }
        is UiState.Success -> {
            val categories = categoriesState.data
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CATEGORIES (${categories.size})", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = onAddCategory, shape = RoundedCornerShape(8.dp), modifier = Modifier.testTag("admin_add_category_button")) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("NEW")
                        }
                    }
                }
                if (categories.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("No categories created yet.", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Create your own categories or bootstrap the 5 core Najam streetwear categories (T-Shirts, Oversized T-Shirts, Hoodies, Sweatshirts, Outerwear) in one tap.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AshGrey
                                )
                                OutlinedButton(
                                    onClick = onBootstrapStarter,
                                    enabled = !isSaving,
                                    modifier = Modifier.testTag("bootstrap_categories_button")
                                ) {
                                    Text("CREATE STARTER CATEGORIES")
                                }
                            }
                        }
                    }
                } else {
                    items(categories, key = { it.id }) { cat ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Slug: ${cat.slug} · Order: ${cat.displayOrder} · ${if (cat.active) "Active" else "Hidden"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AshGrey
                                    )
                                }
                                IconButton(onClick = { onEditCategory(cat) }, modifier = Modifier.testTag("admin_edit_cat_${cat.id}")) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit category")
                                }
                                IconButton(onClick = { onDeleteCategory(cat) }, modifier = Modifier.testTag("admin_delete_cat_${cat.id}")) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete category", tint = SaleCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrdersTab(
    ordersState: UiState<List<Order>>,
    onUpdateStatus: (String, OrderStatus) -> Unit
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }

    when (ordersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(16.dp), Alignment.Center) { Text(ordersState.message, color = SaleCrimson) }
        is UiState.Success -> {
            val allOrders = ordersState.data
            val filtered = if (statusFilter == null) allOrders else allOrders.filter { it.statusEnum == statusFilter }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = statusFilter == null,
                                onClick = { statusFilter = null },
                                label = { Text("All (${allOrders.size})") }
                            )
                        }
                        items(OrderStatus.entries) { st ->
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = if (statusFilter == st) null else st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item { Text("No orders match this status.", color = AshGrey) }
                } else {
                    items(filtered, key = { it.id }) { order ->
                        var expanded by remember(order.id) { mutableStateOf(false) }
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                                    OrderStatusBadge(order.statusEnum)
                                }
                                Text("Customer: ${order.customerName} (${order.phone})", style = MaterialTheme.typography.bodyMedium)
                                Text("Address: ${order.deliveryAddress}, ${order.city}", style = MaterialTheme.typography.bodyMedium, color = AshGrey)
                                if (!order.notes.isNullOrBlank()) {
                                    Text("Note: ${order.notes}", style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                order.items.forEach { item ->
                                    Text(
                                        "${item.quantity}x ${item.productName} (${item.size}, ${item.color}) — ${formatPkr(item.lineTotal)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MistGrey
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${order.paymentMethod} · ${formatPkr(order.totalAmount)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Box {
                                        OutlinedButton(
                                            onClick = { expanded = true },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("admin_order_status_btn_${order.id}")
                                        ) {
                                            Text("Update Status")
                                        }
                                        DropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            OrderStatus.entries.forEach { st ->
                                                DropdownMenuItem(
                                                    text = { Text(st.label) },
                                                    onClick = {
                                                        expanded = false
                                                        onUpdateStatus(order.id, st)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDialog(
    existing: Category?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, desc: String?, displayOrder: Long, active: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var orderText by remember { mutableStateOf((existing?.displayOrder ?: 1L).toString()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Category Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("category_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = orderText,
                    onValueChange = { orderText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Display Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Visible in Storefront")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (error != null) Text(error.orEmpty(), color = SaleCrimson)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Enter a category name"
                    } else {
                        onSave(
                            name.trim(),
                            description.trim().takeIf { it.isNotEmpty() },
                            orderText.toLongOrNull() ?: 0L,
                            active
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("category_save_button")
            ) {
                Text("SAVE")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

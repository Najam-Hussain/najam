package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.formatPkr
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.ProductImage
import com.example.ui.theme.AshGrey
import com.example.ui.theme.MistGrey
import com.example.ui.theme.SaleCrimson
import com.example.ui.theme.StockEmerald

const val STANDARD_DELIVERY_FEE = 200.0
const val FREE_DELIVERY_THRESHOLD = 5000.0

@Composable
fun CartScreen(
    cartState: UiState<List<CartItem>>,
    products: List<Product>,
    onUpdateQty: (CartItem, Long, Long) -> Unit,
    onRemoveItem: (String) -> Unit,
    onProceedToCheckout: () -> Unit,
    onBrowseShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (cartState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(cartState.message, color = SaleCrimson)
            }
        }
        is UiState.Success -> {
            val items = cartState.data
            if (items.isEmpty()) {
                Box(
                    modifier = modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ShoppingBag,
                            contentDescription = null,
                            tint = AshGrey,
                            modifier = Modifier.size(56.dp)
                        )
                        Text("YOUR BAG IS EMPTY", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Add heavyweight hoodies, oversized tees, or sweatshirts to check out.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshGrey
                        )
                        Button(
                            onClick = onBrowseShop,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("empty_cart_shop_button")
                        ) {
                            Text("EXPLORE SHOP")
                        }
                    }
                }
            } else {
                val productMap = remember(products) { products.associateBy { it.id } }
                val subtotal = items.sumOf { it.lineTotal }
                val deliveryFee = if (subtotal >= FREE_DELIVERY_THRESHOLD) 0.0 else STANDARD_DELIVERY_FEE
                val finalTotal = subtotal + deliveryFee

                Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 700.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "SHOPPING BAG (${items.sumOf { it.quantity }})",
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                        items(items, key = { it.id }) { item ->
                            val liveProduct = productMap[item.productId]
                            val maxStock = liveProduct?.stock ?: 99L
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductImage(
                                        imageSource = item.productImage,
                                        contentDescription = item.productName,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = item.productName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "Size: ${item.size}  ·  Color: ${item.color}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AshGrey
                                        )
                                        Text(
                                            text = formatPkr(item.unitPrice),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onUpdateQty(item, item.quantity - 1L, maxStock) },
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .testTag("cart_minus_${item.id}")
                                                    ) {
                                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp))
                                                    }
                                                    Text(
                                                        text = item.quantity.toString(),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        modifier = Modifier.padding(horizontal = 6.dp)
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            if (item.quantity < maxStock) {
                                                                onUpdateQty(item, item.quantity + 1L, maxStock)
                                                            }
                                                        },
                                                        enabled = item.quantity < maxStock,
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .testTag("cart_plus_${item.id}")
                                                    ) {
                                                        Icon(Icons.Filled.Add, contentDescription = "Increase quantity", modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = { onRemoveItem(item.id) },
                                                modifier = Modifier.testTag("cart_remove_${item.id}")
                                            ) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove item", tint = SaleCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Summary Bottom Sheet
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .widthIn(max = 700.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryRow("Subtotal", formatPkr(subtotal))
                            SummaryRow(
                                "Delivery Charges",
                                if (deliveryFee == 0.0) "FREE" else formatPkr(deliveryFee)
                            )
                            if (deliveryFee > 0.0) {
                                Text(
                                    text = "Add ${formatPkr(FREE_DELIVERY_THRESHOLD - subtotal)} more for free nationwide shipping",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AshGrey
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("FINAL TOTAL", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = formatPkr(finalTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Button(
                                onClick = onProceedToCheckout,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("proceed_checkout_button")
                            ) {
                                Text("PROCEED TO CHECKOUT (COD)", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cartItems: List<CartItem>,
    userProfile: UserProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onPlaceOrder: (
        customerName: String,
        phone: String,
        email: String?,
        city: String,
        deliveryAddress: String,
        notes: String?,
        deliveryFee: Double
    ) -> Unit
) {
    var fullName by remember(userProfile) { mutableStateOf(userProfile?.displayName.orEmpty()) }
    var phone by remember(userProfile) { mutableStateOf(userProfile?.phone.orEmpty()) }
    var email by remember(userProfile) { mutableStateOf(userProfile?.email.orEmpty()) }
    var city by remember(userProfile) { mutableStateOf(userProfile?.city.orEmpty()) }
    var address by remember(userProfile) { mutableStateOf(userProfile?.address.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    val subtotal = cartItems.sumOf { it.lineTotal }
    val deliveryFee = if (subtotal >= FREE_DELIVERY_THRESHOLD) 0.0 else STANDARD_DELIVERY_FEE
    val total = subtotal + deliveryFee

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CHECKOUT") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("DELIVERY DETAILS", style = MaterialTheme.typography.titleLarge)
                }

                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; formError = null },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; formError = null },
                        label = { Text("Phone Number *") },
                        placeholder = { Text("0300 1234567") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("checkout_email_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it; formError = null },
                        label = { Text("City *") },
                        placeholder = { Text("Lahore, Karachi, Islamabad...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("checkout_city_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it; formError = null },
                        label = { Text("Complete Delivery Address *") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Order Notes (Optional)") },
                        placeholder = { Text("Call upon arrival, sizing note, etc.") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("checkout_notes_input")
                    )
                }

                // Payment Method: Cash on Delivery Default
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Payments, contentDescription = null, tint = StockEmerald)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Cash on Delivery (COD)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Default payment method · Pay cash to rider at your doorstep",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AshGrey
                                )
                            }
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = StockEmerald)
                        }
                    }
                }

                // Order Totals
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("ORDER SUMMARY (${cartItems.sumOf { it.quantity }} ITEMS)", style = MaterialTheme.typography.labelMedium, color = MistGrey)
                            SummaryRow("Subtotal", formatPkr(subtotal))
                            SummaryRow("Delivery Charges", if (deliveryFee == 0.0) "FREE" else formatPkr(deliveryFee))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            SummaryRow("Total Payable (COD)", formatPkr(total), bold = true)
                        }
                    }
                }

                if (formError != null) {
                    item {
                        Text(
                            text = formError.orEmpty(),
                            color = SaleCrimson,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                item {
                    Button(
                        onClick = {
                            when {
                                fullName.trim().length < 2 -> formError = "Please enter your full name."
                                phone.trim().length < 7 -> formError = "Please enter a valid phone number."
                                city.trim().length < 2 -> formError = "Please enter your city."
                                address.trim().length < 5 -> formError = "Please enter your complete delivery address."
                                cartItems.isEmpty() -> formError = "Your bag is empty."
                                else -> {
                                    formError = null
                                    onPlaceOrder(
                                        fullName.trim(),
                                        phone.trim(),
                                        email.trim().takeIf { it.isNotEmpty() },
                                        city.trim(),
                                        address.trim(),
                                        notes.trim().takeIf { it.isNotEmpty() },
                                        deliveryFee
                                    )
                                }
                            }
                        },
                        enabled = !isBusy && cartItems.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("confirm_cod_order_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("VALIDATING STOCK & PLACING ORDER...")
                        } else {
                            Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("PLACE COD ORDER · ${formatPkr(total)}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderConfirmationScreen(
    order: Order?,
    onViewOrders: () -> Unit,
    onContinueShopping: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Order Confirmed",
                    tint = StockEmerald,
                    modifier = Modifier.size(56.dp)
                )
                Text("ORDER CONFIRMED", style = MaterialTheme.typography.headlineMedium)
                if (order != null) {
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.labelLarge,
                        color = MistGrey
                    )
                    OrderStatusBadge(order.statusEnum)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SummaryRow("Recipient", order.customerName)
                    SummaryRow("Phone", order.phone)
                    SummaryRow("Address", "${order.deliveryAddress}, ${order.city}")
                    SummaryRow("Payment", order.paymentMethod)
                    SummaryRow("Total Payable", formatPkr(order.totalAmount), bold = true)
                } else {
                    Text(
                        "Your Cash on Delivery order has been saved and stock reserved.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AshGrey
                    )
                }
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onViewOrders,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_view_orders_button")
                ) {
                    Text("TRACK MY ORDERS")
                }
                OutlinedButton(
                    onClick = onContinueShopping,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_continue_shopping_button")
                ) {
                    Text("CONTINUE SHOPPING")
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else AshGrey
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

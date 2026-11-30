package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.UiState
import com.example.data.model.formatPkr
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.AshGrey
import com.example.ui.theme.MistGrey
import com.example.ui.theme.SaleCrimson
import com.google.firebase.auth.FirebaseUser

@Composable
fun AccountScreen(
    user: FirebaseUser?,
    isAdmin: Boolean,
    ordersState: UiState<List<Order>>,
    onOpenAdmin: () -> Unit,
    onCancelOrder: (String) -> Unit,
    onContactClick: () -> Unit,
    onAboutClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onReturnPolicyClick: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // User Header
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_najam_logo),
                            contentDescription = "Najam Profile Emblem",
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user?.displayName ?: "Najam Member",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = user?.email.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AshGrey
                            )
                            if (isAdmin) {
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "AUTHORIZED ADMIN",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Admin Studio Entry (only for authorized admins)
            if (isAdmin) {
                item {
                    Button(
                        onClick = onOpenAdmin,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("account_open_admin_button")
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("OPEN NAJAM ADMIN DASHBOARD", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // My Orders Section
            item {
                Text("MY ORDERS", style = MaterialTheme.typography.titleLarge)
            }

            when (ordersState) {
                is UiState.Loading -> {
                    item { CircularProgressIndicator() }
                }
                is UiState.Error -> {
                    item { Text(ordersState.message, color = SaleCrimson) }
                }
                is UiState.Success -> {
                    val orders = ordersState.data
                    if (orders.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null, tint = AshGrey)
                                    Text(
                                        "No orders placed yet. Your COD orders will appear here.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AshGrey
                                    )
                                }
                            }
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                                        OrderStatusBadge(order.statusEnum)
                                    }
                                    order.items.forEach { item ->
                                        Text(
                                            text = "${item.quantity}x ${item.productName} (${item.size}, ${item.color}) — ${formatPkr(item.lineTotal)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MistGrey
                                        )
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${order.paymentMethod} · ${order.city}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AshGrey
                                        )
                                        Text(
                                            text = formatPkr(order.totalAmount),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    if (order.statusEnum == OrderStatus.Pending) {
                                        OutlinedButton(
                                            onClick = { onCancelOrder(order.id) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SaleCrimson),
                                            border = BorderStroke(1.dp, SaleCrimson.copy(alpha = 0.5f)),
                                            modifier = Modifier.testTag("cancel_order_${order.id}")
                                        ) {
                                            Text("Cancel Order", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Store Information Links
            item {
                Text("NAJAM INFORMATION", style = MaterialTheme.typography.titleLarge)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoNavRow("Contact Us", Icons.Outlined.Email, onContactClick, "nav_contact_button")
                    InfoNavRow("About Us", Icons.Outlined.Info, onAboutClick, "nav_about_button")
                    InfoNavRow("Privacy Policy", Icons.Outlined.Policy, onPrivacyClick, "nav_privacy_button")
                    InfoNavRow("Return & Exchange Policy", Icons.Outlined.SwapHoriz, onReturnPolicyClick, "nav_return_button")
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("SIGN OUT")
                }
            }
        }
    }
}

@Composable
private fun InfoNavRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MistGrey, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = AshGrey)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactScreen(
    user: FirebaseUser?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSubmitMessage: (name: String, email: String, phone: String?, subject: String, message: String, onDone: () -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(user?.displayName.orEmpty()) }
    var email by remember { mutableStateOf(user?.email.orEmpty()) }
    var phone by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CONTACT NAJAM") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("contact_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("FLAGSHIP STUDIO", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = AshGrey, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Gulberg III, Lahore, Pakistan", style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Phone, contentDescription = null, tint = AshGrey, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("+92 300 4128900 (Mon–Sat, 11 AM – 8 PM)", style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Email, contentDescription = null, tint = AshGrey, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("support@najamstreetwear.com", style = MaterialTheme.typography.bodyMedium, color = MistGrey)
                            }
                        }
                    }
                }

                item { Text("SEND AN INQUIRY", style = MaterialTheme.typography.titleLarge) }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorText = null },
                        label = { Text("Your Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorText = null },
                        label = { Text("Email *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_email_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_phone_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it; errorText = null },
                        label = { Text("Subject *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_subject_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it; errorText = null },
                        label = { Text("Message *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("contact_message_input")
                    )
                }

                if (errorText != null) {
                    item { Text(errorText.orEmpty(), color = SaleCrimson) }
                }
                if (submitted) {
                    item {
                        Text(
                            "Thank you! Your inquiry has been recorded.",
                            color = MistGrey,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                item {
                    Button(
                        onClick = {
                            when {
                                name.trim().length < 2 -> errorText = "Name must be at least 2 characters"
                                email.trim().length < 3 -> errorText = "Enter a valid email"
                                subject.trim().length < 2 -> errorText = "Enter a subject"
                                message.trim().length < 5 -> errorText = "Message must be at least 5 characters"
                                else -> {
                                    onSubmitMessage(
                                        name,
                                        email,
                                        phone.takeIf { it.isNotBlank() },
                                        subject,
                                        message
                                    ) {
                                        subject = ""
                                        message = ""
                                        submitted = true
                                    }
                                }
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("contact_submit_button")
                    ) {
                        Text("SEND MESSAGE")
                    }
                }
            }
        }
    }
}

enum class PolicyType(val title: String) {
    ABOUT("ABOUT NAJAM"),
    PRIVACY("PRIVACY POLICY"),
    RETURN_EXCHANGE("RETURN & EXCHANGE")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolicyAndAboutScreen(
    type: PolicyType,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(type.title) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("policy_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (type == PolicyType.ABOUT) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_najam_logo),
                                contentDescription = "Najam Brand Logo",
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column {
                                Text("NAJAM ATELIER", style = MaterialTheme.typography.headlineMedium)
                                Text("Founded in Lahore · Monochrome Streetwear", style = MaterialTheme.typography.bodyMedium, color = AshGrey)
                            }
                        }
                    }
                    item {
                        PolicyParagraph(
                            "Our Philosophy",
                            "NAJAM was built around disciplined silhouettes, heavyweight fabrics, and stark monochrome contrast. Every hoodie, oversized tee, and sweatshirt is cut for lasting drape, dense GSM weight, and daily utility."
                        )
                    }
                    item {
                        PolicyParagraph(
                            "Craft & Materials",
                            "From 480gsm brushed cotton fleece hoodies to 260gsm combed jersey oversized tees, we prioritize fabric density, reinforced ribbing, and pre-shrunk finishing."
                        )
                    }
                } else if (type == PolicyType.PRIVACY) {
                    item {
                        PolicyParagraph(
                            "Information We Collect",
                            "We collect your Google account profile (name, email), delivery phone number, city, and street address strictly to process orders and synchronize your shopping bag and wishlist."
                        )
                    }
                    item {
                        PolicyParagraph(
                            "Data Protection & Security",
                            "Your personal records and order details are isolated behind authenticated Firebase Security Rules. Only you and authorized Najam administrators fulfilling your shipment can view your order details."
                        )
                    }
                    item {
                        PolicyParagraph(
                            "Contact for Data Requests",
                            "For account or data inquiries, reach out anytime via support@najamstreetwear.com."
                        )
                    }
                } else {
                    item {
                        PolicyParagraph(
                            "7-Day Easy Exchange & Return",
                            "Unworn, unwashed Najam garments with original tags attached can be exchanged for a different size or returned within 7 days of delivery."
                        )
                    }
                    item {
                        PolicyParagraph(
                            "Defective or Wrong Items",
                            "If you received a damaged garment or incorrect size, Najam covers 100% of pickup and replacement courier charges."
                        )
                    }
                    item {
                        PolicyParagraph(
                            "How to Request an Exchange",
                            "Open Contact Us in the app or WhatsApp +92 300 4128900 with your Order Number (e.g., NJM-...) and preferred replacement size."
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyParagraph(heading: String, body: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(heading, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MistGrey)
        }
    }
}

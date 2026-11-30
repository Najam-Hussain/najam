package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.ui.components.NajamFooter
import com.example.ui.components.ProductCard
import com.example.ui.theme.AshGrey
import com.example.ui.theme.MistGrey
import com.example.ui.theme.ObsidianBlack

@Composable
fun HomeScreen(
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    wishlistIds: Set<String>,
    isAdmin: Boolean,
    onShopAllClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    onAdminClick: () -> Unit,
    onContactClick: () -> Unit,
    onAboutClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onReturnPolicyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val featured = products.filter { it.featured }.ifEmpty { products.take(6) }
    val newArrivals = products.take(6)
    val bestSellers = products.filter { it.bestSeller || it.soldCount > 0 }.sortedByDescending { it.soldCount }.take(6)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. HERO PROMOTIONAL BANNER
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(R.drawable.img_hero_streetwear),
                            contentDescription = "Najam Monochrome Streetwear Drop",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ObsidianBlack.copy(alpha = 0.92f),
                                            ObsidianBlack.copy(alpha = 0.65f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color.White,
                                contentColor = ObsidianBlack,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "SEASON 04 ARCHIVE",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "MONOCHROME\nHEAVYWEIGHT",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    letterSpacing = 1.sp,
                                    lineHeight = 30.sp
                                ),
                                color = Color.White
                            )
                            Text(
                                text = "Oversized Tees, 480gsm Hoodies & Structured Sweatshirts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistGrey
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onShopAllClick,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = ObsidianBlack
                                    ),
                                    modifier = Modifier.testTag("hero_shop_button")
                                ) {
                                    Text("SHOP DROP", style = MaterialTheme.typography.labelLarge)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                if (isAdmin) {
                                    OutlinedButton(
                                        onClick = onAdminClick,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        modifier = Modifier.testTag("hero_admin_button")
                                    ) {
                                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("MANAGE", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. LOOKBOOK EDITORIAL SPLIT CARDS
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LookbookBannerCard(
                    title = "HOODIES",
                    subtitle = "480gsm Fleece",
                    drawableRes = R.drawable.img_drop_hoodies,
                    onClick = {
                        val hoodieCat = categories.firstOrNull { it.name.contains("hoodie", ignoreCase = true) }
                        if (hoodieCat != null) onCategoryClick(hoodieCat.id) else onShopAllClick()
                    },
                    modifier = Modifier.weight(1f)
                )
                LookbookBannerCard(
                    title = "OVERSIZED TEES",
                    subtitle = "Boxy Drop Fit",
                    drawableRes = R.drawable.img_drop_tees,
                    onClick = {
                        val teeCat = categories.firstOrNull { it.name.contains("tee", ignoreCase = true) || it.name.contains("shirt", ignoreCase = true) }
                        if (teeCat != null) onCategoryClick(teeCat.id) else onShopAllClick()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. DYNAMIC CATEGORIES STRIP
        if (categories.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "CATEGORIES",
                        actionLabel = "View All",
                        onActionClick = onShopAllClick
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = false,
                                onClick = { onCategoryClick(cat.id) },
                                label = {
                                    Text(
                                        text = cat.name.uppercase(),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier.testTag("home_category_chip_${cat.slug}")
                            )
                        }
                    }
                }
            }
        }

        // 4. LOADING / ERROR / EMPTY / DYNAMIC STOREFRONT SECTIONS
        when (productsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = productsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (products.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = MistGrey,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "LIVE CATALOG READY",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = if (isAdmin) {
                                        "No products are published yet. Open the Admin Studio to create categories and publish your first Najam Hoodie, Oversized Tee, or Sweatshirt."
                                    } else {
                                        "New Najam drops are being prepared in the studio. Check back shortly!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AshGrey
                                )
                                if (isAdmin) {
                                    Button(
                                        onClick = onAdminClick,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("empty_store_open_admin_button")
                                    ) {
                                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("OPEN ADMIN STUDIO")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // FEATURED PRODUCTS
                    if (featured.isNotEmpty()) {
                        item {
                            ProductCarouselSection(
                                title = "FEATURED DROPS",
                                products = featured,
                                wishlistIds = wishlistIds,
                                onViewAll = onShopAllClick,
                                onProductClick = onProductClick,
                                onToggleWishlist = onToggleWishlist
                            )
                        }
                    }

                    // NEW ARRIVALS
                    if (newArrivals.isNotEmpty()) {
                        item {
                            ProductCarouselSection(
                                title = "NEW ARRIVALS",
                                products = newArrivals,
                                wishlistIds = wishlistIds,
                                onViewAll = onShopAllClick,
                                onProductClick = onProductClick,
                                onToggleWishlist = onToggleWishlist
                            )
                        }
                    }

                    // BEST SELLERS
                    if (bestSellers.isNotEmpty()) {
                        item {
                            ProductCarouselSection(
                                title = "BEST SELLERS",
                                products = bestSellers,
                                wishlistIds = wishlistIds,
                                onViewAll = onShopAllClick,
                                onProductClick = onProductClick,
                                onToggleWishlist = onToggleWishlist
                            )
                        }
                    }
                }
            }
        }

        // 5. FOOTER
        item {
            NajamFooter(
                onContactClick = onContactClick,
                onAboutClick = onAboutClick,
                onPrivacyClick = onPrivacyClick,
                onReturnPolicyClick = onReturnPolicyClick,
                onShopClick = onShopAllClick
            )
        }
    }
}

@Composable
private fun LookbookBannerCard(
    title: String,
    subtitle: String,
    drawableRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .height(140.dp)
            .testTag("lookbook_${title.lowercase().replace(" ", "_")}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.88f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGrey
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.sp)
        )
        TextButton(onClick = onActionClick) {
            Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = MistGrey)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MistGrey, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun ProductCarouselSection(
    title: String,
    products: List<Product>,
    wishlistIds: Set<String>,
    onViewAll: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = title, actionLabel = "Shop All", onActionClick = onViewAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products, key = { it.id }) { product ->
                val saved = wishlistIds.contains(product.id)
                ProductCard(
                    product = product,
                    isWishlisted = saved,
                    onProductClick = { onProductClick(product.id) },
                    onWishlistClick = { onToggleWishlist(product, saved) },
                    modifier = Modifier.width(182.dp)
                )
            }
        }
    }
}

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.data.model.WishlistItem
import com.example.data.model.formatPkr
import com.example.ui.components.ProductImage
import com.example.ui.theme.AshGrey
import com.example.ui.theme.SaleCrimson

@Composable
fun WishlistScreen(
    wishlistState: UiState<List<WishlistItem>>,
    products: List<Product>,
    onProductClick: (String) -> Unit,
    onRemoveFromWishlist: (Product) -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (wishlistState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(wishlistState.message, color = SaleCrimson)
            }
        }
        is UiState.Success -> {
            val savedItems = wishlistState.data
            if (savedItems.isEmpty()) {
                Box(
                    modifier = modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = AshGrey,
                            modifier = Modifier.size(56.dp)
                        )
                        Text("NO SAVED ITEMS YET", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Tap the heart icon on any Najam garment to save it for later.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshGrey
                        )
                        Button(
                            onClick = onExploreClick,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("empty_wishlist_shop_button")
                        ) {
                            Text("BROWSE COLLECTION")
                        }
                    }
                }
            } else {
                val productMap = products.associateBy { it.id }
                Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 700.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text("SAVED ARCHIVE (${savedItems.size})", style = MaterialTheme.typography.headlineMedium)
                        }
                        items(savedItems, key = { it.id }) { wish ->
                            val liveProduct = productMap[wish.productId]
                            Card(
                                onClick = { onProductClick(wish.productId) },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.testTag("wishlist_card_${wish.productId}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductImage(
                                        imageSource = liveProduct?.primaryImage ?: wish.productImage,
                                        contentDescription = wish.productName,
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = wish.categoryName.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AshGrey
                                        )
                                        Text(
                                            text = liveProduct?.name ?: wish.productName,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = formatPkr(liveProduct?.effectivePrice ?: wish.effectivePrice),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val target = liveProduct ?: Product(
                                                id = wish.productId,
                                                name = wish.productName,
                                                categoryName = wish.categoryName,
                                                regularPrice = wish.regularPrice,
                                                salePrice = wish.salePrice,
                                                images = listOf(wish.productImage)
                                            )
                                            onRemoveFromWishlist(target)
                                        },
                                        modifier = Modifier.testTag("wishlist_remove_${wish.productId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = "Remove from wishlist",
                                            tint = SaleCrimson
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

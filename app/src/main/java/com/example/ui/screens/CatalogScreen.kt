package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.ui.components.ProductCard
import com.example.ui.theme.AshGrey
import com.example.ui.theme.MistGrey
import com.example.ui.viewmodel.PriceFilter
import com.example.ui.viewmodel.ProductSort

@Composable
fun CatalogScreen(
    categoriesState: UiState<List<Category>>,
    filteredProducts: List<Product>,
    searchQuery: String,
    selectedCategoryId: String?,
    priceFilter: PriceFilter,
    sortOrder: ProductSort,
    wishlistIds: Set<String>,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onPriceFilterSelect: (PriceFilter) -> Unit,
    onSortChange: (ProductSort) -> Unit,
    onClearFilters: () -> Unit,
    onProductClick: (String) -> Unit,
    onToggleWishlist: (Product, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()

    Column(modifier = modifier.fillMaxSize()) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search hoodies, oversized tees, sweatshirts...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("catalog_search_input")
        )

        // Category Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { onCategorySelect(null) },
                    label = { Text("ALL", style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("filter_cat_all")
                )
            }
            items(categories, key = { it.id }) { cat ->
                FilterChip(
                    selected = selectedCategoryId == cat.id,
                    onClick = { onCategorySelect(if (selectedCategoryId == cat.id) null else cat.id) },
                    label = { Text(cat.name.uppercase(), style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("filter_cat_${cat.slug}")
                )
            }
        }

        // Price & Sort Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(PriceFilter.entries) { pf ->
                FilterChip(
                    selected = priceFilter == pf,
                    onClick = { onPriceFilterSelect(pf) },
                    label = { Text(pf.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("filter_price_${pf.name.lowercase()}")
                )
            }
            items(ProductSort.entries) { sort ->
                FilterChip(
                    selected = sortOrder == sort,
                    onClick = { onSortChange(sort) },
                    label = { Text("Sort: ${sort.label}", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("sort_${sort.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${filteredProducts.size} ITEMS",
                style = MaterialTheme.typography.labelMedium,
                color = AshGrey
            )
            if (searchQuery.isNotEmpty() || selectedCategoryId != null || priceFilter != PriceFilter.ALL) {
                TextButton(
                    onClick = onClearFilters,
                    modifier = Modifier.testTag("clear_filters_button")
                ) {
                    Text("Reset Filters", style = MaterialTheme.typography.labelMedium, color = MistGrey)
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columns = when {
                maxWidth >= 900.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            if (filteredProducts.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SearchOff,
                            contentDescription = null,
                            tint = AshGrey,
                            modifier = Modifier.size(38.dp)
                        )
                        Text("No matching apparel", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Try adjusting your search or filter selections.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AshGrey
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        val saved = wishlistIds.contains(product.id)
                        ProductCard(
                            product = product,
                            isWishlisted = saved,
                            onProductClick = { onProductClick(product.id) },
                            onWishlistClick = { onToggleWishlist(product, saved) }
                        )
                    }
                    item(span = { GridItemSpan(columns) }) {
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

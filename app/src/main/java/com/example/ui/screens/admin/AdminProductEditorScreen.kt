package com.example.ui.screens.admin

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.ui.components.ProductImage
import com.example.ui.theme.AshGrey
import com.example.ui.theme.MistGrey
import com.example.ui.theme.SaleCrimson

private val STANDARD_SIZES = listOf("XS", "S", "M", "L", "XL", "XXL")
private val STANDARD_COLORS = listOf("Black", "White", "Grey", "Charcoal", "Off-White", "Olive", "Navy")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminProductEditorScreen(
    existingProduct: Product?,
    categories: List<Category>,
    isSaving: Boolean,
    onPickImages: (Context, List<Uri>, Int, (List<String>) -> Unit) -> Unit,
    onSave: (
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
    ) -> Unit,
    onBootstrapCategories: () -> Unit,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    val context = LocalContext.current

    var name by remember { mutableStateOf(existingProduct?.name.orEmpty()) }
    var description by remember { mutableStateOf(existingProduct?.description.orEmpty()) }
    var selectedCategory by remember(categories) {
        mutableStateOf(
            categories.firstOrNull { it.id == existingProduct?.categoryId } ?: categories.firstOrNull()
        )
    }
    LaunchedEffect(categories) {
        if (selectedCategory == null && categories.isNotEmpty()) {
            selectedCategory = categories.first()
        }
    }

    var regularPriceText by remember {
        mutableStateOf(existingProduct?.regularPrice?.takeIf { it > 0 }?.toLong()?.toString().orEmpty())
    }
    var salePriceText by remember {
        mutableStateOf(existingProduct?.salePrice?.takeIf { it > 0 }?.toLong()?.toString().orEmpty())
    }
    var stockText by remember {
        mutableStateOf((existingProduct?.stock ?: 25L).toString())
    }

    val images = remember {
        mutableStateListOf<String>().apply {
            if (existingProduct != null) addAll(existingProduct.images)
        }
    }
    var imageUrlInput by remember { mutableStateOf("") }

    val selectedSizes = remember {
        mutableStateListOf<String>().apply {
            if (existingProduct != null) addAll(existingProduct.sizes)
            else addAll(listOf("M", "L", "XL"))
        }
    }
    val selectedColors = remember {
        mutableStateListOf<String>().apply {
            if (existingProduct != null) addAll(existingProduct.colors)
            else addAll(listOf("Black", "Grey"))
        }
    }
    var customColorInput by remember { mutableStateOf("") }

    var featured by remember { mutableStateOf(existingProduct?.featured ?: false) }
    var bestSeller by remember { mutableStateOf(existingProduct?.bestSeller ?: false) }
    var published by remember { mutableStateOf(existingProduct?.published ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPickImages(context, uris, images.size) { encodedList ->
                images.addAll(encodedList)
                validationError = null
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existingProduct == null) "ADD NEW PRODUCT" else "EDIT PRODUCT") },
                navigationIcon = {
                    IconButton(onClick = onCancel, modifier = Modifier.testTag("product_editor_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. PRODUCT IMAGES UPLOAD & PREVIEW
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("PRODUCT IMAGES (MAX 5) *", style = MaterialTheme.typography.labelMedium, color = MistGrey)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = images.size < 5 && !isSaving,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("pick_product_images_button")
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("UPLOAD PHOTOS")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = imageUrlInput,
                                onValueChange = { imageUrlInput = it },
                                label = { Text("Or paste HTTPS Image URL") },
                                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("product_image_url_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    val clean = imageUrlInput.trim()
                                    if (clean.startsWith("http://") || clean.startsWith("https://")) {
                                        if (images.size < 5) {
                                            images.add(clean)
                                            imageUrlInput = ""
                                            validationError = null
                                        }
                                    } else {
                                        validationError = "Enter a valid http/https image URL"
                                    }
                                },
                                enabled = images.size < 5,
                                modifier = Modifier.testTag("add_image_url_button")
                            ) {
                                Text("Add")
                            }
                        }

                        if (images.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(images) { index, imgSrc ->
                                    Box(modifier = Modifier.size(100.dp)) {
                                        ProductImage(
                                            imageSource = imgSrc,
                                            contentDescription = "Uploaded preview ${index + 1}",
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                                        )
                                        Surface(
                                            onClick = { images.removeAt(index) },
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.78f),
                                            contentColor = Color.White,
                                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Filled.Close, contentDescription = "Remove image", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("Upload at least 1 photo to preview and publish.", style = MaterialTheme.typography.bodyMedium, color = AshGrey)
                        }
                    }
                }

                // 2. BASIC DETAILS
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; validationError = null },
                        label = { Text("Product Name *") },
                        placeholder = { Text("e.g., Premium Black Hoodie") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                    )
                }

                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Product Description") },
                        placeholder = { Text("Fabric GSM, fit details, print & care instructions...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("product_desc_input")
                    )
                }

                // 3. CATEGORY SELECTOR
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("CATEGORY *", style = MaterialTheme.typography.labelMedium, color = MistGrey)
                        if (categories.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("No categories exist yet. Create starter categories to assign this product.", color = AshGrey)
                                    OutlinedButton(onClick = onBootstrapCategories, enabled = !isSaving) {
                                        Text("Create Starter Categories")
                                    }
                                }
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                categories.forEach { cat ->
                                    FilterChip(
                                        selected = selectedCategory?.id == cat.id,
                                        onClick = { selectedCategory = cat; validationError = null },
                                        label = { Text(cat.name) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. PRICING & STOCK
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = regularPriceText,
                            onValueChange = { regularPriceText = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                            label = { Text("Regular Price (Rs.) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_regular_price_input")
                        )
                        OutlinedTextField(
                            value = salePriceText,
                            onValueChange = { salePriceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Sale Price (Optional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("product_sale_price_input")
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { ch -> ch.isDigit() }; validationError = null },
                        label = { Text("Stock Quantity *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("product_stock_input")
                    )
                }

                // 5. SIZES & COLORS
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AVAILABLE SIZES *", style = MaterialTheme.typography.labelMedium, color = MistGrey)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            STANDARD_SIZES.forEach { sz ->
                                val isSelected = selectedSizes.contains(sz)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) selectedSizes.remove(sz) else selectedSizes.add(sz)
                                    },
                                    label = { Text(sz) }
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("AVAILABLE COLORS *", style = MaterialTheme.typography.labelMedium, color = MistGrey)
                        val allColorOptions = (STANDARD_COLORS + selectedColors).distinct()
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            allColorOptions.forEach { col ->
                                val isSelected = selectedColors.contains(col)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) selectedColors.remove(col) else selectedColors.add(col)
                                    },
                                    label = { Text(col) }
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customColorInput,
                                onValueChange = { customColorInput = it },
                                label = { Text("Custom Color") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val c = customColorInput.trim()
                                    if (c.isNotEmpty() && !selectedColors.contains(c)) {
                                        selectedColors.add(c)
                                        customColorInput = ""
                                    }
                                }
                            ) {
                                Text("Add")
                            }
                        }
                    }
                }

                // 6. MERCHANDISING FLAGS
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SwitchRow("Publish to Storefront", published) { published = it }
                            SwitchRow("Mark as Featured Drop", featured) { featured = it }
                            SwitchRow("Mark as Best Seller", bestSeller) { bestSeller = it }
                        }
                    }
                }

                if (validationError != null) {
                    item {
                        Text(validationError.orEmpty(), color = SaleCrimson)
                    }
                }

                // 7. PUBLISH / SAVE BUTTON
                item {
                    Button(
                        onClick = {
                            val regPrice = regularPriceText.toDoubleOrNull()
                            val salePrice = salePriceText.takeIf { it.isNotBlank() }?.toDoubleOrNull()
                            val stock = stockText.toLongOrNull()
                            val cat = selectedCategory
                            when {
                                name.trim().length < 2 -> validationError = "Product name must be at least 2 characters"
                                cat == null -> validationError = "Please select or create a category first"
                                regPrice == null || regPrice <= 0.0 -> validationError = "Enter a valid regular price"
                                salePrice != null && salePrice > regPrice -> validationError = "Sale price cannot exceed regular price"
                                images.isEmpty() -> validationError = "Upload or add at least 1 product image"
                                selectedSizes.isEmpty() -> validationError = "Select at least 1 size"
                                selectedColors.isEmpty() -> validationError = "Select at least 1 color"
                                stock == null || stock < 0L -> validationError = "Enter a valid stock quantity"
                                else -> {
                                    validationError = null
                                    onSave(
                                        name.trim(),
                                        description.trim(),
                                        cat,
                                        regPrice,
                                        salePrice,
                                        images.toList(),
                                        selectedSizes.toList(),
                                        selectedColors.toList(),
                                        stock,
                                        featured,
                                        bestSeller,
                                        published
                                    )
                                }
                            }
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("publish_product_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("SAVING...")
                        } else {
                            Text(
                                if (existingProduct == null) {
                                    if (published) "PUBLISH PRODUCT" else "SAVE DRAFT"
                                } else {
                                    "SAVE CHANGES"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

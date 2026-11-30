package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.model.UiState
import com.example.data.repository.StoreRepository
import com.example.ui.components.NajamTopBar
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderConfirmationScreen
import com.example.ui.screens.PolicyAndAboutScreen
import com.example.ui.screens.PolicyType
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.theme.NajamTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object NajamRoutes {
    const val HOME = "home"
    const val SHOP = "shop"
    const val WISHLIST = "wishlist"
    const val CART = "cart"
    const val ACCOUNT = "account"
    const val PRODUCT_DETAIL = "product/{productId}"
    const val CHECKOUT = "checkout"
    const val ORDER_CONFIRMATION = "order_confirmation/{orderId}"
    const val CONTACT = "contact"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val RETURN_POLICY = "return_policy"
    const val ADMIN = "admin"

    fun productDetail(productId: String) = "product/$productId"
    fun orderConfirmation(orderId: String) = "order_confirmation/$orderId"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NajamTheme(darkTheme = true) {
                NajamRootApp()
            }
        }
    }
}

@Composable
fun NajamRootApp(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            NajamAuthenticatedShell(user = user)
        }
    }
}

@Composable
private fun NajamAuthenticatedShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val storeViewModel: StoreViewModel = viewModel(
        key = "store_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StoreViewModel(StoreRepository(db), user.uid, user)
            }
        }
    )

    val isAdmin by storeViewModel.isAdmin.collectAsStateWithLifecycle()
    val categoriesState by storeViewModel.categoriesState.collectAsStateWithLifecycle()
    val productsState by storeViewModel.productsState.collectAsStateWithLifecycle()
    val filteredProducts by storeViewModel.filteredProducts.collectAsStateWithLifecycle()
    val cartState by storeViewModel.cartState.collectAsStateWithLifecycle()
    val wishlistState by storeViewModel.wishlistState.collectAsStateWithLifecycle()
    val userOrdersState by storeViewModel.userOrdersState.collectAsStateWithLifecycle()
    val userProfileState by storeViewModel.userProfileState.collectAsStateWithLifecycle()
    val searchQuery by storeViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by storeViewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val priceFilter by storeViewModel.priceFilter.collectAsStateWithLifecycle()
    val sortOrder by storeViewModel.sortOrder.collectAsStateWithLifecycle()
    val actionMessage by storeViewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by storeViewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            storeViewModel.clearActionMessage()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val cartItems = (cartState as? UiState.Success)?.data ?: emptyList()
    val cartBadgeCount = cartItems.sumOf { it.quantity }.toInt()
    val wishlistItems = (wishlistState as? UiState.Success)?.data ?: emptyList()
    val wishlistIds = remember(wishlistItems) { wishlistItems.map { it.productId }.toSet() }
    val allPublishedProducts = (productsState as? UiState.Success)?.data ?: emptyList()
    val userOrders = (userOrdersState as? UiState.Success)?.data ?: emptyList()
    val userProfile = (userProfileState as? UiState.Success)?.data

    val primaryTabs = remember {
        listOf(
            BottomTab(NajamRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            BottomTab(NajamRoutes.SHOP, "Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront),
            BottomTab(NajamRoutes.WISHLIST, "Saved", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
            BottomTab(NajamRoutes.CART, "Bag", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
            BottomTab(NajamRoutes.ACCOUNT, "Account", Icons.Filled.Person, Icons.Outlined.Person)
        )
    }

    val showChrome = currentRoute in setOf(
        NajamRoutes.HOME,
        NajamRoutes.SHOP,
        NajamRoutes.WISHLIST,
        NajamRoutes.CART,
        NajamRoutes.ACCOUNT
    )

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (showChrome) {
                    NajamTopBar(
                        cartCount = cartBadgeCount,
                        isAdmin = isAdmin,
                        onSearchClick = { navigateTopTab(NajamRoutes.SHOP) },
                        onCartClick = { navigateTopTab(NajamRoutes.CART) },
                        onAdminClick = {
                            if (isAdmin) navController.navigate(NajamRoutes.ADMIN)
                        },
                        onLogoClick = { navigateTopTab(NajamRoutes.HOME) }
                    )
                }
            },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    if (tab.route == NajamRoutes.CART && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(cartBadgeCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("bottom_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showChrome && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        primaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    if (tab.route == NajamRoutes.CART && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(cartBadgeCount.toString()) } }) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = NajamRoutes.HOME
                    ) {
                        composable(NajamRoutes.HOME) {
                            HomeScreen(
                                categoriesState = categoriesState,
                                productsState = productsState,
                                wishlistIds = wishlistIds,
                                isAdmin = isAdmin,
                                onShopAllClick = {
                                    storeViewModel.selectCategory(null)
                                    navigateTopTab(NajamRoutes.SHOP)
                                },
                                onCategoryClick = { catId ->
                                    storeViewModel.selectCategory(catId)
                                    navigateTopTab(NajamRoutes.SHOP)
                                },
                                onProductClick = { prodId ->
                                    navController.navigate(NajamRoutes.productDetail(prodId))
                                },
                                onToggleWishlist = { product, saved ->
                                    storeViewModel.toggleWishlist(product, saved)
                                },
                                onAdminClick = {
                                    if (isAdmin) navController.navigate(NajamRoutes.ADMIN)
                                },
                                onContactClick = { navController.navigate(NajamRoutes.CONTACT) },
                                onAboutClick = { navController.navigate(NajamRoutes.ABOUT) },
                                onPrivacyClick = { navController.navigate(NajamRoutes.PRIVACY) },
                                onReturnPolicyClick = { navController.navigate(NajamRoutes.RETURN_POLICY) }
                            )
                        }

                        composable(NajamRoutes.SHOP) {
                            CatalogScreen(
                                categoriesState = categoriesState,
                                filteredProducts = filteredProducts,
                                searchQuery = searchQuery,
                                selectedCategoryId = selectedCategoryId,
                                priceFilter = priceFilter,
                                sortOrder = sortOrder,
                                wishlistIds = wishlistIds,
                                onSearchChange = storeViewModel::setSearchQuery,
                                onCategorySelect = storeViewModel::selectCategory,
                                onPriceFilterSelect = storeViewModel::setPriceFilter,
                                onSortChange = storeViewModel::setSortOrder,
                                onClearFilters = storeViewModel::clearFilters,
                                onProductClick = { prodId ->
                                    navController.navigate(NajamRoutes.productDetail(prodId))
                                },
                                onToggleWishlist = { product, saved ->
                                    storeViewModel.toggleWishlist(product, saved)
                                }
                            )
                        }

                        composable(NajamRoutes.WISHLIST) {
                            WishlistScreen(
                                wishlistState = wishlistState,
                                products = allPublishedProducts,
                                onProductClick = { prodId ->
                                    navController.navigate(NajamRoutes.productDetail(prodId))
                                },
                                onRemoveFromWishlist = { product ->
                                    storeViewModel.toggleWishlist(product, currentlySaved = true)
                                },
                                onExploreClick = { navigateTopTab(NajamRoutes.SHOP) }
                            )
                        }

                        composable(NajamRoutes.CART) {
                            CartScreen(
                                cartState = cartState,
                                products = allPublishedProducts,
                                onUpdateQty = storeViewModel::updateCartQuantity,
                                onRemoveItem = storeViewModel::removeFromCart,
                                onProceedToCheckout = { navController.navigate(NajamRoutes.CHECKOUT) },
                                onBrowseShop = { navigateTopTab(NajamRoutes.SHOP) }
                            )
                        }

                        composable(NajamRoutes.ACCOUNT) {
                            AccountScreen(
                                user = user,
                                isAdmin = isAdmin,
                                ordersState = userOrdersState,
                                onOpenAdmin = {
                                    if (isAdmin) navController.navigate(NajamRoutes.ADMIN)
                                },
                                onCancelOrder = storeViewModel::cancelOrder,
                                onContactClick = { navController.navigate(NajamRoutes.CONTACT) },
                                onAboutClick = { navController.navigate(NajamRoutes.ABOUT) },
                                onPrivacyClick = { navController.navigate(NajamRoutes.PRIVACY) },
                                onReturnPolicyClick = { navController.navigate(NajamRoutes.RETURN_POLICY) },
                                onSignOut = { signOut(credentialManager, scope) }
                            )
                        }

                        composable(
                            route = NajamRoutes.PRODUCT_DETAIL,
                            arguments = listOf(navArgument("productId") { type = NavType.StringType })
                        ) { entry ->
                            val productId = entry.arguments?.getString("productId").orEmpty()
                            val product = allPublishedProducts.firstOrNull { it.id == productId }
                            val related = allPublishedProducts.filter {
                                it.id != productId && (product == null || it.categoryId == product.categoryId)
                            }.take(6)

                            ProductDetailScreen(
                                product = product,
                                relatedProducts = related,
                                wishlistIds = wishlistIds,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onAddToCart = { prod, size, color, qty ->
                                    storeViewModel.addToCart(prod, size, color, qty)
                                },
                                onToggleWishlist = storeViewModel::toggleWishlist,
                                onRelatedProductClick = { relId ->
                                    navController.navigate(NajamRoutes.productDetail(relId))
                                }
                            )
                        }

                        composable(NajamRoutes.CHECKOUT) {
                            CheckoutScreen(
                                cartItems = cartItems,
                                userProfile = userProfile,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onPlaceOrder = { name, phone, email, city, address, notes, fee ->
                                    storeViewModel.placeOrder(
                                        cartItems = cartItems,
                                        customerName = name,
                                        phone = phone,
                                        email = email,
                                        city = city,
                                        deliveryAddress = address,
                                        notes = notes,
                                        deliveryFee = fee,
                                        onOrderPlaced = { orderId ->
                                            navController.navigate(NajamRoutes.orderConfirmation(orderId)) {
                                                popUpTo(NajamRoutes.CART) { inclusive = false }
                                            }
                                        }
                                    )
                                }
                            )
                        }

                        composable(
                            route = NajamRoutes.ORDER_CONFIRMATION,
                            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
                        ) { entry ->
                            val orderId = entry.arguments?.getString("orderId").orEmpty()
                            val order = userOrders.firstOrNull { it.id == orderId }
                            OrderConfirmationScreen(
                                order = order,
                                onViewOrders = {
                                    navController.navigate(NajamRoutes.ACCOUNT) {
                                        popUpTo(navController.graph.findStartDestination().id)
                                    }
                                },
                                onContinueShopping = {
                                    navController.navigate(NajamRoutes.HOME) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            inclusive = true
                                        }
                                    }
                                }
                            )
                        }

                        composable(NajamRoutes.CONTACT) {
                            ContactScreen(
                                user = user,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onSubmitMessage = { name, email, phone, subject, message, onDone ->
                                    storeViewModel.submitContact(name, email, phone, subject, message, onDone)
                                }
                            )
                        }

                        composable(NajamRoutes.ABOUT) {
                            PolicyAndAboutScreen(
                                type = PolicyType.ABOUT,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(NajamRoutes.PRIVACY) {
                            PolicyAndAboutScreen(
                                type = PolicyType.PRIVACY,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(NajamRoutes.RETURN_POLICY) {
                            PolicyAndAboutScreen(
                                type = PolicyType.RETURN_EXCHANGE,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(NajamRoutes.ADMIN) {
                            if (isAdmin) {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_${user.uid}",
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                            AdminViewModel(StoreRepository(db))
                                        }
                                    }
                                )
                                AdminDashboardScreen(
                                    adminViewModel = adminViewModel,
                                    onBackToStore = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }
                }
            }
        }
    }
}

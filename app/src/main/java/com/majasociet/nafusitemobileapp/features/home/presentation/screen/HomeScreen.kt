package com.majasociet.nafusitemobileapp.features.home.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.AuthViewModel
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartQuickViewModel
import com.majasociet.nafusitemobileapp.features.home.presentation.components.CategoryGroup
import com.majasociet.nafusitemobileapp.features.home.presentation.components.HorizontalScrollableCategory
import com.majasociet.nafusitemobileapp.features.products.domain.model.Category
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductsState
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductsViewModel
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BottomTabScreenScaffold
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistEffect
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartEffect
import com.majasociet.nafusitemobileapp.shared.components.ToastEffects
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistViewModel
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Home tab: categories as chips and a row of products for each category.
 *
 * @param authViewModel auth state shared across the app
 * @param navigateToProfile opens the profile screen
 * @param navigateToSearch opens search
 * @param navigateToCategory opens the products of a category
 * @param navigateToAllCategories opens the all-categories screen
 * @param navigateToProduct opens a product's detail screen
 * @param productsViewModel supplies the catalog
 * @param wishlistViewModel supplies and toggles hearts
 * @param cartViewModel adds items to the cart and shows the badge count
 * @param navigateToCart opens the cart tab
 */
@Composable
fun HomeScreen(
    authViewModel: AuthViewModel,
    navigateToProfile: () -> Unit,
    navigateToSearch: () -> Unit,
    navigateToCategory: (Category) -> Unit,
    navigateToAllCategories: () -> Unit,
    navigateToProduct: (Product) -> Unit,
    productsViewModel: ProductsViewModel,
    wishlistViewModel: WishlistViewModel = hiltViewModel(),
    cartViewModel: CartQuickViewModel = hiltViewModel(),
    navigateToCart: () -> Unit = {}
) {
    val productsState = productsViewModel.state.collectAsStateWithLifecycle().value
    val wishlistState = wishlistViewModel.state.collectAsStateWithLifecycle().value

    ToastEffects(wishlistViewModel.effects) { (it as? WishlistEffect.ShowMessage)?.text }
    ToastEffects(cartViewModel.effects) { (it as? CartEffect.ShowMessage)?.text }

    BottomTabScreenScaffold(
        navigateToProfile = navigateToProfile,
        navigateToSearch = navigateToSearch,
        title = "Shop",
        navigateToCart = navigateToCart
    ) {
        HomeScreenContent(
            state = productsState,
            navigateToCategory = navigateToCategory,
            navigateToAllCategories = navigateToAllCategories,
            navigateToProduct = navigateToProduct,
            likedIds = wishlistState.likedIds,
            onToggleLike = { product -> wishlistViewModel.toggle(product.id) },
            onAddToCart = { product -> cartViewModel.add(product.id) },
            onRetry = productsViewModel::retry
        )
    }
}

/**
 * Stateless home layout: loader, error, or the category chips and per-category product rows.
 *
 * @param state catalog state to display
 * @param navigateToCategory called when a category is chosen
 * @param navigateToAllCategories called when "All" is chosen
 * @param navigateToProduct called when a product is tapped
 * @param likedIds ids of wishlisted products, used to fill hearts
 * @param onToggleLike called when a heart is tapped
 * @param onAddToCart called when a cart icon is tapped
 * @param onRetry called when "Try again" is tapped after a failed or stalled load
 */
@Composable
fun HomeScreenContent(
    state: ProductsState,
    navigateToCategory: (Category) -> Unit,
    navigateToAllCategories: () -> Unit,
    navigateToProduct: (Product) -> Unit,
    likedIds: Set<String> = emptySet(),
    onToggleLike: (Product) -> Unit = {},
    onAddToCart: (Product) -> Unit = {},
    onRetry: () -> Unit = {}
) {
    when {
        state.isLoading -> {
            AppLoaderUI(
                onRetry = onRetry,
                modifier = Modifier.fillMaxSize(),
                message = "Loading content..."
            )
        }

        state.error != null -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium, Alignment.CenterVertically)
            ) {
                ErrorMessage(message = state.error)
                AppButton(text = "Try again", onClick = onRetry)
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(AppTheme.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
            ) {
                item {
                    HorizontalScrollableCategory(
                        categories = state.categories,
                        onSelectCategory = navigateToCategory,
                        onSelectAll = navigateToAllCategories
                    )
                }

                items(state.categories) { category ->
                    CategoryGroup(
                        category = category,
                        products = state.products.filter { it.category == category.id },
                        onSelectProduct = navigateToProduct,
                        likedIds = likedIds,
                        onToggleLike = onToggleLike,
                        onAddToCart = onAddToCart,
                        onExpandCategory = navigateToCategory
                    )
                }
            }
        }
    }
}
package com.majasociet.nafusitemobileapp.features.products.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartQuickViewModel
import com.majasociet.nafusitemobileapp.features.products.presentation.components.ProductGrid
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.CategoryProductsState
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.CategoryProductsViewModel
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistViewModel
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistEffect
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartEffect
import com.majasociet.nafusitemobileapp.shared.components.ToastEffects
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BackNavScaffold
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Lists the products of one category in a grid.
 */
@Composable
fun CategoryProductsScreen(
    navigateBack: () -> Unit,
    navigateToProduct: (Product) -> Unit,
    viewModel: CategoryProductsViewModel = hiltViewModel(),
    wishlistViewModel: WishlistViewModel = hiltViewModel(),
    cartViewModel: CartQuickViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val wishlistState = wishlistViewModel.state.collectAsStateWithLifecycle().value

    ToastEffects(wishlistViewModel.effects) { (it as? WishlistEffect.ShowMessage)?.text }
    ToastEffects(cartViewModel.effects) { (it as? CartEffect.ShowMessage)?.text }

    BackNavScaffold(
        title = state.categoryTitle,
        navigateBack = navigateBack
    ) {
        CategoryProductsContent(
            state = state,
            onRetry = viewModel::retry,
            onSelectProduct = navigateToProduct,
            likedIds = wishlistState.likedIds,
            onToggleLike = { product -> wishlistViewModel.toggle(product.id) },
            onAddToCart = { product -> cartViewModel.add(product.id) }
        )
    }
}

/**
 * Stateless layout: a loader, an error with retry, an empty message or the product grid.
 *
 * @param state products state to display
 * @param onRetry called when the user taps "Try again"
 * @param onSelectProduct called when a product is tapped
 * @param likedIds ids of wishlisted products
 * @param onToggleLike called when a heart is tapped
 * @param onAddToCart called when a cart icon is tapped
 */
@Composable
fun CategoryProductsContent(
    state: CategoryProductsState,
    onRetry: () -> Unit,
    onSelectProduct: (Product) -> Unit,
    likedIds: Set<String> = emptySet(),
    onToggleLike: (Product) -> Unit = {},
    onAddToCart: (Product) -> Unit = {},
) {
    when {
        state.isLoading -> AppLoaderUI(
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize(),
            message = "Loading products..."
        )

        state.error != null -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium, Alignment.CenterVertically)
        ) {
            ErrorMessage(message = state.error)
            AppButton(text = "Try again", onClick = onRetry)
        }

        state.products.isEmpty() -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "No products in this category yet",
                style = MaterialTheme.typography.bodyLarge
            )
        }

        else -> ProductGrid(
            products = state.products,
            onSelectProduct = onSelectProduct,
            likedIds = likedIds,
            onToggleLike = onToggleLike,
            onAddToCart = onAddToCart,
            modifier = Modifier.fillMaxSize()
        )
    }
}

package com.majasociet.nafusitemobileapp.features.wishlist.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartQuickViewModel
import com.majasociet.nafusitemobileapp.features.products.presentation.components.ProductGrid
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistState
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistViewModel
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BottomTabScreenScaffold
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistEffect
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartEffect
import com.majasociet.nafusitemobileapp.shared.components.ToastEffects
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * The wishlist tab: the products the signed-in user saved.
 */
@Composable
fun WishlistScreen(
    navigateToSearch: () -> Unit,
    navigateToProfile: () -> Unit,
    navigateToProduct: (Product) -> Unit,
    viewModel: WishlistViewModel = hiltViewModel(),
    cartViewModel: CartQuickViewModel = hiltViewModel(),
    navigateToCart: () -> Unit = {},
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    ToastEffects(viewModel.effects) { (it as? WishlistEffect.ShowMessage)?.text }
    ToastEffects(cartViewModel.effects) { (it as? CartEffect.ShowMessage)?.text }

    BottomTabScreenScaffold(
        navigateToProfile = navigateToProfile,
        navigateToSearch = navigateToSearch,
        title = "Wishlist",
        navigateToCart = navigateToCart,
        content = {
            WishlistContent(
                state = state,
                onRetry = viewModel::retry,
                onSelectProduct = navigateToProduct,
                onToggleLike = { product -> viewModel.toggle(product.id) },
                onAddToCart = { product -> cartViewModel.add(product.id) }
            )
        }
    )
}

/**
 * Stateless wishlist layout: a loader, an error with retry, an empty message or the product grid.
 *
 * @param state wishlist state to display
 * @param onRetry called when the user taps "Try again"
 * @param onSelectProduct called when a product is tapped
 * @param onToggleLike called when a heart is tapped
 * @param onAddToCart called when a cart icon is tapped
 */
@Composable
fun WishlistContent(
    state: WishlistState,
    onRetry: () -> Unit,
    onSelectProduct: (Product) -> Unit,
    onToggleLike: (Product) -> Unit,
    onAddToCart: (Product) -> Unit = {},
) {
    when {
        state.isLoading -> AppLoaderUI(
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize(),
            message = "Loading your wishlist..."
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
            modifier = Modifier.fillMaxSize().padding(AppTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Your wishlist is empty",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Tap the heart on a product to save it here.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        else -> ProductGrid(
            products = state.products,
            onSelectProduct = onSelectProduct,
            likedIds = state.likedIds,
            onToggleLike = onToggleLike,
            onAddToCart = onAddToCart,
            modifier = Modifier.fillMaxSize()
        )
    }
}

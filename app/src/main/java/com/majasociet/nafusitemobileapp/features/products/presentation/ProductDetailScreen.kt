package com.majasociet.nafusitemobileapp.features.products.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.presentation.components.LikeButton
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductDetailState
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductDetailViewModel
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistViewModel
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.MessageToasts
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BackNavScaffold
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Shows one product with a large image, price and description.
 */
@Composable
fun ProductDetailScreen(
    navigateBack: () -> Unit,
    navigateToCart: () -> Unit,
    viewModel: ProductDetailViewModel = hiltViewModel(),
    wishlistViewModel: WishlistViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val wishlistState = wishlistViewModel.state.collectAsStateWithLifecycle().value

    MessageToasts(wishlistViewModel.messages)
    MessageToasts(viewModel.messages)

    BackNavScaffold(
        title = state.product?.name ?: "Product",
        navigateBack = navigateBack,
        actions = {
            state.product?.let { product ->
                LikeButton(
                    isLiked = product.id in wishlistState.likedIds,
                    onLike = { wishlistViewModel.toggle(product.id) }
                )
            }
        }
    ) {
        ProductDetailContent(
            state = state,
            onRetry = viewModel::load,
            onAddToCart = viewModel::addToCart,
            onViewCart = navigateToCart
        )
    }
}

@Composable
fun ProductDetailContent(
    state: ProductDetailState,
    onRetry: () -> Unit,
    onAddToCart: () -> Unit = {},
    onViewCart: () -> Unit = {},
) {
    when {
        state.isLoading -> AppLoaderUI(
            modifier = Modifier.fillMaxSize(),
            message = "Loading product..."
        )

        state.error != null -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium, Alignment.CenterVertically)
        ) {
            ErrorMessage(message = state.error)
            AppButton(text = "Try again", onClick = onRetry)
        }

        state.product != null -> ProductDetails(
            product = state.product,
            quantityInCart = state.quantityInCart,
            onAddToCart = onAddToCart,
            onViewCart = onViewCart
        )
    }
}

@Composable
private fun ProductDetails(
    product: Product,
    quantityInCart: Int,
    onAddToCart: () -> Unit,
    onViewCart: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // Leave room for the bottom button
                .padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
        ) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                contentScale = ContentScale.Crop
            )
            Column(
                modifier = Modifier.padding(horizontal = AppTheme.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
            ) {
                Text(text = product.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = formatPrice(product.price),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (product.description.isNotBlank()) {
                    Text(text = product.description, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(AppTheme.spacing.medium)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
        ) {
            AppButton(
                text = if (quantityInCart > 0) "Add another (in cart: $quantityInCart)" else "Add to cart",
                onClick = onAddToCart,
                modifier = Modifier.fillMaxWidth()
            )
            if (quantityInCart > 0) {
                AppButton(
                    text = "View cart",
                    onClick = onViewCart,
                    isOutlined = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

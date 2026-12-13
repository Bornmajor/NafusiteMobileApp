package com.majasociet.nafusitemobileapp.features.products.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.cart.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.products.presentation.components.LikeButton
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductDetailState
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductDetailViewModel
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistViewModel
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistEffect
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.ProductDetailEffect
import com.majasociet.nafusitemobileapp.shared.components.ToastEffects
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Shows one product: a large image with round back and heart buttons over it, a sheet with the
 * name, price and description, and a bottom bar with a quantity stepper and the add-to-cart button.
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

    ToastEffects(wishlistViewModel.effects) { (it as? WishlistEffect.ShowMessage)?.text }
    ToastEffects(viewModel.effects) { (it as? ProductDetailEffect.ShowMessage)?.text }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ProductDetailContent(
            state = state,
            onRetry = viewModel::load,
            onAddToCart = viewModel::addToCart,
            onViewCart = navigateToCart
        )

        // Round buttons floating over the image
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = AppTheme.spacing.medium, vertical = AppTheme.spacing.small),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RoundButton(onClick = navigateBack) {
                Icon(
                    painter = painterResource(R.drawable.arrow_back_24px),
                    contentDescription = "Go back",
                    modifier = Modifier.size(24.dp)
                )
            }
            state.product?.let { product ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    LikeButton(
                        isLiked = product.id in wishlistState.likedIds,
                        onLike = { wishlistViewModel.toggle(product.id) }
                    )
                }
            }
        }
    }
}

/**
 * Round white button used for the back and heart buttons over the product image.
 *
 * @param onClick called when tapped
 * @param content icon shown inside the button
 */
@Composable
private fun RoundButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        IconButton(onClick = onClick) { content() }
    }
}

/**
 * Stateless detail layout: a loader, an error with retry, or the product.
 *
 * @param state product state to display
 * @param onRetry called when the user taps "Try again"
 * @param onAddToCart called with the chosen quantity
 * @param onViewCart called when "View cart" is tapped
 */
@Composable
fun ProductDetailContent(
    state: ProductDetailState,
    onRetry: () -> Unit,
    onAddToCart: (quantity: Int) -> Unit = {},
    onViewCart: () -> Unit = {},
) {
    when {
        state.isLoading -> AppLoaderUI(
            onRetry = onRetry,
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

/**
 * Scrollable product page with the image, name, price, description and the bottom add-to-cart bar.
 *
 * @param product product to show
 * @param quantityInCart how many are already in the cart
 * @param onAddToCart called with the quantity chosen on the stepper
 * @param onViewCart called when "View cart" is tapped
 */
@Composable
private fun ProductDetails(
    product: Product,
    quantityInCart: Int,
    onAddToCart: (quantity: Int) -> Unit,
    onViewCart: () -> Unit,
) {
    var quantity by rememberSaveable { mutableIntStateOf(1) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                contentScale = ContentScale.Crop
            )
            // Sheet with rounded top corners overlapping the image
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 0.dp),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier.padding(AppTheme.spacing.medium),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (product.category.isNotBlank()) {
                                Text(
                                    text = product.category.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = formatPrice(product.price),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = AppTheme.spacing.medium)
                        )
                    }
                    if (quantityInCart > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$quantityInCart already in your cart",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(onClick = onViewCart) { Text("View cart") }
                        }
                    }
                    HorizontalDivider()
                    if (product.description.isNotBlank()) {
                        Text(
                            text = "Description",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = product.description, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        // Bottom bar: quantity stepper and the main action
        Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(AppTheme.spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { quantity = (quantity - 1).coerceAtLeast(1) },
                        enabled = quantity > 1
                    ) { Text("-", style = MaterialTheme.typography.titleLarge) }
                    Text(text = quantity.toString(), style = MaterialTheme.typography.titleMedium)
                    IconButton(
                        onClick = { quantity = (quantity + 1).coerceAtMost(MAX_CART_QUANTITY) },
                        enabled = quantity < MAX_CART_QUANTITY
                    ) { Text("+", style = MaterialTheme.typography.titleLarge) }
                }
                Button(
                    onClick = { onAddToCart(quantity) },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = CircleShape
                ) {
                    Text("Add to cart", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

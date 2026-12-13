package com.majasociet.nafusitemobileapp.features.cart.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.cart.domain.model.CartLine
import com.majasociet.nafusitemobileapp.features.cart.domain.model.MAX_CART_QUANTITY
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartState
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartViewModel
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BottomTabScreenScaffold
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartEffect
import com.majasociet.nafusitemobileapp.shared.components.ToastEffects
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * The cart tab: products the signed-in user added, with quantity controls and a total.
 */
@Composable
fun CartScreen(
    navigateToSearch: () -> Unit,
    navigateToProfile: () -> Unit,
    navigateToProduct: (Product) -> Unit,
    navigateToCheckout: () -> Unit,
    viewModel: CartViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    ToastEffects(viewModel.effects) { (it as? CartEffect.ShowMessage)?.text }

    BottomTabScreenScaffold(
        navigateToProfile = navigateToProfile,
        navigateToSearch = navigateToSearch,
        title = "Cart",
        content = {
            CartContent(
                state = state,
                onRetry = viewModel::retry,
                onSelectProduct = navigateToProduct,
                onChangeQuantity = viewModel::changeQuantity,
                onRemove = viewModel::remove,
                onCheckout = navigateToCheckout
            )
        }
    )
}

/**
 * Stateless cart layout: a loader, an error with retry, an empty message or the list of lines with a total.
 *
 * @param state cart state to display
 * @param onRetry called when the user taps "Try again"
 * @param onSelectProduct called when a line's image is tapped
 * @param onChangeQuantity called with the product id and +1 or -1 from the stepper
 * @param onRemove called with the product id when Remove is tapped
 * @param onCheckout called when Checkout is tapped
 */
@Composable
fun CartContent(
    state: CartState,
    onRetry: () -> Unit,
    onSelectProduct: (Product) -> Unit,
    onChangeQuantity: (productId: String, delta: Int) -> Unit,
    onRemove: (productId: String) -> Unit,
    onCheckout: () -> Unit,
) {
    when {
        state.isLoading -> AppLoaderUI(
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize(),
            message = "Loading your cart..."
        )

        state.error != null -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium, Alignment.CenterVertically)
        ) {
            ErrorMessage(message = state.error)
            AppButton(text = "Try again", onClick = onRetry)
        }

        state.lines.isEmpty() -> Column(
            modifier = Modifier.fillMaxSize().padding(AppTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "Your cart is empty", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Add something from a product page.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        else -> Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(AppTheme.spacing.medium),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
            ) {
                items(state.lines, key = { it.product.id }) { line ->
                    CartLineRow(
                        line = line,
                        onClick = { onSelectProduct(line.product) },
                        onChangeQuantity = { delta -> onChangeQuantity(line.product.id, delta) },
                        onRemove = { onRemove(line.product.id) }
                    )
                }
            }
            HorizontalDivider()
            CartSummary(state = state, onCheckout = onCheckout)
        }
    }
}

/**
 * One cart row: image, name, price, quantity stepper and remove button.
 *
 * @param line product and quantity to show
 * @param onClick called when the image is tapped
 * @param onChangeQuantity called with +1 or -1
 * @param onRemove called when the delete icon is tapped
 */
@Composable
private fun CartLineRow(
    line: CartLine,
    onClick: () -> Unit,
    onChangeQuantity: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = line.product.imageUrl,
            contentDescription = line.product.name,
            modifier = Modifier.size(88.dp).clickable(onClick = onClick),
            contentScale = ContentScale.Crop
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
        ) {
            Text(text = line.product.name, style = MaterialTheme.typography.titleSmall)
            Text(text = formatPrice(line.product.price))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { onChangeQuantity(-1) }) { Text("-") }
                Text(
                    text = line.quantity.toString(),
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.medium),
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedButton(
                    onClick = { onChangeQuantity(1) },
                    enabled = line.quantity < MAX_CART_QUANTITY
                ) { Text("+") }
                IconButton(onClick = onRemove) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_delete_24),
                        contentDescription = "Remove ${line.product.name} from cart"
                    )
                }
            }
        }
    }
}

/**
 * Footer with the item count, the total price and a disabled checkout button.
 *
 * @param state cart state providing the total and item count
 */
@Composable
private fun CartSummary(state: CartState, onCheckout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(AppTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Total (${state.itemCount} ${if (state.itemCount == 1) "item" else "items"})",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = formatPrice(state.total),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        AppButton(
            text = "Checkout",
            onClick = onCheckout,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

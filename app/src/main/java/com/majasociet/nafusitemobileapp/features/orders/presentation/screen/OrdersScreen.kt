package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.majasociet.nafusitemobileapp.features.orders.domain.model.progress
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.listLabel
import com.majasociet.nafusitemobileapp.shared.components.SegmentedStepper
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.formatOrderDate
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.label
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrdersState
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrdersViewModel
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BottomTabScreenScaffold
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * The Orders tab: the customer's order history, newest first.
 *
 * @param navigateToSearch navigate to search screen
 * @param navigateToProfile navigate to profile screen
 * @param navigateToOrder called with an order's id when its card is tapped
 */
@Composable
fun OrdersScreen(
    navigateToSearch: () -> Unit,
    navigateToProfile: () -> Unit,
    navigateToOrder: (orderId: String) -> Unit,
    viewModel: OrdersViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    BottomTabScreenScaffold(
        navigateToProfile = navigateToProfile,
        navigateToSearch = navigateToSearch,
        title = "Orders",
        content = {
            OrdersContent(state = state, onRetry = viewModel::retry, onOrderClick = navigateToOrder)
        }
    )
}

/**
 * Stateless orders layout: a loader, an error with retry, an empty message or the list of orders.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped
 * @param onOrderClick called with the id of the tapped order
 */
@Composable
fun OrdersContent(
    state: OrdersState,
    onRetry: () -> Unit,
    onOrderClick: (String) -> Unit,
) {
    when {
        state.isLoading -> AppLoaderUI(modifier = Modifier.fillMaxSize(), message = "Loading your orders...")

        state.error != null -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium, Alignment.CenterVertically)
        ) {
            ErrorMessage(message = state.error)
            AppButton(text = "Try again", onClick = onRetry)
        }

        state.orders.isEmpty() -> Column(
            modifier = Modifier.fillMaxSize().padding(AppTheme.spacing.large),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("No orders yet", style = MaterialTheme.typography.titleMedium)
            Text(
                "Your orders will show up here after checkout.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
        ) {
            items(state.orders, key = { it.id }) { order ->
                OrderCard(order = order, onClick = { onOrderClick(order.id) })
            }
        }
    }
}

@Composable
private fun OrderCard(order: Order, onClick: () -> Unit) {
    val itemCount = order.items.sumOf { it.quantity }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(AppTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extraSmall)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatOrderDate(order.createdAt), style = MaterialTheme.typography.titleSmall)
                Text(
                    order.status.label(),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                order.items.firstOrNull()?.let {
                    AsyncImage(
                        model = it.imageUrl,
                        contentDescription = it.name,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.items.firstOrNull()?.name ?: "Order", maxLines = 1, style = MaterialTheme.typography.bodyMedium)
                    Text("$itemCount ${if (itemCount == 1) "item" else "items"}", style = MaterialTheme.typography.bodySmall)
                }
                Text(formatPrice(order.total), style = MaterialTheme.typography.titleMedium)
            }
            val progress = order.progress()
            if (!progress.isUnknown) {
                SegmentedStepper(
                    totalSteps = progress.total,
                    currentStep = progress.doneCount,
                    barHeight = 4.dp,
                    spaceBetween = 4.dp,
                    modifier = Modifier.padding(top = AppTheme.spacing.small)
                )
            }
            Text(progress.listLabel(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

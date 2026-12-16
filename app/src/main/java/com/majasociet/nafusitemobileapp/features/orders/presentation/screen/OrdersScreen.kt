package com.majasociet.nafusitemobileapp.features.orders.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.formatOrderDate
import com.majasociet.nafusitemobileapp.features.orders.presentation.components.label
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrdersEffect
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrdersState
import com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel.OrdersViewModel
import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BottomTabScreenScaffold
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.features.orders.domain.model.OrderStatus
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * The Orders tab: the customer's order history, newest first. A finished order can be swiped to delete it, which
 * only hides it: the order is archived and the shop keeps it.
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
    val context = LocalContext.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OrdersEffect.ShowMessage -> ToastUtils.show(context, effect.text)
        }
    }

    BottomTabScreenScaffold(
        navigateToProfile = navigateToProfile,
        navigateToSearch = navigateToSearch,
        title = "Orders",
        content = {
            OrdersContent(
                state = state,
                onRetry = viewModel::retry,
                onOrderClick = navigateToOrder,
                onDelete = viewModel::onDeleteRequested,
                onConfirmDelete = viewModel::onDeleteConfirmed,
                onDismissDelete = viewModel::onDeleteDismissed,
            )
        }
    )
}

/**
 * Stateless orders layout: a loader, an error with retry, an empty message or the list of orders.
 *
 * @param state what to show
 * @param onRetry called when "Try again" is tapped
 * @param onOrderClick called with the id of the tapped order
 * @param onDelete called with a finished order the customer swiped to delete
 * @param onConfirmDelete called when deleting is confirmed in the dialog
 * @param onDismissDelete called when the dialog is dismissed
 */
@Composable
fun OrdersContent(
    state: OrdersState,
    onRetry: () -> Unit,
    onOrderClick: (String) -> Unit,
    onDelete: (Order) -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onDismissDelete: () -> Unit = {},
) {
    when {
        state.isLoading -> AppLoaderUI(onRetry = onRetry, modifier = Modifier.fillMaxSize(), message = "Loading your orders...")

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
                SwipeToDeleteOrderCard(
                    order = order,
                    onClick = { onOrderClick(order.id) },
                    onDelete = { onDelete(order) }
                )
            }
        }
    }

    state.pendingDelete?.let {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete this order?") },
            text = { Text("It will be removed from your orders. We keep a record of it, so we can still help you with it.") },
            confirmButton = { TextButton(onClick = onConfirmDelete) { Text("Delete") } },
            dismissButton = { TextButton(onClick = onDismissDelete) { Text("Keep") } }
        )
    }
}

/**
 * An order card. A finished order can be swiped to the left to delete it; the card always springs back and only
 * leaves the list once the customer confirms. Orders still in progress do not swipe.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteOrderCard(order: Order, onClick: () -> Unit, onDelete: () -> Unit) {
    if (!order.isDeletableByCustomer) {
        OrderCard(order = order, onClick = onClick)
        return
    }
    val latestOnDelete by rememberUpdatedState(onDelete)
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            if (target == SwipeToDismissBoxValue.EndToStart) latestOnDelete()
            false
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        modifier = Modifier.semantics {
            // Swiping is not possible with a screen reader, so offer the same action another way
            customActions = listOf(CustomAccessibilityAction("Delete order") { latestOnDelete(); true })
        },
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val swiping = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (swiping) MaterialTheme.colorScheme.errorContainer else Color.Transparent)
                    .padding(horizontal = AppTheme.spacing.large),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (swiping) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_delete_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    ) {
        OrderCard(order = order, onClick = onClick)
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
                    // Green once the order is paid; the other statuses keep the brand colour
                    color = if (order.status == OrderStatus.PAID) AppTheme.success else MaterialTheme.colorScheme.primary,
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
        }
    }
}

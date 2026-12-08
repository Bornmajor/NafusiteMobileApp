package com.majasociet.nafusitemobileapp.shared.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.carts.presentation.viewmodel.CartQuickViewModel
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme


/**
 * Scaffold for the bottom tab screens: a bold title on the left, then search, an optional cart with
 * an item-count badge, and the profile button.
 * @param title - screen title
 * @param navigateToCart - when set, a cart button with a badge is shown
 */
@Composable
fun BottomTabScreenScaffold(
    navigateToProfile: () -> Unit,
    navigateToSearch: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Nafusite",
    navigateToCart: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = AppTheme.spacing.medium, end = AppTheme.spacing.small),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = navigateToSearch) {
                    Icon(
                        modifier = Modifier.size(26.dp),
                        painter = painterResource(R.drawable.baseline_search_24),
                        contentDescription = "Search"
                    )
                }
                if (navigateToCart != null) {
                    CartButton(onClick = navigateToCart)
                }
                IconButton(onClick = navigateToProfile) {
                    Icon(
                        modifier = Modifier.size(26.dp),
                        painter = painterResource(R.drawable.baseline_person_24),
                        contentDescription = "Profile"
                    )
                }
            }
        },
        content = { innerPadding ->
            Box(
                modifier = Modifier.padding(innerPadding).fillMaxSize()
            ) {
                content()
            }
        }
    )
}

/**
 * Cart icon with a badge showing the number of items in the cart.
 *
 * @param onClick called when tapped
 * @param viewModel supplies the item count
 */
@Composable
private fun CartButton(
    onClick: () -> Unit,
    viewModel: CartQuickViewModel = hiltViewModel(),
) {
    val count = viewModel.count.collectAsStateWithLifecycle().value
    IconButton(onClick = onClick) {
        BadgedBox(
            badge = {
                if (count > 0) {
                    Badge { Text(if (count > 99) "99+" else count.toString()) }
                }
            }
        ) {
            Icon(
                modifier = Modifier.size(26.dp),
                painter = painterResource(R.drawable.baseline_shopping_cart_24),
                contentDescription = if (count > 0) "Cart, $count items" else "Cart"
            )
        }
    }
}

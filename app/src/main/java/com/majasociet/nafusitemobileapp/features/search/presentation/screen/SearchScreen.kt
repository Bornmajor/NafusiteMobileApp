package com.majasociet.nafusitemobileapp.features.search.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.products.domain.model.Product
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartQuickViewModel
import com.majasociet.nafusitemobileapp.features.products.presentation.components.ProductGrid
import com.majasociet.nafusitemobileapp.features.search.presentation.viewmodel.SearchState
import com.majasociet.nafusitemobileapp.features.search.presentation.viewmodel.SearchViewModel
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistViewModel
import com.majasociet.nafusitemobileapp.features.wishlist.presentation.viewmodel.WishlistEffect
import com.majasociet.nafusitemobileapp.features.cart.presentation.viewmodel.CartEffect
import com.majasociet.nafusitemobileapp.shared.components.ToastEffects
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Search screen: a text field in the top bar and matching products in a grid below.
 */
@Composable
fun SearchScreen(
    navigateBack: () -> Unit,
    navigateToProduct: (Product) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
    wishlistViewModel: WishlistViewModel = hiltViewModel(),
    cartViewModel: CartQuickViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value
    val wishlistState = wishlistViewModel.state.collectAsStateWithLifecycle().value
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    ToastEffects(wishlistViewModel.effects) { (it as? WishlistEffect.ShowMessage)?.text }
    ToastEffects(cartViewModel.effects) { (it as? CartEffect.ShowMessage)?.text }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = AppTheme.spacing.medium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = navigateBack) {
                    Icon(
                        modifier = Modifier.size(30.dp),
                        painter = painterResource(R.drawable.arrow_back_24px),
                        contentDescription = "Go back"
                    )
                }
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    placeholder = { Text("Search products", maxLines = 1) },
                    singleLine = true,
                    shape = CircleShape,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.baseline_search_24),
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(
                                    painter = painterResource(R.drawable.close_24px),
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() })
                )
            }
        }
    ) { innerPadding ->
        SearchContent(
            state = state,
            onRetry = viewModel::retry,
            onSelectProduct = navigateToProduct,
            likedIds = wishlistState.likedIds,
            onToggleLike = { product -> wishlistViewModel.toggle(product.id) },
            onAddToCart = { product -> cartViewModel.add(product.id) },
            modifier = Modifier.padding(innerPadding).fillMaxSize()
        )
    }
}

/**
 * Stateless search layout: a loader, an error, a prompt, "no results" or the result grid.
 *
 * @param state search state to display
 * @param onRetry called when the user taps "Try again"
 * @param onSelectProduct called when a product is tapped
 * @param likedIds ids of wishlisted products
 * @param onToggleLike called when a heart is tapped
 * @param onAddToCart called when a cart icon is tapped
 * @param modifier modifier for the content
 */
@Composable
fun SearchContent(
    state: SearchState,
    onRetry: () -> Unit,
    onSelectProduct: (Product) -> Unit,
    likedIds: Set<String> = emptySet(),
    onToggleLike: (Product) -> Unit = {},
    onAddToCart: (Product) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> AppLoaderUI(
            onRetry = onRetry,
            modifier = modifier,
            message = "Loading products..."
        )

        state.error != null -> Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium, Alignment.CenterVertically)
        ) {
            ErrorMessage(message = state.error)
            AppButton(text = "Try again", onClick = onRetry)
        }

        state.searchedQuery.isBlank() -> SearchMessage(
            modifier = modifier,
            text = "Search for a ring, necklace, bracelet and more"
        )

        state.results.isEmpty() -> SearchMessage(
            modifier = modifier,
            text = "No results for \"${state.searchedQuery.trim()}\""
        )

        else -> ProductGrid(
            products = state.results,
            onSelectProduct = onSelectProduct,
            likedIds = likedIds,
            onToggleLike = onToggleLike,
            onAddToCart = onAddToCart,
            modifier = modifier
        )
    }
}

/**
 * Centred message for empty and no-result states.
 *
 * @param text message to show
 * @param modifier modifier for the message
 */
@Composable
private fun SearchMessage(text: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(AppTheme.spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
    }
}

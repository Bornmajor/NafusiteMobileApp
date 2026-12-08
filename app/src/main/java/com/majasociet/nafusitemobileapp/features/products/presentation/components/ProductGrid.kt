package com.majasociet.nafusitemobileapp.features.products.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Grid of product cards, two per row, used by the category, search and wishlist screens.
 */
@Composable
fun ProductGrid(
    products: List<Product>,
    onSelectProduct: (Product) -> Unit,
    modifier: Modifier = Modifier,
    likedIds: Set<String> = emptySet(),
    onToggleLike: (Product) -> Unit = {},
    onAddToCart: (Product) -> Unit = {},
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier,
        contentPadding = PaddingValues(AppTheme.spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
    ) {
        items(products, key = { it.id }) { product ->
            ProductCard(
                product = product,
                onSelectProduct = onSelectProduct,
                isLiked = product.id in likedIds,
                onToggleLike = onToggleLike,
                onAddToCart = onAddToCart,
            )
        }
    }
}

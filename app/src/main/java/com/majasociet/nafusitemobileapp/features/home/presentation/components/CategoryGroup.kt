package com.majasociet.nafusitemobileapp.features.home.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.features.products.presentation.components.ProductCard
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * This is the category group for a category.
 */
@Composable
fun CategoryGroup(
    category: Category,
    products: List<Product>,
    onExpandCategory: (Category) -> Unit,
    onSelectProduct: (Product) -> Unit,
    likedIds: Set<String> = emptySet(),
    onToggleLike: (Product) -> Unit = {},
    onAddToCart: (Product) -> Unit = {}
    ){

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        HeaderGroup(
            title = category.title,
            onExpand = { onExpandCategory(category) }
        )
        if(products.isNotEmpty()){
            ProductsGroup(
                products = products,
                onSelectProduct = onSelectProduct,
                likedIds = likedIds,
                onToggleLike = onToggleLike,
                onAddToCart = onAddToCart
            )
        }else{
            Text(
                text = "No products found",
                style = MaterialTheme.typography.bodyMedium
            )
        }

    }

}

/**
 * This is the products group for a category.
 */
@Composable
fun ProductsGroup(
    products: List<Product>,
    onSelectProduct: (Product) -> Unit,
    likedIds: Set<String> = emptySet(),
    onToggleLike: (Product) -> Unit = {},
    onAddToCart: (Product) -> Unit = {}
){
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            AppTheme.spacing.medium
        )
    ) {
        items(products){
            product ->
            ProductCard(
                modifier = Modifier.width(170.dp),
                product = product,
                onSelectProduct = onSelectProduct,
                isLiked = product.id in likedIds,
                onToggleLike = onToggleLike,
                onAddToCart = onAddToCart
            )
        }
    }
}

/**
 * This is the header group for a category.
 */
@Composable
fun HeaderGroup(
    title: String,
    onExpand: () -> Unit
){
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ){
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge
        )
        IconButton(
            onClick = onExpand
        ) {
            Icon(
                painter = painterResource(R.drawable.arrow_forward_ios_24px),
                modifier = Modifier.size(30.dp),
                contentDescription = "Expand category"
            )
        }
    }
}

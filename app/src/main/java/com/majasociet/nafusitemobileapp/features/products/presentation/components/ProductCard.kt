package com.majasociet.nafusitemobileapp.features.products.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * This is a card for a product.
 */
@Composable
fun ProductCard(
    product: Product,
    onSelectProduct: (Product)-> Unit,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    onToggleLike: (Product) -> Unit = {},
) {
    Column(
        modifier = modifier.clickable {
            onSelectProduct(product)
        },
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small),
        horizontalAlignment = Alignment.Start
    ) {
        AsyncImage(
            model = product.imageUrl,
            contentDescription = product.name,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            contentScale = ContentScale.Crop
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            //Text content
            Column(
                modifier = Modifier.weight(2f),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
            ) {
                Text(
                    text = product.name,
                )
                Text(
                    text = formatPrice(product.price)
                )
            }
            // Wishlist item
            LikeButton(
                modifier = Modifier.weight(1f),
                isLiked = isLiked,
                onLike = { onToggleLike(product) }
            )


        }
    }



}

@Composable
fun LikeButton(
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    onLike: () -> Unit
){
    IconButton(
        onClick = onLike
    ){

        Icon(
            painter = if(isLiked) painterResource(R.drawable.baseline_favorite_24)
            else
            painterResource(R.drawable.outline_favorite_border_24),
            contentDescription = if (isLiked) "Remove from wishlist" else "Add to wishlist",
            modifier = Modifier.size(28.dp),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}
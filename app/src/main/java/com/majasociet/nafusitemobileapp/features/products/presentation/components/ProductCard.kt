package com.majasociet.nafusitemobileapp.features.products.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import com.majasociet.nafusitemobileapp.shared.utils.formatPrice
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Card for a product: rounded image with a heart, name, price, an add-to-cart button and a "Buy Now" pill.
 * "Buy Now" opens the product until checkout exists.
 */
@Composable
fun ProductCard(
    product: Product,
    onSelectProduct: (Product) -> Unit,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    onToggleLike: (Product) -> Unit = {},
    onAddToCart: (Product) -> Unit = {},
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onSelectProduct(product) }
        ) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                contentScale = ContentScale.Crop
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(AppTheme.spacing.small),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            ) {
                LikeButton(
                    modifier = Modifier.size(36.dp),
                    isLiked = isLiked,
                    iconSize = 20.dp,
                    onLike = { onToggleLike(product) }
                )
            }
        }
        Text(
            text = product.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable { onSelectProduct(product) }
        )
        Text(
            text = formatPrice(product.price),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                modifier = Modifier.size(36.dp),
                onClick = { onAddToCart(product) }
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_shopping_cart_24),
                    contentDescription = "Add ${product.name} to cart",
                    modifier = Modifier.size(22.dp)
                )
            }
            Button(
                onClick = { onSelectProduct(product) },
                modifier = Modifier.weight(1f).height(36.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text(text = "Buy Now", style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

/**
 * Heart button that shows whether an item is wishlisted.
 *
 * @param modifier modifier for the button
 * @param isLiked true to show a filled heart
 * @param iconSize size of the heart icon
 * @param onLike called when the button is tapped
 */
@Composable
fun LikeButton(
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 28.dp,
    onLike: () -> Unit
) {
    IconButton(
        modifier = modifier,
        onClick = onLike
    ) {
        Icon(
            painter = if (isLiked) painterResource(R.drawable.baseline_favorite_24)
            else painterResource(R.drawable.outline_favorite_border_24),
            contentDescription = if (isLiked) "Remove from wishlist" else "Add to wishlist",
            modifier = Modifier.size(iconSize),
            tint = MaterialTheme.colorScheme.primary
        )
    }
}

package com.majasociet.nafusitemobileapp.features.home.presentation.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.majasociet.nafusitemobileapp.R

/**
 * A pill-shaped category chip. A selected chip shows a check mark.
 */
@Composable
fun CategoryTab(
    name: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        label = {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    painter = painterResource(R.drawable.check_24px),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else null,
    )
}

package com.majasociet.nafusitemobileapp.shared.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Centred progress indicator with a message.
 *
 * @param modifier modifier for the layout
 * @param message text shown under the indicator
 */
@Composable
fun AppLoaderUI(
    modifier: Modifier = Modifier,
    message: String = "Loading content",
){
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small, Alignment.CenterVertically)
    ) {
        CircularProgressIndicator(
         color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

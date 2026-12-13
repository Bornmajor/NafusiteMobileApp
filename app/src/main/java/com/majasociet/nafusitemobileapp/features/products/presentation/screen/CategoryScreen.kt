package com.majasociet.nafusitemobileapp.features.products.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.products.domain.model.Category
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.CategoriesState
import com.majasociet.nafusitemobileapp.features.products.presentation.viewmodel.CategoriesViewModel
import com.majasociet.nafusitemobileapp.shared.components.AppButton
import com.majasociet.nafusitemobileapp.shared.components.AppLoaderUI
import com.majasociet.nafusitemobileapp.shared.components.BackNavScaffold
import com.majasociet.nafusitemobileapp.shared.components.ErrorMessage
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Lists all categories. Selecting one opens its products.
 */
@Composable
fun CategoryScreen(
    navigateBack: () -> Unit,
    navigateToCategory: (Category) -> Unit,
    viewModel: CategoriesViewModel = hiltViewModel(),
) {
    val state = viewModel.state.collectAsStateWithLifecycle().value

    BackNavScaffold(
        title = "Categories",
        navigateBack = navigateBack
    ) {
        CategoriesContent(
            state = state,
            onRetry = viewModel::retry,
            onSelectCategory = navigateToCategory
        )
    }
}

/**
 * Stateless layout: a loader, an error with retry, an empty message or a two-column grid of category tiles.
 *
 * @param state categories state to display
 * @param onRetry called when the user taps "Try again"
 * @param onSelectCategory called when a category tile is tapped
 */
@Composable
fun CategoriesContent(
    state: CategoriesState,
    onRetry: () -> Unit,
    onSelectCategory: (Category) -> Unit,
) {
    when {
        state.isLoading -> AppLoaderUI(
            onRetry = onRetry,
            modifier = Modifier.fillMaxSize(),
            message = "Loading categories..."
        )

        state.error != null -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium, Alignment.CenterVertically)
        ) {
            ErrorMessage(message = state.error)
            AppButton(text = "Try again", onClick = onRetry)
        }

        state.categories.isEmpty() -> Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "No categories yet", style = MaterialTheme.typography.bodyLarge)
        }

        else -> LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppTheme.spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
        ) {
            items(state.categories, key = { it.id }) { category ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clickable { onSelectCategory(category) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(AppTheme.spacing.medium),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = category.title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            modifier = Modifier.size(18.dp),
                            painter = painterResource(R.drawable.arrow_forward_ios_24px),
                            contentDescription = null
                        )
                    }
                }
            }
        }
    }
}

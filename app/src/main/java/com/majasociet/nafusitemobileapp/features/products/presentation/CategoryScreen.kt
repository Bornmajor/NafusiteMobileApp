package com.majasociet.nafusitemobileapp.features.products.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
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
import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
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
            onRetry = viewModel::load,
            onSelectCategory = navigateToCategory
        )
    }
}

@Composable
fun CategoriesContent(
    state: CategoriesState,
    onRetry: () -> Unit,
    onSelectCategory: (Category) -> Unit,
) {
    when {
        state.isLoading -> AppLoaderUI(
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

        else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(state.categories, key = { it.id }) { category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCategory(category) }
                        .padding(AppTheme.spacing.medium),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = category.title, style = MaterialTheme.typography.titleMedium)
                    Icon(
                        modifier = Modifier.size(20.dp),
                        painter = painterResource(R.drawable.arrow_forward_ios_24px),
                        contentDescription = null
                    )
                }
                HorizontalDivider()
            }
        }
    }
}

package com.majasociet.nafusitemobileapp.features.support.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.majasociet.nafusitemobileapp.BuildConfig
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * About Nafusite: the app's name, version and a short description.
 *
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 */
@Composable
fun AboutScreen(navigateBack: () -> Unit, navigateToSearch: () -> Unit) {
    ProfileScaffold(
        title = "About Nafusite",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
            ) {
                Text("Nafusite", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "Jewellery you can browse, save and order from your phone, with delivery across Kenya.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    )
}

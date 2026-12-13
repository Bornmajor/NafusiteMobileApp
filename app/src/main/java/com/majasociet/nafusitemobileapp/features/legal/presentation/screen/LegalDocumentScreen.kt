package com.majasociet.nafusitemobileapp.features.legal.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.majasociet.nafusitemobileapp.features.legal.presentation.content.LegalContent
import com.majasociet.nafusitemobileapp.features.legal.presentation.content.LegalDocument
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Shows a legal document: a draft notice, the last-updated date and each section.
 *
 * @param document the document to show
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 */
@Composable
fun LegalDocumentScreen(document: LegalDocument, navigateBack: () -> Unit, navigateToSearch: () -> Unit) {
    ProfileScaffold(
        title = document.title,
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = { LegalDocumentContent(document) }
    )
}

/**
 * Stateless layout of a legal document.
 *
 * @param document the document to show
 */
@Composable
fun LegalDocumentContent(document: LegalDocument) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.medium)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = LegalContent.DRAFT_NOTICE,
                modifier = Modifier.padding(AppTheme.spacing.medium),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
        Text(
            text = "Last updated: ${document.lastUpdated}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        document.sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extraSmall)) {
                Text(
                    text = section.heading,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(text = section.body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

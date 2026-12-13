package com.majasociet.nafusitemobileapp.features.support.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.features.support.presentation.content.Faq
import com.majasociet.nafusitemobileapp.features.support.presentation.content.SupportContent
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Help and support: common questions and ways to contact the store.
 *
 * @param navigateBack called when the back button is tapped
 * @param navigateToSearch called when the search button is tapped
 */
@Composable
fun HelpSupportScreen(navigateBack: () -> Unit, navigateToSearch: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    ProfileScaffold(
        title = "Help & support",
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            HelpSupportContent(
                onEmail = { uriHandler.openUri("mailto:${SupportContent.EMAIL}") },
                onCall = { uriHandler.openUri("tel:${SupportContent.PHONE}") },
            )
        }
    )
}

/**
 * Stateless layout of the help screen.
 *
 * @param onEmail called when the email row is tapped
 * @param onCall called when the phone row is tapped
 */
@Composable
fun HelpSupportContent(onEmail: () -> Unit, onCall: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        Text("Frequently asked questions", style = MaterialTheme.typography.titleMedium)
        SupportContent.faqs.forEach { FaqItem(it) }

        Text(
            text = "Contact us",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = AppTheme.spacing.medium)
        )
        ContactRow(label = "Email", value = SupportContent.EMAIL, onClick = onEmail)
        ContactRow(label = "Phone", value = SupportContent.PHONE_DISPLAY, onClick = onCall)
        Text(
            text = "Open ${SupportContent.HOURS}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FaqItem(faq: Faq) {
    var expanded by rememberSaveable(faq.question) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .semantics {
                role = Role.Button
                contentDescription = faq.question + if (expanded) ", expanded" else ", collapsed"
            }
            .padding(vertical = AppTheme.spacing.small),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extraSmall)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = faq.question,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge)
        }
        if (expanded) {
            Text(faq.answer, style = MaterialTheme.typography.bodyMedium)
        }
        HorizontalDivider()
    }
}

@Composable
private fun ContactRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = AppTheme.spacing.small),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}

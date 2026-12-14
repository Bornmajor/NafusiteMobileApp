package com.majasociet.nafusitemobileapp.features.profile.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.platform.LocalContext
import com.majasociet.nafusitemobileapp.BuildConfig
import com.majasociet.nafusitemobileapp.shared.utils.ToastUtils
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.majasociet.nafusitemobileapp.features.settings.domain.model.ThemeMode
import com.majasociet.nafusitemobileapp.features.settings.presentation.components.ThemeDialog
import com.majasociet.nafusitemobileapp.features.settings.presentation.components.label
import com.majasociet.nafusitemobileapp.features.settings.presentation.viewmodel.SettingsEffect
import com.majasociet.nafusitemobileapp.features.settings.presentation.viewmodel.SettingsViewModel
import com.majasociet.nafusitemobileapp.shared.components.CollectEffects
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majasociet.nafusitemobileapp.R
import com.majasociet.nafusitemobileapp.features.profile.domain.model.initialsOf
import com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel.NotificationsViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileAvatar
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileItem
import com.majasociet.nafusitemobileapp.features.profile.presentation.components.ProfileScaffold
import com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel.ProfileViewModel
import com.majasociet.nafusitemobileapp.ui.theme.AppTheme

/**
 * Data and callbacks for the stateless profile layout.
 *
 * @param profileImageUrl url of the avatar
 * @param firstName user's first name
 * @param email user's email
 * @param onEditProfile called when "Edit profile" is tapped
 * @param onAddresses called when "Delivery addresses" is tapped
 * @param onOrders called when "My orders" is tapped
 * @param unreadNotifications how many notifications the customer has not opened, shown on the Notifications row
 * @param onNotifications called when "Notifications" is tapped
 * @param initials letters shown on the avatar when there is no photo
 * @param onHelp called when "Help & support" is tapped
 * @param onPrivacy called when "Privacy policy" is tapped
 * @param onTerms called when "Terms of service" is tapped
 * @param onAbout called when "About Nafusite" is tapped
 * @param themeLabel name of the theme in use, shown on the Theme row
 * @param onTheme called when the Theme row is tapped
 * @param onLogout called when "Logout" is tapped
 */
@Immutable
data class ProfileMainScreenContentState(
    val profileImageUrl: String,
    val firstName: String?,
    val email: String?,
    val onEditProfile: () -> Unit,
    val onAddresses: () -> Unit,
    val onOrders: () -> Unit,
    val unreadNotifications: Int,
    val onNotifications: () -> Unit,
    val initials: String,
    val onHelp: () -> Unit,
    val onPrivacy: () -> Unit,
    val onTerms: () -> Unit,
    val onAbout: () -> Unit,
    val themeLabel: String,
    val onTheme: () -> Unit,
    val onLogout: () -> Unit
)

/**
 * Stateful wrapper: reads state from ViewModel and maps to UI state.
 */
@Composable
fun ProfileMainScreen(
    navigateEditProfile: () -> Unit,
    navigateAddresses: () -> Unit,
    navigateOrders: () -> Unit,
    navigateNotifications: () -> Unit,
    navigateHelp: () -> Unit,
    navigateTerms: () -> Unit,
    navigatePrivacy: () -> Unit,
    navigateAbout: () -> Unit,
    logout: () -> Unit,
    profileViewModel: ProfileViewModel,
    navigateBack: () -> Unit,
    navigateToSearch: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    notificationsViewModel: NotificationsViewModel = hiltViewModel(),
) {
    val unread = notificationsViewModel.state.collectAsStateWithLifecycle().value.unreadCount
    val settings = settingsViewModel.state.collectAsStateWithLifecycle().value
    var showThemeDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    CollectEffects(settingsViewModel.effects) { effect ->
        when (effect) {
            is SettingsEffect.ShowMessage -> ToastUtils.show(context, effect.text)
        }
    }

    val profileState = profileViewModel.state.collectAsStateWithLifecycle().value
    val user = profileState.user

    val contentState = ProfileMainScreenContentState(
        profileImageUrl = user?.profileImgUrl.orEmpty(),
        firstName = user?.firstName,
        email = user?.email,
        onEditProfile = navigateEditProfile,
        onAddresses = navigateAddresses,
        onOrders = navigateOrders,
        unreadNotifications = unread,
        onNotifications = navigateNotifications,
        initials = initialsOf(user?.firstName.orEmpty(), user?.lastName.orEmpty()),
        onHelp = navigateHelp,
        onPrivacy = navigatePrivacy,
        onTerms = navigateTerms,
        onAbout = navigateAbout,
        themeLabel = (settings.themeMode ?: ThemeMode.SYSTEM).label(),
        onTheme = { showThemeDialog = true },
        onLogout = logout
    )

    if (showThemeDialog) {
        ThemeDialog(
            selected = settings.themeMode ?: ThemeMode.SYSTEM,
            onSelect = {
                settingsViewModel.onThemeSelected(it)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    ProfileScaffold(
        navigateBack = navigateBack,
        navigateToSearch = navigateToSearch,
        content = {
            ProfileMainScreenContent(state = contentState)
        }
    )
}

/**
 * Stateless layout: only depends on provided state.
 * @param state - profile main screen content state
 */
@Composable
fun ProfileMainScreenContent(
    state: ProfileMainScreenContentState
) {
    val context = LocalContext.current
    // Settings that are not built yet just say so
    val comingSoon = { ToastUtils.show(context, "Coming soon") }

    Column(
        modifier = Modifier
            .fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileAvatar(imageUrl = state.profileImageUrl, initials = state.initials)

        Spacer(modifier = Modifier.padding(AppTheme.spacing.small))

        state.firstName?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                )
            )
        }

        state.email?.let {
            Text(text = it)
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.large))

        SettingsSection(title = "Account") {
            ProfileItem(
                icon = R.drawable.baseline_person_24,
                title = "Edit profile",
                onClick = state.onEditProfile,
                action = { CaretIconButton(onClick = state.onEditProfile) }
            )
            ProfileItem(
                icon = R.drawable.baseline_home_24,
                title = "Delivery addresses",
                onClick = state.onAddresses,
                action = { CaretIconButton(onClick = state.onAddresses) }
            )
            ProfileItem(
                icon = R.drawable.baseline_inventory_2_24,
                title = "My orders",
                onClick = state.onOrders,
                action = { CaretIconButton(onClick = state.onOrders) }
            )
            ProfileItem(
                icon = R.drawable.baseline_notifications_24,
                title = "Notifications",
                onClick = state.onNotifications,
                action = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.unreadNotifications > 0) {
                            Badge { Text(if (state.unreadNotifications > 99) "99+" else state.unreadNotifications.toString()) }
                        }
                        CaretIconButton(onClick = state.onNotifications)
                    }
                }
            )
        }

        SettingsSection(title = "Preferences") {
            ProfileItem(
                icon = R.drawable.baseline_bedtime_24,
                title = "Theme",
                onClick = state.onTheme,
                action = { ValueWithCaret(value = state.themeLabel, onClick = state.onTheme) }
            )
            ProfileItem(
                icon = R.drawable.baseline_language_24,
                title = "Language",
                onClick = comingSoon,
                action = { ValueWithCaret(value = "English", onClick = comingSoon) }
            )
        }

        SettingsSection(title = "Support & legal") {
            ProfileItem(
                icon = R.drawable.baseline_help_24,
                title = "Help & support",
                onClick = state.onHelp,
                action = { CaretIconButton(onClick = state.onHelp) }
            )
            ProfileItem(
                icon = R.drawable.baseline_lock_24,
                title = "Privacy policy",
                onClick = state.onPrivacy,
                action = { CaretIconButton(onClick = state.onPrivacy) }
            )
            ProfileItem(
                icon = R.drawable.baseline_description_24,
                title = "Terms of service",
                onClick = state.onTerms,
                action = { CaretIconButton(onClick = state.onTerms) }
            )
            ProfileItem(
                icon = R.drawable.baseline_info_24,
                title = "About Nafusite",
                onClick = state.onAbout,
                action = { ValueWithCaret(value = "v${BuildConfig.VERSION_NAME}", onClick = state.onAbout) }
            )
        }

        SettingsSection(title = null) {
            ProfileItem(
                icon = R.drawable.baseline_exit_to_app_24,
                title = "Logout",
                onClick = state.onLogout,
                action = { CaretIconButton(onClick = state.onLogout) }
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.medium))
    }
}

/** A titled group of settings rows on a rounded card. */
@Composable
private fun SettingsSection(
    title: String?,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AppTheme.spacing.medium),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.small)
    ) {
        if (title != null) {
            Text(
                text = title,
                modifier = Modifier.padding(start = AppTheme.spacing.small),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Column(
                modifier = Modifier.padding(vertical = AppTheme.spacing.small),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.extraSmall)
            ) {
                content()
            }
        }
    }
}

/** A value such as "English" followed by a caret. */
@Composable
private fun ValueWithCaret(value: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CaretIconButton(onClick = onClick)
    }
}

/**
 * Caret icon button
 * @param onClick - on click
 */
@Composable
fun CaretIconButton(
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Icon(
            painter = painterResource(R.drawable.arrow_forward_ios_24px),
            contentDescription = "Arrow Forward"
        )
    }
}
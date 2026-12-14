package com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.notifications.domain.model.Notification

/**
 * UI state of the notifications screen.
 *
 * @param isLoading true until the first load finishes
 * @param notifications the inbox, newest first
 * @param error message to show when loading failed, null otherwise
 */
data class NotificationsState(
    val isLoading: Boolean = true,
    val notifications: List<Notification> = emptyList(),
    val error: String? = null,
) {
    /** How many messages the customer has not opened yet. */
    val unreadCount: Int get() = notifications.count { !it.isRead }

    /** True when "Mark all as read" has something to do. */
    val hasUnread: Boolean get() = unreadCount > 0
}

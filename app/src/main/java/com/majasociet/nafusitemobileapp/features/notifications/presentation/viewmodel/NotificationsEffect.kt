package com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel

/** One-time things the notifications ViewModel asks a screen to do. */
sealed interface NotificationsEffect {
    /**
     * Show a short message, such as a failed update.
     *
     * @param text friendly message to show
     */
    data class ShowMessage(val text: String) : NotificationsEffect

    /**
     * Open the order a notification is about.
     *
     * @param orderId id of the order
     */
    data class OpenOrder(val orderId: String) : NotificationsEffect
}

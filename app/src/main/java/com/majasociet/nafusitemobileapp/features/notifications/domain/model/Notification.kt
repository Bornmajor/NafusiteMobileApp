package com.majasociet.nafusitemobileapp.features.notifications.domain.model

/** What a notification is about, so the app can show it in the right way. */
enum class NotificationType {
    ORDER,
    PROMO,
    INFO;

    companion object {
        /** Parses the stored text, falling back to [INFO] for anything missing or unrecognised. */
        fun fromValue(value: String?): NotificationType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: INFO
    }
}

/**
 * One message in the customer's inbox.
 *
 * @param id key of the notification in the database
 * @param title short headline
 * @param body the message
 * @param createdAt when it was created, epoch milliseconds
 * @param isRead true once the customer has opened it
 * @param type what it is about
 * @param orderId the order it is about, so tapping it can open that order; null for other messages
 */
data class Notification(
    val id: String,
    val title: String,
    val body: String,
    val createdAt: Long,
    val isRead: Boolean,
    val type: NotificationType,
    val orderId: String? = null,
)

package com.majasociet.nafusitemobileapp.features.notifications.domain.repository

import com.majasociet.nafusitemobileapp.features.notifications.domain.model.Notification
import kotlinx.coroutines.flow.Flow

/**
 * The signed-in customer's inbox. Messages are created by the shop (the backend, or by hand in the Firebase console);
 * the app can only read them, mark them read and delete them.
 */
interface NotificationRepository {
    /**
     * Emits the most recent notifications, newest first, now and whenever they change.
     * Emits an empty list while nobody is signed in, and follows the account when the user changes.
     */
    fun observeNotifications(): Flow<List<Notification>>

    /**
     * Marks notifications as read. Offline, the change is applied on the phone and sent later.
     * Fails with [com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException] when nobody is signed in.
     *
     * @param ids keys of the notifications to mark
     */
    suspend fun markRead(ids: List<String>): Result<Unit>

    /**
     * Removes one notification from the inbox.
     *
     * @param id key of the notification to remove
     */
    suspend fun delete(id: String): Result<Unit>
}

/** How many of the most recent notifications the app loads. Older ones stay in the database. */
const val MAX_NOTIFICATIONS = 50

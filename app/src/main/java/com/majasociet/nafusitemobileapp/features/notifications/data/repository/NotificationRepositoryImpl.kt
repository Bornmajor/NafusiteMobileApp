package com.majasociet.nafusitemobileapp.features.notifications.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.majasociet.nafusitemobileapp.features.notifications.data.model.NotificationRemote
import com.majasociet.nafusitemobileapp.features.notifications.data.model.toDomain
import com.majasociet.nafusitemobileapp.features.notifications.domain.model.Notification
import com.majasociet.nafusitemobileapp.features.notifications.domain.repository.MAX_NOTIFICATIONS
import com.majasociet.nafusitemobileapp.features.notifications.domain.repository.NotificationRepository
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import com.majasociet.nafusitemobileapp.shared.errors.mapErrors
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import com.majasociet.nafusitemobileapp.shared.firebase.awaitOrQueue
import com.majasociet.nafusitemobileapp.shared.firebase.observeSnapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Reads the inbox at notifications/{uid}/{id}. It lives outside users/{uid} on purpose: the customer may only mark
 * messages read or delete them, and only the shop can create them (see docs/FIREBASE_RULES.md). Only the latest
 * [MAX_NOTIFICATIONS] are loaded.
 */
class NotificationRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val currentUser: CurrentUserProvider,
) : NotificationRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeNotifications(): Flow<List<Notification>> =
        currentUser.observeUserId().flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                latest(userId).observeSnapshots().map { it.toNotifications() }
            }
        }.mapErrors("We couldn't load your notifications.")

    override suspend fun markRead(ids: List<String>): Result<Unit> =
        safeCall("We couldn't update your notifications. Please try again.") {
            val userId = currentUser.currentUserId() ?: throw NotSignedInException()
            if (ids.isNotEmpty()) {
                // One write for all of them. Offline it is applied on the phone and sent later
                database.reference.child("notifications").child(userId)
                    .updateChildren(ids.associate { "$it/read" to true })
                    .awaitOrQueue()
            }
            Unit
        }

    override suspend fun delete(id: String): Result<Unit> =
        safeCall("We couldn't delete that notification. Please try again.") {
            val userId = currentUser.currentUserId() ?: throw NotSignedInException()
            database.reference.child("notifications").child(userId).child(id).removeValue().awaitOrQueue()
            Unit
        }

    /**
     * The query for the latest notifications. Push keys are in time order, so the last ones are the newest.
     * [com.majasociet.nafusitemobileapp.shared.firebase.SyncKeeper] keeps this same query ready offline.
     */
    private fun latest(userId: String): Query =
        database.reference.child("notifications").child(userId).limitToLast(MAX_NOTIFICATIONS)

    /** Newest first; entries that cannot be read are skipped. */
    private fun DataSnapshot.toNotifications(): List<Notification> = children
        .mapNotNull { child ->
            val id = child.key ?: return@mapNotNull null
            child.getValue(NotificationRemote::class.java)?.toDomain(id)
        }
        .sortedWith(compareByDescending<Notification> { it.createdAt }.thenByDescending { it.id })
}

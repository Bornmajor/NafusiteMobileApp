package com.majasociet.nafusitemobileapp.features.notifications.data.model

import com.majasociet.nafusitemobileapp.features.notifications.domain.model.Notification
import com.majasociet.nafusitemobileapp.features.notifications.domain.model.NotificationType

/**
 * Firebase shape of a notification at notifications/{uid}/{id}. Needs defaults and a no-arg constructor for Firebase
 * reflection.
 * The stored field is called `read`, so the property has the same name.
 */
data class NotificationRemote(
    val title: String = "",
    val body: String = "",
    val createdAt: Long = 0,
    val read: Boolean = false,
    val type: String? = null,
    val orderId: String? = null,
)

/** Maps the database model to the domain model, using the node key as the notification id. */
fun NotificationRemote.toDomain(id: String): Notification = Notification(
    id = id,
    title = title,
    body = body,
    createdAt = createdAt,
    isRead = read,
    type = NotificationType.fromValue(type),
    orderId = orderId?.takeIf { it.isNotBlank() },
)

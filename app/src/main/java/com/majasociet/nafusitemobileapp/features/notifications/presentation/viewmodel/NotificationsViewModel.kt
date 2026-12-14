package com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.majasociet.nafusitemobileapp.features.notifications.domain.model.Notification
import com.majasociet.nafusitemobileapp.features.notifications.domain.repository.NotificationRepository
import com.majasociet.nafusitemobileapp.shared.effects.EffectChannel
import com.majasociet.nafusitemobileapp.shared.errors.userMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Shows the customer's inbox, marks messages read and opens the order a message is about. The profile screen also
 * uses it for the unread count on the Notifications row.
 */
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: NotificationRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(NotificationsState())
    val state = _state.asStateFlow()

    private val _effects = EffectChannel<NotificationsEffect>()

    /** One-time effects for the screen, such as a toast or opening an order. */
    val effects: Flow<NotificationsEffect> = _effects.flow

    private var job: Job? = null

    init {
        observe()
    }

    /** Loads again after a failure or a stalled load. */
    fun retry() = observe()

    /**
     * Handles a tap on a message: marks it read and, when it is about an order, opens that order.
     *
     * @param notification the message that was tapped
     */
    fun onOpen(notification: Notification) {
        if (!notification.isRead) markRead(listOf(notification.id))
        notification.orderId?.let { orderId ->
            viewModelScope.launch { _effects.send(NotificationsEffect.OpenOrder(orderId)) }
        }
    }

    /** Marks every unread message as read. */
    fun onMarkAllRead() {
        val unread = _state.value.notifications.filter { !it.isRead }.map { it.id }
        if (unread.isNotEmpty()) markRead(unread)
    }

    private fun markRead(ids: List<String>) {
        viewModelScope.launch {
            repository.markRead(ids).onFailure { error ->
                _effects.send(NotificationsEffect.ShowMessage(error.userMessage))
            }
        }
    }

    private fun observe() {
        _state.update { it.copy(isLoading = true, error = null) }
        job?.cancel()
        job = viewModelScope.launch {
            repository.observeNotifications()
                .catch { error -> _state.update { it.copy(isLoading = false, error = error.userMessage) } }
                .collect { list -> _state.update { it.copy(isLoading = false, error = null, notifications = list) } }
        }
    }
}

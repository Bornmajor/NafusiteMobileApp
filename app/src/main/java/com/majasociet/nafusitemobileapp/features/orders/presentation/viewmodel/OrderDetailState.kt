package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order

/**
 * UI state of the order detail screen.
 *
 * @param isLoading true until the order has loaded
 * @param order the order, or null while loading or when it does not exist
 * @param error message when loading failed, null otherwise
 * @param notFound true when the order does not exist
 * @param isCancelling true while a cancel is running
 * @param showCancelConfirm true while the cancel confirmation is open
 * @param isDeleting true while a delete is running
 * @param showDeleteConfirm true while the delete confirmation is open
 * @param isOnline false while the phone cannot reach the server; cancelling waits until it can
 */
data class OrderDetailState(
    val isLoading: Boolean = true,
    val order: Order? = null,
    val error: String? = null,
    val notFound: Boolean = false,
    val isCancelling: Boolean = false,
    val showCancelConfirm: Boolean = false,
    val isDeleting: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val isOnline: Boolean = true,
) {
    /** True when the Cancel order button should be shown, even if it is disabled. */
    val showCancel: Boolean get() = order?.isCancellableByCustomer == true

    /** True when the Cancel order button can be used now. */
    val canCancel: Boolean get() = showCancel && !isCancelling && isOnline

    /** True when the Delete order button should be shown: the order is finished and not deleted yet. */
    val showDelete: Boolean get() = order?.isDeletableByCustomer == true

    /** True when the Delete order button can be used now. Works offline, the change is saved and synced later. */
    val canDelete: Boolean get() = showDelete && !isDeleting
}

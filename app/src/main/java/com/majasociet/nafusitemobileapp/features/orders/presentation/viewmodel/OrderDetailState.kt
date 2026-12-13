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
 */
data class OrderDetailState(
    val isLoading: Boolean = true,
    val order: Order? = null,
    val error: String? = null,
    val notFound: Boolean = false,
    val isCancelling: Boolean = false,
    val showCancelConfirm: Boolean = false,
) {
    /** True when the Cancel order button should be offered. */
    val canCancel: Boolean get() = order?.isCancellableByCustomer == true && !isCancelling
}

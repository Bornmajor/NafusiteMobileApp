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
 * @param isOnline false while the phone cannot reach the server; cancelling and paying wait until it can
 * @param isGooglePayChecked true once Google Pay has said whether this phone can pay
 * @param isGooglePayReady true when this phone can pay with Google Pay
 * @param isPaying true from tapping Pay until the payment has been decided, the Google Pay sheet included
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
    val isGooglePayChecked: Boolean = false,
    val isGooglePayReady: Boolean = false,
    val isPaying: Boolean = false,
) {
    /** True when the Cancel order button should be shown, even if it is disabled. */
    val showCancel: Boolean get() = order?.isCancellableByCustomer == true

    /** True when the Cancel order button can be used now. Not while a payment is under way. */
    val canCancel: Boolean get() = showCancel && !isCancelling && isOnline && !isPaying

    /** True when the order waits for payment, so the Pay area should be shown. */
    val showPay: Boolean get() = order?.isPayableByCustomer == true

    /** True when the Google Pay button should be shown. */
    val showPayButton: Boolean get() = showPay && isGooglePayReady

    /** True when Google Pay was checked and this phone cannot use it, so a hint is shown instead of the button. */
    val showPayUnavailable: Boolean get() = showPay && isGooglePayChecked && !isGooglePayReady

    /** True when the Google Pay button can be tapped now. */
    val canPay: Boolean get() = showPayButton && !isPaying && isOnline && !isCancelling

    /** One note for the bottom of the screen while offline, naming what needs a connection, or null when online or nothing does. */
    val offlineNote: String? get() = when {
        isOnline -> null
        showPayButton && showCancel -> "You are offline. Connect to the internet to pay or cancel this order."
        showPayButton -> "You are offline. Connect to the internet to pay."
        showCancel -> "You are offline. Connect to the internet to cancel this order."
        else -> null
    }

    /** True when the Delete order button should be shown: the order is finished and not deleted yet. */
    val showDelete: Boolean get() = order?.isDeletableByCustomer == true

    /** True when the Delete order button can be used now. Works offline, the change is saved and synced later. */
    val canDelete: Boolean get() = showDelete && !isDeleting
}

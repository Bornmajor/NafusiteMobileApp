package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import com.majasociet.nafusitemobileapp.features.orders.domain.model.Order

/**
 * UI state of the Orders tab.
 *
 * @param isLoading true until the first load finishes
 * @param orders the customer's orders, newest first
 * @param error message when loading failed, null otherwise
 */
data class OrdersState(
    val isLoading: Boolean = true,
    val orders: List<Order> = emptyList(),
    val error: String? = null,
)

package com.majasociet.nafusitemobileapp.features.orders.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome

/** Toast text after an order was deleted. Offline, the change is only saved on the phone until it can sync. */
fun orderDeletedMessage(outcome: WriteOutcome): String =
    if (outcome == WriteOutcome.QUEUED) "Order deleted. It will sync when you're back online." else "Order deleted"

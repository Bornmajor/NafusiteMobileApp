package com.majasociet.nafusitemobileapp.shared.utils

import java.text.NumberFormat
import java.util.Locale

private const val CURRENCY_CODE = "KES"

/** Formats a whole-shilling price for display, e.g. 12500 -> "KES 12,500". */
fun formatPrice(price: Int): String {
    val amount = NumberFormat.getIntegerInstance(Locale.US).format(price)
    return "$CURRENCY_CODE $amount"
}

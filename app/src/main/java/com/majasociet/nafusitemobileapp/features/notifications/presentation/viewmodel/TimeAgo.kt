package com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS

/**
 * Short, friendly age of a message: "Just now", "5m ago", "3h ago", "Yesterday", "3d ago", then a date.
 * Days are counted on the calendar (in [timeZone]), so a message from 23:00 is "Yesterday" at 01:00.
 *
 * @param then when the message was created, epoch milliseconds
 * @param now the current time, epoch milliseconds
 * @param timeZone the phone's time zone
 * @param locale the phone's language, used for the date
 */
fun timeAgo(
    then: Long,
    now: Long,
    timeZone: TimeZone = TimeZone.getDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    val elapsed = now - then
    if (elapsed < MINUTE_MS) return "Just now"   // also covers a clock a little ahead of the server
    if (elapsed < HOUR_MS) return "${elapsed / MINUTE_MS}m ago"

    val days = Math.round((startOfDay(now, timeZone) - startOfDay(then, timeZone)) / DAY_MS.toDouble()).toInt()
    return when {
        days <= 0 -> "${elapsed / HOUR_MS}h ago"
        days == 1 -> "Yesterday"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("d MMM yyyy", locale).apply { this.timeZone = timeZone }.format(Date(then))
    }
}

private fun startOfDay(millis: Long, timeZone: TimeZone): Long =
    Calendar.getInstance(timeZone).apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

package com.majasociet.nafusitemobileapp.features.notifications.presentation.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class TimeAgoTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        Calendar.getInstance(utc).apply { clear(); set(2026, Calendar.DECEMBER, day, hour, minute) }.timeInMillis

    private fun ago(then: Long, now: Long) = timeAgo(then, now, utc, Locale.ENGLISH)

    @Test
    fun `under a minute is just now`() {
        assertEquals("Just now", ago(at(14, 10, 0), at(14, 10, 0) + 59_000))
    }

    @Test
    fun `a clock slightly ahead is still just now`() {
        assertEquals("Just now", ago(at(14, 10, 5), at(14, 10, 0)))
    }

    @Test
    fun `minutes under an hour`() {
        assertEquals("5m ago", ago(at(14, 10, 0), at(14, 10, 5)))
        assertEquals("59m ago", ago(at(14, 10, 0), at(14, 10, 59)))
    }

    @Test
    fun `hours on the same day`() {
        assertEquals("1h ago", ago(at(14, 8, 0), at(14, 9, 30)))
        assertEquals("3h ago", ago(at(14, 8, 0), at(14, 11, 0)))
    }

    @Test
    fun `a message from late yesterday is yesterday even when under 24 hours old`() {
        assertEquals("Yesterday", ago(at(13, 23, 0), at(14, 1, 0)))
    }

    @Test
    fun `a few days old counts calendar days`() {
        assertEquals("Yesterday", ago(at(13, 9, 0), at(14, 18, 0)))
        assertEquals("2d ago", ago(at(12, 9, 0), at(14, 8, 0)))
        assertEquals("6d ago", ago(at(8, 9, 0), at(14, 8, 0)))
    }

    @Test
    fun `a week or more shows the date`() {
        assertEquals("7 Dec 2026", ago(at(7, 9, 0), at(14, 8, 0)))
    }
}

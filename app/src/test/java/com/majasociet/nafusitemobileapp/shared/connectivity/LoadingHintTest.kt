package com.majasociet.nafusitemobileapp.shared.connectivity

import org.junit.Assert.assertEquals
import org.junit.Test

class LoadingHintTest {
    @Test
    fun `online and just started shows the normal message`() {
        assertEquals(LoadingHint.NORMAL, loadingHint(isOnline = true, waitedLong = false))
    }

    @Test
    fun `online but slow says it is taking longer`() {
        assertEquals(LoadingHint.SLOW, loadingHint(isOnline = true, waitedLong = true))
    }

    @Test
    fun `offline says so at once, without waiting`() {
        assertEquals(LoadingHint.OFFLINE, loadingHint(isOnline = false, waitedLong = false))
    }

    @Test
    fun `offline wins over slow`() {
        assertEquals(LoadingHint.OFFLINE, loadingHint(isOnline = false, waitedLong = true))
    }
}

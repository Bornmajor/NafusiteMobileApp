package com.majasociet.nafusitemobileapp.shared.connectivity

import app.cash.turbine.test
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionBannerStateTest {

    private val online = MutableSharedFlow<Boolean>(replay = 1)

    @Test
    fun `starting online shows nothing`() = runTest {
        online.emit(true)

        online.toBannerState().test {
            assertEquals(ConnectionBannerState.HIDDEN, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `going offline shows the offline strip until the connection returns`() = runTest {
        online.emit(true)

        online.toBannerState().test {
            assertEquals(ConnectionBannerState.HIDDEN, awaitItem())
            online.emit(false)
            assertEquals(ConnectionBannerState.OFFLINE, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `coming back shows back online briefly and then hides`() = runTest {
        online.emit(false)

        online.toBannerState().test {
            assertEquals(ConnectionBannerState.OFFLINE, awaitItem())

            online.emit(true)
            assertEquals(ConnectionBannerState.BACK_ONLINE, awaitItem())
            advanceTimeBy(BACK_ONLINE_MS - 100)
            expectNoEvents()
            advanceTimeBy(200)
            assertEquals(ConnectionBannerState.HIDDEN, awaitItem())
        }
    }

    @Test
    fun `dropping again during back online goes straight to offline`() = runTest {
        online.emit(false)

        online.toBannerState().test {
            assertEquals(ConnectionBannerState.OFFLINE, awaitItem())
            online.emit(true)
            assertEquals(ConnectionBannerState.BACK_ONLINE, awaitItem())

            online.emit(false)
            assertEquals(ConnectionBannerState.OFFLINE, awaitItem())
        }
    }
}

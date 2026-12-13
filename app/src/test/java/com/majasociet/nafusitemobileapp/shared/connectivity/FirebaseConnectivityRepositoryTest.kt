package com.majasociet.nafusitemobileapp.shared.connectivity

import app.cash.turbine.test
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class FirebaseConnectivityRepositoryTest {

    private val database: FirebaseDatabase = mockk()
    private val ref: DatabaseReference = mockk()
    private val listener = slot<ValueEventListener>()

    private fun repository(): FirebaseConnectivityRepository {
        every { database.getReference(".info/connected") } returns ref
        every { ref.addValueEventListener(capture(listener)) } returns mockk()
        every { ref.removeEventListener(any<ValueEventListener>()) } returns Unit
        return FirebaseConnectivityRepository(database)
    }

    private fun connected(value: Boolean?): DataSnapshot = mockk { every { getValue(Boolean::class.java) } returns value }

    @Test
    fun `connected is reported straight away`() = runTest {
        repository().observeIsOnline().test {
            listener.captured.onDataChange(connected(true))
            assertEquals(true, awaitItem())
        }
    }

    @Test
    fun `a lasting drop is reported as offline after the grace period`() = runTest {
        repository().observeIsOnline().test {
            listener.captured.onDataChange(connected(true))
            assertEquals(true, awaitItem())

            listener.captured.onDataChange(connected(false))
            advanceTimeBy(OFFLINE_GRACE_MS - 100)
            expectNoEvents()
            advanceTimeBy(200)
            assertEquals(false, awaitItem())
        }
    }

    @Test
    fun `a short blip is never reported`() = runTest {
        repository().observeIsOnline().test {
            listener.captured.onDataChange(connected(true))
            assertEquals(true, awaitItem())

            listener.captured.onDataChange(connected(false))
            advanceTimeBy(500)
            listener.captured.onDataChange(connected(true))
            advanceTimeBy(OFFLINE_GRACE_MS * 2)

            expectNoEvents()
        }
    }
}

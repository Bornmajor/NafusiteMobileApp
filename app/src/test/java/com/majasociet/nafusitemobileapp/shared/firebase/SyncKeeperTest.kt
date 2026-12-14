package com.majasociet.nafusitemobileapp.shared.firebase

import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SyncKeeperTest {

    private val database: FirebaseDatabase = mockk()
    private val currentUser: CurrentUserProvider = mockk()
    private val root: DatabaseReference = mockk()
    private val delivery: DatabaseReference = mockk(relaxed = true)
    private val addresses: DatabaseReference = mockk(relaxed = true)
    private val cart: DatabaseReference = mockk(relaxed = true)
    private val inbox: Query = mockk(relaxed = true)
    private val users = MutableSharedFlow<String?>(replay = 1)

    private fun keeper(scope: kotlinx.coroutines.CoroutineScope): SyncKeeper {
        every { database.reference } returns root
        every { root.child("config") } returns root
        every { root.child("delivery") } returns delivery
        every { root.child("users") } returns root
        every { root.child("uid1") } returns root
        every { root.child("addresses") } returns addresses
        every { root.child("cart") } returns cart
        every { root.child("notifications") } returns root
        every { root.limitToLast(50) } returns inbox
        every { database.purgeOutstandingWrites() } just Runs
        every { currentUser.observeUserId() } returns users
        return SyncKeeper(database, currentUser, scope)
    }

    @Test
    fun `signing in keeps addresses, cart and delivery settings synced`() = runTest {
        val keeper = keeper(TestScope(UnconfinedTestDispatcher(testScheduler)))
        users.tryEmit("uid1")

        keeper.start()

        verify { delivery.keepSynced(true) }
        verify { addresses.keepSynced(true) }
        verify { cart.keepSynced(true) }
        verify { inbox.keepSynced(true) }
    }

    @Test
    fun `signing out releases the paths and drops queued writes`() = runTest {
        val keeper = keeper(TestScope(UnconfinedTestDispatcher(testScheduler)))
        users.tryEmit("uid1")
        keeper.start()

        users.tryEmit(null)

        verify { addresses.keepSynced(false) }
        verify { cart.keepSynced(false) }
        verify { inbox.keepSynced(false) }
        verify(exactly = 1) { database.purgeOutstandingWrites() }
    }

    @Test
    fun `starting twice does not watch twice`() = runTest {
        val keeper = keeper(TestScope(UnconfinedTestDispatcher(testScheduler)))
        users.tryEmit("uid1")

        keeper.start()
        keeper.start()

        verify(exactly = 1) { delivery.keepSynced(true) }
    }
}

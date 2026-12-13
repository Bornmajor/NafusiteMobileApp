package com.majasociet.nafusitemobileapp.features.addresses.data.repository

import app.cash.turbine.test
import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.majasociet.nafusitemobileapp.features.addresses.domain.repository.SavedAddress
import com.majasociet.nafusitemobileapp.shared.firebase.WriteOutcome
import kotlinx.coroutines.awaitCancellation
import com.majasociet.nafusitemobileapp.features.addresses.data.model.SavedAddressRemote
import com.majasociet.nafusitemobileapp.features.orders.domain.validation.AddressInput
import com.majasociet.nafusitemobileapp.shared.auth.CurrentUserProvider
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AddressRepositoryImplTest {

    private val database: FirebaseDatabase = mockk()
    private val currentUser: CurrentUserProvider = mockk()
    private val root: DatabaseReference = mockk()
    private val ref: DatabaseReference = mockk()
    private lateinit var repository: AddressRepositoryImpl

    private val input = AddressInput("Home", "Amina", "0712345678", "Nairobi", "Kilimani", "Block B")

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        every { database.reference } returns root
        every { root.child("users") } returns root
        every { root.child("uid1") } returns root
        every { root.child("addresses") } returns ref
        repository = AddressRepositoryImpl(database, currentUser)
    }

    @After
    fun tearDown() {
        unmockkStatic("kotlinx.coroutines.tasks.TasksKt")
    }

    private fun child(key: String, primary: Boolean): DataSnapshot = mockk {
        every { this@mockk.key } returns key
        every { getValue(SavedAddressRemote::class.java) } returns SavedAddressRemote(primary = primary)
    }

    private fun stubExisting(vararg children: DataSnapshot) {
        every { currentUser.currentUserId() } returns "uid1"
        val snapshot: DataSnapshot = mockk { every { this@mockk.children } returns children.toList() }
        // The first value of the listener is what the repository reads, as it comes from the phone's own copy
        every { ref.addValueEventListener(any<ValueEventListener>()) } answers {
            firstArg<ValueEventListener>().onDataChange(snapshot)
            firstArg()
        }
        every { ref.removeEventListener(any<ValueEventListener>()) } returns Unit
    }

    @Test
    fun `observeAddresses is empty when nobody is signed in`() = runTest {
        every { currentUser.observeUserId() } returns flowOf(null)

        repository.observeAddresses().test {
            assertEquals(emptyList<Any>(), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `save writes one multi path update`() = runTest {
        stubExisting()
        every { ref.push() } returns mockk { every { key } returns "newKey" }
        val writeTask: Task<Void> = mockk()
        val updates = slot<Map<String, Any?>>()
        every { ref.updateChildren(capture(updates)) } returns writeTask
        coEvery { writeTask.await() } returns mockk()

        val result = repository.save(input)

        assertEquals(SavedAddress("newKey", WriteOutcome.SYNCED), result.getOrThrow())
        assertEquals("+254712345678", updates.captured["newKey/phone"])
        assertEquals(true, updates.captured["newKey/primary"])
    }

    @Test
    fun `delete of a missing address writes nothing`() = runTest {
        stubExisting(child("a", primary = true))

        val result = repository.delete("zzz")

        assertTrue(result.isSuccess)
        verify(exactly = 0) { ref.updateChildren(any()) }
    }

    @Test
    fun `setDefault of a missing address fails`() = runTest {
        stubExisting(child("a", primary = true))

        assertTrue(repository.setDefault("zzz").isFailure)
    }

    @Test
    fun `save fails when nobody is signed in`() = runTest {
        every { currentUser.currentUserId() } returns null

        assertTrue(repository.save(input).exceptionOrNull() is NotSignedInException)
    }

    @Test
    fun `a write the server never confirms is reported as queued, not hung`() = runTest {
        stubExisting()
        every { ref.push() } returns mockk { every { key } returns "newKey" }
        val writeTask: Task<Void> = mockk()
        every { ref.updateChildren(any()) } returns writeTask
        coEvery { writeTask.await() } coAnswers { awaitCancellation() }

        val result = repository.save(input)

        assertEquals(WriteOutcome.QUEUED, result.getOrThrow().outcome)
    }

    @Test
    fun `a change with nothing to write counts as synced`() = runTest {
        stubExisting(child("a", primary = true))

        assertEquals(WriteOutcome.SYNCED, repository.delete("zzz").getOrThrow())
    }
}

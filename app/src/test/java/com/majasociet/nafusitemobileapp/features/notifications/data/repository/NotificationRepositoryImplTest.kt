package com.majasociet.nafusitemobileapp.features.notifications.data.repository

import app.cash.turbine.test
import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import com.majasociet.nafusitemobileapp.features.notifications.data.model.NotificationRemote
import com.majasociet.nafusitemobileapp.features.notifications.domain.model.NotificationType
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationRepositoryImplTest {

    private val database: FirebaseDatabase = mockk()
    private val currentUser: CurrentUserProvider = mockk()
    private val root: DatabaseReference = mockk()
    private val inbox: DatabaseReference = mockk()
    private val latest: Query = mockk()
    private lateinit var repository: NotificationRepositoryImpl

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        every { database.reference } returns root
        every { root.child("notifications") } returns root
        every { root.child("uid1") } returns inbox
        every { inbox.limitToLast(50) } returns latest
        repository = NotificationRepositoryImpl(database, currentUser)
    }

    @After
    fun tearDown() {
        unmockkStatic("kotlinx.coroutines.tasks.TasksKt")
    }

    private fun child(key: String?, remote: NotificationRemote?): DataSnapshot = mockk {
        every { this@mockk.key } returns key
        every { getValue(NotificationRemote::class.java) } returns remote
    }

    private fun stubInbox(vararg children: DataSnapshot) {
        every { currentUser.observeUserId() } returns flowOf("uid1")
        val snapshot: DataSnapshot = mockk { every { this@mockk.children } returns children.toList() }
        every { latest.addValueEventListener(any<ValueEventListener>()) } answers {
            firstArg<ValueEventListener>().onDataChange(snapshot)
            firstArg()
        }
        every { latest.removeEventListener(any<ValueEventListener>()) } returns Unit
    }

    @Test
    fun `the inbox is empty when nobody is signed in`() = runTest {
        every { currentUser.observeUserId() } returns flowOf(null)

        repository.observeNotifications().test {
            assertEquals(emptyList<Any>(), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `messages come newest first and are mapped`() = runTest {
        stubInbox(
            child("a", NotificationRemote(title = "Old", body = "b", createdAt = 100, read = true)),
            child("b", NotificationRemote(title = "New", body = "b", createdAt = 300, type = "order", orderId = "o1")),
            child("c", NotificationRemote(title = "Mid", body = "b", createdAt = 200, type = "promo")),
        )

        repository.observeNotifications().test {
            val list = awaitItem()
            assertEquals(listOf("b", "c", "a"), list.map { it.id })
            assertEquals(NotificationType.ORDER, list[0].type)
            assertEquals("o1", list[0].orderId)
            assertEquals(false, list[0].isRead)
            assertEquals(true, list[2].isRead)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `an unknown type becomes info and a blank order id is dropped`() = runTest {
        stubInbox(child("a", NotificationRemote(title = "Hi", type = "banana", orderId = " ")))

        repository.observeNotifications().test {
            val item = awaitItem().single()
            assertEquals(NotificationType.INFO, item.type)
            assertNull(item.orderId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `entries that cannot be read are skipped`() = runTest {
        stubInbox(child(null, NotificationRemote(title = "No key")), child("x", null), child("ok", NotificationRemote(title = "Ok")))

        repository.observeNotifications().test {
            assertEquals(listOf("ok"), awaitItem().map { it.id })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `markRead writes read true for each id in one update`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val task: Task<Void> = mockk()
        val updates = slot<Map<String, Any?>>()
        every { inbox.updateChildren(capture(updates)) } returns task
        coEvery { task.await() } returns mockk()

        val result = repository.markRead(listOf("a", "b"))

        assertTrue(result.isSuccess)
        assertEquals(mapOf("a/read" to true, "b/read" to true), updates.captured)
    }

    @Test
    fun `markRead with nothing to mark writes nothing`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"

        assertTrue(repository.markRead(emptyList()).isSuccess)
        verify(exactly = 0) { inbox.updateChildren(any()) }
    }

    @Test
    fun `markRead fails when nobody is signed in`() = runTest {
        every { currentUser.currentUserId() } returns null

        assertTrue(repository.markRead(listOf("a")).exceptionOrNull() is NotSignedInException)
    }

    @Test
    fun `delete removes that one message`() = runTest {
        every { currentUser.currentUserId() } returns "uid1"
        val item: DatabaseReference = mockk()
        val task: Task<Void> = mockk()
        every { inbox.child("a") } returns item
        every { item.removeValue() } returns task
        coEvery { task.await() } returns mockk()

        assertTrue(repository.delete("a").isSuccess)
        verify { item.removeValue() }
    }
}

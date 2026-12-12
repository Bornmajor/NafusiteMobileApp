package com.majasociet.nafusitemobileapp.shared.auth

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionProviderTest {

    private val currentUser: CurrentUserProvider = mockk()
    private val userIds = MutableSharedFlow<String?>(replay = 1)
    private val scopes = mutableListOf<CoroutineScope>()

    private fun TestScope.provider(): SessionProvider {
        every { currentUser.observeUserId() } returns userIds
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + SupervisorJob()).also { scopes += it }
        return SessionProvider(currentUser, scope)
    }

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
    }

    @Test
    fun `is loading until Firebase answers`() = runTest {
        val sessions = provider()

        assertEquals(Session.Loading, sessions.session.value)
    }

    @Test
    fun `is signed out when nobody is signed in`() = runTest {
        val sessions = provider()

        userIds.emit(null)

        assertEquals(Session.SignedOut, sessions.session.value)
    }

    @Test
    fun `is signed in with the user id and follows sign out`() = runTest {
        val sessions = provider()

        userIds.emit("uid1")
        assertEquals(Session.SignedIn("uid1"), sessions.session.value)

        userIds.emit(null)
        assertEquals(Session.SignedOut, sessions.session.value)
    }

    @Test
    fun `ignores changes while held and publishes the final one afterwards`() = runTest {
        val sessions = provider()
        userIds.emit(null)

        sessions.holdWhile {
            userIds.emit("uid1")
            assertEquals(Session.SignedOut, sessions.session.value)
        }

        assertEquals(Session.SignedIn("uid1"), sessions.session.value)
    }

    @Test
    fun `a hold that ends back where it started publishes nothing new`() = runTest {
        val sessions = provider()
        userIds.emit(null)

        sessions.holdWhile {
            userIds.emit("uid1")
            userIds.emit(null)
        }

        assertEquals(Session.SignedOut, sessions.session.value)
    }

    @Test
    fun `releases the hold when the block throws`() = runTest {
        val sessions = provider()
        userIds.emit(null)

        runCatching { sessions.holdWhile { userIds.emit("uid1"); error("boom") } }

        assertEquals(Session.SignedIn("uid1"), sessions.session.value)
    }
}

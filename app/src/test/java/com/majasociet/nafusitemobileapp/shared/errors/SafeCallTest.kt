package com.majasociet.nafusitemobileapp.shared.errors

import app.cash.turbine.test
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class SafeCallTest {

    @Test
    fun `returns the value on success`() = runTest {
        val result = safeCall("fallback") { 42 }

        assertEquals(42, result.getOrNull())
    }

    @Test
    fun `maps a technical failure to a friendly message and kind`() = runTest {
        val result = safeCall("fallback") { throw IOException("socket closed") }

        val error = result.exceptionOrNull() as UserFacingException
        assertEquals(NO_CONNECTION_MESSAGE, error.message)
        assertEquals(ErrorKind.Network, error.kind)
    }

    @Test
    fun `uses the fallback for an unknown failure and keeps the cause`() = runTest {
        val cause = IllegalStateException("boom")

        val result = safeCall("We couldn't do that.") { throw cause }

        val error = result.exceptionOrNull() as UserFacingException
        assertEquals("We couldn't do that.", error.message)
        assertEquals(ErrorKind.Unknown, error.kind)
        assertSame(cause, error.cause)
    }

    @Test
    fun `passes an existing user facing exception through unchanged`() = runTest {
        val original = UserFacingException("Please sign in to continue.", ErrorKind.NotSignedIn)

        val result = safeCall("fallback") { throw original }

        assertSame(original, result.exceptionOrNull())
    }

    @Test
    fun `rethrows cancellation instead of returning a failure`() = runTest {
        try {
            safeCall("fallback") { throw CancellationException("cancelled") }
            fail("Cancellation should propagate")
        } catch (e: CancellationException) {
            assertEquals("cancelled", e.message)
        }
    }

    @Test
    fun `mapErrors turns a flow failure into a user facing exception`() = runTest {
        val source = flow<Int> { throw IOException("offline") }

        source.mapErrors("fallback").test {
            val error = awaitError()
            assertTrue(error is UserFacingException)
            assertEquals(ErrorKind.Network, (error as UserFacingException).kind)
        }
    }

    @Test
    fun `mapErrors does not change values`() = runTest {
        flow { emit(1); emit(2) }.mapErrors("fallback").test {
            assertEquals(1, awaitItem())
            assertEquals(2, awaitItem())
            awaitComplete()
        }
    }
}

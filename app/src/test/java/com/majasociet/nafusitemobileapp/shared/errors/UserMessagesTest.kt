package com.majasociet.nafusitemobileapp.shared.errors

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.database.DatabaseException
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class UserMessagesTest {

    @Test
    fun `wrong password and unknown account share one message`() {
        assertEquals(INVALID_LOGIN_MESSAGE, mockk<FirebaseAuthInvalidCredentialsException>().toUserMessage())
        assertEquals(INVALID_LOGIN_MESSAGE, mockk<FirebaseAuthInvalidUserException>().toUserMessage())
    }

    @Test
    fun `email already registered`() {
        assertEquals(EMAIL_TAKEN_MESSAGE, mockk<FirebaseAuthUserCollisionException>().toUserMessage())
    }

    @Test
    fun `weak password`() {
        assertEquals(WEAK_PASSWORD_MESSAGE, mockk<FirebaseAuthWeakPasswordException>().toUserMessage())
    }

    @Test
    fun `too many attempts`() {
        assertEquals(TOO_MANY_ATTEMPTS_MESSAGE, mockk<FirebaseTooManyRequestsException>().toUserMessage())
    }

    @Test
    fun `connection problems map to the internet message`() {
        assertEquals(NO_CONNECTION_MESSAGE, mockk<FirebaseNetworkException>().toUserMessage())
        assertEquals(NO_CONNECTION_MESSAGE, UnknownHostException("host").toUserMessage())
        assertEquals(NO_CONNECTION_MESSAGE, SocketTimeoutException("slow").toUserMessage())
    }

    @Test
    fun `a read with no connection and nothing cached maps to the connection message`() {
        val error = DatabaseException("Client is offline").toUserFacing()

        assertEquals(NO_CONNECTION_MESSAGE, error.message)
        assertEquals(ErrorKind.Network, error.kind)
    }

    @Test
    fun `database permission denied maps to the access message`() {
        assertEquals(NO_ACCESS_MESSAGE, DatabaseException("Permission denied").toUserMessage())
    }

    @Test
    fun `other database errors use the fallback`() {
        assertEquals("Fallback", DatabaseException("Something odd").toUserMessage("Fallback"))
    }

    @Test
    fun `missing item maps to the not available message`() {
        assertEquals(NOT_AVAILABLE_MESSAGE, NoSuchElementException("Product not found").toUserMessage())
    }

    @Test
    fun `user facing messages are shown as written`() {
        assertEquals("Please pick another image.", UserFacingException("Please pick another image.").toUserMessage())
        assertEquals("Please sign in to continue.", NotSignedInException().toUserMessage())
    }

    @Test
    fun `blank user facing message falls back`() {
        assertEquals("Fallback", UserFacingException("  ").toUserMessage("Fallback"))
    }

    @Test
    fun `unknown exceptions use the fallback and never leak the raw text`() {
        val message = IllegalStateException("java.lang.NullPointerException at line 42").toUserMessage()

        assertEquals(GENERIC_ERROR_MESSAGE, message)
        assertFalse(message.contains("NullPointer"))
        assertEquals("Custom fallback", RuntimeException("boom").toUserMessage("Custom fallback"))
    }

    
    fun `each mapping carries the matching kind`() {
        assertEquals(ErrorKind.InvalidCredentials, mockk<FirebaseAuthInvalidCredentialsException>().toUserFacing().kind)
        assertEquals(ErrorKind.InvalidCredentials, mockk<FirebaseAuthInvalidUserException>().toUserFacing().kind)
        assertEquals(ErrorKind.WeakPassword, mockk<FirebaseAuthWeakPasswordException>().toUserFacing().kind)
        assertEquals(ErrorKind.EmailTaken, mockk<FirebaseAuthUserCollisionException>().toUserFacing().kind)
        assertEquals(ErrorKind.TooManyAttempts, mockk<FirebaseTooManyRequestsException>().toUserFacing().kind)
        assertEquals(ErrorKind.Network, UnknownHostException("x").toUserFacing().kind)
        assertEquals(ErrorKind.NotFound, NoSuchElementException().toUserFacing().kind)
        assertEquals(ErrorKind.NoAccess, DatabaseException("Permission denied").toUserFacing().kind)
        assertEquals(ErrorKind.NotSignedIn, NotSignedInException().toUserFacing().kind)
        assertEquals(ErrorKind.Unknown, RuntimeException("boom").toUserFacing().kind)
    }

    
    fun `userMessage reads a user facing message and hides everything else`() {
        assertEquals("Hello", UserFacingException("Hello").userMessage)
        assertEquals(GENERIC_ERROR_MESSAGE, RuntimeException("raw").userMessage)
    }
}

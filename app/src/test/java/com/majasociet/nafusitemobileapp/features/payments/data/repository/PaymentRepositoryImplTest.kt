package com.majasociet.nafusitemobileapp.features.payments.data.repository

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GetTokenResult
import com.majasociet.nafusitemobileapp.features.payments.data.model.PayOrderRequest
import com.majasociet.nafusitemobileapp.features.payments.data.model.PayOrderResponse
import com.majasociet.nafusitemobileapp.features.payments.data.service.PaymentsService
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class PaymentRepositoryImplTest {

    private val service: PaymentsService = mockk()
    private val auth: FirebaseAuth = mockk()
    private val user: FirebaseUser = mockk()
    private val tokenTask: Task<GetTokenResult> = mockk()
    private lateinit var repository: PaymentRepositoryImpl

    @Before
    fun setUp() {
        mockkStatic("kotlinx.coroutines.tasks.TasksKt")
        every { auth.currentUser } returns user
        every { user.getIdToken(false) } returns tokenTask
        coEvery { tokenTask.await() } returns mockk<GetTokenResult> { every { token } returns "login-token" }
        repository = PaymentRepositoryImpl(service, auth)
    }

    @After
    fun tearDown() = unmockkStatic("kotlinx.coroutines.tasks.TasksKt")

    private fun errorResponse(code: Int, body: String): Response<PayOrderResponse> =
        Response.error(code, body.toResponseBody("application/json".toMediaType()))

    @Test
    fun `sends the order id and token with the login header and returns the receipt`() = runTest {
        coEvery { service.payWithGooglePay(any(), any()) } returns
            Response.success(PayOrderResponse("PAID", "ref_1", false))

        val receipt = repository.payWithGooglePay("o1", "gp-token").getOrThrow()

        assertEquals("ref_1", receipt.reference)
        assertEquals(false, receipt.alreadyPaid)
        coVerify { service.payWithGooglePay("Bearer login-token", PayOrderRequest("o1", "gp-token")) }
    }

    @Test
    fun `an order that was already paid is reported as such`() = runTest {
        coEvery { service.payWithGooglePay(any(), any()) } returns
            Response.success(PayOrderResponse("PAID", "ref_1", true))

        assertTrue(repository.payWithGooglePay("o1", "t").getOrThrow().alreadyPaid)
    }

    @Test
    fun `a declined card shows the server's sentence`() = runTest {
        coEvery { service.payWithGooglePay(any(), any()) } returns
            errorResponse(402, """{"error":"Your payment was declined. Please try another card."}""")

        val error = repository.payWithGooglePay("o1", "t").exceptionOrNull() as UserFacingException

        assertEquals("Your payment was declined. Please try another card.", error.message)
    }

    @Test
    fun `a 401 means sign in again`() = runTest {
        coEvery { service.payWithGooglePay(any(), any()) } returns errorResponse(401, """{"error":"Please sign in again."}""")

        val error = repository.payWithGooglePay("o1", "t").exceptionOrNull() as UserFacingException

        assertEquals(ErrorKind.NotSignedIn, error.kind)
    }

    @Test
    fun `an error with no readable body gets the fallback sentence`() = runTest {
        coEvery { service.payWithGooglePay(any(), any()) } returns errorResponse(500, "<html>oops</html>")

        val error = repository.payWithGooglePay("o1", "t").exceptionOrNull() as UserFacingException

        assertEquals(SERVER_PROBLEM_MESSAGE, error.message)
    }

    @Test
    fun `a server that cannot be reached says so instead of blaming the internet`() = runTest {
        coEvery { service.payWithGooglePay(any(), any()) } throws IOException("refused")

        val error = repository.payWithGooglePay("o1", "t").exceptionOrNull() as UserFacingException

        assertEquals(ErrorKind.Network, error.kind)
        assertEquals(SERVER_UNREACHABLE_MESSAGE, error.message)
    }

    @Test
    fun `nobody signed in fails without calling the server`() = runTest {
        every { auth.currentUser } returns null

        val error = repository.payWithGooglePay("o1", "t").exceptionOrNull() as UserFacingException

        assertEquals(ErrorKind.NotSignedIn, error.kind)
        coVerify(exactly = 0) { service.payWithGooglePay(any(), any()) }
    }
}

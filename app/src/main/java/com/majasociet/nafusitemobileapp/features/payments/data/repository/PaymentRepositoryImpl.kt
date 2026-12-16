package com.majasociet.nafusitemobileapp.features.payments.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.majasociet.nafusitemobileapp.features.payments.data.model.PayErrorResponse
import com.majasociet.nafusitemobileapp.features.payments.data.model.PayOrderRequest
import com.majasociet.nafusitemobileapp.features.payments.data.service.PaymentsService
import com.majasociet.nafusitemobileapp.features.payments.domain.model.PaymentReceipt
import com.majasociet.nafusitemobileapp.features.payments.domain.repository.PaymentRepository
import com.majasociet.nafusitemobileapp.shared.auth.NotSignedInException
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import kotlinx.coroutines.tasks.await
import java.io.IOException
import javax.inject.Inject

internal const val PAYMENT_FALLBACK_MESSAGE = "We couldn't complete your payment. Please try again."
internal const val SERVER_UNREACHABLE_MESSAGE = "We couldn't reach the payment server. Please try again in a moment."
internal const val SERVER_PROBLEM_MESSAGE = "The payment server had a problem. Please try again."

/**
 * Turns an error answer from the payments server into an exception safe to show. The server writes its messages for
 * customers, so its sentence is used when there is one.
 *
 * @param code the HTTP status code
 * @param serverMessage the server's "error" sentence, or null
 */
internal fun paymentFailure(code: Int, serverMessage: String?): UserFacingException {
    val kind = when (code) {
        401 -> ErrorKind.NotSignedIn
        404 -> ErrorKind.NotFound
        else -> ErrorKind.Unknown
    }
    val message = serverMessage?.takeIf { it.isNotBlank() }
        ?: if (code >= 500) SERVER_PROBLEM_MESSAGE else PAYMENT_FALLBACK_MESSAGE
    return UserFacingException(message, kind)
}

/** Sends Google Pay tokens to our payments server together with the signed-in customer's Firebase login token. */
class PaymentRepositoryImpl @Inject constructor(
    private val service: PaymentsService,
    private val auth: FirebaseAuth,
) : PaymentRepository {

    override suspend fun payWithGooglePay(orderId: String, googlePayToken: String): Result<PaymentReceipt> =
        safeCall(PAYMENT_FALLBACK_MESSAGE) {
            val user = auth.currentUser ?: throw NotSignedInException()
            // A fresh login token proves to the server who is paying. It is sent in a header and never logged.
            val loginToken = user.getIdToken(false).await().token ?: throw NotSignedInException()
            // The Pay button only works while the phone is online, so a connection failure here means our server
            // cannot be reached (not running, wrong address, down), not that the customer has no internet.
            val response = try {
                service.payWithGooglePay("Bearer $loginToken", PayOrderRequest(orderId, googlePayToken))
            } catch (e: IOException) {
                throw UserFacingException(SERVER_UNREACHABLE_MESSAGE, ErrorKind.Network, e)
            }
            val body = response.body()
            if (response.isSuccessful && body?.status == "PAID") {
                PaymentReceipt(reference = body.reference.orEmpty(), alreadyPaid = body.alreadyPaid == true)
            } else {
                val serverMessage = runCatching {
                    Gson().fromJson(response.errorBody()?.string(), PayErrorResponse::class.java)?.error
                }.getOrNull()
                throw paymentFailure(response.code(), serverMessage)
            }
        }
}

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
import javax.inject.Inject

internal const val PAYMENT_FALLBACK_MESSAGE = "We couldn't complete your payment. Please try again."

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
    val message = serverMessage?.takeIf { it.isNotBlank() } ?: PAYMENT_FALLBACK_MESSAGE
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
            val response = service.payWithGooglePay("Bearer $loginToken", PayOrderRequest(orderId, googlePayToken))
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

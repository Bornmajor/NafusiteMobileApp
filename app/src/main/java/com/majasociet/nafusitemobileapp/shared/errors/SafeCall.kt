package com.majasociet.nafusitemobileapp.shared.errors

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import timber.log.Timber

/**
 * Runs a data-source call and wraps the outcome in a [Result].
 * A failure is logged with its real cause and returned as a [UserFacingException] with a friendly message
 * and an [ErrorKind]. Cancellation is rethrown, so cancelling a coroutine still stops it.
 *
 * @param fallback friendly message used when the error has no specific mapping
 * @param block the call to run; throw to report a failure
 * @return the value on success, or a failure holding a [UserFacingException]
 */
suspend fun <T> safeCall(fallback: String, block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, fallback)
        Result.failure(e.toUserFacing(fallback))
    }

/**
 * Makes errors from a live flow friendly, the same way [safeCall] does for one-shot calls.
 * Downstream `catch` blocks then receive a [UserFacingException]. Cancellation is not affected.
 *
 * @param fallback friendly message used when the error has no specific mapping
 * @return a flow that fails with a [UserFacingException] instead of the raw error
 */
fun <T> Flow<T>.mapErrors(fallback: String): Flow<T> = catch { e ->
    Timber.e(e, fallback)
    throw e.toUserFacing(fallback)
}

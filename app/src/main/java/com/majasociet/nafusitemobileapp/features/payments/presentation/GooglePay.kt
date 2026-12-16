package com.majasociet.nafusitemobileapp.features.payments.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.wallet.IsReadyToPayRequest
import com.google.android.gms.wallet.PaymentDataRequest
import com.google.android.gms.wallet.Wallet
import com.google.android.gms.wallet.WalletConstants
import com.google.android.gms.wallet.contract.TaskResultContracts
import com.majasociet.nafusitemobileapp.features.payments.domain.GooglePayRequests
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** What came back from the Google Pay sheet. */
sealed interface GooglePayResult {
    /** The customer approved a card. [paymentDataJson] holds the token and must never be logged. */
    data class Approved(val paymentDataJson: String) : GooglePayResult

    /** The customer closed the sheet. */
    data object Cancelled : GooglePayResult

    /** Google Pay could not finish. */
    data object Failed : GooglePayResult
}

/**
 * Connects the screen to Google Pay. It asks once whether this phone can pay and reports it through [onAvailability],
 * and returns a function that opens the Google Pay sheet for a request. The answer comes back through [onResult].
 *
 * It uses Google's TEST environment: no real money moves and no Google business profile is needed. Switching to
 * production is listed in docs/TODO.md.
 *
 * @param onAvailability called with true when this phone can pay with Google Pay
 * @param onResult called when the sheet closes
 * @return a function that opens the sheet, given the payment request JSON
 */
@Composable
fun rememberGooglePay(
    onAvailability: (Boolean) -> Unit,
    onResult: (GooglePayResult) -> Unit,
): (String) -> Unit {
    val context = LocalContext.current
    val currentOnAvailability by rememberUpdatedState(onAvailability)
    val currentOnResult by rememberUpdatedState(onResult)

    val client = remember {
        Wallet.getPaymentsClient(
            context,
            Wallet.WalletOptions.Builder().setEnvironment(WalletConstants.ENVIRONMENT_TEST).build()
        )
    }

    val launcher = rememberLauncherForActivityResult(TaskResultContracts.GetPaymentDataResult()) { taskResult ->
        val json = if (taskResult.status.statusCode == CommonStatusCodes.SUCCESS) taskResult.result?.toJson() else null
        currentOnResult(
            when {
                json != null -> GooglePayResult.Approved(json)
                taskResult.status.statusCode == CommonStatusCodes.CANCELED -> GooglePayResult.Cancelled
                else -> {
                    // Only the status code is logged: the result may hold payment data.
                    Timber.w("Google Pay failed with status ${taskResult.status.statusCode}")
                    GooglePayResult.Failed
                }
            }
        )
    }

    LaunchedEffect(client) {
        val ready = runCatching {
            client.isReadyToPay(IsReadyToPayRequest.fromJson(GooglePayRequests.isReadyToPayJson())).await()
        }.getOrDefault(false)
        currentOnAvailability(ready)
    }

    return { requestJson ->
        // The launcher accepts the task only once it has finished: it then shows the Google Pay sheet, or reports the
        // failure. Launching it while the task is still running crashes with "The task has to be executed".
        client.loadPaymentData(PaymentDataRequest.fromJson(requestJson)).addOnCompleteListener { task ->
            launcher.launch(task)
        }
    }
}

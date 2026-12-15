package com.majasociet.nafusitemobileapp.features.payments.data.service

import com.majasociet.nafusitemobileapp.features.payments.data.model.PayOrderRequest
import com.majasociet.nafusitemobileapp.features.payments.data.model.PayOrderResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/** Retrofit definition of our payments server. */
interface PaymentsService {

    /**
     * Pays an order with a Google Pay token.
     *
     * @param authorization "Bearer" plus the Firebase login token, so the server knows who is paying
     * @param body the order id and the Google Pay token
     */
    @POST("payments/google-pay")
    suspend fun payWithGooglePay(
        @Header("Authorization") authorization: String,
        @Body body: PayOrderRequest,
    ): Response<PayOrderResponse>
}

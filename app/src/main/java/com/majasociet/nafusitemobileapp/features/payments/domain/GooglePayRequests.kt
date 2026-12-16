package com.majasociet.nafusitemobileapp.features.payments.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Builds the JSON that Google Pay asks for, and reads the token out of its answer. Pure text in and out, so it is
 * easy to test and has no Android classes.
 */
object GooglePayRequests {

    /**
     * Name of the payment gateway in Google's test mode. "example" gives tokens that cannot be charged for real.
     * TODO: replace with the real gateway's name and our merchant id from it, when a gateway is chosen.
     */
    const val GATEWAY = "example"

    /** Our account id at the gateway. TODO: replace together with [GATEWAY]. */
    const val GATEWAY_MERCHANT_ID = "exampleGatewayMerchantId"

    /** Shown on the Google Pay sheet. */
    const val MERCHANT_NAME = "Nafusite"

    private const val CURRENCY = "KES"
    private const val COUNTRY = "KE"

    /** Formats whole shillings the way Google Pay wants a price, for example 6500 becomes "6500.00". */
    fun formatTotal(totalKes: Int): String = "$totalKes.00"

    /** The card payment method, with or without the part that says which gateway turns the card into a token. */
    private fun cardMethod(withTokenization: Boolean): JsonObject = buildJsonObject {
        put("type", "CARD")
        putJsonObject("parameters") {
            putJsonArray("allowedAuthMethods") { add("PAN_ONLY"); add("CRYPTOGRAM_3DS") }
            putJsonArray("allowedCardNetworks") { add("MASTERCARD"); add("VISA") }
        }
        if (withTokenization) {
            putJsonObject("tokenizationSpecification") {
                put("type", "PAYMENT_GATEWAY")
                putJsonObject("parameters") {
                    put("gateway", GATEWAY)
                    put("gatewayMerchantId", GATEWAY_MERCHANT_ID)
                }
            }
        }
    }

    /** Request that asks Google Pay whether this phone can pay with a card at all. */
    fun isReadyToPayJson(): String = buildJsonObject {
        put("apiVersion", 2)
        put("apiVersionMinor", 0)
        put("allowedPaymentMethods", buildJsonArray { add(cardMethod(withTokenization = false)) })
    }.toString()

    /** The allowed payment methods as a JSON array, which the Google Pay button needs to draw itself. */
    fun allowedPaymentMethodsJson(): String =
        JsonArray(listOf(cardMethod(withTokenization = true))).toString()

    /**
     * Request that opens the Google Pay sheet.
     *
     * @param totalKes order total in whole shillings, shown on the sheet. The server charges the total it stores.
     */
    fun paymentDataJson(totalKes: Int): String = buildJsonObject {
        put("apiVersion", 2)
        put("apiVersionMinor", 0)
        put("allowedPaymentMethods", JsonArray(listOf(cardMethod(withTokenization = true))))
        putJsonObject("transactionInfo") {
            put("totalPriceStatus", "FINAL")
            put("totalPrice", formatTotal(totalKes))
            put("currencyCode", CURRENCY)
            put("countryCode", COUNTRY)
        }
        putJsonObject("merchantInfo") { put("merchantName", MERCHANT_NAME) }
    }.toString()

    /**
     * Pulls the token out of what Google Pay returned.
     *
     * @param paymentDataJson the JSON Google Pay returned
     * @return the token text to send to the server, or null if the answer has no token
     */
    fun tokenFrom(paymentDataJson: String): String? = runCatching {
        Json.parseToJsonElement(paymentDataJson).jsonObject["paymentMethodData"]
            ?.jsonObject?.get("tokenizationData")
            ?.jsonObject?.get("token")
            ?.jsonPrimitive?.content
    }.getOrNull()?.takeIf { it.isNotBlank() }
}

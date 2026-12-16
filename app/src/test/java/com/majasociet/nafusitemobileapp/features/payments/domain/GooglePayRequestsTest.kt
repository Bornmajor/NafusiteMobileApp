package com.majasociet.nafusitemobileapp.features.payments.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GooglePayRequestsTest {

    private fun parse(text: String) = Json.parseToJsonElement(text).jsonObject

    @Test
    fun `price has two decimals`() {
        assertEquals("6500.00", GooglePayRequests.formatTotal(6500))
        assertEquals("0.00", GooglePayRequests.formatTotal(0))
    }

    @Test
    fun `payment request carries the total in shillings for Kenya`() {
        val info = parse(GooglePayRequests.paymentDataJson(6500))["transactionInfo"]!!.jsonObject

        assertEquals("6500.00", info["totalPrice"]!!.jsonPrimitive.content)
        assertEquals("KES", info["currencyCode"]!!.jsonPrimitive.content)
        assertEquals("KE", info["countryCode"]!!.jsonPrimitive.content)
        assertEquals("FINAL", info["totalPriceStatus"]!!.jsonPrimitive.content)
    }

    @Test
    fun `payment request names the gateway that turns the card into a token`() {
        val method = parse(GooglePayRequests.paymentDataJson(100))["allowedPaymentMethods"]!!.jsonArray[0].jsonObject
        val spec = method["tokenizationSpecification"]!!.jsonObject

        assertEquals("CARD", method["type"]!!.jsonPrimitive.content)
        assertEquals("PAYMENT_GATEWAY", spec["type"]!!.jsonPrimitive.content)
        assertEquals(GooglePayRequests.GATEWAY, spec["parameters"]!!.jsonObject["gateway"]!!.jsonPrimitive.content)
    }

    @Test
    fun `ready to pay request has no gateway part`() {
        val method = parse(GooglePayRequests.isReadyToPayJson())["allowedPaymentMethods"]!!.jsonArray[0].jsonObject

        assertFalse(method.containsKey("tokenizationSpecification"))
        assertEquals(2, parse(GooglePayRequests.isReadyToPayJson())["apiVersion"]!!.jsonPrimitive.content.toInt())
    }

    @Test
    fun `button methods are a json array with the gateway`() {
        val methods = Json.parseToJsonElement(GooglePayRequests.allowedPaymentMethodsJson()).jsonArray

        assertEquals(1, methods.size)
        assertTrue(methods[0].jsonObject.containsKey("tokenizationSpecification"))
    }

    @Test
    fun `token is read from what Google Pay returned`() {
        val answer = """{"paymentMethodData":{"tokenizationData":{"type":"PAYMENT_GATEWAY","token":"tok_abc"}}}"""

        assertEquals("tok_abc", GooglePayRequests.tokenFrom(answer))
    }

    @Test
    fun `a missing, empty or broken answer gives no token`() {
        assertNull(GooglePayRequests.tokenFrom("""{"paymentMethodData":{}}"""))
        assertNull(GooglePayRequests.tokenFrom("""{"paymentMethodData":{"tokenizationData":{"token":" "}}}"""))
        assertNull(GooglePayRequests.tokenFrom("not json"))
    }
}

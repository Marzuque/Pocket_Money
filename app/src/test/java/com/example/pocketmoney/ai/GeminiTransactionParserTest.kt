package com.example.pocketmoney.ai

import com.example.pocketmoney.parser.TransactionType
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class GeminiTransactionParserTest {

    private class FakeTransport(
        private val responder: (apiKey: String, bodyJson: String) -> GeminiHttpResponse
    ) : GeminiHttpTransport {
        var lastApiKey: String? = null
        var lastBodyJson: String? = null
        var callCount: Int = 0

        override fun postInteraction(apiKey: String, bodyJson: String): GeminiHttpResponse {
            callCount++
            lastApiKey = apiKey
            lastBodyJson = bodyJson
            return responder(apiKey, bodyJson)
        }
    }

    private fun settings(
        apiKey: String = "test-key",
        model: String = GeminiConfigStore.MODEL_FLASH_LITE,
        enabled: Boolean = true
    ) = GeminiSettings(
        apiKey = apiKey,
        model = model,
        geminiEnabled = enabled,
        monitorAllApps = true
    )

    private fun wrapInteractionJson(modelJsonText: String): String {
        val escaped = JSONObject.quote(modelJsonText)
        return """
            {
              "id": "v1_test",
              "object": "interaction",
              "status": "completed",
              "steps": [
                {
                  "type": "model_output",
                  "content": [
                    {
                      "type": "text",
                      "text": $escaped
                    }
                  ]
                }
              ]
            }
        """.trimIndent()
    }

    @Test
    fun buildRequestJson_usesInteractionsSchemaAndStatelessStoreFalse() {
        val parser = GeminiTransactionParser()
        val request = parser.buildRequestJson(
            model = GeminiConfigStore.MODEL_FLASH_LITE,
            sourcePackage = "com.infonow.bofa",
            sanitizedTitle = "Bank of America",
            sanitizedText = "You sent $42.50 to Sam via Zelle."
        )

        assertEquals(GeminiConfigStore.MODEL_FLASH_LITE, request.getString("model"))
        assertFalse(request.getBoolean("store"))
        assertEquals(
            "minimal",
            request.getJSONObject("generation_config").getString("thinking_level")
        )
        val responseFormat = request.getJSONObject("response_format")
        assertEquals("text", responseFormat.getString("type"))
        assertEquals("application/json", responseFormat.getString("mime_type"))
        assertTrue(responseFormat.has("schema"))
    }

    @Test
    fun buildRequestJson_usesLowThinkingLevelForHydrogen() {
        val parser = GeminiTransactionParser()
        val request = parser.buildRequestJson(
            model = GeminiConfigStore.MODEL_HYDROGEN,
            sourcePackage = "com.venmo",
            sanitizedTitle = "Venmo",
            sanitizedText = "Alex paid you $15.00"
        )

        assertEquals(
            "low",
            request.getJSONObject("generation_config").getString("thinking_level")
        )
    }

    @Test
    fun parse_sanitizesSensitiveNumbersBeforeSending() {
        val transport = FakeTransport { _, _ ->
            GeminiHttpResponse(
                statusCode = 200,
                body = wrapInteractionJson(
                    """
                    {
                      "is_transaction": true,
                      "amount_in_cents": 1999,
                      "currency": "USD",
                      "type": "EXPENSE",
                      "merchant": "Target",
                      "account_last_four": "4321",
                      "confidence": 94
                    }
                    """.trimIndent()
                )
            )
        }
        val parser = GeminiTransactionParser(transport)

        val result = parser.parse(
            sourcePackage = "com.infonow.bofa",
            title = "Alert",
            text = "Purchase $19.99 at Target on card 4111 2222 3333 4321 code 987654",
            settings = settings()
        )

        assertTrue(result is GeminiParseResult.Parsed)
        val body = transport.lastBodyJson.orEmpty()
        assertFalse(body.contains("4111 2222 3333 4321"))
        assertFalse(body.contains("987654"))
        assertTrue(body.contains("[REDACTED_NUMBER]"))
        assertTrue(body.contains("[REDACTED_CODE]"))
    }

    @Test
    fun parse_nonTransactionReturnsNotATransaction() {
        val transport = FakeTransport { _, _ ->
            GeminiHttpResponse(
                statusCode = 200,
                body = wrapInteractionJson(
                    """
                    {
                      "is_transaction": false,
                      "amount_in_cents": null,
                      "currency": "USD",
                      "type": "UNKNOWN",
                      "merchant": null,
                      "account_last_four": null,
                      "confidence": 95
                    }
                    """.trimIndent()
                )
            )
        }
        val parser = GeminiTransactionParser(transport)

        val result = parser.parse(
            sourcePackage = "com.venmo",
            title = "Promo",
            text = "Get $10 cash back on your next Venmo order!",
            settings = settings()
        )

        assertEquals(GeminiParseResult.NotATransaction, result)
    }

    @Test
    fun parse_lowConfidenceOrRateLimitRoutesToNeedsReview() {
        val lowConfTransport = FakeTransport { _, _ ->
            GeminiHttpResponse(
                statusCode = 200,
                body = wrapInteractionJson(
                    """
                    {
                      "is_transaction": true,
                      "amount_in_cents": 5000,
                      "currency": "USD",
                      "type": "EXPENSE",
                      "merchant": "Unknown",
                      "account_last_four": null,
                      "confidence": 45
                    }
                    """.trimIndent()
                )
            )
        }
        val lowConfResult = GeminiTransactionParser(lowConfTransport).parse(
            sourcePackage = "com.infonow.bofa",
            title = "Alert",
            text = "Something happened for $50.00",
            settings = settings()
        )
        assertTrue(lowConfResult is GeminiParseResult.NeedsReview)

        val rateLimitTransport = FakeTransport { _, _ ->
            GeminiHttpResponse(statusCode = 429, body = "rate limited")
        }
        val rateLimitResult = GeminiTransactionParser(rateLimitTransport).parse(
            sourcePackage = "com.infonow.bofa",
            title = "Alert",
            text = "Spent $50.00",
            settings = settings()
        )
        assertTrue(rateLimitResult is GeminiParseResult.NeedsReview)
        assertTrue((rateLimitResult as GeminiParseResult.NeedsReview).reason.contains("429"))
    }

    @Test
    fun parse_networkExceptionOrMissingKeyRoutesToNeedsReview() {
        val offlineTransport = FakeTransport { _, _ -> throw IOException("No internet") }
        val offlineResult = GeminiTransactionParser(offlineTransport).parse(
            sourcePackage = "com.infonow.bofa",
            title = "Alert",
            text = "Spent $12.00",
            settings = settings()
        )
        assertTrue(offlineResult is GeminiParseResult.NeedsReview)

        val noKeyTransport = FakeTransport { _, _ -> error("Should not call network") }
        val noKeyResult = GeminiTransactionParser(noKeyTransport).parse(
            sourcePackage = "com.infonow.bofa",
            title = "Alert",
            text = "Spent $12.00",
            settings = settings(apiKey = "")
        )
        assertTrue(noKeyResult is GeminiParseResult.NeedsReview)
        assertEquals(0, noKeyTransport.callCount)
    }

    @Test
    fun parse_whenGeminiIsDisabledDoesNotSendRequest() {
        val transport = FakeTransport { _, _ ->
            error("Disabled Gemini must not make a request")
        }
        val result = GeminiTransactionParser(transport).parse(
            sourcePackage = "com.infonow.bofa",
            title = "Account alert",
            text = "Purchase $12.00",
            settings = settings(enabled = false)
        )

        assertTrue(result is GeminiParseResult.NeedsReview)
        assertEquals(0, transport.callCount)
    }

    @Test
    fun parse_zelleReceivedMapsToIncome() {
        val transport = FakeTransport { _, _ ->
            GeminiHttpResponse(
                statusCode = 200,
                body = wrapInteractionJson(
                    """
                    {
                      "is_transaction": true,
                      "amount_in_cents": 12500,
                      "currency": "USD",
                      "type": "INCOME",
                      "merchant": "Clara",
                      "account_last_four": null,
                      "confidence": 96
                    }
                    """.trimIndent()
                )
            )
        }
        val result = GeminiTransactionParser(transport).parse(
            sourcePackage = "com.infonow.bofa",
            title = "Zelle",
            text = "Clara sent you $125.00 via Zelle",
            settings = settings()
        )

        val parsed = (result as GeminiParseResult.Parsed).transaction
        assertEquals(12500L, parsed.amountInCents)
        assertEquals(TransactionType.INCOME, parsed.type)
        assertEquals("Clara", parsed.merchant)
    }
}

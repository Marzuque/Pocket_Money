package com.example.pocketmoney.ai

import com.example.pocketmoney.parser.NotificationSanitizer
import com.example.pocketmoney.parser.ParsedTransaction
import com.example.pocketmoney.parser.TransactionType
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface GeminiParseResult {
    data class Parsed(val transaction: ParsedTransaction) : GeminiParseResult
    data object NotATransaction : GeminiParseResult
    data class NeedsReview(val reason: String) : GeminiParseResult
}

interface NotificationAiParser {
    fun parse(
        sourcePackage: String,
        title: String?,
        text: String?,
        settings: GeminiSettings
    ): GeminiParseResult
}

class GeminiTransactionParser(
    private val transport: GeminiHttpTransport = HttpUrlConnectionGeminiTransport()
) : NotificationAiParser {

    override fun parse(
        sourcePackage: String,
        title: String?,
        text: String?,
        settings: GeminiSettings
    ): GeminiParseResult {
        if (!settings.geminiEnabled) {
            return GeminiParseResult.NeedsReview("Gemini parsing disabled")
        }
        if (!settings.hasApiKey) {
            return GeminiParseResult.NeedsReview("Missing Gemini API key")
        }

        val sanitizedTitle = NotificationSanitizer.sanitize(title)
        val sanitizedText = NotificationSanitizer.sanitize(text)
        if (sanitizedTitle.isNullOrBlank() && sanitizedText.isNullOrBlank()) {
            return GeminiParseResult.NotATransaction
        }

        val requestJson = buildRequestJson(
            model = settings.model,
            sourcePackage = sourcePackage,
            sanitizedTitle = sanitizedTitle,
            sanitizedText = sanitizedText
        )

        val response = try {
            transport.postInteraction(
                apiKey = settings.apiKey,
                bodyJson = requestJson.toString()
            )
        } catch (e: IOException) {
            return GeminiParseResult.NeedsReview("Network error: ${e.message ?: "offline"}")
        } catch (e: Exception) {
            return GeminiParseResult.NeedsReview("Request failed: ${e.message ?: "unknown"}")
        }

        if (response.statusCode !in 200..299) {
            val reason = when (response.statusCode) {
                401, 403 -> "Invalid Gemini API key (${response.statusCode})"
                429 -> "Gemini free-tier rate limit reached (429)"
                else -> "Gemini API error (${response.statusCode})"
            }
            return GeminiParseResult.NeedsReview(reason)
        }

        return parseInteractionResponse(response.body)
    }

    internal fun buildRequestJson(
        model: String,
        sourcePackage: String,
        sanitizedTitle: String?,
        sanitizedText: String?
    ): JSONObject {
        val thinkingLevel = when (model) {
            GeminiConfigStore.MODEL_HYDROGEN -> "low"
            else -> "minimal"
        }

        val promptInput = buildString {
            append("Source package: ").append(sourcePackage).append('\n')
            if (!sanitizedTitle.isNullOrBlank()) {
                append("Title: ").append(sanitizedTitle).append('\n')
            }
            if (!sanitizedText.isNullOrBlank()) {
                append("Body: ").append(sanitizedText)
            }
        }.trim()

        val properties = JSONObject()
            .put("is_transaction", JSONObject().put("type", "boolean"))
            .put(
                "amount_in_cents",
                JSONObject().put("type", JSONArray(listOf("integer", "null")))
            )
            .put("currency", JSONObject().put("type", "string"))
            .put(
                "type",
                JSONObject()
                    .put("type", "string")
                    .put(
                        "enum",
                        JSONArray(TransactionType.entries.map { it.name })
                    )
            )
            .put(
                "merchant",
                JSONObject().put("type", JSONArray(listOf("string", "null")))
            )
            .put(
                "account_last_four",
                JSONObject().put("type", JSONArray(listOf("string", "null")))
            )
            .put(
                "confidence",
                JSONObject()
                    .put("type", "integer")
                    .put("minimum", 0)
                    .put("maximum", 100)
            )

        val schema = JSONObject()
            .put("type", "object")
            .put("properties", properties)
            .put(
                "required",
                JSONArray(listOf("is_transaction", "currency", "type", "confidence"))
            )

        val responseFormat = JSONObject()
            .put("type", "text")
            .put("mime_type", "application/json")
            .put("schema", schema)

        val generationConfig = JSONObject()
            .put("thinking_level", thinkingLevel)
            .put("max_output_tokens", 300)

        return JSONObject()
            .put("model", model)
            .put("store", false)
            .put("system_instruction", SYSTEM_INSTRUCTION)
            .put("input", promptInput)
            .put("generation_config", generationConfig)
            .put("response_format", responseFormat)
    }

    internal fun parseInteractionResponse(responseBody: String): GeminiParseResult {
        return try {
            val root = JSONObject(responseBody)
            val steps = root.optJSONArray("steps")
                ?: return GeminiParseResult.NeedsReview("Missing steps in Gemini response")

            val outputText = extractModelOutputText(steps)
                ?: return GeminiParseResult.NeedsReview("No model text output returned")

            parseStructuredPayload(outputText)
        } catch (e: Exception) {
            GeminiParseResult.NeedsReview("Malformed Gemini response: ${e.message ?: "parse error"}")
        }
    }

    private fun extractModelOutputText(steps: JSONArray): String? {
        for (i in steps.length() - 1 downTo 0) {
            val step = steps.optJSONObject(i) ?: continue
            if (step.optString("type") != "model_output") continue
            val content = step.optJSONArray("content") ?: continue
            val textBuilder = StringBuilder()
            for (j in 0 until content.length()) {
                val item = content.optJSONObject(j) ?: continue
                if (item.optString("type") == "text") {
                    val piece = item.optString("text")
                    if (piece.isNotBlank()) {
                        textBuilder.append(piece)
                    }
                }
            }
            val result = textBuilder.toString().trim()
            if (result.isNotEmpty()) {
                return result
            }
        }
        return null
    }

    internal fun parseStructuredPayload(jsonText: String): GeminiParseResult {
        val cleaned = jsonText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val payload = JSONObject(cleaned)
        val isTransaction = payload.optBoolean("is_transaction", false)
        if (!isTransaction) {
            return GeminiParseResult.NotATransaction
        }

        val confidence = payload.optInt("confidence", 0).coerceIn(0, 100)
        val rawType = payload.optString("type", TransactionType.UNKNOWN.name)
        val type = TransactionType.entries.firstOrNull { it.name == rawType }
            ?: TransactionType.UNKNOWN

        val amountInCents = if (payload.isNull("amount_in_cents")) {
            null
        } else {
            payload.optLong("amount_in_cents", -1L).takeIf { it > 0L }
        }

        if (type == TransactionType.UNKNOWN || amountInCents == null || confidence < MIN_CONFIDENCE) {
            return GeminiParseResult.NeedsReview(
                "Low confidence ($confidence) or missing fields"
            )
        }

        val currency = payload.optString("currency", "USD")
            .trim()
            .ifBlank { "USD" }
            .uppercase()

        val merchant = if (payload.isNull("merchant")) {
            null
        } else {
            payload.optString("merchant").trim().ifBlank { null }
        }

        val accountLastFour = if (payload.isNull("account_last_four")) {
            null
        } else {
            payload.optString("account_last_four")
                .trim()
                .takeIf { it.length == 4 && it.all(Char::isDigit) }
        }

        return GeminiParseResult.Parsed(
            ParsedTransaction(
                amountInCents = amountInCents,
                currency = currency,
                type = type,
                merchant = merchant,
                accountLastFour = accountLastFour,
                confidence = confidence
            )
        )
    }

    companion object {
        const val MIN_CONFIDENCE = 70

        private val SYSTEM_INSTRUCTION = """
            You classify Android banking, card, payment-app, and SMS notifications into personal finance transactions.
            Return JSON strictly matching the schema.

            Classification rules:
            - Set is_transaction = false for OTP/verification codes, login alerts, balance summaries without a transaction, promotional offers, coupons, shipping/order tracking without payment confirmation, or casual chat messages.
            - EXPENSE: Debit card purchase, credit card charge/purchase, tap-to-pay, bill paid to a merchant/utility, or money SENT via Zelle/Venmo/Cash App/PayPal/Apple Cash.
            - INCOME: Direct deposit, paycheck, interest earned, or money RECEIVED via Zelle/Venmo/Cash App/PayPal/Apple Cash from another person.
            - REFUND: Merchant refund, return credit, or transaction reversal.
            - PAYMENT: Paying off your own credit card balance (e.g. "credit card payment received/posted").
            - TRANSFER: Moving money between your own bank accounts (checking/savings).
            - ATM_WITHDRAWAL: Cash withdrawn at an ATM.
            - FEE: Bank fee, overdraft fee, monthly maintenance fee, foreign transaction fee.
            - DECLINED: Attempted transaction that was declined/denied/not approved.
            - UNKNOWN: Looks like a financial transaction notification, but you cannot reliably determine the amount or whether money came in or went out.

            Field rules:
            - amount_in_cents: Positive integer in cents (e.g. $12.34 -> 1234). Null if no transaction amount exists.
            - merchant: Concise merchant name or person name (e.g. "Walmart", "Clara", "Chase Fee"). Null if unclear.
            - account_last_four: 4-digit card/account suffix if present, otherwise null.
            - confidence: 0 to 100. Use < 70 if ambiguous so the user can review manually.
        """.trimIndent()
    }
}

data class GeminiHttpResponse(
    val statusCode: Int,
    val body: String
)

interface GeminiHttpTransport {
    fun postInteraction(apiKey: String, bodyJson: String): GeminiHttpResponse
}

class HttpUrlConnectionGeminiTransport(
    private val endpointUrl: String = INTERACTIONS_ENDPOINT,
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 20_000
) : GeminiHttpTransport {

    override fun postInteraction(apiKey: String, bodyJson: String): GeminiHttpResponse {
        val connection = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        return try {
            connection.outputStream.use { output ->
                output.write(bodyJson.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val responseBody = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            GeminiHttpResponse(statusCode = code, body = responseBody)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val INTERACTIONS_ENDPOINT =
            "https://generativelanguage.googleapis.com/v1/interactions"
    }
}

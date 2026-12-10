package com.example.pocketmoney.export

import com.example.pocketmoney.data.local.TransactionEntity
import com.example.pocketmoney.ui.sourceDisplayName
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TransactionExporter {

    private val isoFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun toCsv(
        transactions: List<TransactionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val builder = StringBuilder()
        builder.appendLine(
            "id,date_iso,type,amount_dollars,amount_cents,currency,merchant,source_package,source_name,notification_key"
        )

        for (tx in transactions) {
            val isoDate = Instant.ofEpochMilli(tx.timestamp)
                .atZone(zoneId)
                .format(isoFormatter)
            val dollars = String.format(Locale.US, "%.2f", tx.amountInCents / 100.0)
            val row = listOf(
                tx.id.toString(),
                isoDate,
                tx.type,
                dollars,
                tx.amountInCents.toString(),
                tx.currency,
                tx.merchant.orEmpty(),
                tx.sourcePackage,
                sourceDisplayName(tx.sourcePackage),
                tx.notificationKey
            ).joinToString(",") { escapeCsvCell(it) }
            builder.appendLine(row)
        }

        return builder.toString()
    }

    fun toBackupJson(
        transactions: List<TransactionEntity>,
        exportedAtMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val array = JSONArray()
        for (tx in transactions) {
            array.put(
                JSONObject()
                    .put("amount_in_cents", tx.amountInCents)
                    .put("currency", tx.currency)
                    .put("type", tx.type)
                    .put("merchant", tx.merchant ?: JSONObject.NULL)
                    .put("source_package", tx.sourcePackage)
                    .put("timestamp", tx.timestamp)
                    .put("notification_key", tx.notificationKey)
            )
        }

        val root = JSONObject()
            .put("schema_version", 1)
            .put(
                "exported_at",
                Instant.ofEpochMilli(exportedAtMillis).atZone(zoneId).format(isoFormatter)
            )
            .put("transaction_count", transactions.size)
            .put("transactions", array)

        return root.toString(2)
    }

    fun parseBackupJson(jsonText: String): List<TransactionEntity> {
        val root = JSONObject(jsonText)
        val array = root.optJSONArray("transactions") ?: return emptyList()
        val result = ArrayList<TransactionEntity>(array.length())

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val amount = obj.optLong("amount_in_cents", -1L)
            val type = obj.optString("type", "").trim()
            val timestamp = obj.optLong("timestamp", -1L)
            val notificationKey = obj.optString("notification_key", "").trim()
            if (amount <= 0L || type.isBlank() || timestamp <= 0L || notificationKey.isBlank()) {
                continue
            }

            val merchant = if (obj.isNull("merchant")) {
                null
            } else {
                obj.optString("merchant").trim().ifBlank { null }
            }

            result.add(
                TransactionEntity(
                    amountInCents = amount,
                    currency = obj.optString("currency", "USD").ifBlank { "USD" },
                    type = type,
                    merchant = merchant,
                    sourcePackage = obj.optString("source_package", "backup-restore")
                        .ifBlank { "backup-restore" },
                    timestamp = timestamp,
                    notificationKey = notificationKey
                )
            )
        }

        return result
    }

    private fun escapeCsvCell(value: String): String {
        val needsQuotes = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuotes) {
            return value
        }
        return "\"${value.replace("\"", "\"\"")}\""
    }
}

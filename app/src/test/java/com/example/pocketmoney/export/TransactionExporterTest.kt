package com.example.pocketmoney.export

import com.example.pocketmoney.data.local.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class TransactionExporterTest {

    @Test
    fun toCsv_formatsRowsAndEscapesCommasAndQuotes() {
        val transactions = listOf(
            TransactionEntity(
                id = 1L,
                amountInCents = 2450L,
                currency = "USD",
                type = "EXPENSE",
                merchant = "Joe's \"Best\", Cafe",
                sourcePackage = "com.wf.wellsfargomobile",
                timestamp = 1765324800000L,
                notificationKey = "k-1"
            ),
            TransactionEntity(
                id = 2L,
                amountInCents = 125000L,
                currency = "USD",
                type = "INCOME",
                merchant = null,
                sourcePackage = "com.onedebit.chime",
                timestamp = 1765324800000L,
                notificationKey = "k-2"
            )
        )

        val csv = TransactionExporter.toCsv(transactions, ZoneOffset.UTC)
        val lines = csv.trim().lines()

        assertEquals(3, lines.size)
        assertTrue(lines[0].startsWith("id,date_iso,type,amount_dollars,"))
        assertTrue(lines[1].contains("24.50"))
        assertTrue(lines[1].contains("\"Joe's \"\"Best\"\", Cafe\""))
        assertTrue(lines[1].contains("Wells Fargo"))
        assertTrue(lines[2].contains("1250.00"))
        assertTrue(lines[2].contains("Chime"))
    }

    @Test
    fun toBackupJsonAndParseBackupJson_roundTripsTransactions() {
        val transactions = listOf(
            TransactionEntity(
                id = 10L,
                amountInCents = 4500L,
                currency = "USD",
                type = "EXPENSE",
                merchant = "Alex Rivera",
                sourcePackage = "com.infonow.bofa",
                timestamp = 1765324800000L,
                notificationKey = "zelle-10"
            ),
            TransactionEntity(
                id = 11L,
                amountInCents = 9900L,
                currency = "USD",
                type = "REFUND",
                merchant = null,
                sourcePackage = "com.chase.sig.android",
                timestamp = 1765328400000L,
                notificationKey = "refund-11"
            )
        )

        val json = TransactionExporter.toBackupJson(
            transactions = transactions,
            exportedAtMillis = 1765332000000L,
            zoneId = ZoneOffset.UTC
        )
        val restored = TransactionExporter.parseBackupJson(json)

        assertEquals(2, restored.size)
        assertEquals(4500L, restored[0].amountInCents)
        assertEquals("EXPENSE", restored[0].type)
        assertEquals("Alex Rivera", restored[0].merchant)
        assertEquals("com.infonow.bofa", restored[0].sourcePackage)
        assertEquals("zelle-10", restored[0].notificationKey)

        assertEquals(9900L, restored[1].amountInCents)
        assertEquals("REFUND", restored[1].type)
        assertNull(restored[1].merchant)
        assertEquals("refund-11", restored[1].notificationKey)
    }

    @Test
    fun parseBackupJson_skipsInvalidRows() {
        val json = """
            {
              "schema_version": 1,
              "transactions": [
                { "amount_in_cents": -5, "type": "EXPENSE", "timestamp": 1000, "notification_key": "bad" },
                { "amount_in_cents": 1200, "type": "INCOME", "timestamp": 1765324800000, "notification_key": "good-1" }
              ]
            }
        """.trimIndent()

        val restored = TransactionExporter.parseBackupJson(json)
        assertEquals(1, restored.size)
        assertEquals("good-1", restored[0].notificationKey)
    }
}

package com.example.pocketmoney.notification

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.pocketmoney.ai.GeminiConfigStore
import com.example.pocketmoney.data.TransactionRepository
import com.example.pocketmoney.data.UnrecognizedNotificationRepository
import com.example.pocketmoney.data.local.AppDatabase
import com.example.pocketmoney.data.local.TransactionEntity
import com.example.pocketmoney.data.local.UnrecognizedNotificationEntity
import com.example.pocketmoney.parser.NotificationDecision
import com.example.pocketmoney.parser.NotificationProcessor
import com.example.pocketmoney.parser.NotificationSanitizer
import com.example.pocketmoney.widget.PocketMoneyWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BankNotificationListener : NotificationListenerService() {

    private val serviceJob = SupervisorJob()

    private val serviceScope = CoroutineScope(
        serviceJob + Dispatchers.IO
    )

    private lateinit var repository: TransactionRepository
    private lateinit var unrecognizedRepository: UnrecognizedNotificationRepository
    private lateinit var geminiConfigStore: GeminiConfigStore
    private val notificationProcessor = NotificationProcessor()

    override fun onCreate() {
        super.onCreate()

        val database = AppDatabase.getInstance(
            applicationContext
        )

        repository = TransactionRepository(
            database.transactionDao()
        )

        unrecognizedRepository = UnrecognizedNotificationRepository(
            database.unrecognizedNotificationDao()
        )

        geminiConfigStore = GeminiConfigStore(applicationContext)
    }

    override fun onNotificationPosted(
        sbn: StatusBarNotification
    ) {
        if (sbn.packageName == packageName) {
            return
        }

        if (sbn.isOngoing) {
            return
        }

        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            return
        }

        val extras = sbn.notification.extras

        val title = extras
            .getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()

        val textToParse = extractNotificationText(
            sbn.notification
        )

        val settings = geminiConfigStore.load()
        val transactionTime = getNotificationTransactionTime(sbn)
        val notificationKey = createTransactionKey(
            sbn = sbn,
            text = textToParse
        )

        serviceScope.launch {
            when (
                val decision = notificationProcessor.process(
                    sourcePackage = sbn.packageName,
                    title = title,
                    text = textToParse,
                    settings = settings
                )
            ) {
                is NotificationDecision.SaveTransaction -> {
                    Log.d(
                        "PocketMoneyNotification",
                        "Parsed from ${sbn.packageName} (ai=${decision.parsedByAi}): ${decision.transaction.type}"
                    )
                    repository.insert(
                        TransactionEntity(
                            amountInCents = decision.transaction.amountInCents,
                            currency = decision.transaction.currency,
                            type = decision.transaction.type.name,
                            merchant = decision.transaction.merchant,
                            sourcePackage = sbn.packageName,
                            timestamp = transactionTime,
                            notificationKey = notificationKey
                        )
                    )
                    PocketMoneyWidgetUpdater.refreshAll(applicationContext)
                }

                is NotificationDecision.SaveForReview -> {
                    Log.d(
                        "PocketMoneyNotification",
                        "Queued for review from ${sbn.packageName}: ${decision.reason}"
                    )
                    saveUnrecognizedNotification(
                        sourcePackage = sbn.packageName,
                        title = title,
                        text = textToParse,
                        timestamp = transactionTime,
                        notificationKey = notificationKey
                    )
                    PocketMoneyWidgetUpdater.refreshAll(applicationContext)
                }

                NotificationDecision.Ignore -> Unit
            }
        }
    }

    private fun extractNotificationText(
        notification: Notification
    ): String? {
        val extras = notification.extras

        val regularText = extras
            .getCharSequence(Notification.EXTRA_TEXT)
            ?.toString()
            ?.takeIf { it.isNotBlank() }

        val expandedText = extras
            .getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?.toString()
            ?.takeIf { it.isNotBlank() }

        val latestTextLine = extras
            .getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { line ->
                line
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
            }
            ?.lastOrNull()

        val messagingStyle =
            NotificationCompat.MessagingStyle
                .extractMessagingStyleFromNotification(
                    notification
                )

        val latestMessageText = messagingStyle
            ?.messages
            ?.lastOrNull()
            ?.text
            ?.toString()
            ?.takeIf { it.isNotBlank() }

        return listOfNotNull(
            latestMessageText,
            latestTextLine,
            expandedText,
            regularText
        )
            .distinct()
            .joinToString(" ")
            .takeIf { it.isNotBlank() }
    }

    private suspend fun saveUnrecognizedNotification(
        sourcePackage: String,
        title: String?,
        text: String?,
        timestamp: Long,
        notificationKey: String
    ) {
        unrecognizedRepository.insert(
            UnrecognizedNotificationEntity(
                sourcePackage = sourcePackage,
                title = NotificationSanitizer.sanitize(title),
                sanitizedText = NotificationSanitizer.sanitize(text),
                timestamp = timestamp,
                notificationKey = notificationKey
            )
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createTransactionKey(
        sbn: StatusBarNotification,
        text: String?
    ): String {
        val messagingStyle =
            NotificationCompat.MessagingStyle
                .extractMessagingStyleFromNotification(
                    sbn.notification
                )

        val latestMessageTimestamp =
            messagingStyle
                ?.messages
                ?.lastOrNull()
                ?.timestamp

        val textHash = text
            ?.trim()
            ?.hashCode()
            ?: 0

        return buildString {
            append(sbn.key)
            append("-")
            append(latestMessageTimestamp ?: sbn.postTime)
            append("-")
            append(textHash)
        }
    }

    private fun getNotificationTransactionTime(
        sbn: StatusBarNotification
    ): Long {
        val messagingStyle =
            NotificationCompat.MessagingStyle
                .extractMessagingStyleFromNotification(
                    sbn.notification
                )

        return messagingStyle
            ?.messages
            ?.lastOrNull()
            ?.timestamp
            ?: sbn.postTime
    }
}

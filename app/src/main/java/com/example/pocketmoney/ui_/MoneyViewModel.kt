package com.example.pocketmoney.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pocketmoney.ai.GeminiConfigStore
import com.example.pocketmoney.ai.GeminiParseResult
import com.example.pocketmoney.ai.GeminiSettings
import com.example.pocketmoney.ai.GeminiTransactionParser
import com.example.pocketmoney.data.TransactionRepository
import com.example.pocketmoney.data.UnrecognizedNotificationRepository
import com.example.pocketmoney.data.local.TransactionEntity
import com.example.pocketmoney.data.local.UnrecognizedNotificationEntity
import com.example.pocketmoney.export.TransactionExporter
import com.example.pocketmoney.parser.NotificationDecision
import com.example.pocketmoney.parser.NotificationProcessor
import com.example.pocketmoney.parser.TransactionParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.YearMonth

class MoneyViewModel(
    private val repository: TransactionRepository,
    private val unrecognizedRepository:
    UnrecognizedNotificationRepository,
    private val geminiConfigStore: GeminiConfigStore? = null,
    private val notificationProcessor: NotificationProcessor = NotificationProcessor(),
    private val geminiParser: GeminiTransactionParser = GeminiTransactionParser(),
    private val onDataChanged: suspend () -> Unit = {}
) : ViewModel() {

    val transactions: StateFlow<List<TransactionEntity>> =
        repository.transactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )
    private val selectedMonth =
        MutableStateFlow(YearMonth.now())

    val currentMonth = selectedMonth
    val monthlySummary =
        combine(
            transactions,
            selectedMonth
        ) { transactionList, month ->

            calculateMonthlySummary(
                allTransactions = transactionList,
                selectedMonth = month
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MonthlySummary(
                month = YearMonth.now(),
                transactions = emptyList(),
                totalIncome = 0L,
                totalExpenses = 0L
            )
        )


    val totalExpenses: StateFlow<Long> =
        repository.totalExpenses.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0L
        )

    val totalIncome: StateFlow<Long> =
        repository.totalIncome.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0L
        )

    val unrecognizedNotifications =
        unrecognizedRepository.notifications.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val unrecognizedCount =
        unrecognizedRepository.count.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    private val _geminiSettings = MutableStateFlow(
        geminiConfigStore?.load() ?: GeminiSettings(
            apiKey = "",
            model = GeminiConfigStore.DEFAULT_MODEL,
            geminiEnabled = false,
            monitorAllApps = false
        )
    )
    val geminiSettings: StateFlow<GeminiSettings> = _geminiSettings.asStateFlow()

    private val _geminiTestStatus = MutableStateFlow<String?>(null)
    val geminiTestStatus: StateFlow<String?> = _geminiTestStatus.asStateFlow()

    private val _isTestingGemini = MutableStateFlow(false)
    val isTestingGemini: StateFlow<Boolean> = _isTestingGemini.asStateFlow()

    private val _reviewActionStatus = MutableStateFlow<String?>(null)
    val reviewActionStatus: StateFlow<String?> = _reviewActionStatus.asStateFlow()

    private val _isRetryingReview = MutableStateFlow(false)
    val isRetryingReview: StateFlow<Boolean> = _isRetryingReview.asStateFlow()

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun clearExportStatus() {
        _exportStatus.value = null
    }

    fun setExportStatus(message: String) {
        _exportStatus.value = message
    }

    suspend fun buildMonthCsv(): String = withContext(Dispatchers.IO) {
        val month = selectedMonth.value
        val monthSummary = calculateMonthlySummary(repository.getAllOnce(), month)
        TransactionExporter.toCsv(monthSummary.transactions)
    }

    suspend fun buildAllCsv(): String = withContext(Dispatchers.IO) {
        TransactionExporter.toCsv(repository.getAllOnce())
    }

    suspend fun buildBackupJson(): String = withContext(Dispatchers.IO) {
        TransactionExporter.toBackupJson(repository.getAllOnce())
    }

    fun restoreBackupJson(jsonText: String) {
        viewModelScope.launch {
            val resultMessage = withContext(Dispatchers.IO) {
                try {
                    val items = TransactionExporter.parseBackupJson(jsonText)
                    if (items.isEmpty()) {
                        "No valid transactions found in that backup file."
                    } else {
                        val rowIds = repository.insertAll(items)
                        val insertedCount = rowIds.count { it > 0L }
                        val skippedCount = items.size - insertedCount
                        onDataChanged()
                        "Restored $insertedCount transaction(s) ($skippedCount duplicate(s) skipped)."
                    }
                } catch (e: Exception) {
                    "Could not read backup: ${e.message ?: "invalid JSON"}"
                }
            }
            _exportStatus.value = resultMessage
        }
    }

    fun saveGeminiSettings(
        apiKey: String,
        model: String,
        geminiEnabled: Boolean,
        monitorAllApps: Boolean
    ): Boolean {
        val saveError = geminiConfigStore?.save(
            apiKey = apiKey,
            model = model,
            geminiEnabled = geminiEnabled,
            monitorAllApps = monitorAllApps
        )
        if (saveError != null) {
            _geminiTestStatus.value = saveError
            return false
        }
        _geminiSettings.value = geminiConfigStore?.load() ?: GeminiSettings(
            apiKey = apiKey.trim(),
            model = model,
            geminiEnabled = geminiEnabled,
            monitorAllApps = monitorAllApps
        )
        _geminiSettings.value.keyStorageError?.let { error ->
            _geminiTestStatus.value = error
            return false
        }
        _geminiTestStatus.value = null
        return true
    }

    fun clearGeminiTestStatus() {
        _geminiTestStatus.value = null
    }

    fun testGeminiParsing(
        apiKey: String,
        model: String,
        sourcePackage: String,
        title: String,
        text: String
    ) {
        if (_isTestingGemini.value) return
        _isTestingGemini.value = true
        _geminiTestStatus.value = "Testing Gemini API..."

        val testSettings = GeminiSettings(
            apiKey = apiKey.trim(),
            model = model,
            geminiEnabled = true,
            monitorAllApps = true
        )

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                geminiParser.parse(
                    sourcePackage = sourcePackage,
                    title = title,
                    text = text,
                    settings = testSettings
                )
            }
            _geminiTestStatus.value = when (result) {
                is GeminiParseResult.Parsed -> {
                    val tx = result.transaction
                    val dollars = String.format(java.util.Locale.US, "$%.2f", tx.amountInCents / 100.0)
                    "Parsed: ${tx.type.name} $dollars (${tx.merchant ?: "Unknown merchant"}, confidence ${tx.confidence}%)"
                }

                GeminiParseResult.NotATransaction ->
                    "Classified as non-transaction (ignored)."

                is GeminiParseResult.NeedsReview ->
                    "Needs review: ${result.reason}"
            }
            _isTestingGemini.value = false
        }
    }

    fun retryReviewWithGemini(
        notifications: List<UnrecognizedNotificationEntity>
    ) {
        if (_isRetryingReview.value || notifications.isEmpty()) return
        val currentSettings = geminiConfigStore?.load() ?: _geminiSettings.value
        if (!currentSettings.geminiEnabled || !currentSettings.hasApiKey) {
            _reviewActionStatus.value = "Add and enable your Gemini API key in AI Settings first."
            return
        }

        _isRetryingReview.value = true
        _reviewActionStatus.value = "Analyzing ${notifications.size} item(s) with Gemini..."

        viewModelScope.launch {
            var parsedCount = 0
            var ignoredCount = 0
            var stillReviewCount = 0

            withContext(Dispatchers.IO) {
                for (item in notifications) {
                    when (
                        val decision = notificationProcessor.process(
                            sourcePackage = item.sourcePackage,
                            title = item.title,
                            text = item.sanitizedText,
                            settings = currentSettings
                        )
                    ) {
                        is NotificationDecision.SaveTransaction -> {
                            repository.insert(
                                TransactionEntity(
                                    amountInCents = decision.transaction.amountInCents,
                                    currency = decision.transaction.currency,
                                    type = decision.transaction.type.name,
                                    merchant = decision.transaction.merchant,
                                    sourcePackage = item.sourcePackage,
                                    timestamp = item.timestamp,
                                    notificationKey = "retried-${item.notificationKey}"
                                )
                            )
                            unrecognizedRepository.delete(item)
                            parsedCount++
                        }

                        NotificationDecision.Ignore -> {
                            unrecognizedRepository.delete(item)
                            ignoredCount++
                        }

                        is NotificationDecision.SaveForReview -> {
                            stillReviewCount++
                        }
                    }
                }
            }

            _reviewActionStatus.value =
                "AI check done: $parsedCount saved, $ignoredCount non-transactions removed, $stillReviewCount still need review."
            onDataChanged()
            _isRetryingReview.value = false
        }
    }

    fun clearReviewActionStatus() {
        _reviewActionStatus.value = null
    }
    fun testExpenseNotification() {
        val parsed = TransactionParser.parse(
            sourcePackage = "com.chase.sig.android",
            title = "Bank alert",
            text = "Purchase of $36.75 at WALMART."
        ) ?: return

        saveParsedTransaction(
            parsedAmount = parsed.amountInCents,
            parsedCurrency = parsed.currency,
            parsedType = parsed.type.name,
            parsedMerchant = parsed.merchant
        )
    }

    fun testIncomeNotification() {
        val parsed = TransactionParser.parse(
            sourcePackage = "com.onedebit.chime",
            title = "Payment alert",
            text = "You received $250.00 from Alex."
        ) ?: return

        saveParsedTransaction(
            parsedAmount = parsed.amountInCents,
            parsedCurrency = parsed.currency,
            parsedType = parsed.type.name,
            parsedMerchant = parsed.merchant
        )
    }
    fun showPreviousMonth() {
        selectedMonth.value =
            selectedMonth.value.minusMonths(1)
    }

    fun showNextMonth() {
        selectedMonth.value =
            selectedMonth.value.plusMonths(1)
    }

    private fun saveParsedTransaction(
        parsedAmount: Long,
        parsedCurrency: String,
        parsedType: String,
        parsedMerchant: String?
    ) {
        viewModelScope.launch {
            repository.insert(
                TransactionEntity(
                    amountInCents = parsedAmount,
                    currency = parsedCurrency,
                    type = parsedType,
                    merchant = parsedMerchant,
                    sourcePackage = "parser-test",
                    timestamp = System.currentTimeMillis(),
                    notificationKey = "parser-${System.nanoTime()}"
                )
            )
        }
    }
    fun addTestExpense() {
        viewModelScope.launch {
            repository.insert(
                TransactionEntity(
                    amountInCents = 2450,
                    currency = "USD",
                    type = "EXPENSE",
                    merchant = "Test Store",
                    sourcePackage = "manual-test",
                    timestamp = System.currentTimeMillis(),
                    notificationKey = "expense-${System.nanoTime()}"
                )
            )
        }
    }

    fun convertUnrecognizedToTransaction(
        notification: UnrecognizedNotificationEntity,
        amountInCents: Long,
        merchant: String?,
        type: String
    ) {
        viewModelScope.launch {

            repository.insert(
                TransactionEntity(
                    amountInCents = amountInCents,
                    currency = "USD",
                    type = type,
                    merchant = merchant,
                    sourcePackage = notification.sourcePackage,
                    timestamp = notification.timestamp,
                    notificationKey =
                        "converted-${notification.notificationKey}"
                )
            )

            unrecognizedRepository.delete(notification)
            onDataChanged()
        }
    }

    fun addTestIncome() {
        viewModelScope.launch {
            repository.insert(
                TransactionEntity(
                    amountInCents = 10000,
                    currency = "USD",
                    type = "INCOME",
                    merchant = "Test Deposit",
                    sourcePackage = "manual-test",
                    timestamp = System.currentTimeMillis(),
                    notificationKey = "income-${System.nanoTime()}"
                )
            )
        }
    }

    fun addUnrecognizedTest() {
        viewModelScope.launch {
            unrecognizedRepository.insert(
                UnrecognizedNotificationEntity(
                    sourcePackage =
                        "com.chase.sig.android",
                    title = "Chase alert",
                    sanitizedText =
                        "An unusual banking alert format for $25.00.",
                    timestamp =
                        System.currentTimeMillis(),
                    notificationKey =
                        "review-test-${System.nanoTime()}"
                )
            )
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            repository.deleteAll()
            onDataChanged()
        }
    }

    fun addManualTransaction(
        amountInCents: Long,
        merchant: String?,
        type: String
    ) {
        viewModelScope.launch {
            repository.insert(
                TransactionEntity(
                    amountInCents = amountInCents,
                    currency = "USD",
                    type = type,
                    merchant = merchant,
                    sourcePackage = "manual-entry",
                    timestamp = System.currentTimeMillis(),
                    notificationKey = "manual-${System.nanoTime()}"
                )
            )
            onDataChanged()
        }
    }

    fun deleteTransaction(
        transaction: TransactionEntity
    ) {
        viewModelScope.launch {
            repository.delete(transaction)
            onDataChanged()
        }
    }

    fun updateTransaction(
        transaction: TransactionEntity
    ) {
        viewModelScope.launch {
            repository.update(transaction)
            onDataChanged()
        }
    }

    fun runFullParserTest() {
        val tests = listOf(
            Triple(
                "com.wf.wellsfargomobile",
                "Wells Fargo alert",
                "Purchase of $24.18 at TARGET on card ending 1234."
            ),
            Triple(
                "com.chase.sig.android",
                "Chase alert",
                "Your $65.42 purchase at COSTCO was approved."
            ),
            Triple(
                "com.citi.citimobile",
                "Citi alert",
                "A charge of $12.99 at NETFLIX was made on card ending 5678."
            ),
            Triple(
                "com.discoverfinancial.mobile",
                "Discover alert",
                "Your transaction of $43.20 at AMAZON was approved."
            ),
            Triple(
                "com.konylabs.capitalone",
                "Capital One alert",
                "You spent $18.75 at STARBUCKS."
            ),
            Triple(
                "com.onedebit.chime",
                "Chime alert",
                "Direct deposit of $1,250.00 was deposited into your account."
            ),
            Triple(
                "com.americanexpress.android.acctsvcs.us",
                "American Express alert",
                "A charge for $89.31 at HOME DEPOT was approved."
            ),
            Triple(
                "com.chase.sig.android",
                "Payment alert",
                "Your credit card payment of $300.00 was received."
            ),
            Triple(
                "com.discoverfinancial.mobile",
                "Refund alert",
                "A refund of $42.50 from WALMART was credited to your card."
            ),
            Triple(
                "com.wf.wellsfargomobile",
                "Declined alert",
                "A purchase of $77.00 at BEST BUY was declined."
            )
        )

        tests.forEachIndexed { index, test ->

            val parsed = TransactionParser.parse(
                sourcePackage = test.first,
                title = test.second,
                text = test.third
            ) ?: return@forEachIndexed

            viewModelScope.launch {
                repository.insert(
                    TransactionEntity(
                        amountInCents = parsed.amountInCents,
                        currency = parsed.currency,
                        type = parsed.type.name,
                        merchant = parsed.merchant,
                        sourcePackage = test.first,
                        timestamp = System.currentTimeMillis(),
                        notificationKey =
                            "full-parser-test-$index-${System.nanoTime()}"
                    )
                )
            }
        }
    }
    fun deleteUnrecognized(
        notification: UnrecognizedNotificationEntity
    ) {
        viewModelScope.launch {
            unrecognizedRepository.delete(notification)
            onDataChanged()
        }
    }

    fun deleteAllUnrecognized() {
        viewModelScope.launch {
            unrecognizedRepository.deleteAll()
            onDataChanged()
        }
    }

}

class MoneyViewModelFactory(
    private val repository: TransactionRepository,
    private val unrecognizedRepository:
    UnrecognizedNotificationRepository,
    private val geminiConfigStore: GeminiConfigStore? = null,
    private val onDataChanged: suspend () -> Unit = {}
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {
        if (modelClass.isAssignableFrom(MoneyViewModel::class.java)) {
            return MoneyViewModel(
                repository = repository,
                unrecognizedRepository = unrecognizedRepository,
                geminiConfigStore = geminiConfigStore,
                onDataChanged = onDataChanged
            ) as T
        }

        throw IllegalArgumentException(
            "Unknown ViewModel class: ${modelClass.name}"
        )
    }
}
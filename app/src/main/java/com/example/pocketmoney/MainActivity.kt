package com.example.pocketmoney

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.example.pocketmoney.ai.GeminiConfigStore
import com.example.pocketmoney.data.TransactionRepository
import com.example.pocketmoney.data.UnrecognizedNotificationRepository
import com.example.pocketmoney.data.local.AppDatabase
import com.example.pocketmoney.notification.BankNotificationListener
import com.example.pocketmoney.ui.AiSettingsDialog
import com.example.pocketmoney.ui.MoneyViewModel
import com.example.pocketmoney.ui.MoneyViewModelFactory
import com.example.pocketmoney.ui.ReviewScreen
import com.example.pocketmoney.ui.TransactionsScreen
import com.example.pocketmoney.ui.theme.PocketMoneyTheme
import com.example.pocketmoney.widget.PocketMoneyWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private val database by lazy {
        AppDatabase.getInstance(applicationContext)
    }

    private val unrecognizedRepository by lazy {
        UnrecognizedNotificationRepository(
            database.unrecognizedNotificationDao()
        )
    }

    private val repository by lazy {
        TransactionRepository(
            database.transactionDao()
        )
    }

    private val geminiConfigStore by lazy {
        GeminiConfigStore(applicationContext)
    }

    private val viewModel: MoneyViewModel by viewModels {
        MoneyViewModelFactory(
            repository,
            unrecognizedRepository,
            geminiConfigStore,
            onDataChanged = {
                PocketMoneyWidgetUpdater.refreshAll(applicationContext)
            }
        )
    }

    private val onboardingPreferences by lazy {
        getSharedPreferences(
            "pocket_money_preferences",
            MODE_PRIVATE
        )
    }

    private fun isNotificationAccessEnabled(): Boolean {
        val notificationManager =
            getSystemService(NotificationManager::class.java)

        val componentName = ComponentName(
            this,
            BankNotificationListener::class.java
        )

        return notificationManager
            .isNotificationListenerAccessGranted(
                componentName
            )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PocketMoneyTheme {
                val unrecognizedCount by
                viewModel.unrecognizedCount.collectAsState()

                val unrecognizedNotifications by
                viewModel.unrecognizedNotifications.collectAsState()

                val monthlySummary by
                viewModel.monthlySummary.collectAsState()

                val geminiSettings by
                viewModel.geminiSettings.collectAsState()

                val geminiTestStatus by
                viewModel.geminiTestStatus.collectAsState()

                val isTestingGemini by
                viewModel.isTestingGemini.collectAsState()

                val reviewActionStatus by
                viewModel.reviewActionStatus.collectAsState()

                val isRetryingReview by
                viewModel.isRetryingReview.collectAsState()

                val exportStatus by
                viewModel.exportStatus.collectAsState()

                val uiScope = rememberCoroutineScope()

                var pendingExportPayload by remember {
                    mutableStateOf<String?>(null)
                }

                val createCsvLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("text/csv")
                ) { uri: Uri? ->
                    val content = pendingExportPayload
                    pendingExportPayload = null
                    if (uri != null && content != null) {
                        uiScope.launch {
                            writeUriText(uri, content)
                            viewModel.setExportStatus("CSV saved to device.")
                        }
                    }
                }

                val createJsonLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri: Uri? ->
                    val content = pendingExportPayload
                    pendingExportPayload = null
                    if (uri != null && content != null) {
                        uiScope.launch {
                            writeUriText(uri, content)
                            viewModel.setExportStatus("JSON backup saved to device.")
                        }
                    }
                }

                val restoreJsonLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        uiScope.launch {
                            val jsonText = readUriText(uri)
                            if (jsonText != null) {
                                viewModel.restoreBackupJson(jsonText)
                            } else {
                                viewModel.setExportStatus("Could not read the selected file.")
                            }
                        }
                    }
                }

                var currentScreen by remember {
                    mutableStateOf("transactions")
                }

                var showAiSettingsDialog by remember {
                    mutableStateOf(false)
                }

                var showNotificationAccessDialog by remember {
                    mutableStateOf(
                        !isNotificationAccessEnabled() &&
                            !onboardingPreferences.getBoolean(
                                "notification_access_prompt_shown",
                                false
                            )
                    )
                }

                when (currentScreen) {
                    "transactions" -> {
                        TransactionsScreen(
                            monthlySummary = monthlySummary,
                            unrecognizedCount = unrecognizedCount,
                            geminiConfigured = geminiSettings.hasApiKey && geminiSettings.geminiEnabled,
                            exportStatus = exportStatus,
                            onClearExportStatus = viewModel::clearExportStatus,
                            onPreviousMonth = viewModel::showPreviousMonth,
                            onNextMonth = viewModel::showNextMonth,
                            onOpenReview = {
                                viewModel.clearReviewActionStatus()
                                currentScreen = "review"
                            },
                            onOpenAiSettings = {
                                viewModel.clearGeminiTestStatus()
                                showAiSettingsDialog = true
                            },
                            onAddManualTransaction = viewModel::addManualTransaction,
                            onDeleteTransaction = viewModel::deleteTransaction,
                            onUpdateTransaction = viewModel::updateTransaction,
                            onSaveMonthCsv = {
                                uiScope.launch {
                                    pendingExportPayload = viewModel.buildMonthCsv()
                                    createCsvLauncher.launch("pocketmoney-${monthlySummary.month}.csv")
                                }
                            },
                            onShareMonthCsv = {
                                uiScope.launch {
                                    val csv = viewModel.buildMonthCsv()
                                    shareExportFile(
                                        fileName = "pocketmoney-${monthlySummary.month}.csv",
                                        mimeType = "text/csv",
                                        content = csv
                                    )
                                }
                            },
                            onSaveAllCsv = {
                                uiScope.launch {
                                    pendingExportPayload = viewModel.buildAllCsv()
                                    createCsvLauncher.launch("pocketmoney-all-${LocalDate.now()}.csv")
                                }
                            },
                            onSaveBackupJson = {
                                uiScope.launch {
                                    pendingExportPayload = viewModel.buildBackupJson()
                                    createJsonLauncher.launch("pocketmoney-backup-${LocalDate.now()}.json")
                                }
                            },
                            onShareBackupJson = {
                                uiScope.launch {
                                    val json = viewModel.buildBackupJson()
                                    shareExportFile(
                                        fileName = "pocketmoney-backup-${LocalDate.now()}.json",
                                        mimeType = "application/json",
                                        content = json
                                    )
                                }
                            },
                            onRestoreBackupJson = {
                                restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            }
                        )
                    }

                    "review" -> {
                        ReviewScreen(
                            notifications = unrecognizedNotifications,
                            isRetryingAi = isRetryingReview,
                            reviewActionStatus = reviewActionStatus,
                            onBack = {
                                currentScreen = "transactions"
                            },
                            onDelete = viewModel::deleteUnrecognized,
                            onClearAll = viewModel::deleteAllUnrecognized,
                            onRetryWithAi = {
                                viewModel.retryReviewWithGemini(
                                    unrecognizedNotifications
                                )
                            },
                            onConvert = viewModel::convertUnrecognizedToTransaction
                        )
                    }
                }

                if (showAiSettingsDialog) {
                    AiSettingsDialog(
                        initialSettings = geminiSettings,
                        testStatus = geminiTestStatus,
                        isTesting = isTestingGemini,
                        notificationAccessEnabled = isNotificationAccessEnabled(),
                        onOpenNotificationAccess = {
                            startActivity(
                                Intent(
                                    Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                                )
                            )
                        },
                        onTestParsing = { apiKey, model, sampleText ->
                            viewModel.testGeminiParsing(
                                apiKey = apiKey,
                                model = model,
                                sourcePackage = "com.infonow.bofa",
                                title = "Account Alert",
                                text = sampleText
                            )
                        },
                        onSave = { apiKey, model, geminiEnabled, monitorAllApps ->
                            val saved = viewModel.saveGeminiSettings(
                                apiKey = apiKey,
                                model = model,
                                geminiEnabled = geminiEnabled,
                                monitorAllApps = monitorAllApps
                            )
                            if (saved) {
                                showAiSettingsDialog = false
                            }
                        },
                        onDismiss = {
                            viewModel.clearGeminiTestStatus()
                            showAiSettingsDialog = false
                        }
                    )
                }

                if (showNotificationAccessDialog) {
                    NotificationAccessDialog(
                        onEnable = {
                            onboardingPreferences
                                .edit()
                                .putBoolean(
                                    "notification_access_prompt_shown",
                                    true
                                )
                                .apply()

                            showNotificationAccessDialog = false

                            startActivity(
                                Intent(
                                    Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                                )
                            )
                        },
                        onNotNow = {
                            onboardingPreferences
                                .edit()
                                .putBoolean(
                                    "notification_access_prompt_shown",
                                    true
                                )
                                .apply()

                            showNotificationAccessDialog = false
                        }
                    )
                }
            }
        }
    }

    private suspend fun writeUriText(uri: Uri, content: String) {
        withContext(Dispatchers.IO) {
            contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(content.toByteArray(Charsets.UTF_8))
            }
        }
    }

    private suspend fun readUriText(uri: Uri): String? {
        return withContext(Dispatchers.IO) {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        }
    }

    private suspend fun shareExportFile(
        fileName: String,
        mimeType: String,
        content: String
    ) {
        val file = withContext(Dispatchers.IO) {
            val exportDir = File(cacheDir, "exports").apply { mkdirs() }
            File(exportDir, fileName).apply {
                writeText(content, Charsets.UTF_8)
            }
        }
        val uri = FileProvider.getUriForFile(
            this,
            "$packageName.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "Share $fileName"))
    }
}

@Composable
private fun NotificationAccessDialog(
    onEnable: () -> Unit,
    onNotNow: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onNotNow,
        title = {
            Text("Notification access")
        },
        text = {
            Text(
                "Android will let PoMo read notification titles, text, source apps, and times. PoMo uses this to recognize financial alerts and stores matched transactions or unmatched financial alerts on this device. Other apps are ignored unless you enable Monitor all apps. Gemini is off by default; if you enable it, sanitized alert text and its source app are sent to Google for classification."
            )
        },
        confirmButton = {
            Button(onClick = onEnable) {
                Text("Continue to settings")
            }
        },
        dismissButton = {
            TextButton(onClick = onNotNow) {
                Text("Not now")
            }
        }
    )
}

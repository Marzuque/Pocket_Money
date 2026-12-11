package com.example.pocketmoney.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.pocketmoney.R
import com.example.pocketmoney.ai.GeminiConfigStore
import com.example.pocketmoney.ai.GeminiSettings
import com.example.pocketmoney.data.local.UnrecognizedNotificationEntity
import com.example.pocketmoney.parser.ParserUtils
import com.example.pocketmoney.ui.theme.LocalFinanceColors
import java.util.Locale

@Composable
fun ReviewScreen(
    notifications: List<UnrecognizedNotificationEntity>,
    isRetryingAi: Boolean,
    reviewActionStatus: String?,
    onBack: () -> Unit,
    onDelete: (UnrecognizedNotificationEntity) -> Unit,
    onClearAll: () -> Unit,
    onRetryWithAi: () -> Unit,
    onConvert: (
        UnrecognizedNotificationEntity,
        Long,
        String?,
        String
    ) -> Unit
) {
    val financeColors = LocalFinanceColors.current
    var notificationToConvert by remember {
        mutableStateOf<UnrecognizedNotificationEntity?>(null)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 44.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Needs Review",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (notifications.size == 1) {
                                "1 alert needs your attention"
                            } else {
                                "${notifications.size} alerts need your attention"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, financeColors.cardBorder)
                    ) {
                        Text(
                            text = "‹ Back",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (notifications.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Review queue",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Let Gemini try parsing these automatically, or add manually.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = onClearAll) {
                                    Text("Clear all")
                                }
                            }

                            Button(
                                onClick = onRetryWithAi,
                                enabled = !isRetryingAi,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    if (isRetryingAi) {
                                        "Parsing with Gemini..."
                                    } else {
                                        "Auto-parse with Gemini AI"
                                    }
                                )
                            }

                            reviewActionStatus?.let { status ->
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            } else if (reviewActionStatus != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, financeColors.cardBorder)
                    ) {
                        Text(
                            text = reviewActionStatus,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyReviewCard()
                }
            } else {
                items(
                    items = notifications,
                    key = { it.id }
                ) { notification ->
                    ReviewNotificationCard(
                        notification = notification,
                        onConvert = { notificationToConvert = notification },
                        onDelete = { onDelete(notification) }
                    )
                }
            }
        }
    }

    notificationToConvert?.let { notification ->
        ConvertNotificationDialog(
            notification = notification,
            onDismiss = { notificationToConvert = null },
            onConfirm = { amountInCents, merchant, type ->
                onConvert(notification, amountInCents, merchant, type)
                notificationToConvert = null
            }
        )
    }
}

@Composable
private fun ReviewNotificationCard(
    notification: UnrecognizedNotificationEntity,
    onDelete: () -> Unit,
    onConvert: () -> Unit
) {
    val financeColors = LocalFinanceColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(financeColors.warningContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = financeColors.warning
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = notification.title ?: "Unrecognized alert",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${sourceDisplayName(notification.sourcePackage)} • ${formatFullDateTime(notification.timestamp)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = notification.sanitizedText ?: "No notification text available.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text("Dismiss")
                }

                Button(
                    onClick = onConvert,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Convert")
                }
            }
        }
    }
}

@Composable
private fun EmptyReviewCard() {
    val financeColors = LocalFinanceColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(financeColors.incomeContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = financeColors.income
                )
            }

            Text(
                text = "You're all caught up",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "There are no unrecognized financial alerts waiting for review.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConvertNotificationDialog(
    notification: UnrecognizedNotificationEntity,
    onDismiss: () -> Unit,
    onConfirm: (
        amountInCents: Long,
        merchant: String?,
        type: String
    ) -> Unit
) {
    val suggestedAmountText = remember(notification.id) {
        val combined = listOfNotNull(notification.title, notification.sanitizedText)
            .joinToString(" ")
        val cents = ParserUtils.extractAmountInCents(combined)
        if (cents != null) {
            String.format(Locale.US, "%.2f", cents / 100.0)
        } else {
            ""
        }
    }

    var amountText by rememberSaveable(notification.id) {
        mutableStateOf(suggestedAmountText)
    }

    var merchantText by rememberSaveable(notification.id) {
        mutableStateOf("")
    }

    var selectedType by rememberSaveable(notification.id) {
        mutableStateOf("EXPENSE")
    }

    var errorMessage by rememberSaveable(notification.id) {
        mutableStateOf<String?>(null)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Convert to transaction") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = notification.sanitizedText
                            ?: notification.title
                            ?: "Unrecognized notification",
                        modifier = Modifier.padding(10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { newValue ->
                        amountText = newValue.filter { it.isDigit() || it == '.' }
                        errorMessage = null
                    },
                    label = { Text("Amount ($)") },
                    placeholder = { Text("24.50") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it },
                    label = { Text("Merchant or person") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Transaction type",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectablePillButton(
                        label = "Expense",
                        selected = selectedType == "EXPENSE",
                        onClick = { selectedType = "EXPENSE" },
                        modifier = Modifier.weight(1f)
                    )
                    SelectablePillButton(
                        label = "Income",
                        selected = selectedType == "INCOME",
                        onClick = { selectedType = "INCOME" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectablePillButton(
                        label = "Refund",
                        selected = selectedType == "REFUND",
                        onClick = { selectedType = "REFUND" },
                        modifier = Modifier.weight(1f)
                    )
                    SelectablePillButton(
                        label = "Payment",
                        selected = selectedType == "PAYMENT",
                        onClick = { selectedType = "PAYMENT" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectablePillButton(
                        label = "Transfer",
                        selected = selectedType == "TRANSFER",
                        onClick = { selectedType = "TRANSFER" },
                        modifier = Modifier.weight(1f)
                    )
                    SelectablePillButton(
                        label = "Fee",
                        selected = selectedType == "FEE",
                        onClick = { selectedType = "FEE" },
                        modifier = Modifier.weight(1f)
                    )
                }

                errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountInCents = dollarsToCents(amountText)
                    if (amountInCents == null || amountInCents <= 0L) {
                        errorMessage = "Enter a valid amount, such as 24.50."
                        return@Button
                    }
                    onConfirm(
                        amountInCents,
                        merchantText.trim().ifBlank { null },
                        selectedType
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AiSettingsDialog(
    initialSettings: GeminiSettings,
    testStatus: String?,
    isTesting: Boolean,
    notificationAccessEnabled: Boolean,
    onOpenNotificationAccess: () -> Unit,
    onTestParsing: (apiKey: String, model: String, sampleText: String) -> Unit,
    onSave: (
        apiKey: String,
        model: String,
        geminiEnabled: Boolean,
        monitorAllApps: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    var apiKey by remember { mutableStateOf(initialSettings.apiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var selectedModel by rememberSaveable { mutableStateOf(initialSettings.model) }
    var geminiEnabled by rememberSaveable { mutableStateOf(initialSettings.geminiEnabled) }
    var monitorAllApps by rememberSaveable { mutableStateOf(initialSettings.monitorAllApps) }
    var showGeminiConsent by rememberSaveable { mutableStateOf(false) }
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val privacyPolicy = remember(context) {
        context.resources.openRawResource(R.raw.privacy_policy)
            .bufferedReader()
            .use { it.readText() }
    }
    var sampleNotificationText by rememberSaveable {
        mutableStateOf("Zelle: You sent $45.00 to Alex Rivera from checking.")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gemini AI Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Gemini is optional and off by default. When enabled, PoMo sends the source app and sanitized notification title/body to Google when local rules cannot parse an alert or when you request AI parsing. Number-like sequences and potential verification codes are redacted on-device, but names or other identifying details may remain. Test parser sends the sample text you provide to Google. Use your own API key; Google handles API requests under its terms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(onClick = { showPrivacyPolicy = true }) {
                    Text("Privacy policy")
                }

                initialSettings.keyStorageError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Google AI Studio API Key") },
                    placeholder = { Text("AIza...") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        TextButton(onClick = { showApiKey = !showApiKey }) {
                            Text(if (showApiKey) "Hide" else "Show")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Model",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectablePillButton(
                        label = "3.5 Flash-Lite",
                        selected = selectedModel == GeminiConfigStore.MODEL_FLASH_LITE,
                        onClick = { selectedModel = GeminiConfigStore.MODEL_FLASH_LITE },
                        modifier = Modifier.weight(1f)
                    )
                    SelectablePillButton(
                        label = "4 Hydrogen",
                        selected = selectedModel == GeminiConfigStore.MODEL_HYDROGEN,
                        onClick = { selectedModel = GeminiConfigStore.MODEL_HYDROGEN },
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = financeColors.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Gemini fallback",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Only runs when local rules miss",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = geminiEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                showGeminiConsent = true
                            } else {
                                geminiEnabled = false
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Monitor all apps",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Off by default; opt in to check other apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = monitorAllApps,
                        onCheckedChange = { monitorAllApps = it }
                    )
                }

                if (!notificationAccessEnabled) {
                    OutlinedButton(
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Grant Notification Access")
                    }
                }

                HorizontalDivider(color = financeColors.cardBorder)

                Text(
                    text = "Test parser",
                    style = MaterialTheme.typography.titleSmall
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {
                            sampleNotificationText =
                                "Zelle: You sent $45.00 to Alex Rivera from checking."
                        },
                        label = { Text("Zelle Sent") }
                    )
                    AssistChip(
                        onClick = {
                            sampleNotificationText =
                                "Venmo: Clara Lee paid you $32.50 for dinner."
                        },
                        label = { Text("Venmo In") }
                    )
                    AssistChip(
                        onClick = {
                            sampleNotificationText =
                                "Bank of America: Debit card purchase $18.42 at TRADER JOES."
                        },
                        label = { Text("BoA Debit") }
                    )
                }

                OutlinedTextField(
                    value = sampleNotificationText,
                    onValueChange = { sampleNotificationText = it },
                    label = { Text("Sample notification") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        onTestParsing(apiKey, selectedModel, sampleNotificationText)
                    },
                    enabled = !isTesting && apiKey.isNotBlank() && sampleNotificationText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isTesting) "Testing..." else "Test with Gemini")
                }

                testStatus?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(apiKey, selectedModel, geminiEnabled, monitorAllApps)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showGeminiConsent) {
        AlertDialog(
            onDismissRequest = { showGeminiConsent = false },
            title = { Text("Enable Gemini parsing?") },
            text = {
                Text(
                    "When enabled, PoMo sends the source app and sanitized notification title/body to Google for classification. Redaction may not remove names or all identifying details. This uses your Google AI Studio API key. You can turn Gemini off at any time."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        geminiEnabled = true
                        showGeminiConsent = false
                    }
                ) {
                    Text("Enable Gemini")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGeminiConsent = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPrivacyPolicy) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicy = false },
            title = { Text("PoMo Privacy Policy") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                    text = privacyPolicy,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyPolicy = false }) {
                    Text("Close")
                }
            }
        )
    }
}

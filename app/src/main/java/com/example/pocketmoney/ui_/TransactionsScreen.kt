package com.example.pocketmoney.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.pocketmoney.data.local.TransactionEntity
import com.example.pocketmoney.parser.TransactionType
import com.example.pocketmoney.ui.theme.LocalFinanceColors
import java.math.BigDecimal
import java.time.format.DateTimeFormatter

private enum class TransactionFilter(val label: String) {
    ALL("All"),
    MONEY_IN("Money In"),
    MONEY_OUT("Money Out"),
    OTHER("Transfers & Other")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    monthlySummary: MonthlySummary,
    unrecognizedCount: Int,
    geminiConfigured: Boolean,
    exportStatus: String?,
    onClearExportStatus: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onAddManualTransaction: (amountInCents: Long, merchant: String?, type: String) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onUpdateTransaction: (TransactionEntity) -> Unit,
    onSaveMonthCsv: () -> Unit,
    onShareMonthCsv: () -> Unit,
    onSaveAllCsv: () -> Unit,
    onSaveBackupJson: () -> Unit,
    onShareBackupJson: () -> Unit,
    onRestoreBackupJson: () -> Unit
) {
    var selectedFilter by rememberSaveable { mutableStateOf(TransactionFilter.ALL) }
    var selectedTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var transactionToEdit by remember { mutableStateOf<TransactionEntity?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var showExportSheet by rememberSaveable { mutableStateOf(false) }

    val monthName = monthlySummary.month.format(
        DateTimeFormatter.ofPattern("MMMM yyyy")
    )

    val filteredTransactions = remember(monthlySummary.transactions, selectedFilter) {
        when (selectedFilter) {
            TransactionFilter.ALL -> monthlySummary.transactions
            TransactionFilter.MONEY_IN -> monthlySummary.transactions.filter {
                it.type == "INCOME" || it.type == "REFUND"
            }
            TransactionFilter.MONEY_OUT -> monthlySummary.transactions.filter {
                it.type in setOf("EXPENSE", "FEE", "ATM_WITHDRAWAL")
            }
            TransactionFilter.OTHER -> monthlySummary.transactions.filter {
                it.type !in setOf("INCOME", "REFUND", "EXPENSE", "FEE", "ATM_WITHDRAWAL")
            }
        }
    }

    val groupedByDay = remember(filteredTransactions) {
        filteredTransactions.groupBy { toLocalDate(it.timestamp) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(
                    text = "+",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 44.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TopHeaderRow(
                    geminiConfigured = geminiConfigured,
                    unrecognizedCount = unrecognizedCount,
                    onOpenAiSettings = onOpenAiSettings,
                    onOpenReview = onOpenReview
                )
            }

            item {
                HeroCashflowCard(
                    monthName = monthName,
                    incomePlusRefunds = monthlySummary.totalIncome + monthlySummary.totalRefunds,
                    expenses = monthlySummary.totalExpenses,
                    balance = monthlySummary.balance,
                    transactionCount = monthlySummary.transactions.size,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth
                )
            }

            if (unrecognizedCount > 0) {
                item {
                    ReviewAlertBanner(
                        unrecognizedCount = unrecognizedCount,
                        onClick = onOpenReview
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Activity",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Surface(
                        onClick = {
                            onClearExportStatus()
                            showExportSheet = true
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, LocalFinanceColors.current.cardBorder)
                    ) {
                        Text(
                            text = "Export & Backup",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            item {
                FilterChipsRow(
                    selectedFilter = selectedFilter,
                    onSelectFilter = { selectedFilter = it }
                )
            }

            if (filteredTransactions.isEmpty()) {
                item {
                    EmptyMonthCard(
                        monthName = monthName,
                        filtered = selectedFilter != TransactionFilter.ALL
                    )
                }
            } else {
                groupedByDay.forEach { (date, dayTransactions) ->
                    item(key = "header-$date") {
                        DayGroupHeader(
                            title = formatDayHeader(date),
                            transactions = dayTransactions
                        )
                    }

                    items(
                        items = dayTransactions,
                        key = { it.id }
                    ) { transaction ->
                        TransactionRowCard(
                            transaction = transaction,
                            onClick = { selectedTransaction = transaction }
                        )
                    }
                }
            }
        }
    }

    selectedTransaction?.let { tx ->
        ModalBottomSheet(
            onDismissRequest = { selectedTransaction = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            TransactionDetailsSheetContent(
                transaction = tx,
                onEdit = {
                    transactionToEdit = tx
                    selectedTransaction = null
                },
                onDelete = {
                    onDeleteTransaction(tx)
                    selectedTransaction = null
                },
                onClose = { selectedTransaction = null }
            )
        }
    }

    transactionToEdit?.let { tx ->
        TransactionEditorDialog(
            transaction = tx,
            onDismiss = { transactionToEdit = null },
            onConfirm = { amountInCents, merchant, type ->
                onUpdateTransaction(
                    tx.copy(
                        amountInCents = amountInCents,
                        merchant = merchant,
                        type = type
                    )
                )
                transactionToEdit = null
            }
        )
    }

    if (showAddDialog) {
        TransactionEditorDialog(
            transaction = null,
            onDismiss = { showAddDialog = false },
            onConfirm = { amountInCents, merchant, type ->
                onAddManualTransaction(amountInCents, merchant, type)
                showAddDialog = false
            }
        )
    }

    if (showExportSheet) {
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            ExportBackupSheetContent(
                monthName = monthName,
                exportStatus = exportStatus,
                onSaveMonthCsv = onSaveMonthCsv,
                onShareMonthCsv = onShareMonthCsv,
                onSaveAllCsv = onSaveAllCsv,
                onSaveBackupJson = onSaveBackupJson,
                onShareBackupJson = onShareBackupJson,
                onRestoreBackupJson = onRestoreBackupJson,
                onClose = { showExportSheet = false }
            )
        }
    }
}

@Composable
private fun TopHeaderRow(
    geminiConfigured: Boolean,
    unrecognizedCount: Int,
    onOpenAiSettings: () -> Unit,
    onOpenReview: () -> Unit
) {
    val financeColors = LocalFinanceColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "PoMo",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Smart cashflow tracker",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onOpenAiSettings,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, financeColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (geminiConfigured) financeColors.income else financeColors.warning
                            )
                    )
                    Text(
                        text = if (geminiConfigured) "AI Active" else "Set up AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                onClick = onOpenReview,
                shape = RoundedCornerShape(50),
                color = if (unrecognizedCount > 0) {
                    financeColors.warningContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    if (unrecognizedCount > 0) financeColors.warning.copy(alpha = 0.4f) else financeColors.cardBorder
                )
            ) {
                Text(
                    text = if (unrecognizedCount > 0) "Review ($unrecognizedCount)" else "Review",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unrecognizedCount > 0) {
                        financeColors.warning
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

@Composable
private fun HeroCashflowCard(
    monthName: String,
    incomePlusRefunds: Long,
    expenses: Long,
    balance: Long,
    transactionCount: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val totalFlow = (incomePlusRefunds + expenses).coerceAtLeast(1L)
    val incomeFraction = (incomePlusRefunds.toFloat() / totalFlow.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        financeColors.heroStart,
                        financeColors.heroEnd
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onPreviousMonth,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "‹",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }

                AnimatedContent(targetState = monthName, label = "month_name") { label ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "$transactionCount ${if (transactionCount == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                Surface(
                    onClick = onNextMonth,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "›",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Net monthly cashflow",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f)
                )

                val balanceColor = when {
                    balance > 0L -> Color(0xFF6EE7B7)
                    balance < 0L -> Color(0xFFFDA4AF)
                    else -> Color.White
                }

                Text(
                    text = formatSignedMoney(balance),
                    style = MaterialTheme.typography.displaySmall,
                    color = balanceColor
                )
            }

            // Cashflow ratio bar
            if (incomePlusRefunds > 0L || expenses > 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFB7185).copy(alpha = 0.85f))
                ) {
                    if (incomeFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(incomeFraction)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF34D399))
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroStatPill(
                    title = "Money In",
                    amount = "+${formatMoney(incomePlusRefunds)}",
                    accent = Color(0xFF6EE7B7),
                    modifier = Modifier.weight(1f)
                )
                HeroStatPill(
                    title = "Money Out",
                    amount = "−${formatMoney(expenses)}",
                    accent = Color(0xFFFDA4AF),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    title: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )
    }
}

@Composable
private fun ReviewAlertBanner(
    unrecognizedCount: Int,
    onClick: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = financeColors.warningContainer,
        border = BorderStroke(1.dp, financeColors.warning.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$unrecognizedCount alert${if (unrecognizedCount == 1) "" else "s"} waiting in Review",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap to auto-parse with Gemini or add manually",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Open ›",
                style = MaterialTheme.typography.labelMedium,
                color = financeColors.warning
            )
        }
    }
}

@Composable
private fun FilterChipsRow(
    selectedFilter: TransactionFilter,
    onSelectFilter: (TransactionFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TransactionFilter.entries.forEach { filter ->
            val selected = filter == selectedFilter
            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    }
}

@Composable
private fun DayGroupHeader(
    title: String,
    transactions: List<TransactionEntity>
) {
    val dayNet = remember(transactions) {
        transactions.sumOf { tx ->
            when (tx.type) {
                "INCOME", "REFUND" -> tx.amountInCents
                "EXPENSE", "FEE", "ATM_WITHDRAWAL" -> -tx.amountInCents
                else -> 0L
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (dayNet != 0L) {
            Text(
                text = formatSignedMoney(dayNet),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TransactionRowCard(
    transaction: TransactionEntity,
    onClick: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val isPositive = transaction.type == "INCOME" || transaction.type == "REFUND"
    val isNegative = transaction.type in setOf("EXPENSE", "FEE", "ATM_WITHDRAWAL")

    val badgeContainerColor = when {
        isPositive -> financeColors.incomeContainer
        isNegative -> financeColors.expenseContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }

    val badgeContentColor = when {
        isPositive -> financeColors.income
        isNegative -> financeColors.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val amountColor = when {
        isPositive -> financeColors.income
        isNegative -> financeColors.expense
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val displayTitle = transaction.merchant ?: transactionDisplayName(transaction.type)
    val avatarLabel = displayTitle.firstOrNull()?.uppercaseChar()?.toString() ?: "$"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, financeColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = avatarLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeContentColor
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${sourceDisplayName(transaction.sourcePackage)} • ${transactionDisplayName(transaction.type)} • ${formatTimeOnly(transaction.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "${transactionSign(transaction.type)}${formatMoney(transaction.amountInCents)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

@Composable
private fun EmptyMonthCard(
    monthName: String,
    filtered: Boolean
) {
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (filtered) "No matching entries" else "No transactions yet",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (filtered) {
                    "Try switching the filter above to see all entries for $monthName."
                } else {
                    "Incoming bank, Zelle, and SMS alerts for $monthName will appear here automatically."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TransactionDetailsSheetContent(
    transaction: TransactionEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    val financeColors = LocalFinanceColors.current
    val isPositive = transaction.type == "INCOME" || transaction.type == "REFUND"
    val isNegative = transaction.type in setOf("EXPENSE", "FEE", "ATM_WITHDRAWAL")
    val amountColor = when {
        isPositive -> financeColors.income
        isNegative -> financeColors.expense
        else -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = transaction.merchant ?: transactionDisplayName(transaction.type),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = "${transactionSign(transaction.type)}${formatMoney(transaction.amountInCents)}",
            style = MaterialTheme.typography.displaySmall,
            color = amountColor
        )

        HorizontalDivider(color = financeColors.cardBorder)

        DetailRow("Type", transactionDisplayName(transaction.type))
        DetailRow("Source", sourceDisplayName(transaction.sourcePackage))
        DetailRow("Date", formatFullDateTime(transaction.timestamp))
        DetailRow("Currency", transaction.currency)

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.weight(1f)
            ) {
                Text("Edit")
            }
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = financeColors.expense
                )
            ) {
                Text("Delete")
            }
            Button(
                onClick = onClose,
                modifier = Modifier.weight(1f)
            ) {
                Text("Done")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TransactionEditorDialog(
    transaction: TransactionEntity?,
    onDismiss: () -> Unit,
    onConfirm: (amountInCents: Long, merchant: String?, type: String) -> Unit
) {
    var amountText by rememberSaveable(transaction?.id) {
        mutableStateOf(
            transaction?.amountInCents?.let { BigDecimal.valueOf(it, 2).toPlainString() } ?: ""
        )
    }
    var merchantText by rememberSaveable(transaction?.id) {
        mutableStateOf(transaction?.merchant.orEmpty())
    }
    var selectedType by rememberSaveable(transaction?.id) {
        mutableStateOf(transaction?.type ?: "EXPENSE")
    }
    var errorMessage by rememberSaveable(transaction?.id) {
        mutableStateOf<String?>(null)
    }
    var typeMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (transaction == null) "Add transaction" else "Edit transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() || it == '.' }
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
                    placeholder = { Text("e.g. Coffee Shop, Alex") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Type",
                    style = MaterialTheme.typography.titleSmall
                )

                if (transaction == null) {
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
                            label = "Transfer",
                            selected = selectedType == "TRANSFER",
                            onClick = { selectedType = "TRANSFER" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Box {
                        OutlinedButton(onClick = { typeMenuExpanded = true }) {
                            Text(transactionDisplayName(selectedType))
                        }
                        DropdownMenu(
                            expanded = typeMenuExpanded,
                            onDismissRequest = { typeMenuExpanded = false }
                        ) {
                            TransactionType.entries.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(transactionDisplayName(type.name)) },
                                    onClick = {
                                        selectedType = type.name
                                        typeMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cents = dollarsToCents(amountText)
                    if (cents == null || cents <= 0L) {
                        errorMessage = "Enter a valid dollar amount."
                        return@Button
                    }
                    onConfirm(cents, merchantText.trim().ifBlank { null }, selectedType)
                }
            ) {
                Text(if (transaction == null) "Save" else "Save changes")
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
private fun ExportBackupSheetContent(
    monthName: String,
    exportStatus: String?,
    onSaveMonthCsv: () -> Unit,
    onShareMonthCsv: () -> Unit,
    onSaveAllCsv: () -> Unit,
    onSaveBackupJson: () -> Unit,
    onShareBackupJson: () -> Unit,
    onRestoreBackupJson: () -> Unit,
    onClose: () -> Unit
) {
    val financeColors = LocalFinanceColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Export & Local Backup",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = "Export transactions as CSV for spreadsheets, or create a full JSON backup you can restore anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        exportStatus?.let { status ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = status,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        HorizontalDivider(color = financeColors.cardBorder)

        Text(
            text = "$monthName (CSV)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSaveMonthCsv,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save CSV")
            }
            OutlinedButton(
                onClick = onShareMonthCsv,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Share CSV")
            }
        }

        OutlinedButton(
            onClick = onSaveAllCsv,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Save All History (CSV)")
        }

        HorizontalDivider(color = financeColors.cardBorder)

        Text(
            text = "Full Backup & Restore (JSON)",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSaveBackupJson,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Backup")
            }
            OutlinedButton(
                onClick = onShareBackupJson,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Share Backup")
            }
        }

        OutlinedButton(
            onClick = onRestoreBackupJson,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Restore from JSON Backup")
        }

        TextButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.End)
        ) {
            Text("Close")
        }
    }
}

@Composable
internal fun SelectablePillButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

package com.example.pocketmoney.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.pocketmoney.MainActivity
import com.example.pocketmoney.data.local.AppDatabase
import com.example.pocketmoney.ui.calculateMonthlySummary
import com.example.pocketmoney.ui.formatMoney
import com.example.pocketmoney.ui.formatSignedMoney
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class PocketMoneyWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val currentMonth = YearMonth.now()
        val (summary, reviewCount) = withContext(Dispatchers.IO) {
            val db = AppDatabase.getInstance(context.applicationContext)
            val allTransactions = db.transactionDao().getAllOnce()
            val pendingReview = db.unrecognizedNotificationDao().getCountOnce()
            calculateMonthlySummary(allTransactions, currentMonth) to pendingReview
        }

        provideContent {
            PocketMoneyWidgetContent(
                monthLabel = currentMonth.format(DateTimeFormatter.ofPattern("MMM yyyy")),
                balanceCents = summary.balance,
                incomePlusRefundsCents = summary.totalIncome + summary.totalRefunds,
                expensesCents = summary.totalExpenses,
                reviewCount = reviewCount
            )
        }
    }
}

@Composable
private fun PocketMoneyWidgetContent(
    monthLabel: String,
    balanceCents: Long,
    incomePlusRefundsCents: Long,
    expensesCents: Long,
    reviewCount: Int
) {
    val bgColor = Color(0xFF131924)
    val pillBg = Color(0xFF1E2738)
    val mutedText = Color(0xFF94A3B8)
    val primaryText = Color(0xFFF1F5F9)
    val incomeColor = Color(0xFF6EE7B7)
    val expenseColor = Color(0xFFFDA4AF)
    val warningColor = Color(0xFFFBBF24)

    val balanceColor = when {
        balanceCents > 0L -> incomeColor
        balanceCents < 0L -> expenseColor
        else -> primaryText
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .cornerRadius(20.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(16.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "PocketMoney • $monthLabel",
                style = TextStyle(
                    color = ColorProvider(mutedText),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            if (reviewCount > 0) {
                Text(
                    text = "$reviewCount review",
                    style = TextStyle(
                        color = ColorProvider(warningColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
            }
            Text(
                text = "↻",
                modifier = GlanceModifier
                    .clickable(actionRunCallback<RefreshWidgetAction>())
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                style = TextStyle(
                    color = ColorProvider(mutedText),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Text(
            text = formatSignedMoney(balanceCents),
            style = TextStyle(
                color = ColorProvider(balanceColor),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(pillBg)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "In",
                    style = TextStyle(
                        color = ColorProvider(mutedText),
                        fontSize = 11.sp
                    )
                )
                Text(
                    text = "+${formatMoney(incomePlusRefundsCents)}",
                    style = TextStyle(
                        color = ColorProvider(incomeColor),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .background(pillBg)
                    .cornerRadius(12.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Out",
                    style = TextStyle(
                        color = ColorProvider(mutedText),
                        fontSize = 11.sp
                    )
                )
                Text(
                    text = "−${formatMoney(expensesCents)}",
                    style = TextStyle(
                        color = ColorProvider(expenseColor),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        PocketMoneyWidgetUpdater.refreshAll(context)
    }
}

class PocketMoneyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PocketMoneyWidget()
}

object PocketMoneyWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        runCatching {
            PocketMoneyWidget().updateAll(context.applicationContext)
        }
    }
}

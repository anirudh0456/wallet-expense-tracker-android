package com.wallet.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wallet.expensetracker.core.Dates
import com.wallet.expensetracker.core.Money
import com.wallet.expensetracker.data.TxnType
import com.wallet.expensetracker.ui.EmptyState
import com.wallet.expensetracker.ui.LocalWalletColors
import com.wallet.expensetracker.ui.MonthSwitcher
import com.wallet.expensetracker.ui.WalletCard
import com.wallet.expensetracker.ui.WalletViewModel

@Composable
fun InsightsScreen(viewModel: WalletViewModel, onOpenBudget: () -> Unit) {
    val extras = LocalWalletColors.current
    val month by viewModel.month.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val transactions by viewModel.monthTransactions.collectAsStateWithLifecycle()
    val trend by viewModel.sixMonthTrend.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    val hasData = transactions.isNotEmpty()
    val maxTrend = trend.maxOfOrNull { it.expensePaise } ?: 0L
    val expenseTotal = summary.expensePaise.coerceAtLeast(1L)
    val topCategories = transactions
        .filter { it.type == TxnType.EXPENSE }
        .groupBy { it.categoryId }
        .mapValues { entry -> entry.value.sumOf { it.amountPaise } }
        .toList()
        .sortedByDescending { it.second }
        .take(4)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Insights", style = MaterialTheme.typography.headlineLarge)
            MonthSwitcher(
                label = Dates.monthLabel(month),
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )
        }

        WalletCard(padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Spent this month", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Money.format(summary.expensePaise), style = MaterialTheme.typography.headlineMedium)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    trend.forEach { bar ->
                        val ratio = if (maxTrend > 0) (bar.expensePaise.toFloat() / maxTrend) else 0f
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height((96 * ratio.coerceAtLeast(if (bar.expensePaise > 0) 0.06f else 0f)).dp)
                                    .background(
                                        if (bar.month == month) MaterialTheme.colorScheme.primary else extras.mintStrong,
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    trend.forEach { bar ->
                        Text(
                            bar.month.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bar.month == month) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        WalletCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Income vs expenses", style = MaterialTheme.typography.titleMedium)
                MetricBar("Income", summary.incomePaise, summary.incomePaise.coerceAtLeast(1L), extras.income)
                MetricBar("Expenses", summary.expensePaise, summary.incomePaise.coerceAtLeast(1L), extras.expense)
                Text(
                    if (summary.incomePaise > 0)
                        "You kept ${((summary.netPaise.coerceAtLeast(0) * 100) / summary.incomePaise)}% of what came in."
                    else "No income recorded for ${Dates.monthLabel(month)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        WalletCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Where it went", style = MaterialTheme.typography.titleMedium)
                if (!hasData || topCategories.isEmpty()) {
                    Text(
                        "Add a few expenses and the breakdown appears here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    topCategories.forEach { (categoryId, amount) ->
                        val category = categories.firstOrNull { it.id == categoryId }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(category?.name ?: "Uncategorised", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(Money.format(amount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(999.dp))
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(amount.toFloat() / expenseTotal)
                                        .height(5.dp)
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(999.dp))
                                )
                            }
                        }
                    }
                    Text(
                        "Based on ${transactions.size} transactions in ${Dates.monthLabel(month)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!hasData) {
            EmptyState(
                title = "No insights yet",
                body = "Insights appear once there are transactions in this month. Nothing is estimated."
            )
        }

        Spacer(Modifier.height(72.dp))
    }
}

@Composable
private fun MetricBar(label: String, value: Long, max: Long, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Money.format(value), style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(999.dp))
        ) {
            Box(
                Modifier
                    .fillMaxWidth((value.toFloat() / max).coerceIn(0f, 1f))
                    .height(8.dp)
                    .background(color, RoundedCornerShape(999.dp))
            )
        }
    }
}

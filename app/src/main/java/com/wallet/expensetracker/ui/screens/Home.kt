package com.wallet.expensetracker.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wallet.expensetracker.core.Dates
import com.wallet.expensetracker.core.Money
import com.wallet.expensetracker.data.TxnType
import com.wallet.expensetracker.ui.LocalWalletColors
import com.wallet.expensetracker.ui.MonthSwitcher
import com.wallet.expensetracker.ui.SectionHeader
import com.wallet.expensetracker.ui.TransactionRow
import com.wallet.expensetracker.ui.WalletCard
import com.wallet.expensetracker.ui.WalletPill
import com.wallet.expensetracker.ui.WalletViewModel

@Composable
fun HomeScreen(
    viewModel: WalletViewModel,
    onAdd: () -> Unit,
    onSeeAll: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenTransaction: (String) -> Unit
) {
    val extras = LocalWalletColors.current
    val month by viewModel.month.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val transactions by viewModel.monthTransactions.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    val budgetTotal = budgets.sumOf { it.limitPaise }
    val fraction = if (budgetTotal > 0) (summary.expensePaise.toFloat() / budgetTotal).coerceIn(0f, 1f) else 0f
    val overBudget = budgetTotal > 0 && summary.expensePaise > budgetTotal

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("WALLET", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Your month", style = MaterialTheme.typography.headlineMedium)
            }
            Surface(
                shape = CircleShape,
                color = extras.mint,
                modifier = Modifier
                    .size(42.dp)
                    .clickable { onOpenProfile() }
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("W", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        WalletCard(padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MonthSwitcher(
                        label = Dates.monthLabel(month),
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth
                    )
                    WalletPill("CALCULATED", selected = true)
                }
                Text("Net balance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    Money.format(summary.netPaise),
                    style = MaterialTheme.typography.displaySmall,
                    color = if (summary.netPaise < 0) extras.expense else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    "From ${transactions.size} manual ${if (transactions.size == 1) "entry" else "entries"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("INCOME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Money.format(summary.incomePaise), style = MaterialTheme.typography.titleMedium, color = extras.income)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("EXPENSES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Money.format(summary.expensePaise), style = MaterialTheme.typography.titleMedium, color = extras.expense)
                    }
                }
            }
        }

        WalletCard(onClick = onOpenBudget) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Monthly budget", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (budgetTotal > 0) "${(fraction * 100).toInt()}% used" else "Not set",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overBudget) extras.expense else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (budgetTotal > 0) {
                    ProgressBar(fraction = fraction, over = overBudget)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "${Money.format(summary.expensePaise)} spent",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            if (overBudget) "${Money.format(summary.expensePaise - budgetTotal)} over"
                            else "${Money.format(budgetTotal - summary.expensePaise)} left",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overBudget) extras.expense else extras.income,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Text(
                        "Set a monthly limit to see how the month is tracking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionHeader("Recent activity", action = "See all", onAction = onSeeAll)
        }

        if (transactions.isEmpty()) {
            WalletCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("No transactions yet", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Record an expense or income and totals appear here instantly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onAdd, shape = RoundedCornerShape(14.dp)) { Text("Add first transaction") }
                }
            }
        } else {
            Column {
                transactions.take(4).forEach { transaction ->
                    TransactionRow(
                        transaction = transaction,
                        category = categories.firstOrNull { it.id == transaction.categoryId },
                        onClick = { onOpenTransaction(transaction.id) }
                    )
                }
            }
            if (transactions.any { it.type == TxnType.INCOME }) {
                Text(
                    "Income and expenses are the entries you recorded here - not a bank balance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(72.dp))
    }
}

@Composable
fun ProgressBar(fraction: Float, over: Boolean) {
    val extras = LocalWalletColors.current
    val color = if (over) extras.expense else MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(999.dp))
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .background(color, RoundedCornerShape(999.dp))
        )
    }
}

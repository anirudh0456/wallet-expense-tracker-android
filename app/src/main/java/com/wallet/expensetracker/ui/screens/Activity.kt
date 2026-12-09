package com.wallet.expensetracker.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wallet.expensetracker.core.Dates
import com.wallet.expensetracker.core.Money
import com.wallet.expensetracker.data.PayMethod
import com.wallet.expensetracker.data.TransactionEntity
import com.wallet.expensetracker.data.TxnType
import com.wallet.expensetracker.ui.EmptyState
import com.wallet.expensetracker.ui.MonthSwitcher
import com.wallet.expensetracker.ui.TransactionRow
import com.wallet.expensetracker.ui.WalletPill
import com.wallet.expensetracker.ui.WalletViewModel
import java.time.LocalDate

private enum class TypeFilter(val label: String) {
    ALL("All"), EXPENSE("Expense"), INCOME("Income")
}

private enum class MethodFilter(val label: String) {
    ALL("Any method"), UPI("UPI"), CASH("Cash")
}

@Composable
fun ActivityScreen(
    viewModel: WalletViewModel,
    onOpenTransaction: (String) -> Unit,
    onAdd: () -> Unit,
    onOpenBudget: () -> Unit
) {
    val month by viewModel.month.collectAsStateWithLifecycle()
    val transactions by viewModel.monthTransactions.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(TypeFilter.ALL) }
    var methodFilter by remember { mutableStateOf(MethodFilter.ALL) }

    val filtered = transactions.filter { transaction ->
        val matchesType = when (typeFilter) {
            TypeFilter.ALL -> true
            TypeFilter.EXPENSE -> transaction.type == TxnType.EXPENSE
            TypeFilter.INCOME -> transaction.type == TxnType.INCOME
        }
        val matchesMethod = when (methodFilter) {
            MethodFilter.ALL -> true
            MethodFilter.UPI -> transaction.paymentMethod == PayMethod.UPI
            MethodFilter.CASH -> transaction.paymentMethod == PayMethod.CASH
        }
        val categoryName = categories.firstOrNull { it.id == transaction.categoryId }?.name ?: ""
        val matchesQuery = query.isBlank() ||
            transaction.note.contains(query, ignoreCase = true) ||
            categoryName.contains(query, ignoreCase = true)
        matchesType && matchesMethod && matchesQuery
    }

    val grouped = filtered.groupBy { it.epochDay }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Activity", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "${filtered.size} ${if (filtered.size == 1) "entry" else "entries"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search notes, categories") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }

        item {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonthSwitcher(
                    label = Dates.monthLabel(month),
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth
                )
                Text(
                    "${Money.format(filtered.filter { it.type == TxnType.EXPENSE }.sumOf { it.amountPaise })} spent",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TypeFilter.entries.forEach { filter ->
                    WalletPill(
                        text = filter.label,
                        selected = typeFilter == filter,
                        onClick = { typeFilter = filter }
                    )
                }
                MethodFilter.entries.forEach { filter ->
                    WalletPill(
                        text = filter.label,
                        selected = methodFilter == filter,
                        onClick = { methodFilter = filter }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (filtered.isEmpty()) {
            item {
                EmptyState(
                    title = if (transactions.isEmpty()) "No transactions yet" else "Nothing matches",
                    body = if (transactions.isEmpty())
                        "Your month starts with one entry. Add an expense or income to see it here."
                    else "Try a different search or clear the filters."
                )
                Button(
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("Add transaction") }
            }
        } else {
            grouped.forEach { (epochDay, dayTransactions) ->
                item(key = "header-$epochDay") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            Dates.groupHeader(LocalDate.ofEpochDay(epochDay), LocalDate.now()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            Money.format(dayTransactions.filter { it.type == TxnType.EXPENSE }.sumOf { it.amountPaise }),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(dayTransactions, key = { it.id }) { transaction: TransactionEntity ->
                    TransactionRow(
                        transaction = transaction,
                        category = categories.firstOrNull { it.id == transaction.categoryId },
                        onClick = { onOpenTransaction(transaction.id) }
                    )
                }
            }
        }
    }
}

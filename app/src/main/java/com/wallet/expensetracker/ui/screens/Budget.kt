package com.wallet.expensetracker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wallet.expensetracker.core.Dates
import com.wallet.expensetracker.core.Money
import com.wallet.expensetracker.data.BudgetEntity
import com.wallet.expensetracker.data.TxnType
import com.wallet.expensetracker.ui.LocalWalletColors
import com.wallet.expensetracker.ui.MonthSwitcher
import com.wallet.expensetracker.ui.WalletCard
import com.wallet.expensetracker.ui.WalletViewModel
import com.wallet.expensetracker.ui.iconFor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetScreen(viewModel: WalletViewModel) {
    val extras = LocalWalletColors.current
    val month by viewModel.month.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val transactions by viewModel.monthTransactions.collectAsStateWithLifecycle()

    var showDialog by remember { mutableStateOf(false) }
    var dialogCategoryId by remember { mutableStateOf<String?>(null) }
    var dialogAmount by remember { mutableStateOf("") }

    val expenseCategories = categories.filter { it.type == TxnType.EXPENSE }
    val spentByCategory = transactions
        .filter { it.type == TxnType.EXPENSE }
        .groupBy { it.categoryId }
        .mapValues { entry -> entry.value.sumOf { it.amountPaise } }
    val totalLimit = budgets.sumOf { it.limitPaise }
    val totalSpent = transactions.filter { it.type == TxnType.EXPENSE }.sumOf { it.amountPaise }
    val over = totalLimit > 0 && totalSpent > totalLimit

    fun openDialog(categoryId: String?) {
        dialogCategoryId = categoryId ?: expenseCategories.firstOrNull()?.id
        dialogAmount = budgets.firstOrNull { it.categoryId == dialogCategoryId }
            ?.let { Money.editableText(it.limitPaise) } ?: ""
        showDialog = true
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Budget", style = MaterialTheme.typography.headlineLarge)
            MonthSwitcher(
                label = Dates.monthLabel(month),
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )
        }

        WalletCard(padding = 20.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Left to spend", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        Money.format((totalLimit - totalSpent).coerceAtLeast(0L)),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (over) extras.expense else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        if (totalLimit > 0) "of ${Money.format(totalLimit)}" else "no limit set",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                ProgressBar(
                    fraction = if (totalLimit > 0) (totalSpent.toFloat() / totalLimit).coerceIn(0f, 1f) else 0f,
                    over = over
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${Money.format(totalSpent)} spent", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (over) "${Money.format(totalSpent - totalLimit)} over"
                        else if (totalLimit > 0) "${(totalSpent * 100 / totalLimit)}% used" else "Set budgets below",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (over) extras.expense else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Text("Category budgets", style = MaterialTheme.typography.titleLarge)

        if (budgets.isEmpty()) {
            WalletCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No category budgets yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Give a category a monthly limit. Each month keeps its own limits, so January never leaks into February.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        budgets.sortedBy { it.categoryId }.forEach { budget: BudgetEntity ->
            val category = categories.firstOrNull { it.id == budget.categoryId }
            val spent = spentByCategory[budget.categoryId] ?: 0L
            val fraction = if (budget.limitPaise > 0) (spent.toFloat() / budget.limitPaise).coerceIn(0f, 1f) else 0f
            val isOver = spent > budget.limitPaise
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openDialog(budget.categoryId) }
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                iconFor(category?.icon ?: "tag"),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(category?.name ?: "Category", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            if (isOver) "${Money.format(spent - budget.limitPaise)} over"
                            else "${Money.format(spent)} / ${Money.format(budget.limitPaise)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOver) extras.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isOver) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(999.dp))
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .background(if (isOver) extras.expense else MaterialTheme.colorScheme.primary, RoundedCornerShape(999.dp))
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { openDialog(null) },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Add category budget")
        }

        Spacer(Modifier.height(72.dp))
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Category budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        expenseCategories.forEach { category ->
                            val selected = category.id == dialogCategoryId
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.clickable {
                                    dialogCategoryId = category.id
                                    dialogAmount = budgets.firstOrNull { it.categoryId == category.id }
                                        ?.let { Money.editableText(it.limitPaise) } ?: ""
                                }
                            ) {
                                Text(
                                    category.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = dialogAmount,
                        onValueChange = { input ->
                            val cleaned = input.filter { it.isDigit() || it == '.' }
                            if (cleaned.count { it == '.' } <= 1) dialogAmount = cleaned
                        },
                        label = { Text("Monthly limit") },
                        prefix = { Text("\u20B9") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Text(
                        "Applies to ${Dates.monthLabel(month)} only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = dialogCategoryId
                    val paise = Money.parseToPaise(dialogAmount) ?: 0L
                    if (id != null) viewModel.setBudget(id, paise)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                Row {
                    val existingBudget = budgets.firstOrNull { it.categoryId == dialogCategoryId }
                    if (existingBudget != null) {
                        TextButton(onClick = {
                            viewModel.removeBudget(existingBudget.id)
                            showDialog = false
                        }) { Text("Remove", color = extras.expense) }
                    }
                    TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

package com.wallet.expensetracker.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wallet.expensetracker.WalletApp
import com.wallet.expensetracker.core.Money
import com.wallet.expensetracker.data.Backup
import com.wallet.expensetracker.data.BudgetEntity
import com.wallet.expensetracker.data.CategoryEntity
import com.wallet.expensetracker.data.TransactionEntity
import com.wallet.expensetracker.data.TxnType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class Summary(val incomePaise: Long, val expensePaise: Long) {
    val netPaise: Long get() = incomePaise - expensePaise
}

data class InsightBar(val month: YearMonth, val expensePaise: Long)

@OptIn(ExperimentalCoroutinesApi::class)
class WalletViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = (app as WalletApp).container.repository
    private val prefs = (app as WalletApp).container.prefs

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    val theme: StateFlow<String> =
        prefs.theme.stateIn(viewModelScope, SharingStarted.Eagerly, "system")

    val onboarded: StateFlow<Boolean> =
        prefs.onboarded.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val allTransactions: StateFlow<List<TransactionEntity>> =
        repository.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val allCategories: StateFlow<List<CategoryEntity>> =
        repository.categories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = allCategories

    val monthTransactions: StateFlow<List<TransactionEntity>> =
        combine(allTransactions, _month) { list, month ->
            list.filter { YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) == month }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> =
        _month.flatMapLatest { repository.budgets(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val summary: StateFlow<Summary> = monthTransactions
        .map { list ->
            Summary(
                incomePaise = list.filter { it.type == TxnType.INCOME }.sumOf { it.amountPaise },
                expensePaise = list.filter { it.type == TxnType.EXPENSE }.sumOf { it.amountPaise }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Summary(0L, 0L))

    /** Last six months of expenses, oldest first, for the Insights chart. */
    val sixMonthTrend: StateFlow<List<InsightBar>> = allTransactions
        .map { list ->
            val current = YearMonth.now()
            (5 downTo 0).map { offset ->
                val month = current.minusMonths(offset.toLong())
                val total = list
                    .filter {
                        it.type == TxnType.EXPENSE &&
                            YearMonth.from(LocalDate.ofEpochDay(it.epochDay)) == month
                    }
                    .sumOf { it.amountPaise }
                InsightBar(month, total)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) { repository.seedIfEmpty() }
    }

    fun previousMonth() {
        _month.value = _month.value.minusMonths(1)
    }

    fun nextMonth() {
        _month.value = _month.value.plusMonths(1)
    }

    fun categoryFor(id: String): CategoryEntity? = allCategories.value.firstOrNull { it.id == id }

    fun saveTransaction(
        id: String?,
        type: String,
        amountPaise: Long,
        categoryId: String,
        paymentMethod: String,
        date: LocalDate,
        note: String
    ) {
        if (amountPaise <= 0L) {
            _message.value = "Enter an amount greater than zero."
            return
        }
        viewModelScope.launch {
            val existing = id?.let { existingId -> allTransactions.value.firstOrNull { it.id == existingId } }
            repository.upsert(
                TransactionEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    type = type,
                    amountPaise = amountPaise,
                    categoryId = categoryId,
                    paymentMethod = paymentMethod,
                    epochDay = date.toEpochDay(),
                    note = note.trim(),
                    createdAt = existing?.createdAt ?: 0L,
                    updatedAt = 0L
                )
            )
            _message.value = if (existing == null) "Saved." else "Updated."
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.delete(transaction)
            _message.value = "Transaction deleted."
        }
    }

    fun setBudget(categoryId: String, limitPaise: Long) {
        viewModelScope.launch {
            repository.setBudget(categoryId, _month.value, limitPaise)
            _message.value = if (limitPaise <= 0L) "Budget removed." else "Budget saved."
        }
    }

    fun removeBudget(id: String) {
        viewModelScope.launch {
            repository.removeBudget(id)
            _message.value = "Budget removed."
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    fun setTheme(value: String) {
        viewModelScope.launch { prefs.setTheme(value) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefs.completeOnboarding() }
    }

    fun exportBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = Backup.toJson(
                        transactions = repository.allTransactions(),
                        budgets = repository.allBudgets(),
                        categories = repository.categoriesOnce()
                    )
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open the file.")
                }
            }
            _message.value = if (result.isSuccess) "Backup saved." else "Backup failed: ${result.exceptionOrNull()?.message}"
        }
    }

    fun exportCsv(context: Context, uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val csv = Backup.toCsv(repository.allTransactions(), repository.categoriesOnce())
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Could not open the file.")
                }
            }
            _message.value = if (result.isSuccess) "CSV exported." else "Export failed: ${result.exceptionOrNull()?.message}"
        }
    }

    fun restoreBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: throw IllegalStateException("Could not read the file.")
                    Backup.parse(text)
                }.getOrElse { Backup.RestoreResult.Failure(it.message ?: "Could not read the file.") }
            }
            when (outcome) {
                is Backup.RestoreResult.Failure -> _message.value = outcome.reason
                is Backup.RestoreResult.Success -> {
                    withContext(Dispatchers.IO) {
                        repository.replaceEverything(
                            transactions = outcome.payload.transactions,
                            budgets = outcome.payload.budgets,
                            categories = outcome.payload.categories.ifEmpty { com.wallet.expensetracker.data.DefaultCategories.all }
                        )
                    }
                    _message.value = "Restored ${outcome.payload.transactions.size} transactions."
                }
            }
        }
    }

    fun resetAll() {
        viewModelScope.launch {
            repository.resetAll()
            _message.value = "All data cleared."
        }
    }

    fun amountLabel(paise: Long): String = Money.format(paise)
}

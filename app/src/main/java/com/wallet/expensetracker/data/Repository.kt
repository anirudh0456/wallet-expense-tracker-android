package com.wallet.expensetracker.data

import kotlinx.coroutines.flow.Flow
import java.time.YearMonth
import java.util.UUID

object DefaultCategories {
    val all: List<CategoryEntity> = listOf(
        CategoryEntity("cat-food", "Food & dining", TxnType.EXPENSE, "coffee", 0),
        CategoryEntity("cat-grocery", "Groceries", TxnType.EXPENSE, "cart", 1),
        CategoryEntity("cat-transport", "Transport", TxnType.EXPENSE, "transport", 2),
        CategoryEntity("cat-housing", "Housing", TxnType.EXPENSE, "home", 3),
        CategoryEntity("cat-bills", "Bills", TxnType.EXPENSE, "bill", 4),
        CategoryEntity("cat-shopping", "Shopping", TxnType.EXPENSE, "tag", 5),
        CategoryEntity("cat-health", "Health", TxnType.EXPENSE, "health", 6),
        CategoryEntity("cat-fun", "Entertainment", TxnType.EXPENSE, "play", 7),
        CategoryEntity("cat-study", "Education", TxnType.EXPENSE, "book", 8),
        CategoryEntity("cat-salary", "Salary", TxnType.INCOME, "salary", 9),
        CategoryEntity("cat-freelance", "Freelance", TxnType.INCOME, "freelance", 10),
        CategoryEntity("cat-gift", "Gift", TxnType.INCOME, "gift", 11),
        CategoryEntity("cat-interest", "Interest", TxnType.INCOME, "interest", 12)
    )
}

class WalletRepository(private val dao: WalletDao) {

    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()

    suspend fun seedIfEmpty() {
        if (dao.categoriesOnce().isEmpty()) {
            dao.insertCategories(DefaultCategories.all)
        }
    }

    suspend fun categoriesOnce(): List<CategoryEntity> = dao.categoriesOnce()

    suspend fun upsert(transaction: TransactionEntity) {
        val now = System.currentTimeMillis()
        dao.upsertTransaction(
            transaction.copy(
                updatedAt = now,
                createdAt = if (transaction.createdAt == 0L) now else transaction.createdAt
            )
        )
    }

    suspend fun delete(transaction: TransactionEntity) = dao.deleteTransaction(transaction.id)

    fun budgets(month: YearMonth): Flow<List<BudgetEntity>> =
        dao.observeBudgets(month.year, month.monthValue)

    suspend fun setBudget(categoryId: String, month: YearMonth, limitPaise: Long) {
        val existing = dao.findBudget(categoryId, month.year, month.monthValue)
        val now = System.currentTimeMillis()
        if (limitPaise <= 0L) {
            if (existing != null) dao.deleteBudget(existing.id)
            return
        }
        dao.upsertBudget(
            BudgetEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                categoryId = categoryId,
                year = month.year,
                month = month.monthValue,
                limitPaise = limitPaise,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
    }

    suspend fun removeBudget(id: String) = dao.deleteBudget(id)

    suspend fun allTransactions(): List<TransactionEntity> = dao.allTransactions()
    suspend fun allBudgets(): List<BudgetEntity> = dao.allBudgets()

    suspend fun replaceEverything(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>
    ) {
        dao.clearTransactions()
        dao.clearBudgets()
        dao.clearCategories()
        if (categories.isNotEmpty()) dao.insertCategories(categories)
        transactions.forEach { dao.upsertTransaction(it) }
        budgets.forEach { dao.upsertBudget(it) }
    }

    suspend fun resetAll() {
        dao.clearTransactions()
        dao.clearBudgets()
        dao.clearCategories()
        seedIfEmpty()
    }
}

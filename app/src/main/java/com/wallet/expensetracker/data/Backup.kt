package com.wallet.expensetracker.data

import com.wallet.expensetracker.core.Money
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Versioned JSON backup plus CSV export. Files are plain text written only when
 * the user explicitly picks a destination.
 */
object Backup {

    const val FORMAT_VERSION = 1
    const val APP_ID = "wallet-expense-tracker"

    data class Payload(
        val transactions: List<TransactionEntity>,
        val budgets: List<BudgetEntity>,
        val categories: List<CategoryEntity>
    )

    sealed interface RestoreResult {
        data class Success(val payload: Payload) : RestoreResult
        data class Failure(val reason: String) : RestoreResult
    }

    fun toJson(
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("app", APP_ID)
        root.put("version", FORMAT_VERSION)
        root.put("exportedAt", exportedAt)

        val categoryArray = JSONArray()
        categories.forEach { category ->
            categoryArray.put(
                JSONObject()
                    .put("id", category.id)
                    .put("name", category.name)
                    .put("type", category.type)
                    .put("icon", category.icon)
                    .put("sortOrder", category.sortOrder)
            )
        }
        root.put("categories", categoryArray)

        val transactionArray = JSONArray()
        transactions.forEach { transaction ->
            transactionArray.put(
                JSONObject()
                    .put("id", transaction.id)
                    .put("type", transaction.type)
                    .put("amountPaise", transaction.amountPaise)
                    .put("categoryId", transaction.categoryId)
                    .put("paymentMethod", transaction.paymentMethod)
                    .put("epochDay", transaction.epochDay)
                    .put("note", transaction.note)
                    .put("createdAt", transaction.createdAt)
                    .put("updatedAt", transaction.updatedAt)
            )
        }
        root.put("transactions", transactionArray)

        val budgetArray = JSONArray()
        budgets.forEach { budget ->
            budgetArray.put(
                JSONObject()
                    .put("id", budget.id)
                    .put("categoryId", budget.categoryId)
                    .put("year", budget.year)
                    .put("month", budget.month)
                    .put("limitPaise", budget.limitPaise)
                    .put("createdAt", budget.createdAt)
                    .put("updatedAt", budget.updatedAt)
            )
        }
        root.put("budgets", budgetArray)

        return root.toString(2)
    }

    fun parse(json: String): RestoreResult {
        val root = try {
            JSONObject(json)
        } catch (error: Exception) {
            return RestoreResult.Failure("This file is not a Wallet backup (invalid JSON).")
        }

        val app = root.optString("app", "")
        if (app != APP_ID) {
            return RestoreResult.Failure("This file was not created by Wallet.")
        }

        val version = root.optInt("version", -1)
        if (version <= 0) {
            return RestoreResult.Failure("The backup is missing its version number.")
        }
        if (version > FORMAT_VERSION) {
            return RestoreResult.Failure("This backup was made by a newer version of Wallet (format $version).")
        }

        return try {
            val categories = root.optJSONArray("categories").mapObjects { item ->
                CategoryEntity(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    type = item.getString("type"),
                    icon = item.optString("icon", "tag"),
                    sortOrder = item.optInt("sortOrder", 0)
                )
            }
            val transactions = root.optJSONArray("transactions").mapObjects { item ->
                val amount = item.getLong("amountPaise")
                require(amount >= 0L) { "negative amount" }
                val type = item.getString("type")
                require(type == TxnType.EXPENSE || type == TxnType.INCOME) { "unknown type" }
                TransactionEntity(
                    id = item.getString("id"),
                    type = type,
                    amountPaise = amount,
                    categoryId = item.getString("categoryId"),
                    paymentMethod = if (item.optString("paymentMethod") == PayMethod.CASH) PayMethod.CASH else PayMethod.UPI,
                    epochDay = item.getLong("epochDay"),
                    note = item.optString("note", ""),
                    createdAt = item.optLong("createdAt", 0L),
                    updatedAt = item.optLong("updatedAt", 0L)
                )
            }
            val budgets = root.optJSONArray("budgets").mapObjects { item ->
                val month = item.getInt("month")
                require(month in 1..12) { "bad month" }
                BudgetEntity(
                    id = item.getString("id"),
                    categoryId = item.getString("categoryId"),
                    year = item.getInt("year"),
                    month = month,
                    limitPaise = item.getLong("limitPaise"),
                    createdAt = item.optLong("createdAt", 0L),
                    updatedAt = item.optLong("updatedAt", 0L)
                )
            }
            RestoreResult.Success(Payload(transactions, budgets, categories))
        } catch (error: Exception) {
            RestoreResult.Failure("The backup is damaged: ${error.message ?: "unreadable entry"}.")
        }
    }

    fun toCsv(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>
    ): String {
        val byId = categories.associateBy { it.id }
        val builder = StringBuilder()
        builder.append("date,type,amount_inr,category,payment_method,note\n")
        transactions
            .sortedBy { it.epochDay }
            .forEach { transaction ->
                val date = LocalDate.ofEpochDay(transaction.epochDay).toString()
                val amount = Money.editableText(transaction.amountPaise)
                val category = byId[transaction.categoryId]?.name ?: transaction.categoryId
                builder
                    .append(csvField(date)).append(',')
                    .append(if (transaction.type == TxnType.INCOME) "income" else "expense").append(',')
                    .append(amount).append(',')
                    .append(csvField(category)).append(',')
                    .append(if (transaction.paymentMethod == PayMethod.CASH) "cash" else "upi").append(',')
                    .append(csvField(transaction.note))
                    .append('\n')
            }
        return builder.toString()
    }

    private fun csvField(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' }
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    private fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val result = ArrayList<T>(length())
        for (index in 0 until length()) {
            result.add(transform(getJSONObject(index)))
        }
        return result
    }
}

/** Suggested file names for the document picker. */
fun backupFileName(today: LocalDate = LocalDate.now()): String = "wallet-backup-$today.json"

fun csvFileName(today: LocalDate = LocalDate.now()): String = "wallet-export-$today.csv"

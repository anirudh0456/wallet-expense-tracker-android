package com.wallet.expensetracker.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * All money is stored as integer paise (Long). Nothing in this file or the app
 * ever puts a monetary value through a Float or Double.
 */
object Money {

    fun format(paise: Long): String {
        val negative = paise < 0
        val absolute = if (negative) -paise else paise
        val rupees = absolute / 100
        val fraction = (absolute % 100).toInt()
        return buildString {
            if (negative) append('\u2212')
            append('\u20B9')
            append(group(rupees))
            append('.')
            append(fraction.toString().padStart(2, '0'))
        }
    }

    fun formatSigned(paise: Long, income: Boolean): String {
        val body = format(if (paise < 0) -paise else paise)
        return if (income) "+$body" else "\u2212$body"
    }

    /** Indian grouping: 12,34,567 */
    fun group(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3)
        val builder = StringBuilder()
        var index = rest.length
        while (index > 0) {
            val start = maxOf(0, index - 2)
            builder.insert(0, rest.substring(start, index))
            if (start > 0) builder.insert(0, ",")
            index = start
        }
        return builder.toString() + "," + last3
    }

    /** Parses a user-typed amount ("1,240.75", "₹60") into paise. */
    fun parseToPaise(raw: String): Long? {
        val cleaned = raw.replace("\u20B9", "").replace(",", "").replace(" ", "").trim()
        if (cleaned.isEmpty() || cleaned == ".") return null
        val decimal = cleaned.toBigDecimalOrNull() ?: return null
        if (decimal < BigDecimal.ZERO) return null
        return decimal.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    /** Plain editable text for a stored amount, e.g. 124075 -> "1240.75" */
    fun editableText(paise: Long): String =
        BigDecimal(paise).divide(BigDecimal(100)).stripTrailingZeros().toPlainString()
}

object Dates {
    private val monthFormat = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val dayFormat = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val fullFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

    fun monthLabel(month: YearMonth): String = month.format(monthFormat)
    fun dayLabel(date: LocalDate): String = date.format(dayFormat)
    fun fullLabel(date: LocalDate): String = date.format(fullFormat)

    fun groupHeader(date: LocalDate, today: LocalDate): String {
        val prefix = when (date) {
            today -> "TODAY"
            today.minusDays(1) -> "YESTERDAY"
            else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
        }
        return prefix + " \u00B7 " + dayLabel(date)
    }
}

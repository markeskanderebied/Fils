package com.markeskanderebied.fils.core

import com.markeskanderebied.fils.domain.model.Expense
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Turns a month of expenses into CSV a spreadsheet can open. Amounts are plain
 * decimals in major units (125.00) and dates are ISO (2026-12-03), so a spreadsheet
 * reads both as numbers and dates instead of as text.
 */
object ExpenseCsv {

    const val HEADER = "Date,Title,Category,Amount,Note"

    fun build(expenses: List<Expense>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val rows = expenses
            .sortedWith(compareBy({ it.dateMillis }, { it.id }))
            .map { expense ->
                listOf(
                    dateFormat.format(Date(expense.dateMillis)),
                    expense.title,
                    expense.category.label,
                    MoneyFormatter.toEditableString(expense.amountMinor),
                    expense.note
                ).joinToString(",") { escape(it) }
            }
        return (listOf(HEADER) + rows).joinToString(separator = "\n", postfix = "\n")
    }

    /** Quotes anything that would otherwise break the columns. */
    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }
}

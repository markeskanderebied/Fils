package com.markeskanderebied.fils.core

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import java.text.SimpleDateFormat
import java.util.Calendar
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

    /** What came out of a file: the rows that made sense, and how many did not. */
    data class Parsed(val expenses: List<Expense>, val unreadable: Int)

    /**
     * Reads the format [build] writes, and refuses anything it cannot place rather than
     * guessing: a row without a date, a category it does not know or a positive amount
     * is counted as unreadable and left out.
     */
    fun parse(text: String): Parsed {
        val lines = text.split("\n").filter { it.isNotBlank() }
        if (lines.isEmpty()) return Parsed(emptyList(), 0)
        val body = if (splitRow(lines.first()).firstOrNull()?.trim() == "Date") {
            lines.drop(1)
        } else {
            lines
        }
        var unreadable = 0
        val expenses = body.mapNotNull { line ->
            val expense = toExpense(splitRow(line))
            if (expense == null) unreadable++
            expense
        }
        return Parsed(expenses, unreadable)
    }

    private fun toExpense(cells: List<String>): Expense? {
        if (cells.size < 4) return null
        val dateMillis = parseDate(cells[0].trim()) ?: return null
        val title = cells[1].trim()
        val category = parseCategory(cells[2].trim()) ?: return null
        val amountMinor = MoneyFormatter.parseToMinor(cells[3].trim()) ?: return null
        if (title.isEmpty() || amountMinor <= 0L) return null
        return Expense(
            title = title,
            amountMinor = amountMinor,
            category = category,
            dateMillis = dateMillis,
            note = cells.getOrElse(4) { "" }
        )
    }

    private fun parseDate(value: String): Long? {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val date = runCatching { format.parse(value) }.getOrNull() ?: return null
        // Noon, so a row never lands on the wrong day because of a time zone.
        return Calendar.getInstance().apply {
            timeInMillis = date.time
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun parseCategory(value: String): Category? =
        Category.entries.firstOrNull { it.label.equals(value, ignoreCase = true) }
            ?: Category.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }

    /** Splits one row, keeping commas that sit inside quotes. */
    private fun splitRow(line: String): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                quoted && char == '"' && line.getOrNull(index + 1) == '"' -> {
                    current.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    cells += current.toString()
                    current.clear()
                }
                else -> current.append(char)
            }
            index++
        }
        cells += current.toString()
        return cells
    }

    /** Quotes anything that would otherwise break the columns. */
    private fun escape(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }
}

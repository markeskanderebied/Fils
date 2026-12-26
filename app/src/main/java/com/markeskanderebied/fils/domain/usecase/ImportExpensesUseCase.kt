package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.core.ExpenseCsv
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.ImportSummary
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import java.util.Calendar
import javax.inject.Inject

/**
 * Reads a CSV file into the database without doubling anything. A row counts as a
 * duplicate when the same expense is already there: same title, same amount, same
 * category, same day. The day is compared as a day, not as a millisecond, because a
 * file written on another phone will not agree with this one to the millisecond.
 */
class ImportExpensesUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {

    suspend operator fun invoke(csv: String): ImportSummary {
        val parsed = ExpenseCsv.parse(csv)
        if (parsed.expenses.isEmpty()) {
            return ImportSummary(added = 0, duplicates = 0, unreadable = parsed.unreadable)
        }

        val seen = repository.allExpenses().map { it.key() }.toMutableSet()
        val fresh = mutableListOf<Expense>()
        var duplicates = 0
        parsed.expenses.forEach { candidate ->
            if (seen.add(candidate.key())) fresh += candidate else duplicates++
        }

        if (fresh.isNotEmpty()) repository.insertAll(fresh)
        return ImportSummary(
            added = fresh.size,
            duplicates = duplicates,
            unreadable = parsed.unreadable
        )
    }

    private fun Expense.key(): String {
        val day = Calendar.getInstance().apply { timeInMillis = dateMillis }
        return listOf(
            title.trim().lowercase(),
            amountMinor.toString(),
            category.name,
            day.get(Calendar.YEAR).toString(),
            day.get(Calendar.DAY_OF_YEAR).toString()
        ).joinToString("|")
    }
}

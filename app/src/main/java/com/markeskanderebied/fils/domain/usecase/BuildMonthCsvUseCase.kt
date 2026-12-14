package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.core.ExpenseCsv
import com.markeskanderebied.fils.domain.model.CsvExport
import com.markeskanderebied.fils.domain.model.MonthBounds
import com.markeskanderebied.fils.domain.model.MonthRange
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Reads one window once and turns it into a CSV file ready to share. */
class BuildMonthCsvUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(range: MonthRange = MonthBounds.current()): CsvExport {
        val expenses = repository
            .observeExpenses(range.startMillis, range.endMillisExclusive)
            .first()
        return CsvExport(
            fileName = fileNameFor(range),
            content = ExpenseCsv.build(expenses)
        )
    }

    /** A whole month is named after the month; anything else gets both dates. */
    private fun fileNameFor(range: MonthRange): String {
        if (MonthBounds.of(range.startMillis) == range) {
            val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(range.startMillis))
            return "fils-$month.csv"
        }
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val start = day.format(Date(range.startMillis))
        val end = day.format(Date(range.endMillisExclusive - 1L))
        return "fils-${start}_$end.csv"
    }
}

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

/** Reads one month once and turns it into a CSV file ready to share. */
class BuildMonthCsvUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(range: MonthRange = MonthBounds.current()): CsvExport {
        val expenses = repository
            .observeExpenses(range.startMillis, range.endMillisExclusive)
            .first()
        val month = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(range.startMillis))
        return CsvExport(
            fileName = "fils-$month.csv",
            content = ExpenseCsv.build(expenses)
        )
    }
}

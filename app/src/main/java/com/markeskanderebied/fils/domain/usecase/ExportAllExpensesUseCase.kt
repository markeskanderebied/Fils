package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.core.ExpenseCsv
import com.markeskanderebied.fils.domain.model.CsvExport
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/** Every expense the app holds, as one CSV file the user can put wherever they like. */
class ExportAllExpensesUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {
    suspend operator fun invoke(): CsvExport {
        val rows = repository.allExpenses()
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return CsvExport(fileName = "fils-expenses-$stamp.csv", content = ExpenseCsv.build(rows))
    }
}

package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import java.util.Calendar
import javax.inject.Inject

/**
 * Carries a monthly repeat forward: for each expense marked as repeating, posts the
 * next occurrence once its day has come, and moves the repeat flag onto the newest
 * occurrence so there is only ever one live template. A phone that was off for two
 * months gets both months, oldest first, because the loop keeps stepping forward until
 * it reaches today. `Calendar.add` clamps the 31st to the last day of a short month.
 */
class PostRecurringExpensesUseCase @Inject constructor(
    private val repository: ExpenseRepository
) {

    suspend operator fun invoke(now: Long = System.currentTimeMillis()): Int {
        var posted = 0
        repository.recurringExpenses().forEach { template ->
            var next = nextOccurrence(template.dateMillis)
            var newestId: Long? = null
            var guard = 0
            while (next <= now && guard < MAX_CATCH_UP_MONTHS) {
                newestId = repository.add(
                    template.copy(id = 0L, dateMillis = next, repeatMonthly = false)
                )
                posted++
                next = nextOccurrence(next)
                guard++
            }
            if (newestId != null) {
                repository.setRepeating(template.id, false)
                repository.setRepeating(newestId, true)
            }
        }
        return posted
    }

    private fun nextOccurrence(dateMillis: Long): Long =
        Calendar.getInstance().apply {
            timeInMillis = dateMillis
            add(Calendar.MONTH, 1)
        }.timeInMillis

    private companion object {
        /** A year of missed months is the most one run will write, so a bad row cannot loop. */
        const val MAX_CATCH_UP_MONTHS = 12
    }
}

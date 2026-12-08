package com.markeskanderebied.fils.data.local

import com.markeskanderebied.fils.domain.model.Category
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.max

/**
 * Sample expenses for a brand new install, so the first launch shows a populated
 * month instead of an empty screen. They are written once, when the database file is
 * created, and are ordinary rows afterwards: edit or delete them like any other.
 *
 * Every seeded expense lands inside the month of [nowMillis] and never in the future,
 * so the month total on the list and on the widget is always believable.
 */
object DemoExpenses {

    fun forMonthOf(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): List<ExpenseEntity> {
        val now = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val today = now.get(Calendar.DAY_OF_MONTH)
        val currentHour = now.get(Calendar.HOUR_OF_DAY)

        /** A moment on an earlier day this month, pinned to now when it would be today. */
        fun onDay(fractionOfToday: Double, hourOfDay: Int): Long {
            val day = max(1, (today * fractionOfToday).toInt())
            val hour = if (day == today) minOf(hourOfDay, currentHour) else hourOfDay
            return Calendar.getInstance(timeZone).apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        return listOf(
            ExpenseEntity(
                title = "Groceries - Metro",
                amountMinor = 24_500L,
                category = Category.FOOD.name,
                dateMillis = onDay(0.1, 19),
                note = "Weekly shop"
            ),
            ExpenseEntity(
                title = "Uber to work",
                amountMinor = 4_800L,
                category = Category.TRANSPORT.name,
                dateMillis = onDay(0.3, 8),
                note = ""
            ),
            ExpenseEntity(
                title = "Internet bill",
                amountMinor = 35_000L,
                category = Category.BILLS.name,
                dateMillis = onDay(0.5, 12),
                note = "Monthly line rental"
            ),
            ExpenseEntity(
                title = "Pharmacy",
                amountMinor = 12_750L,
                category = Category.HEALTH.name,
                dateMillis = onDay(0.7, 17),
                note = ""
            ),
            ExpenseEntity(
                title = "Coffee at 30 North",
                amountMinor = 4_500L,
                category = Category.FOOD.name,
                dateMillis = nowMillis,
                note = ""
            )
        )
    }
}

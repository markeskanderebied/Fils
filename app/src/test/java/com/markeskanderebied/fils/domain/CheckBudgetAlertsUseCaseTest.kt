package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.MonthlyBudget
import com.markeskanderebied.fils.domain.usecase.BudgetAlertOutcome
import com.markeskanderebied.fils.domain.usecase.CheckBudgetAlertsUseCase
import java.util.Calendar
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A category that goes over its budget speaks up once a month, and never per expense. */
class CheckBudgetAlertsUseCaseTest {

    private val expenses = FakeExpenseRepository()
    private val budgets = FakeBudgetRepository()
    private val alerts = FakeBudgetAlertRepository()
    private val notifier = FakeBudgetNotifier()
    private val settings = FakeSettingsRepository()

    private val check = CheckBudgetAlertsUseCase(
        budgets = budgets,
        expenses = expenses,
        alerts = alerts,
        notifier = notifier,
        settings = settings
    )

    private fun millisOf(year: Int, month: Int, day: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, 12, 0, 0)
        }.timeInMillis

    private val december = millisOf(2026, Calendar.DECEMBER, 15)
    private val january = millisOf(2027, Calendar.JANUARY, 3)

    private suspend fun spend(category: Category, amountMinor: Long, at: Long = december) {
        expenses.add(
            Expense(
                title = "Something",
                amountMinor = amountMinor,
                category = category,
                dateMillis = at,
                note = ""
            )
        )
    }

    @Test
    fun `a category over its budget speaks up once`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 10_000L))
        spend(Category.FOOD, 6_000L)
        spend(Category.FOOD, 5_000L)

        assertEquals(BudgetAlertOutcome.POSTED, check(december))
        assertEquals(1, notifier.posted.size)
        assertTrue(notifier.posted.single().startsWith("FOOD:11000/10000/"))
    }

    @Test
    fun `a second expense in the same month says nothing more`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 10_000L))
        spend(Category.FOOD, 11_000L)
        check(december)

        spend(Category.FOOD, 2_000L)

        assertEquals(BudgetAlertOutcome.NOTHING, check(december))
        assertEquals(1, notifier.posted.size)
    }

    @Test
    fun `the next month can speak up again`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 10_000L))
        spend(Category.FOOD, 11_000L, at = december)
        check(december)

        spend(Category.FOOD, 12_000L, at = january)

        assertEquals(BudgetAlertOutcome.POSTED, check(january))
        assertEquals(2, notifier.posted.size)
    }

    @Test
    fun `spending under the budget says nothing`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 10_000L))
        spend(Category.FOOD, 9_999L)

        assertEquals(BudgetAlertOutcome.NOTHING, check(december))
        assertTrue(notifier.posted.isEmpty())
    }

    @Test
    fun `spending exactly the budget is not over it`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 10_000L))
        spend(Category.FOOD, 10_000L)

        assertEquals(BudgetAlertOutcome.NOTHING, check(december))
        assertTrue(notifier.posted.isEmpty())
    }

    @Test
    fun `a category with no budget says nothing`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 10_000L))
        spend(Category.BILLS, 90_000L)

        assertEquals(BudgetAlertOutcome.NOTHING, check(december))
        assertTrue(notifier.posted.isEmpty())
    }

    @Test
    fun `without the notification permission nothing is posted and nothing is recorded`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 10_000L))
        spend(Category.FOOD, 11_000L)
        notifier.permissionGranted = false

        assertEquals(BudgetAlertOutcome.NEEDS_PERMISSION, check(december))
        assertTrue(notifier.posted.isEmpty())

        // Once the user allows notifications, the alert that was held back still goes out.
        notifier.permissionGranted = true
        assertEquals(BudgetAlertOutcome.POSTED, check(december))
        assertEquals(1, notifier.posted.size)
    }

    @Test
    fun `two categories over budget are two alerts`() = runTest {
        budgets.setBudget(MonthlyBudget(category = Category.FOOD, amountMinor = 1_000L))
        budgets.setBudget(MonthlyBudget(category = Category.BILLS, amountMinor = 1_000L))
        spend(Category.FOOD, 2_000L)
        spend(Category.BILLS, 3_000L)

        assertEquals(BudgetAlertOutcome.POSTED, check(december))
        assertEquals(2, notifier.posted.size)
    }
}

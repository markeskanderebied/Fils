package com.markeskanderebied.fils.domain.usecase

import com.markeskanderebied.fils.domain.model.MonthBounds
import com.markeskanderebied.fils.domain.notifications.BudgetNotifier
import com.markeskanderebied.fils.domain.repository.BudgetAlertRepository
import com.markeskanderebied.fils.domain.repository.BudgetRepository
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import com.markeskanderebied.fils.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** What a check did, so the screen knows whether it has a permission to ask for. */
enum class BudgetAlertOutcome { POSTED, NEEDS_PERMISSION, NOTHING }

/**
 * Speaks up when a category goes over its budget: once per category per month, never
 * once per expense. The record of what has been said lives in the database, so adding
 * three more expenses to an overspent category in the same month says nothing, and the
 * next month starts clean. If Android will not let the app post, the alert is not
 * recorded either, so it can still be delivered once the user allows notifications.
 */
class CheckBudgetAlertsUseCase @Inject constructor(
    private val budgets: BudgetRepository,
    private val expenses: ExpenseRepository,
    private val alerts: BudgetAlertRepository,
    private val notifier: BudgetNotifier,
    private val settings: SettingsRepository
) {

    suspend operator fun invoke(now: Long = System.currentTimeMillis()): BudgetAlertOutcome {
        val month = MonthBounds.of(now)
        val budgetsThisMonth = budgets.observeBudgets().first()
        if (budgetsThisMonth.isEmpty()) return BudgetAlertOutcome.NOTHING

        val totals = expenses
            .observeCategoryTotals(month.startMillis, month.endMillisExclusive)
            .first()
        val currencyCode = settings.settings.first().currency.code

        var outcome = BudgetAlertOutcome.NOTHING
        budgetsThisMonth.forEach { budget ->
            val spentMinor = totals.firstOrNull { it.category == budget.category }?.totalMinor ?: 0L
            if (spentMinor <= budget.amountMinor) return@forEach
            if (alerts.alreadyAlerted(budget.category, month.startMillis)) return@forEach
            if (!notifier.canPost()) {
                outcome = BudgetAlertOutcome.NEEDS_PERMISSION
                return@forEach
            }
            notifier.notifyOverBudget(
                category = budget.category,
                spentMinor = spentMinor,
                budgetMinor = budget.amountMinor,
                currencyCode = currencyCode
            )
            alerts.recordAlert(budget.category, month.startMillis, now)
            outcome = BudgetAlertOutcome.POSTED
        }
        return outcome
    }
}

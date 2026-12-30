package com.markeskanderebied.fils.domain.notifications

import com.markeskanderebied.fils.domain.model.Category

/**
 * The one thing the domain asks of Android: say that a category is over its budget.
 * Kept as an interface so the rule can be tested without a phone, and so the app can
 * decline quietly when the user has not allowed notifications.
 */
interface BudgetNotifier {

    /** Whether Android would let the app post a notification right now. */
    fun canPost(): Boolean

    /** Posts the alert and says whether it went out. */
    fun notifyOverBudget(
        category: Category,
        spentMinor: Long,
        budgetMinor: Long,
        currencyCode: String
    ): Boolean
}

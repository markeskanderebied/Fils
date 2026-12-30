package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.notifications.BudgetNotifier

/** Records what would have been posted, and can pretend the permission is missing. */
class FakeBudgetNotifier : BudgetNotifier {

    var permissionGranted: Boolean = true
    val posted = mutableListOf<String>()

    override fun canPost(): Boolean = permissionGranted

    override fun notifyOverBudget(
        category: Category,
        spentMinor: Long,
        budgetMinor: Long,
        currencyCode: String
    ): Boolean {
        if (!permissionGranted) return false
        posted += "${category.name}:$spentMinor/$budgetMinor/$currencyCode"
        return true
    }
}

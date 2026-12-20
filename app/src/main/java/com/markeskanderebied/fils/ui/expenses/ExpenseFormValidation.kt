package com.markeskanderebied.fils.ui.expenses

import com.markeskanderebied.fils.core.MoneyFormatter

/**
 * What the editor dialog says about the two fields it can be given wrong. The rules
 * are the ones the use cases already enforce; this only decides when to say them, so
 * an amount that cannot be read is called out as it is typed, and a missing name waits
 * until the user has tried to save.
 */
object ExpenseFormValidation {

    const val NOT_A_NUMBER = "Use digits only, like 42.50"
    const val NOT_POSITIVE = "Enter an amount greater than zero"
    const val MISSING_AMOUNT = "Enter an amount"
    const val MISSING_TITLE = "Give the expense a name"

    /** Null while the field is empty, because an empty amount is not a mistake yet. */
    fun amountError(amount: String): String? {
        if (amount.isBlank()) return null
        if (amount.trim().startsWith("-")) return NOT_POSITIVE
        val minor = MoneyFormatter.parseToMinor(amount) ?: return NOT_A_NUMBER
        return if (minor <= 0L) NOT_POSITIVE else null
    }

    /** The same rule, but an empty field counts once the user has pressed Save. */
    fun missingAmountError(amount: String): String? =
        if (amount.isBlank()) MISSING_AMOUNT else amountError(amount)

    fun titleError(title: String): String? =
        if (title.isBlank()) MISSING_TITLE else null
}

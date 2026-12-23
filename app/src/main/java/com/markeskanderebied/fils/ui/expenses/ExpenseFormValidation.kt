package com.markeskanderebied.fils.ui.expenses

import androidx.annotation.StringRes
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.core.MoneyFormatter

/**
 * What the editor dialog says about the two fields it can be given wrong. The rules
 * are the ones the use cases already enforce; this only decides when to say them, so
 * an amount that cannot be read is called out as it is typed, and a missing name waits
 * until the user has tried to save. The messages are resource ids, so the dialog shows
 * them in the phone's language.
 */
object ExpenseFormValidation {

    /** Null while the field is empty, because an empty amount is not a mistake yet. */
    @StringRes
    fun amountError(amount: String): Int? {
        if (amount.isBlank()) return null
        if (amount.trim().startsWith("-")) return R.string.error_not_positive
        val minor = MoneyFormatter.parseToMinor(amount) ?: return R.string.error_not_a_number
        return if (minor <= 0L) R.string.error_not_positive else null
    }

    /** The same rule, but an empty field counts once the user has pressed Save. */
    @StringRes
    fun missingAmountError(amount: String): Int? =
        if (amount.isBlank()) R.string.error_missing_amount else amountError(amount)

    @StringRes
    fun titleError(title: String): Int? =
        if (title.isBlank()) R.string.error_missing_title else null
}

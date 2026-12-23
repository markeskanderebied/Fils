package com.markeskanderebied.fils.ui

import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.ui.expenses.ExpenseFormValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseFormValidationTest {

    @Test
    fun `an empty amount is not an error while typing`() {
        assertNull(ExpenseFormValidation.amountError(""))
        assertNull(ExpenseFormValidation.amountError("   "))
    }

    @Test
    fun `a readable amount passes`() {
        assertNull(ExpenseFormValidation.amountError("42.50"))
        assertNull(ExpenseFormValidation.amountError("1250"))
    }

    @Test
    fun `letters are called out as they are typed`() {
        assertEquals(R.string.error_not_a_number, ExpenseFormValidation.amountError("12a"))
    }

    @Test
    fun `zero and a minus sign are called out as not positive`() {
        assertEquals(R.string.error_not_positive, ExpenseFormValidation.amountError("0"))
        assertEquals(R.string.error_not_positive, ExpenseFormValidation.amountError("-5"))
    }

    @Test
    fun `an empty amount counts once save is pressed`() {
        assertEquals(R.string.error_missing_amount, ExpenseFormValidation.missingAmountError(""))
        assertNull(ExpenseFormValidation.missingAmountError("42.50"))
    }

    @Test
    fun `a name is only missing when it is blank`() {
        assertEquals(R.string.error_missing_title, ExpenseFormValidation.titleError("  "))
        assertNull(ExpenseFormValidation.titleError("Lunch"))
    }
}

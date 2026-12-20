package com.markeskanderebied.fils.ui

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
        assertEquals(
            ExpenseFormValidation.NOT_A_NUMBER,
            ExpenseFormValidation.amountError("12a")
        )
    }

    @Test
    fun `zero and a minus sign are called out as not positive`() {
        assertEquals(
            ExpenseFormValidation.NOT_POSITIVE,
            ExpenseFormValidation.amountError("0")
        )
        assertEquals(
            ExpenseFormValidation.NOT_POSITIVE,
            ExpenseFormValidation.amountError("-5")
        )
    }

    @Test
    fun `an empty amount counts once save is pressed`() {
        assertEquals(
            ExpenseFormValidation.MISSING_AMOUNT,
            ExpenseFormValidation.missingAmountError("")
        )
        assertNull(ExpenseFormValidation.missingAmountError("42.50"))
    }

    @Test
    fun `a name is only missing when it is blank`() {
        assertEquals(ExpenseFormValidation.MISSING_TITLE, ExpenseFormValidation.titleError("  "))
        assertNull(ExpenseFormValidation.titleError("Lunch"))
    }
}

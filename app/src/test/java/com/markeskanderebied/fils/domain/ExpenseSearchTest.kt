package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.Expense
import com.markeskanderebied.fils.domain.model.matchesSearch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpenseSearchTest {

    private fun expense(title: String, note: String = "") = Expense(
        title = title,
        amountMinor = 1_000L,
        category = Category.FOOD,
        dateMillis = 1_000L,
        note = note
    )

    @Test
    fun `a blank query matches everything`() {
        assertTrue(expense("Lunch").matchesSearch(""))
        assertTrue(expense("Lunch").matchesSearch("   "))
    }

    @Test
    fun `matches the title regardless of case`() {
        assertTrue(expense("Lunch with Sara").matchesSearch("lunch"))
        assertTrue(expense("Lunch with Sara").matchesSearch("SARA"))
    }

    @Test
    fun `matches the note too`() {
        assertTrue(expense("Lunch", note = "with Sara").matchesSearch("sara"))
    }

    @Test
    fun `does not match a word that is not there`() {
        assertFalse(expense("Lunch", note = "with Sara").matchesSearch("taxi"))
    }

    @Test
    fun `ignores spaces around the query`() {
        assertTrue(expense("Lunch").matchesSearch("  lunch  "))
    }
}

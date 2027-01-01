package com.markeskanderebied.fils.widget

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.CategoryTotal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetSummaryTest {

    @Test
    fun `an empty month shows a zero total and no top category`() {
        val summary = WidgetSummary.of(0L, emptyList())

        assertEquals("0.00 EGP", summary.totalFormatted)
        assertNull(summary.topCategory)
    }

    @Test
    fun `the biggest category is the one named`() {
        val summary = WidgetSummary.of(
            totalMinor = 18_000L,
            totals = listOf(
                CategoryTotal(Category.TRANSPORT, 3_000L),
                CategoryTotal(Category.FOOD, 15_000L)
            )
        )

        assertEquals("180.00 EGP", summary.totalFormatted)
        assertEquals(Category.FOOD, summary.topCategory)
        assertEquals("150.00 EGP", summary.topAmountFormatted)
    }

    @Test
    fun `the widget reads as one sentence for a screen reader`() {
        val noTop = "Spent this month: %1\$s"
        val withTop = "Spent this month: %1\$s. Top: %2\$s %3\$s"

        val empty = WidgetSummary.of(0L, emptyList())
        assertEquals(
            "Spent this month: 0.00 EGP",
            empty.spokenLabel(noTop, withTop, categoryName = "")
        )

        val top = WidgetSummary.of(
            totalMinor = 18_000L,
            totals = listOf(CategoryTotal(Category.FOOD, 15_000L))
        )
        assertEquals(
            "Spent this month: 180.00 EGP. Top: Food 150.00 EGP",
            top.spokenLabel(noTop, withTop, categoryName = "Food")
        )
    }

    @Test
    fun `a single category is the top category`() {
        val summary = WidgetSummary.of(
            totalMinor = 24_500L,
            totals = listOf(CategoryTotal(Category.BILLS, 24_500L))
        )

        assertEquals(Category.BILLS, summary.topCategory)
        assertEquals("245.00 EGP", summary.topAmountFormatted)
    }

    @Test
    fun `a widget watching one category shows that category`() {
        val summary = WidgetSummary.ofCategory(
            categoryTotalMinor = 15_000L,
            category = Category.FOOD
        )

        assertEquals("150.00 EGP", summary.totalFormatted)
        assertEquals(Category.FOOD, summary.watchedCategory)
        assertNull(summary.topCategory)
    }

    @Test
    fun `a rate converts the widget the way it converts the list`() {
        val summary = WidgetSummary.of(
            totalMinor = 100_000L,
            totals = listOf(CategoryTotal(Category.FOOD, 100_000L)),
            currencyCode = "USD",
            perEgp = 0.02
        )

        assertEquals("20.00 USD", summary.totalFormatted)
        assertEquals("20.00 USD", summary.topAmountFormatted)
    }

    @Test
    fun `without a rate the widget stays in pounds`() {
        val summary = WidgetSummary.ofCategory(
            categoryTotalMinor = 100_000L,
            category = Category.FOOD,
            currencyCode = "USD",
            perEgp = null
        )

        assertEquals("1,000.00 EGP", summary.totalFormatted)
    }
}

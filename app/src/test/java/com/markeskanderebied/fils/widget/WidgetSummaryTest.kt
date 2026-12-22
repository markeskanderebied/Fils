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
        assertNull(summary.topCategoryLine)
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
        assertEquals("Top: Food 150.00 EGP", summary.topCategoryLine)
    }

    @Test
    fun `the widget reads as one sentence for a screen reader`() {
        assertEquals(
            "Spent this month: 0.00 EGP",
            WidgetSummary.of(0L, emptyList()).spokenLabel
        )
        assertEquals(
            "Spent this month: 180.00 EGP. Top: Food 150.00 EGP",
            WidgetSummary.of(
                totalMinor = 18_000L,
                totals = listOf(CategoryTotal(Category.FOOD, 15_000L))
            ).spokenLabel
        )
    }

    @Test
    fun `a single category is the top category`() {
        val summary = WidgetSummary.of(
            totalMinor = 24_500L,
            totals = listOf(CategoryTotal(Category.BILLS, 24_500L))
        )

        assertEquals("Top: Bills 245.00 EGP", summary.topCategoryLine)
    }
}

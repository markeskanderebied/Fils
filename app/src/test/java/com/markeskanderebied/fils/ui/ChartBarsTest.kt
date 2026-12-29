package com.markeskanderebied.fils.ui

import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.ui.expenses.CategoryBreakdownItem
import com.markeskanderebied.fils.ui.expenses.chartBars
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The columns of the month chart: the biggest category fills the frame, the rest follow. */
class ChartBarsTest {

    private fun item(category: Category, share: Float) = CategoryBreakdownItem(
        category = category,
        totalFormatted = "100.00 EGP",
        shareFraction = share,
        shareLabel = "${(share * 100).toInt()}%"
    )

    @Test
    fun `the biggest category draws at full height`() {
        val bars = chartBars(listOf(item(Category.FOOD, 0.5f), item(Category.BILLS, 0.25f)))

        assertEquals(1f, bars.first().heightFraction, 0.001f)
        assertEquals(0.5f, bars.last().heightFraction, 0.001f)
    }

    @Test
    fun `a category with a tiny share still draws something`() {
        val bars = chartBars(listOf(item(Category.FOOD, 1f), item(Category.OTHER, 0.0001f)))

        assertTrue(bars.last().heightFraction > 0f)
    }

    @Test
    fun `no categories means no chart`() {
        assertTrue(chartBars(emptyList()).isEmpty())
    }

    @Test
    fun `a month of zeroes has nothing to draw`() {
        assertTrue(chartBars(listOf(item(Category.FOOD, 0f), item(Category.OTHER, 0f))).isEmpty())
    }

    @Test
    fun `the bars keep the order they came in`() {
        val bars = chartBars(
            listOf(
                item(Category.BILLS, 0.6f),
                item(Category.FOOD, 0.3f),
                item(Category.OTHER, 0.1f)
            )
        )

        assertEquals(
            listOf(Category.BILLS, Category.FOOD, Category.OTHER),
            bars.map { it.item.category }
        )
    }
}

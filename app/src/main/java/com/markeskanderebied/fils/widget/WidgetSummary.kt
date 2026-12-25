package com.markeskanderebied.fils.widget

import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.CategoryTotal

/**
 * What the widget puts on the home screen: the month total and, once there is
 * spending, the category that took the biggest bite. Kept out of the Glance code so
 * it can be unit tested on the JVM, and free of resources so the widget can put the
 * words in the phone's language.
 */
data class WidgetSummary(
    val totalFormatted: String,
    val topCategory: Category? = null,
    val topAmountFormatted: String? = null
) {
    /**
     * The whole widget as one sentence for TalkBack. The three lines on screen read as
     * three separate labels otherwise, which turns a two-second glance into a puzzle.
     */
    fun spokenLabel(noTopTemplate: String, withTopTemplate: String, categoryName: String): String =
        if (topCategory == null || topAmountFormatted == null) {
            noTopTemplate.format(totalFormatted)
        } else {
            withTopTemplate.format(totalFormatted, categoryName, topAmountFormatted)
        }

    companion object {
        fun of(
            totalMinor: Long,
            totals: List<CategoryTotal>,
            currencyCode: String = "EGP"
        ): WidgetSummary {
            val top = totals.maxByOrNull { it.totalMinor }
            return WidgetSummary(
                totalFormatted = MoneyFormatter.format(totalMinor, currencyCode),
                topCategory = top?.category,
                topAmountFormatted = top?.let { MoneyFormatter.format(it.totalMinor, currencyCode) }
            )
        }
    }
}

package com.markeskanderebied.fils.widget

import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.model.CategoryTotal
import kotlin.math.roundToLong

/**
 * What the widget puts on the home screen: the month total and, once there is
 * spending, the category that took the biggest bite. Kept out of the Glance code so
 * it can be unit tested on the JVM, and free of resources so the widget can put the
 * words in the phone's language.
 */
data class WidgetSummary(
    val totalFormatted: String,
    val topCategory: Category? = null,
    val topAmountFormatted: String? = null,
    /** Set when the widget watches one category: its name replaces the "top" line. */
    val watchedCategory: Category? = null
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
            currencyCode: String = "EGP",
            perEgp: Double? = null
        ): WidgetSummary {
            val top = totals.maxByOrNull { it.totalMinor }
            return WidgetSummary(
                totalFormatted = money(totalMinor, currencyCode, perEgp),
                topCategory = top?.category,
                topAmountFormatted = top?.let { money(it.totalMinor, currencyCode, perEgp) }
            )
        }

        /** The widget set to one category: that category's total for the month. */
        fun ofCategory(
            categoryTotalMinor: Long,
            category: Category,
            currencyCode: String = "EGP",
            perEgp: Double? = null
        ): WidgetSummary = WidgetSummary(
            totalFormatted = money(categoryTotalMinor, currencyCode, perEgp),
            watchedCategory = category
        )

        /**
         * Amounts are stored in pounds. With another currency and a rate the widget
         * converts exactly the way the list does; without a rate it stays in pounds
         * rather than wearing a currency it was never converted into.
         */
        private fun money(minor: Long, currencyCode: String, perEgp: Double?): String =
            if (currencyCode == "EGP" || perEgp == null) {
                MoneyFormatter.format(minor, "EGP")
            } else {
                MoneyFormatter.format((minor * perEgp).roundToLong(), currencyCode)
            }
    }
}

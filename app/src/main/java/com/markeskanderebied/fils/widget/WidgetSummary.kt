package com.markeskanderebied.fils.widget

import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.domain.model.CategoryTotal

/**
 * What the widget puts on the home screen: the month total and, once there is
 * spending, the category that took the biggest bite. Kept out of the Glance code so
 * it can be unit tested on the JVM.
 */
data class WidgetSummary(
    val totalFormatted: String,
    val topCategoryLine: String?
) {
    /**
     * The whole widget as one sentence for TalkBack. The three lines on screen read as
     * three separate labels otherwise, which turns a two-second glance into a puzzle.
     */
    val spokenLabel: String
        get() = if (topCategoryLine == null) {
            "Spent this month: $totalFormatted"
        } else {
            "Spent this month: $totalFormatted. $topCategoryLine"
        }

    companion object {
        fun of(totalMinor: Long, totals: List<CategoryTotal>): WidgetSummary {
            val top = totals.maxByOrNull { it.totalMinor }
            return WidgetSummary(
                totalFormatted = MoneyFormatter.format(totalMinor),
                topCategoryLine = top?.let {
                    "Top: ${it.category.label} ${MoneyFormatter.format(it.totalMinor)}"
                }
            )
        }
    }
}

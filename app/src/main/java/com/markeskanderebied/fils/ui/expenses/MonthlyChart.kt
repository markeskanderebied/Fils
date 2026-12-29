package com.markeskanderebied.fils.ui.expenses

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.markeskanderebied.fils.R

/** One column: the category's numbers, and how tall it draws next to the biggest one. */
data class ChartBar(
    val item: CategoryBreakdownItem,
    val heightFraction: Float
)

/**
 * The columns of the chart: every category as tall as its share of the biggest one, so
 * the tallest bar always fills the frame and the rest read against it. An empty month,
 * or a month whose shares are all zero, has no chart to draw.
 */
fun chartBars(items: List<CategoryBreakdownItem>): List<ChartBar> {
    val biggest = items.maxOfOrNull { it.shareFraction } ?: return emptyList()
    if (biggest <= 0f) return emptyList()
    return items.map { item ->
        ChartBar(item, (item.shareFraction / biggest).coerceIn(0.04f, 1f))
    }
}

/**
 * The month by category, drawn with Canvas: one column per category, the theme's own
 * colours, and the amounts already formatted in the currency the user picked. There is
 * no chart library behind this; a rounded rectangle per category is the whole chart.
 */
@Composable
fun MonthlyChart(items: List<CategoryBreakdownItem>, modifier: Modifier = Modifier) {
    val bars = chartBars(items)
    if (bars.isEmpty()) return
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEachIndexed { index, bar ->
                val description = stringResource(
                    R.string.chart_bar_description,
                    bar.item.category.labelText(),
                    bar.item.totalFormatted,
                    bar.item.shareLabel
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(bar.heightFraction)
                            .semantics { contentDescription = description }
                    ) {
                        drawRoundRect(
                            color = colors[index % colors.size],
                            cornerRadius = CornerRadius(size.width / 4f, size.width / 4f)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            bars.forEach { bar ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = bar.item.category.labelText(),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = bar.item.shareLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

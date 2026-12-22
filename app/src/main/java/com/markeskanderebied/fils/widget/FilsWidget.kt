package com.markeskanderebied.fils.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.markeskanderebied.fils.domain.model.MonthBounds
import dagger.hilt.android.EntryPointAccessors

class FilsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
        val range = MonthBounds.current()
        val repository = entryPoint.expenseRepository()
        val totalFlow = repository.observeTotal(range.startMillis, range.endMillisExclusive)
        val totalsFlow = repository.observeCategoryTotals(range.startMillis, range.endMillisExclusive)

        provideContent {
            val totalMinor by totalFlow.collectAsState(initial = 0L)
            val totals by totalsFlow.collectAsState(initial = emptyList())
            WidgetContent(summary = WidgetSummary.of(totalMinor, totals))
        }
    }
}

@Composable
private fun WidgetContent(summary: WidgetSummary) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .semantics { contentDescription = summary.spokenLabel }
            .background(ColorProvider(Color(0xFF0F2A22)))
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "Spent this month",
            style = TextStyle(
                color = ColorProvider(Color(0xFF9FD5C1)),
                fontSize = 12.sp
            )
        )
        Text(
            text = summary.totalFormatted,
            style = TextStyle(
                color = ColorProvider(Color(0xFFF6F3EC)),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        )
        summary.topCategoryLine?.let { line ->
            Text(
                text = line,
                style = TextStyle(
                    color = ColorProvider(Color(0xFF9FD5C1)),
                    fontSize = 11.sp
                )
            )
        }
    }
}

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
import androidx.compose.ui.platform.LocalContext
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.core.labelRes
import com.markeskanderebied.fils.domain.model.MonthBounds
import com.markeskanderebied.fils.domain.model.Settings
import dagger.hilt.android.EntryPointAccessors

class FilsWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
        val range = MonthBounds.current()
        val repository = entryPoint.expenseRepository()
        val totalFlow = repository.observeTotal(range.startMillis, range.endMillisExclusive)
        val totalsFlow = repository.observeCategoryTotals(range.startMillis, range.endMillisExclusive)
        val settingsFlow = entryPoint.settingsRepository().settings

        provideContent {
            val totalMinor by totalFlow.collectAsState(initial = 0L)
            val totals by totalsFlow.collectAsState(initial = emptyList())
            val settings by settingsFlow.collectAsState(initial = Settings())
            WidgetContent(
                // The widget speaks in the currency the amounts are stored in: it has no
                // rate of its own yet, and a pound total wearing a dollar sign would be
                // worse than a pound total wearing a pound sign.
                summary = WidgetSummary.of(totalMinor, totals, EGP)
            )
        }
    }
}

@Composable
private fun WidgetContent(summary: WidgetSummary) {
    val context = LocalContext.current
    val topCategoryName = summary.topCategory?.let { context.getString(it.labelRes()) }
    val topLine = if (topCategoryName != null && summary.topAmountFormatted != null) {
        context.getString(R.string.widget_top, topCategoryName, summary.topAmountFormatted)
    } else {
        null
    }
    val spoken = summary.spokenLabel(
        noTopTemplate = context.getString(R.string.widget_spoken),
        withTopTemplate = context.getString(R.string.widget_spoken_with_top),
        categoryName = topCategoryName.orEmpty()
    )
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .semantics { contentDescription = spoken }
            .background(ColorProvider(Color(0xFF0F2A22)))
            .padding(12.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = context.getString(R.string.summary_spent_this_month),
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
        topLine?.let { line ->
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

private const val EGP = "EGP"

package com.markeskanderebied.fils.data.widgets

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.markeskanderebied.fils.domain.widgets.HomeWidgetRefresher
import com.markeskanderebied.fils.widget.FilsWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Redraws every placed widget after a write, so the home screen is never behind the list. */
class GlanceWidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context
) : HomeWidgetRefresher {
    override suspend fun refresh() {
        FilsWidget().updateAll(context)
    }
}

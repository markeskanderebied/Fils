package com.markeskanderebied.fils.domain.widgets

/**
 * Asks the home screen to redraw its widgets. The app writes; the widget is somebody
 * else's process, so it has to be told, and this keeps that knowledge out of the view
 * model.
 */
interface HomeWidgetRefresher {
    suspend fun refresh()
}

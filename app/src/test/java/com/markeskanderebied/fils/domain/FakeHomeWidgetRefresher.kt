package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.widgets.HomeWidgetRefresher

class FakeHomeWidgetRefresher : HomeWidgetRefresher {
    var refreshes = 0
    override suspend fun refresh() {
        refreshes++
    }
}

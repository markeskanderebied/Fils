package com.markeskanderebied.fils.domain.repository

import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.Settings
import com.markeskanderebied.fils.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** The user's choices about currency and theme, kept between launches. */
interface SettingsRepository {
    val settings: Flow<Settings>
    suspend fun setCurrency(currency: Currency)
    suspend fun setThemeMode(mode: ThemeMode)
}

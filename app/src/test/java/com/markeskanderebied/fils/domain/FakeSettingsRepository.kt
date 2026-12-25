package com.markeskanderebied.fils.domain

import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.Settings
import com.markeskanderebied.fils.domain.model.ThemeMode
import com.markeskanderebied.fils.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeSettingsRepository(
    initial: Settings = Settings()
) : SettingsRepository {

    private val state = MutableStateFlow(initial)

    override val settings: Flow<Settings> = state.asStateFlow()

    override suspend fun setCurrency(currency: Currency) {
        state.value = state.value.copy(currency = currency)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }
}

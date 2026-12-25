package com.markeskanderebied.fils.data.repository

import android.content.Context
import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.Settings
import com.markeskanderebied.fils.domain.model.ThemeMode
import com.markeskanderebied.fils.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Two choices do not need a database, so they live in the app's preferences file. The
 * flow is the source of truth while the app runs and the file is what survives a
 * restart, so nothing has to read the file twice.
 */
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context
) : SettingsRepository {

    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val state = MutableStateFlow(read())

    override val settings: Flow<Settings> = state.asStateFlow()

    override suspend fun setCurrency(currency: Currency) {
        preferences.edit().putString(KEY_CURRENCY, currency.name).apply()
        state.value = state.value.copy(currency = currency)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        preferences.edit().putString(KEY_THEME, mode.name).apply()
        state.value = state.value.copy(themeMode = mode)
    }

    private fun read(): Settings = Settings(
        currency = preferences.getString(KEY_CURRENCY, null)
            ?.let { name -> Currency.entries.firstOrNull { it.name == name } }
            ?: Currency.EGP,
        themeMode = preferences.getString(KEY_THEME, null)
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
            ?: ThemeMode.SYSTEM
    )

    private companion object {
        const val FILE_NAME = "settings"
        const val KEY_CURRENCY = "currency"
        const val KEY_THEME = "theme"
    }
}

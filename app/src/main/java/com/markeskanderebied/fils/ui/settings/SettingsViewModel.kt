package com.markeskanderebied.fils.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.Settings
import com.markeskanderebied.fils.domain.model.ThemeMode
import com.markeskanderebied.fils.domain.usecase.ObserveSettingsUseCase
import com.markeskanderebied.fils.domain.usecase.SetCurrencyUseCase
import com.markeskanderebied.fils.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The two choices the settings screen offers, read from and written to the store. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val setCurrency: SetCurrencyUseCase,
    private val setThemeMode: SetThemeModeUseCase
) : ViewModel() {

    val state: StateFlow<Settings> = observeSettings().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Settings()
    )

    fun chooseCurrency(currency: Currency) {
        viewModelScope.launch { setCurrency(currency) }
    }

    fun chooseTheme(mode: ThemeMode) {
        viewModelScope.launch { setThemeMode(mode) }
    }
}

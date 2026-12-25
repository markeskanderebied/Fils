package com.markeskanderebied.fils.ui

import com.markeskanderebied.fils.domain.FakeSettingsRepository
import com.markeskanderebied.fils.domain.model.Currency
import com.markeskanderebied.fils.domain.model.Settings
import com.markeskanderebied.fils.domain.model.ThemeMode
import com.markeskanderebied.fils.domain.usecase.ObserveSettingsUseCase
import com.markeskanderebied.fils.domain.usecase.SetCurrencyUseCase
import com.markeskanderebied.fils.domain.usecase.SetThemeModeUseCase
import com.markeskanderebied.fils.ui.settings.SettingsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModelFor(repository: FakeSettingsRepository) = SettingsViewModel(
        observeSettings = ObserveSettingsUseCase(repository),
        setCurrency = SetCurrencyUseCase(repository),
        setThemeMode = SetThemeModeUseCase(repository)
    )

    @Test
    fun `it starts on what is already stored`() = runTest {
        val repository = FakeSettingsRepository(
            Settings(currency = Currency.USD, themeMode = ThemeMode.DARK)
        )
        val viewModel = viewModelFor(repository)
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { }
        }
        advanceUntilIdle()

        assertEquals(Currency.USD, viewModel.state.value.currency)
        assertEquals(ThemeMode.DARK, viewModel.state.value.themeMode)
        collector.cancel()
    }

    @Test
    fun `choosing a currency keeps it and leaves the theme alone`() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = viewModelFor(repository)
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { }
        }
        advanceUntilIdle()

        viewModel.chooseCurrency(Currency.EUR)
        advanceUntilIdle()

        assertEquals(Currency.EUR, viewModel.state.value.currency)
        assertEquals(ThemeMode.SYSTEM, viewModel.state.value.themeMode)
        collector.cancel()
    }

    @Test
    fun `choosing a theme keeps it and leaves the currency alone`() = runTest {
        val repository = FakeSettingsRepository()
        val viewModel = viewModelFor(repository)
        val collector = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { }
        }
        advanceUntilIdle()

        viewModel.chooseTheme(ThemeMode.LIGHT)
        advanceUntilIdle()

        assertEquals(ThemeMode.LIGHT, viewModel.state.value.themeMode)
        assertEquals(Currency.EGP, viewModel.state.value.currency)
        collector.cancel()
    }
}

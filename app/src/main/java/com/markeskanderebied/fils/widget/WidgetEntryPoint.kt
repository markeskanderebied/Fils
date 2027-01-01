package com.markeskanderebied.fils.widget

import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import com.markeskanderebied.fils.domain.repository.ExchangeRateRepository
import com.markeskanderebied.fils.domain.repository.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun expenseRepository(): ExpenseRepository
    fun settingsRepository(): SettingsRepository
    fun exchangeRateRepository(): ExchangeRateRepository
}

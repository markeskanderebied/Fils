package com.markeskanderebied.fils.di

import com.markeskanderebied.fils.data.notifications.AndroidBudgetNotifier
import com.markeskanderebied.fils.data.repository.BudgetAlertRepositoryImpl
import com.markeskanderebied.fils.data.rates.HttpExchangeRateSource
import com.markeskanderebied.fils.data.widgets.GlanceWidgetRefresher
import com.markeskanderebied.fils.data.repository.BudgetRepositoryImpl
import com.markeskanderebied.fils.data.repository.ExchangeRateRepositoryImpl
import com.markeskanderebied.fils.data.repository.ExpenseRepositoryImpl
import com.markeskanderebied.fils.data.repository.SettingsRepositoryImpl
import com.markeskanderebied.fils.domain.notifications.BudgetNotifier
import com.markeskanderebied.fils.domain.repository.BudgetAlertRepository
import com.markeskanderebied.fils.domain.rates.ExchangeRateSource
import com.markeskanderebied.fils.domain.widgets.HomeWidgetRefresher
import com.markeskanderebied.fils.domain.repository.BudgetRepository
import com.markeskanderebied.fils.domain.repository.ExchangeRateRepository
import com.markeskanderebied.fils.domain.repository.ExpenseRepository
import com.markeskanderebied.fils.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindExpenseRepository(impl: ExpenseRepositoryImpl): ExpenseRepository

    @Binds
    @Singleton
    abstract fun bindBudgetRepository(impl: BudgetRepositoryImpl): BudgetRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindBudgetAlertRepository(impl: BudgetAlertRepositoryImpl): BudgetAlertRepository

    @Binds
    @Singleton
    abstract fun bindBudgetNotifier(impl: AndroidBudgetNotifier): BudgetNotifier

    @Binds
    @Singleton
    abstract fun bindExchangeRateRepository(impl: ExchangeRateRepositoryImpl): ExchangeRateRepository

    @Binds
    @Singleton
    abstract fun bindExchangeRateSource(impl: HttpExchangeRateSource): ExchangeRateSource

    @Binds
    @Singleton
    abstract fun bindHomeWidgetRefresher(impl: GlanceWidgetRefresher): HomeWidgetRefresher
}

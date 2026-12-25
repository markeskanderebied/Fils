package com.markeskanderebied.fils.di

import com.markeskanderebied.fils.data.repository.BudgetRepositoryImpl
import com.markeskanderebied.fils.data.repository.ExpenseRepositoryImpl
import com.markeskanderebied.fils.data.repository.SettingsRepositoryImpl
import com.markeskanderebied.fils.domain.repository.BudgetRepository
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
}

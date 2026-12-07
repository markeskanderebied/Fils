package com.markeskanderebied.fils.di

import android.content.Context
import androidx.room.Room
import com.markeskanderebied.fils.data.local.ExpenseDao
import com.markeskanderebied.fils.data.local.FilsDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FilsDatabase =
        Room.databaseBuilder(context, FilsDatabase::class.java, FilsDatabase.NAME).build()

    @Provides
    fun provideExpenseDao(database: FilsDatabase): ExpenseDao = database.expenseDao()
}

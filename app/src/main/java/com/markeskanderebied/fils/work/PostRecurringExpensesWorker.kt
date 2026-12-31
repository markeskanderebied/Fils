package com.markeskanderebied.fils.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.markeskanderebied.fils.domain.usecase.PostRecurringExpensesUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

/**
 * Runs [PostRecurringExpensesUseCase] in the background, so a repeat lands whether or
 * not the app is open. WorkManager keeps the schedule across reboots; the app asks for
 * a daily check and for one run as soon as it starts, which is what catches up a phone
 * that was off on the day itself.
 */
class PostRecurringExpensesWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            RecurringEntryPoint::class.java
        )
        return runCatching {
            entryPoint.postRecurringExpenses()()
            Result.success()
        }.getOrElse { Result.retry() }
    }
}

/** The one use case the worker needs, handed over without a Hilt worker factory. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface RecurringEntryPoint {
    fun postRecurringExpenses(): PostRecurringExpensesUseCase
}

/** The two pieces of work the app keeps alive. */
object RecurringWork {

    private const val PERIODIC_NAME = "post-recurring-expenses"
    private const val IMMEDIATE_NAME = "post-recurring-expenses-now"

    fun schedule(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<PostRecurringExpensesWorker>(1, TimeUnit.DAYS).build()
        )
        workManager.enqueueUniqueWork(
            IMMEDIATE_NAME,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<PostRecurringExpensesWorker>().build()
        )
    }
}

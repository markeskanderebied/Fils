package com.markeskanderebied.fils.data.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.markeskanderebied.fils.MainActivity
import com.markeskanderebied.fils.R
import com.markeskanderebied.fils.core.MoneyFormatter
import com.markeskanderebied.fils.core.labelRes
import com.markeskanderebied.fils.domain.model.Category
import com.markeskanderebied.fils.domain.notifications.BudgetNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * The budget alert as an Android notification: one channel of its own, the app's own
 * icon, and a tap that opens the list. Everything Android-specific about alerts lives
 * here, so the rule that decides when to speak stays testable off the phone.
 */
class AndroidBudgetNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) : BudgetNotifier {

    private val manager = NotificationManagerCompat.from(context)

    override fun canPost(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    override fun notifyOverBudget(
        category: Category,
        spentMinor: Long,
        budgetMinor: Long,
        currencyCode: String
    ): Boolean {
        if (!canPost()) return false
        ensureChannel()
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(context.getString(R.string.budget_alert_title, context.getString(category.labelRes())))
            .setContentText(
                context.getString(
                    R.string.budget_alert_text,
                    MoneyFormatter.format(spentMinor, currencyCode),
                    MoneyFormatter.format(budgetMinor, currencyCode)
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        return runCatching {
            manager.notify(NOTIFICATION_ID_BASE + category.ordinal, notification)
            true
        }.getOrDefault(false)
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.budget_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.budget_channel_description)
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "budget_alerts"
        const val NOTIFICATION_ID_BASE = 1000
    }
}

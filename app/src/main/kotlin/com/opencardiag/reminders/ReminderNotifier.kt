package com.opencardiag.reminders

import android.Manifest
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
import com.opencardiag.MainActivity
import com.opencardiag.R
import com.opencardiag.data.LanguageSettings
import com.opencardiag.garage.DueStatus
import com.opencardiag.garage.Reminder
import com.opencardiag.garage.ServiceType
import com.opencardiag.ui.Section
import com.opencardiag.ui.services.ServiceArt

/** Posts the service reminder notification. One notification lists every service that needs attention. */
object ReminderNotifier {
    private const val CHANNEL_ID = "service_reminders"
    private const val NOTIFICATION_ID = 1001
    private const val MAX_LINES = 5

    /** Android 13+ asks the user; older versions allow notifications unless the user blocked them. */
    fun canNotify(context: Context): Boolean {
        val granted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Creating the channel again is harmless and refreshes its name after a language change. */
    fun createChannel(context: Context) {
        val localized = LanguageSettings.localize(context)
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = localized.getString(R.string.reminder_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Returns false when notifications are not allowed; the caller then keeps the reminders for later. */
    fun show(
        context: Context,
        reminders: List<Reminder>,
    ): Boolean {
        if (reminders.isEmpty() || !canNotify(context)) return false
        createChannel(context)
        val localized = LanguageSettings.localize(context)
        val lines = reminders.map { line(localized, it) }
        val title = localized.resources.getQuantityString(R.plurals.reminder_title, reminders.size, reminders.size)
        val style = NotificationCompat.InboxStyle().setBigContentTitle(title)
        lines.take(MAX_LINES).forEach(style::addLine)
        if (lines.size > MAX_LINES) style.setSummaryText(localized.getString(R.string.reminder_more))
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_build)
                .setContentTitle(title)
                .setContentText(lines.first())
                .setStyle(style)
                .setContentIntent(openServices(context))
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .build()
        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post.
            false
        }
    }

    private fun line(
        context: Context,
        reminder: Reminder,
    ): String {
        val plan = reminder.due.plan
        val service =
            plan.customName?.takeIf { plan.type == ServiceType.CUSTOM && it.isNotBlank() }
                ?: context.getString(ServiceArt.name(plan.type))
        val status =
            context.getString(
                if (reminder.due.status == DueStatus.OVERDUE) R.string.status_overdue else R.string.status_soon,
            )
        return context.getString(R.string.reminder_line, service, reminder.vehicle.name, status)
    }

    private fun openServices(context: Context): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_SECTION, Section.SERVICES.name)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

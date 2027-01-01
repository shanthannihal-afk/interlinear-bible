package org.openinterlinear.bible.notify

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.openinterlinear.bible.AppLanguage
import org.openinterlinear.bible.MainActivity
import org.openinterlinear.bible.R
import org.openinterlinear.bible.data.PlanState
import org.openinterlinear.bible.data.ReadingPlan
import org.openinterlinear.bible.data.today

/**
 * The optional daily reading reminder: an inexact daily alarm (no exact-alarm
 * permission needed) that posts one notification. Nothing leaves the phone.
 */
object Reminders {
    private const val CHANNEL = "reading"
    private const val NOTIFICATION_ID = 1
    const val EXTRA_OPEN = "open"

    /**
     * Sets the next reminder. A one-off alarm with a 30-minute window (a daily repeating
     * alarm may be delivered many hours late); each reminder sets the following one.
     */
    fun schedule(context: Context, minutesAfterMidnight: Int) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(minutesAfterMidnight / 60, minutesAfterMidnight % 60)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val millis = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        alarms(context).setWindow(AlarmManager.RTC_WAKEUP, millis, WINDOW, alarmIntent(context))
    }

    private const val WINDOW = 30 * 60 * 1000L

    fun cancel(context: Context) = alarms(context).cancel(alarmIntent(context))

    /** Whether a reminder would be seen: Android 13+ asks the reader first, and anyone can switch them off in settings. */
    fun allowed(context: Context) = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    private fun alarms(context: Context) = context.getSystemService(AlarmManager::class.java)

    private fun alarmIntent(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** The plan as saved by UserStore (read directly: the receiver may run without the app's UI). */
    fun savedPlan(context: Context): PlanState {
        val prefs = context.getSharedPreferences("plan", Context.MODE_PRIVATE)
        val start = prefs.getLong("start", Long.MIN_VALUE)
        return PlanState(
            planId = prefs.getString("planId", null),
            start = if (start == Long.MIN_VALUE) null else LocalDate.ofEpochDay(start),
            reminder = prefs.getBoolean("reminder", false),
            reminderAt = prefs.getInt("reminderAt", 7 * 60),
        )
    }

    fun notify(outside: Context) {
        val context = AppLanguage.wrap(outside) // in the language of the app
        val state = savedPlan(context)
        val plan = ReadingPlan.byId(state.planId) ?: return
        val day = state.today() ?: return
        if (!state.reminder || day > plan.days || !allowed(context)) return

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN, "plans").addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val chapters = plan.schedule[day - 1].size
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_book)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(context.getString(R.string.reminder_text, day, plan.days, chapters, context.getString(plan.title)))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // checked by allowed() above
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

/** Fired once a day by the alarm: show today's reading and set tomorrow's reminder. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.notify(context)
        val state = Reminders.savedPlan(context)
        if (state.reminder && state.planId != null) Reminders.schedule(context, state.reminderAt)
    }
}

/** Alarms are cleared when the phone restarts; set the reminder again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val state = Reminders.savedPlan(context)
        if (state.reminder && state.planId != null) Reminders.schedule(context, state.reminderAt)
    }
}

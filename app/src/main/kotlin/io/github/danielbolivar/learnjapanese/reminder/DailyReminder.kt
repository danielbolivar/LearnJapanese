package io.github.danielbolivar.learnjapanese.reminder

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
import io.github.danielbolivar.learnjapanese.MainActivity
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.data.FinishedLessonDayProgress
import io.github.danielbolivar.learnjapanese.data.DayProgress
import io.github.danielbolivar.learnjapanese.data.DeviceLearnerStore
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * One gentle notification a day at the learner's chosen time, only if today isn't done yet.
 * An inexact alarm is enough (a few minutes late is fine) and needs no special permission.
 */
object DailyReminder {
    private const val CHANNEL = "daily_reminder"
    private const val NOTIFICATION_ID = 1

    /** Sets the next alarm from the saved settings, or cancels it when the reminder is off. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context)
        alarms.cancel(pending)
        val reminder = ReminderSettings(context).get()
        if (!reminder.enabled) return
        // A minute of margin so an alarm that fires a little early never schedules itself again for today.
        val next = reminder.nextAfter(ZonedDateTime.now().plusMinutes(1))
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending)
    }

    /** Called when the alarm fires. Blocking: reads the learner store. */
    fun remindIfNeeded(context: Context, progress: DayProgress = FinishedLessonDayProgress(DeviceLearnerStore(context))) {
        val reminder = ReminderSettings(context).get()
        if (!reminder.enabled) return
        if (progress.isDone(LocalDate.now())) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.reminder_title))
            .setContentText(
                reminder.anchor?.let { context.getString(R.string.reminder_text_anchor, context.getString(it.label)) }
                    ?: context.getString(R.string.reminder_text),
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

/** The alarm itself: remind if needed, then set tomorrow's alarm. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        Thread {
            try {
                DailyReminder.remindIfNeeded(app)
                DailyReminder.schedule(app)
            } finally {
                result.finish()
            }
        }.start()
    }
}

/** Alarms don't survive a reboot, an app update or a clock change: set them again. */
class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        DailyReminder.schedule(context.applicationContext)
        EveningReview.schedule(context.applicationContext)
    }
}

/** How the anchor is named in a sentence ("after breakfast"). */
val Anchor.label: Int
    get() = when (this) {
        Anchor.Breakfast -> R.string.anchor_breakfast
        Anchor.Commute -> R.string.anchor_commute
        Anchor.Lunch -> R.string.anchor_lunch
        Anchor.AfterWork -> R.string.anchor_after_work
        Anchor.Dinner -> R.string.anchor_dinner
        Anchor.BeforeBed -> R.string.anchor_before_bed
    }

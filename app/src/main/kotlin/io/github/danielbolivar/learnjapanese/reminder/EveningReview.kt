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
import io.github.danielbolivar.learnjapanese.data.DayProgress
import io.github.danielbolivar.learnjapanese.data.DeviceLearnerStore
import io.github.danielbolivar.learnjapanese.data.FinishedLessonDayProgress
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * The optional evening mini-review: off by default; when on, one note at [TIME], only on days the learner already
 * did a lesson, offering a short lesson before sleep. Practice with sleep between sessions is remembered better
 * (Mazza et al. 2016). It never nags on a day with no lesson: the daily reminder covers that.
 */
object EveningReview {
    val TIME: LocalTime = LocalTime.of(21, 30)
    private const val CHANNEL = "evening_review"
    private const val NOTIFICATION_ID = 2
    private const val KEY = "evening_review"

    fun isOn(context: Context): Boolean = prefs(context).getBoolean(KEY, false)

    fun set(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(KEY, on).apply()
        schedule(context)
    }

    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context)
        alarms.cancel(pending)
        if (!isOn(context)) return
        val next = Reminder(enabled = true, time = TIME).nextAfter(ZonedDateTime.now().plusMinutes(1))
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pending)
    }

    /** Called when the alarm fires. Blocking: reads the learner store. */
    fun remindIfNeeded(context: Context, progress: DayProgress = FinishedLessonDayProgress(DeviceLearnerStore(context))) {
        if (!isOn(context) || !progress.isDone(LocalDate.now())) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.evening_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = android.app.Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.evening_title))
            .setContentText(context.getString(R.string.evening_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun prefs(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        1,
        Intent(context, EveningReviewReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

/** The evening alarm: note if needed, then set tomorrow's. */
class EveningReviewReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        val app = context.applicationContext
        Thread {
            try {
                EveningReview.remindIfNeeded(app)
                EveningReview.schedule(app)
            } finally {
                result.finish()
            }
        }.start()
    }
}

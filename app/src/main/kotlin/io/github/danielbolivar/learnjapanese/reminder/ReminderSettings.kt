package io.github.danielbolivar.learnjapanese.reminder

import android.content.Context
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * A moment of the learner's day the lesson is tied to ("after breakfast"): an implementation intention, which
 * makes doing a planned thing much more likely (Gollwitzer & Sheeran 2006). [time] is the suggested reminder time.
 */
enum class Anchor(val time: LocalTime) {
    Breakfast(LocalTime.of(8, 0)),
    Commute(LocalTime.of(8, 30)),
    Lunch(LocalTime.of(13, 30)),
    AfterWork(LocalTime.of(18, 30)),
    Dinner(LocalTime.of(20, 30)),
    BeforeBed(LocalTime.of(22, 0)),
}

/**
 * The daily reminder: off by default; when on, one gentle notification at [time]. [anchor] is the moment of the
 * day the learner chose for it, if any; the notification names it.
 */
data class Reminder(val enabled: Boolean = false, val time: LocalTime = DEFAULT_TIME, val anchor: Anchor? = null) {
    /** The next moment to remind, strictly after [now]: today at [time] if still ahead, else tomorrow. */
    fun nextAfter(now: ZonedDateTime): ZonedDateTime {
        val today = now.toLocalDate().atTime(time).atZone(now.zone)
        return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(time).atZone(now.zone)
    }

    companion object {
        val DEFAULT_TIME: LocalTime = LocalTime.of(20, 0)
    }
}

/** Saved with the other settings, so Android's backup brings it to a new phone too. */
class ReminderSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun get(): Reminder {
        val minutes = prefs.getInt(KEY_MINUTES, Reminder.DEFAULT_TIME.hour * 60 + Reminder.DEFAULT_TIME.minute)
        return Reminder(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            time = LocalTime.of((minutes / 60).coerceIn(0, 23), (minutes % 60).coerceIn(0, 59)),
            anchor = Anchor.entries.firstOrNull { it.name == prefs.getString(KEY_ANCHOR, null) },
        )
    }

    fun set(reminder: Reminder) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, reminder.enabled)
            .putInt(KEY_MINUTES, reminder.time.hour * 60 + reminder.time.minute)
            .putString(KEY_ANCHOR, reminder.anchor?.name)
            .apply()
    }

    private companion object {
        const val KEY_ENABLED = "reminder_enabled"
        const val KEY_MINUTES = "reminder_minutes"
        const val KEY_ANCHOR = "reminder_anchor"
    }
}

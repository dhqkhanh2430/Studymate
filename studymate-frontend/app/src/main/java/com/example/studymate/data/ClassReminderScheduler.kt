package com.example.studymate.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.time.DayOfWeek
import java.util.Calendar
import java.util.Locale

object ClassReminderScheduler {

    const val EXTRA_CLASS_ID = "extra_class_id"
    const val EXTRA_CLASS_NAME = "extra_class_name"
    const val EXTRA_SUBJECT = "extra_subject"
    const val EXTRA_TIME = "extra_time"
    const val EXTRA_REMINDER_STR = "extra_reminder_str"
    const val EXTRA_DAY_OF_WEEK = "extra_day_of_week"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"
    const val EXTRA_REMINDER_MINS = "extra_reminder_mins"

    fun parseReminderMinutes(reminderStr: String): Int {
        val lower = reminderStr.lowercase(Locale.ENGLISH)
        return when {
            lower.contains("5 min") || lower.contains("5m") -> 5
            lower.contains("10 min") || lower.contains("10m") -> 10
            lower.contains("15 min") || lower.contains("15m") -> 15
            lower.contains("30 min") || lower.contains("30m") -> 30
            lower.contains("1 hour") || lower.contains("60 min") -> 60
            else -> 10
        }
    }

    fun parseStartTime(timeStr: String): Pair<Int, Int> {
        val firstPart = timeStr.split("–", "-").firstOrNull()?.trim() ?: "10:00"
        val parts = firstPart.split(":")
        val h = parts.getOrNull(0)?.trim()?.toIntOrNull() ?: 10
        val m = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
        return Pair(h, m)
    }

    fun scheduleClassReminder(
        context: Context,
        classId: String,
        className: String,
        subjectName: String,
        timeStr: String,
        daysOfWeek: List<Int>,
        reminderStr: String
    ) {
        val reminderMins = parseReminderMinutes(reminderStr)
        val (startHour, startMinute) = parseStartTime(timeStr)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        for (dayOfWeek in daysOfWeek) {
            val triggerAtMillis = calculateNextTriggerMillis(dayOfWeek, startHour, startMinute, reminderMins)
            val requestCode = generateRequestCode(classId, dayOfWeek)

            val intent = Intent(context, ClassReminderReceiver::class.java).apply {
                putExtra(EXTRA_CLASS_ID, classId)
                putExtra(EXTRA_CLASS_NAME, className)
                putExtra(EXTRA_SUBJECT, subjectName)
                putExtra(EXTRA_TIME, timeStr)
                putExtra(EXTRA_REMINDER_STR, reminderStr)
                putExtra(EXTRA_DAY_OF_WEEK, dayOfWeek)
                putExtra(EXTRA_HOUR, startHour)
                putExtra(EXTRA_MINUTE, startMinute)
                putExtra(EXTRA_REMINDER_MINS, reminderMins)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                        )
                    }
                } else {
                    alarmManager.set(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
                Log.d("ClassReminderScheduler", "Scheduled reminder for class $className on day $dayOfWeek at $triggerAtMillis")
            } catch (e: Exception) {
                Log.e("ClassReminderScheduler", "Failed to schedule alarm for $className", e)
            }
        }
    }

    fun cancelClassReminder(context: Context, classId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (dayOfWeek in 1..7) {
            val requestCode = generateRequestCode(classId, dayOfWeek)
            val intent = Intent(context, ClassReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun calculateNextTriggerMillis(
        dayOfWeek: Int, // 1 = Monday, 7 = Sunday
        hour: Int,
        minute: Int,
        reminderMinutes: Int
    ): Long {
        val cal = Calendar.getInstance()
        val nowMillis = cal.timeInMillis

        // Calendar DAY_OF_WEEK: Sunday = 1, Monday = 2 ... Saturday = 7
        val calendarDayOfWeek = when (dayOfWeek) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            7 -> Calendar.SUNDAY
            else -> Calendar.MONDAY
        }

        cal.set(Calendar.DAY_OF_WEEK, calendarDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        cal.add(Calendar.MINUTE, -reminderMinutes)

        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 7)
        }

        return cal.timeInMillis
    }

    private fun generateRequestCode(classId: String, dayOfWeek: Int): Int {
        return (classId.hashCode() and 0x7FFFFFFF) / 10 * 10 + dayOfWeek
    }
}

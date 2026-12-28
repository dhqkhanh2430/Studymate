package com.example.studymate.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.studymate.ui.screens.StudyMateNotifier

class ClassReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        val classId = intent.getStringExtra(ClassReminderScheduler.EXTRA_CLASS_ID) ?: return
        val className = intent.getStringExtra(ClassReminderScheduler.EXTRA_CLASS_NAME) ?: "Class"
        val subjectName = intent.getStringExtra(ClassReminderScheduler.EXTRA_SUBJECT) ?: ""
        val timeStr = intent.getStringExtra(ClassReminderScheduler.EXTRA_TIME) ?: ""
        val reminderStr = intent.getStringExtra(ClassReminderScheduler.EXTRA_REMINDER_STR) ?: "10 min before"
        val dayOfWeek = intent.getIntExtra(ClassReminderScheduler.EXTRA_DAY_OF_WEEK, 1)

        Log.d("ClassReminderReceiver", "Alarm triggered for class: $className ($subjectName) at $timeStr")

        val notiTitle = "Upcoming Class: $className"
        val notiSubtitle = if (subjectName.isNotBlank()) "$subjectName · $timeStr ($reminderStr)" else "$timeStr ($reminderStr)"

        StudyMateNotifier.sendDeadlineNotification(
            context = context,
            notificationId = (classId.hashCode() and 0x7FFFFFFF) + dayOfWeek,
            title = notiTitle,
            subtitle = notiSubtitle
        )

        // Reschedule for next week (7 days later)
        ClassReminderScheduler.scheduleClassReminder(
            context = context,
            classId = classId,
            className = className,
            subjectName = subjectName,
            timeStr = timeStr,
            daysOfWeek = listOf(dayOfWeek),
            reminderStr = reminderStr
        )
    }
}

package com.example.studymate.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClassBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            Log.d("ClassBootReceiver", "Device boot completed, rescheduling class reminders...")

            val prefs = context.getSharedPreferences("studymate_prefs", Context.MODE_PRIVATE)
            val savedToken = prefs.getString("auth_token", null).orEmpty()
            if (savedToken.isBlank()) return

            CoroutineScope(Dispatchers.IO).launch {
                ClassApiClient.listClasses(savedToken).onSuccess { classes ->
                    for (c in classes) {
                        if (c.daysOfWeek.isNotEmpty()) {
                            ClassReminderScheduler.scheduleClassReminder(
                                context = context,
                                classId = c.classId,
                                className = c.className.ifBlank { c.subjectName },
                                subjectName = c.subjectName,
                                timeStr = c.time,
                                daysOfWeek = c.daysOfWeek,
                                reminderStr = "10 min before"
                            )
                        }
                    }
                }
            }
        }
    }
}

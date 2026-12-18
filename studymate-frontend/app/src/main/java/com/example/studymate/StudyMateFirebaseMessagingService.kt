package com.example.studymate

import android.util.Log
import com.example.studymate.ui.screens.StudyMateNotifier
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class StudyMateFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("FCM_SYNC", "New token: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Task Reminder"
        val body = message.notification?.body ?: message.data["body"] ?: "You have an upcoming task due soon!"

        StudyMateNotifier.sendDeadlineNotification(
            context = applicationContext,
            notificationId = System.currentTimeMillis().toInt(),
            title = title,
            subtitle = body
        )
    }
}

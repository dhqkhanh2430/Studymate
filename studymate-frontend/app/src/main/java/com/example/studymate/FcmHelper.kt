// Set package name
package com.example.studymate

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object FcmHelper {
    // Set backend URL
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"

    fun syncToken(activity: Activity, accessToken: String?) {
        if (accessToken.isNullOrBlank()) {
            Log.w("FCM_SYNC", "Missing accessToken")
            return
        }

        // Request notification permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                activity,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        // Get FCM token
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.e("FCM_SYNC", "Failed to get FCM token", task.exception)
                return@addOnCompleteListener
            }

            val fcmToken = task.result
            Log.d("FCM_SYNC", "FCM Token: $fcmToken")
            sendTokenToBackend(accessToken, fcmToken)
        }
    }

    // Send token to server
    private fun sendTokenToBackend(accessToken: String, fcmToken: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = URL("$BASE_URL/api/reminders/fcm-token")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    doOutput = true
                    connectTimeout = 15000
                    readTimeout = 15000
                }

                val payload = JSONObject().apply {
                    put("token", fcmToken)
                    put("deviceType", "android")
                }.toString()

                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                Log.d("FCM_SYNC", "Server response ($code): $body")
            } catch (e: Exception) {
                Log.e("FCM_SYNC", "Error sending token", e)
            }
        }
    }
}
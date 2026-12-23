package com.example.studymate.data

import android.content.Context
import org.json.JSONObject

data class StreakInfo(
    val currentStreak: Int = 5,
    val longestStreak: Int = 5,
    val lastLoginDate: String = ""
)

data class AuthUser(
    val userId: String = "",
    val email: String = "",
    val username: String = "",
    val fullName: String = ""
)

data class PersistedSession(
    val token: String = "",
    val user: AuthUser? = null,
    val streak: StreakInfo? = null
)

object AuthSessionStore {
    private const val PREFS_NAME = "studymate_auth_prefs"
    private const val KEY_TOKEN = "auth_token"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_EMAIL = "email"
    private const val KEY_USERNAME = "username"
    private const val KEY_FULL_NAME = "full_name"
    private const val KEY_CURRENT_STREAK = "current_streak"
    private const val KEY_LONGEST_STREAK = "longest_streak"
    private const val KEY_LAST_LOGIN_DATE = "last_login_date"

    fun parseSessionFromJson(jsonString: String): PersistedSession? {
        return try {
            val root = JSONObject(jsonString)
            val sessionObj = root.optJSONObject("session")
            val token = sessionObj?.optString("token")
                ?: root.optString("token", root.optString("accessToken", ""))
            if (token.isBlank()) return null

            val userObj = root.optJSONObject("user")
            val user = if (userObj != null) {
                AuthUser(
                    userId = userObj.optString("userId", userObj.optString("id", "")),
                    email = userObj.optString("email", ""),
                    username = userObj.optString("username", ""),
                    fullName = userObj.optString("fullName", "")
                )
            } else null

            val streakObj = root.optJSONObject("streak")
            val streak = if (streakObj != null) {
                StreakInfo(
                    currentStreak = streakObj.optInt("currentStreak", 1),
                    longestStreak = streakObj.optInt("longestStreak", 1),
                    lastLoginDate = streakObj.optString("lastLoginDate", "")
                )
            } else null

            PersistedSession(token = token, user = user, streak = streak)
        } catch (_: Exception) {
            null
        }
    }

    fun saveFromJson(context: Context, jsonString: String): PersistedSession? {
        return try {
            val session = parseSessionFromJson(jsonString) ?: return null
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_TOKEN, session.token)
                .putString(KEY_USER_ID, session.user?.userId.orEmpty())
                .putString(KEY_EMAIL, session.user?.email.orEmpty())
                .putString(KEY_USERNAME, session.user?.username.orEmpty())
                .putString(KEY_FULL_NAME, session.user?.fullName.orEmpty())
                .putInt(KEY_CURRENT_STREAK, session.streak?.currentStreak ?: 5)
                .putInt(KEY_LONGEST_STREAK, session.streak?.longestStreak ?: 5)
                .putString(KEY_LAST_LOGIN_DATE, session.streak?.lastLoginDate.orEmpty())
                .apply()

            session
        } catch (_: Exception) {
            null
        }
    }

    fun load(context: Context): PersistedSession? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        if (token.isBlank()) return null

        val user = AuthUser(
            userId = prefs.getString(KEY_USER_ID, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            username = prefs.getString(KEY_USERNAME, "").orEmpty(),
            fullName = prefs.getString(KEY_FULL_NAME, "").orEmpty()
        )
        val streak = StreakInfo(
            currentStreak = prefs.getInt(KEY_CURRENT_STREAK, 5),
            longestStreak = prefs.getInt(KEY_LONGEST_STREAK, 5),
            lastLoginDate = prefs.getString(KEY_LAST_LOGIN_DATE, "").orEmpty()
        )
        return PersistedSession(token = token, user = user, streak = streak)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}

package com.example.studymate

import android.content.Context
import android.content.SharedPreferences
import com.example.studymate.data.AuthSessionStore
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.*
import org.junit.Test

class AuthSessionStoreTest {

    @Test
    fun parseSessionFromJson_validJson_returnsPersistedSession() {
        val json = """
            {
                "valid": true,
                "session": {
                    "token": "test_token_123",
                    "expiresAt": "2026-12-31T23:59:59Z"
                },
                "user": {
                    "userId": "usr_1",
                    "email": "hung@studymate.com",
                    "username": "hung_nv",
                    "fullName": "Nguyen Van Hung"
                },
                "streak": {
                    "currentStreak": 5,
                    "longestStreak": 10,
                    "lastLoginDate": "2026-12-15"
                }
            }
        """.trimIndent()

        val session = AuthSessionStore.parseSessionFromJson(json)
        assertNotNull(session)
        assertEquals("test_token_123", session?.token)
        assertEquals("usr_1", session?.user?.userId)
        assertEquals("hung@studymate.com", session?.user?.email)
        assertEquals("hung_nv", session?.user?.username)
        assertEquals("Nguyen Van Hung", session?.user?.fullName)
        assertEquals(5, session?.streak?.currentStreak)
        assertEquals(10, session?.streak?.longestStreak)
        assertEquals("2026-12-15", session?.streak?.lastLoginDate)
    }

    @Test
    fun saveFromJson_validContext_savesAndReturnsSession() {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)

        every { context.getSharedPreferences("studymate_auth_prefs", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor

        val json = """
            {
                "token": "token_abc",
                "user": { "userId": "usr_2", "email": "test@m.com", "username": "u2", "fullName": "Full" },
                "streak": { "currentStreak": 2, "longestStreak": 4, "lastLoginDate": "2026-12-10" }
            }
        """.trimIndent()

        val session = AuthSessionStore.saveFromJson(context, json)
        assertNotNull(session)
        assertEquals("token_abc", session?.token)
        verify { editor.putString("auth_token", "token_abc") }
    }

    @Test
    fun load_existingToken_returnsPersistedSession() {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>(relaxed = true)

        every { context.getSharedPreferences("studymate_auth_prefs", Context.MODE_PRIVATE) } returns prefs
        every { prefs.getString("auth_token", null) } returns "valid_token_xyz"
        every { prefs.getString("user_id", "") } returns "usr_99"
        every { prefs.getString("email", "") } returns "user99@test.com"
        every { prefs.getString("username", "") } returns "user99"
        every { prefs.getString("full_name", "") } returns "User NinetyNine"
        every { prefs.getInt("current_streak", 1) } returns 3
        every { prefs.getInt("longest_streak", 1) } returns 7
        every { prefs.getString("last_login_date", "") } returns "2026-12-14"

        val session = AuthSessionStore.load(context)
        assertNotNull(session)
        assertEquals("valid_token_xyz", session?.token)
        assertEquals("usr_99", session?.user?.userId)
    }

    @Test
    fun load_noToken_returnsNull() {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>()

        every { context.getSharedPreferences("studymate_auth_prefs", Context.MODE_PRIVATE) } returns prefs
        every { prefs.getString("auth_token", null) } returns null

        val session = AuthSessionStore.load(context)
        assertNull(session)
    }

    @Test
    fun clear_clearsPreferences() {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)

        every { context.getSharedPreferences("studymate_auth_prefs", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor
        every { editor.clear() } returns editor

        AuthSessionStore.clear(context)
        verify { editor.clear() }
    }
}

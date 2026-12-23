package com.example.studymate

import com.example.studymate.data.AuthSessionStore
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
    fun parseSessionFromJson_nestedTaskFormat_returnsPersistedSession() {
        val json = """
            {
                "token": "token_abc",
                "expiresAt": "2026-12-31T23:59:59Z",
                "userId": "usr_2",
                "email": "user2@test.com",
                "username": "user2",
                "fullName": "User Two"
            }
        """.trimIndent()

        val session = AuthSessionStore.parseSessionFromJson(json)
        assertNotNull(session)
        assertEquals("token_abc", session?.token)
    }

    @Test
    fun parseSessionFromJson_accessTokenWithUser_returnsPersistedSession() {
        val json = """
            {
                "accessToken": "tok_access_1",
                "user": { "id": "usr_id_only", "email": "a@b.com", "username": "u1", "fullName": "Full Name" }
            }
        """.trimIndent()

        val session = AuthSessionStore.parseSessionFromJson(json)
        assertNotNull(session)
        assertEquals("tok_access_1", session?.token)
        assertEquals("usr_id_only", session?.user?.userId)
    }

    @Test
    fun parseSessionFromJson_blankToken_returnsNull() {
        val json = """{ "token": "   " }"""
        val session = AuthSessionStore.parseSessionFromJson(json)
        assertNull(session)
    }

    @Test
    fun parseSessionFromJson_invalidJson_returnsNull() {
        val session = AuthSessionStore.parseSessionFromJson("invalid_json_string")
        assertNull(session)
    }

    @Test
    fun parseSessionFromJson_emptyJson_returnsNull() {
        val session = AuthSessionStore.parseSessionFromJson("{}")
        assertNull(session)
    }
}

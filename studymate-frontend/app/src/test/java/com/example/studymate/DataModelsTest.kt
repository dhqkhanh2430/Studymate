package com.example.studymate

import androidx.compose.ui.graphics.Color
import com.example.studymate.data.AuthUser
import com.example.studymate.data.GroupDto
import com.example.studymate.data.PersistedSession
import com.example.studymate.data.StreakInfo
import com.example.studymate.data.StudyGroupItemUi
import com.example.studymate.data.SubjectDto
import com.example.studymate.data.SubjectItemUi
import com.example.studymate.data.TaskCountsDto
import com.example.studymate.data.TaskDto
import com.example.studymate.data.UpcomingTasksResponseDto
import com.example.studymate.data.toStudyGroupItemUi
import com.example.studymate.data.toSubjectItemUi
import org.junit.Assert.*
import org.junit.Test

class DataModelsTest {

    @Test
    fun authUser_fullCoverage() {
        val user1 = AuthUser("u1", "a@b.com", "user1", "User One")
        val user2 = AuthUser("u1", "a@b.com", "user1", "User One")
        val user3 = AuthUser("u2", "a@b.com", "user1", "User One")
        val defaultUser = AuthUser()

        assertEquals("u1", user1.userId)
        assertEquals("a@b.com", user1.email)
        assertEquals("user1", user1.username)
        assertEquals("User One", user1.fullName)
        assertEquals(user1, user2)
        assertNotEquals(user1, user3)
        assertNotEquals(user1, "not_a_user")
        assertEquals(user1.hashCode(), user2.hashCode())
        assertTrue(user1.toString().contains("u1"))
        assertEquals("", defaultUser.userId)

        val copyUser = user1.copy(userId = "u99")
        assertEquals("u99", copyUser.userId)
    }

    @Test
    fun streakInfo_fullCoverage() {
        val s1 = StreakInfo(3, 5, "2026-12-15")
        val s2 = StreakInfo(3, 5, "2026-12-15")
        val s3 = StreakInfo(1, 1, "2026-12-10")
        val defaultStreak = StreakInfo()

        assertEquals(3, s1.currentStreak)
        assertEquals(5, s1.longestStreak)
        assertEquals("2026-12-15", s1.lastLoginDate)
        assertEquals(s1, s2)
        assertNotEquals(s1, s3)
        assertNotEquals(s1, "not_a_streak")
        assertEquals(s1.hashCode(), s2.hashCode())
        assertTrue(s1.toString().contains("2026-12-15"))
        assertEquals(1, defaultStreak.currentStreak)

        val copyStreak = s1.copy(currentStreak = 99)
        assertEquals(99, copyStreak.currentStreak)
    }

    @Test
    fun persistedSession_fullCoverage() {
        val u = AuthUser("u1", "a@b.com", "user1", "User One")
        val s = StreakInfo(1, 1, "2026-12-15")
        val sess1 = PersistedSession("token_1", u, s)
        val sess2 = PersistedSession("token_1", u, s)
        val sess3 = PersistedSession("token_2", u, s)
        val defaultSess = PersistedSession()

        assertEquals("token_1", sess1.token)
        assertEquals(u, sess1.user)
        assertEquals(s, sess1.streak)
        assertEquals(sess1, sess2)
        assertNotEquals(sess1, sess3)
        assertNotEquals(sess1, "not_a_session")
        assertEquals(sess1.hashCode(), sess2.hashCode())
        assertTrue(sess1.toString().contains("token_1"))
        assertEquals("", defaultSess.token)

        val copySess = sess1.copy(token = "token_99")
        assertEquals("token_99", copySess.token)
    }

    @Test
    fun subjectItemUi_and_groupItemUi_coverage() {
        val subUi = SubjectItemUi("sub1", "Math", "5 tasks", Color.Red, Color.Blue)
        assertEquals("sub1", subUi.id)
        assertEquals("Math", subUi.name)
        assertEquals("5 tasks", subUi.taskCountText)
        assertNotNull(subUi.toString())

        val grpUi = StudyGroupItemUi("grp1", "Group 1", "3 members", "G1")
        assertEquals("grp1", grpUi.id)
        assertEquals("Group 1", grpUi.name)
        assertEquals("3 members", grpUi.membersText)
        assertEquals("G1", grpUi.badgeText)
        assertNotNull(grpUi.toString())
    }

    @Test
    fun toSubjectItemUi_withEmptyCounts_returnsDescriptionOrFallback() {
        val dto = SubjectDto(
            subjectId = "s1",
            name = "Physics",
            colorHex = "INVALID_COLOR",
            description = "Physics desc",
            totalCount = 0,
            pendingCount = 0
        )
        val ui = dto.toSubjectItemUi()
        assertEquals("s1", ui.id)
        assertEquals("Physics", ui.name)
        assertEquals("Physics desc", ui.taskCountText)
    }

    @Test
    fun toSubjectItemUi_withEmptyDescription_returnsFallbackZeroTasks() {
        val dto = SubjectDto(
            subjectId = "s2",
            name = "Chemistry",
            colorHex = "#2E7D32",
            description = "",
            totalCount = 0,
            pendingCount = 0
        )
        val ui = dto.toSubjectItemUi()
        assertEquals("0 tasks", ui.taskCountText)
    }

    @Test
    fun toStudyGroupItemUi_withEmptyInviteCode_usesNameFallback() {
        val dto = GroupDto(
            groupId = "g1",
            name = "Algorithms",
            subjectId = null,
            subjectName = null,
            subjectColor = null,
            inviteCode = "",
            leaderId = "u1",
            role = "MEMBER",
            memberCount = 2,
            members = emptyList(),
            pendingTaskCount = 0,
            totalTaskCount = 0,
            createdAt = ""
        )
        val ui = dto.toStudyGroupItemUi()
        assertEquals("AL", ui.badgeText)
        assertEquals("2 member(s)", ui.membersText)
    }

    @Test
    fun taskDto_and_upcoming_coverage() {
        val task = TaskDto("t1", "s1", "Math", "#8A00FF", "Title", "2026-12-25", "Note", "high", false, null, 2)
        assertEquals("t1", task.taskId)
        assertEquals(2, task.daysRemaining)

        val counts = TaskCountsDto(1, 2, 3, 4)
        assertEquals(1, counts.overdue)

        val resp = UpcomingTasksResponseDto("2026-12-15", counts, listOf(task), emptyList(), emptyList(), emptyList())
        assertEquals("2026-12-15", resp.localDate)
    }
}

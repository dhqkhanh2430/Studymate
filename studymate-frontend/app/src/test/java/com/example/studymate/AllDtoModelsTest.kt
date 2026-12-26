package com.example.studymate

import com.example.studymate.data.ClassDto
import com.example.studymate.data.FocusHistoryResponseDto
import com.example.studymate.data.FocusSessionDto
import com.example.studymate.data.GroupDto
import com.example.studymate.data.GroupMemberDto
import com.example.studymate.data.GroupSubjectDto
import com.example.studymate.data.GroupTaskAssigneeDto
import com.example.studymate.data.GroupTaskDto
import com.example.studymate.data.PostCommentDto
import com.example.studymate.data.PostGroupOptionDto
import com.example.studymate.data.PostNotificationDto
import com.example.studymate.data.PostNotificationsResponseDto
import com.example.studymate.data.PostReportDto
import com.example.studymate.data.PostReportsResponseDto
import com.example.studymate.data.StudyPostDto
import com.example.studymate.data.StudyPostsResponseDto
import com.example.studymate.data.SubjectAnalyticsDto
import com.example.studymate.data.SubjectFocusSummaryDto
import com.example.studymate.data.TaskAnalyticsResponseDto
import com.example.studymate.data.TaskCountsDto
import com.example.studymate.data.TaskDto
import com.example.studymate.data.TaskSummaryAnalyticsDto
import com.example.studymate.data.UpcomingTasksResponseDto
import com.example.studymate.data.UserSearchDto
import org.junit.Assert.*
import org.junit.Test

class AllDtoModelsTest {

    @Test
    fun classDto_coverage() {
        val c1 = ClassDto("c1", "s1", "OS", "#8B1DF6", "OS Lab", "10:00", listOf(1, 3), true, "2026-12-15")
        val c2 = c1.copy(className = "OS Lecture")

        assertEquals("c1", c1.classId)
        assertEquals("s1", c1.subjectId)
        assertEquals("OS", c1.subjectName)
        assertEquals("OS Lab", c1.className)
        assertEquals("10:00", c1.time)
        assertEquals(listOf(1, 3), c1.daysOfWeek)
        assertTrue(c1.repeatWeekly)
        assertEquals("2026-12-15", c1.createdAt)
        assertNotEquals(c1, c2)
        assertNotNull(c1.toString())
    }

    @Test
    fun focusDto_coverage() {
        val sess = FocusSessionDto("fs1", "SUBJECT", "s1", "Math", "s1", "Math", 45, 2700, "rain.mp3", "COMPLETED", "2026-12-15", "2026-12-15T10:00:00Z")
        val sess2 = sess.copy(actualSeconds = 3000)

        assertEquals("fs1", sess.sessionId)
        assertEquals(45, sess.plannedMinutes)
        assertEquals(2700, sess.actualSeconds)
        assertNotEquals(sess, sess2)
        assertNotNull(sess.toString())

        val subjSum = SubjectFocusSummaryDto("s1", "Math", 7200, 120, 3)
        assertEquals("s1", subjSum.subjectId)
        assertEquals(120, subjSum.totalMinutes)
        assertEquals(3, subjSum.sessionCount)
        assertNotNull(subjSum.toString())

        val histResp = FocusHistoryResponseDto(3, 7200, 120, listOf(subjSum), listOf(sess))
        assertEquals(120, histResp.totalMinutes)
        assertEquals(1, histResp.bySubject.size)
        assertEquals(1, histResp.sessions.size)
        assertNotNull(histResp.toString())
    }

    @Test
    fun groupTaskAndMemberDto_coverage() {
        val member = GroupMemberDto("u1", "Hung", "hung_nv", "hung@test.com", "LEADER", "2026-12-10")
        assertEquals("u1", member.userId)
        assertEquals("LEADER", member.role)

        val assignee = GroupTaskAssigneeDto("u1", "Hung", "hung_nv")
        assertEquals("u1", assignee.userId)

        val groupTask = GroupTaskDto(
            groupTaskId = "gt1",
            groupId = "g1",
            title = "Group Project",
            dueDate = "2026-12-25",
            note = "Notes",
            priority = "high",
            createdBy = "u1",
            assignedTo = listOf("u1"),
            assignees = listOf(assignee),
            isCompleted = true,
            completedAt = "2026-12-25T17:00:00Z",
            createdAt = "2026-12-10"
        )
        assertEquals("gt1", groupTask.groupTaskId)
        assertTrue(groupTask.isCompleted)
        assertNotNull(groupTask.toString())

        val grpSubject = GroupSubjectDto("s1", "Math", "#8A00FF")
        assertEquals("s1", grpSubject.subjectId)
    }

    @Test
    fun studyPostDtos_coverage() {
        val comment = PostCommentDto("cm1", null, null, "u1", "Hung", "H", "Nice post!", "2026-12-15")
        assertEquals("cm1", comment.commentId)
        assertEquals("Nice post!", comment.content)

        val report = PostReportDto("r1", "p1", "Title", "Content", "Math", "Author", "Reporter", "R", "Spam", "Detail", "PENDING", "", "2026-12-15")
        assertEquals("r1", report.reportId)
        assertEquals("PENDING", report.status)

        val repResp = PostReportsResponseDto(1, listOf(report))
        assertEquals(1, repResp.pendingCount)

        val notif = PostNotificationDto("n1", "POST_LIKE", "User 2", "U2", "p1", "Title", "Liked your post", "Preview", false, "2026-12-15")
        assertEquals("n1", notif.notificationId)

        val notifResp = PostNotificationsResponseDto(1, listOf(notif))
        assertEquals(1, notifResp.unreadCount)

        val grpOpt = PostGroupOptionDto("g1", "Group A", "Desc", 5)
        assertEquals("g1", grpOpt.groupId)

        val post = StudyPostDto(
            postId = "p1",
            authorId = "u1",
            authorName = "Hung",
            authorInitials = "H",
            subjectId = "s1",
            subjectName = "Math",
            title = "Math Notes",
            content = "Algebra formulas",
            imagesBase64 = emptyList(),
            visibility = "PUBLIC",
            groupId = null,
            groupName = null,
            status = "PUBLISHED",
            likeCount = 5,
            commentCount = 1,
            isLiked = true,
            isGroupMember = false,
            groupMemberCount = 0,
            isOwner = true,
            comments = listOf(comment),
            createdAt = "2026-12-15",
            updatedAt = "2026-12-15"
        )
        assertEquals("p1", post.postId)
        assertTrue(post.isOwner)
        assertTrue(post.isLiked)

        val postsResp = StudyPostsResponseDto(1, 1, listOf(post))
        assertEquals(1, postsResp.posts.size)

        val userSearch = UserSearchDto("u1", "Hung", "hung_nv", "hung@test.com")
        assertEquals("u1", userSearch.userId)
    }

    @Test
    fun analyticsDtos_coverage() {
        val subjAna = SubjectAnalyticsDto("s1", "Math", "#8A00FF", 10, 8, 2, 80.0)
        assertEquals("s1", subjAna.subjectId)
        assertEquals(80.0, subjAna.completionRate, 0.01)

        val sumAna = TaskSummaryAnalyticsDto(10, 8, 2, 7, 1, 80.0, 70.0)
        assertEquals(10, sumAna.totalTasks)

        val anaResp = TaskAnalyticsResponseDto("week", "2026-12-15", "2026-12-21", sumAna, listOf(subjAna))
        assertEquals("week", anaResp.period)
    }
}

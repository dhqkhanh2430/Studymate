package com.example.studymate

import com.example.studymate.data.GroupApiClient
import com.example.studymate.data.GroupDto
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
import com.example.studymate.data.TaskApiClient
import com.example.studymate.data.TaskDto
import com.example.studymate.data.TaskManager
import com.example.studymate.data.defaultTomorrowDate
import com.example.studymate.data.formatDueAtIso
import com.example.studymate.ui.screens.parseTaskDueDate
import com.example.studymate.ui.screens.toTimelineSlot
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskManagerTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setUp() {
        mockkObject(SubjectApiClient)
        mockkObject(GroupApiClient)
        mockkObject(TaskApiClient)
    }

    @After
    fun tearDown() {
        unmockkObject(SubjectApiClient)
        unmockkObject(GroupApiClient)
        unmockkObject(TaskApiClient)
    }

    @Test
    fun defaultTomorrowDate_returnsFormattedDate() {
        val dateStr = defaultTomorrowDate()
        assertNotNull(dateStr)
        assertTrue(dateStr.matches(Regex("""\d{4}-\d{2}-\d{2}""")))
    }

    @Test
    fun formatDueAtIso_returnsIsoFormattedStringWithTz() {
        val iso = formatDueAtIso("2026-12-25", "5:00 PM")
        assertNotNull(iso)
        assertTrue(iso.contains("2026-12-25T17:00:00"))
    }

    @Test
    fun parseTaskDueDate_allBranchesCoverage() {
        val p1 = parseTaskDueDate(null)
        assertNull(p1.date)
        assertEquals("All day", p1.timeLabel)

        val p2 = parseTaskDueDate("")
        assertNull(p2.date)

        val p3 = parseTaskDueDate("2026-12-25")
        assertNotNull(p3.date)
        assertEquals("All day", p3.timeLabel)

        val p4 = parseTaskDueDate("2026-12-25 05:30 PM")
        assertNotNull(p4.date)
        assertEquals("17:30", p4.timeLabel)

        val p5 = parseTaskDueDate("2026-12-25 12:30 AM")
        assertNotNull(p5.date)
        assertEquals("00:30", p5.timeLabel)

        val p6 = parseTaskDueDate("2026-12-25 12:30 PM")
        assertNotNull(p6.date)
        assertEquals("12:30", p6.timeLabel)

        val p7 = parseTaskDueDate("2026-12-25 08:15 AM")
        assertNotNull(p7.date)
        assertEquals("08:15", p7.timeLabel)

        val p8 = parseTaskDueDate("2026-12-25T14:45:00Z")
        assertNotNull(p8.date)
        assertEquals("14:45", p8.timeLabel)
    }

    @Test
    fun toTimelineSlot_allBranchesCoverage() {
        val t1 = TaskDto("t1", "s1", "Math", "#8A00FF", "Algebra", "2026-12-25 09:00 AM", "Study notes", "high", false, null)
        val slot1 = t1.toTimelineSlot()
        assertEquals("Algebra", slot1.title)
        assertTrue(slot1.isHighlighted)

        val t2 = TaskDto("t2", "s2", "Physics", "INVALID_HEX", "Lab", "2026-12-20", null, "low", true, "2026-12-20")
        val slot2 = t2.toTimelineSlot()
        assertEquals("Lab", slot2.title)
        assertFalse(slot2.isHighlighted)
    }

    @Test
    fun loadSubjects_success_populatesSubjectsList() {
        val sampleSubjects = listOf(
            SubjectDto(subjectId = "s1", name = "Math", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0),
            SubjectDto(subjectId = "s2", name = "Physics", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        )
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(sampleSubjects)

        val manager = TaskManager(testScope) { "token_123" }
        manager.loadSubjects()

        assertEquals(2, manager.subjectsList.size)
        assertEquals("s1", manager.selectedSubject?.subjectId)
    }

    @Test
    fun loadSubjects_whenAlreadyHasSelectedSubject_preservesSelectedSubject() {
        val sampleSubjects = listOf(
            SubjectDto(subjectId = "s1", name = "Math", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0),
            SubjectDto(subjectId = "s2", name = "Physics", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        )
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(sampleSubjects)

        val manager = TaskManager(testScope) { "token_123" }
        manager.selectedSubject = sampleSubjects[1]
        manager.loadSubjects()

        assertEquals("s2", manager.selectedSubject?.subjectId)
    }

    @Test
    fun loadSubjects_failure_doesNotSetSelectedSubject() {
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.failure(Exception("Failed to list subjects"))

        val manager = TaskManager(testScope) { "token_123" }
        manager.loadSubjects()

        assertTrue(manager.subjectsList.isEmpty())
        assertNull(manager.selectedSubject)
    }

    @Test
    fun loadGroups_success_populatesGroupsList() {
        val sampleGroups = listOf(
            GroupDto(
                groupId = "g1",
                name = "DSA Group",
                subjectId = null,
                subjectName = null,
                subjectColor = null,
                inviteCode = "INV1",
                leaderId = "u1",
                role = "LEADER",
                memberCount = 1,
                members = emptyList(),
                pendingTaskCount = 0,
                totalTaskCount = 0,
                createdAt = ""
            )
        )
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.success(sampleGroups)

        val manager = TaskManager(testScope) { "token_123" }
        manager.loadGroups("g1")

        assertFalse(manager.isLoadingGroups)
        assertEquals(1, manager.groupsList.size)
        assertEquals("g1", manager.selectedGroup?.groupId)
    }

    @Test
    fun loadGroups_failure_setsGroupTaskError() {
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.failure(Exception("Network Timeout"))

        val manager = TaskManager(testScope) { "token_123" }
        manager.loadGroups()

        assertEquals("Network Timeout", manager.groupTaskError)
        assertFalse(manager.isLoadingGroups)
    }

    @Test
    fun createSubjectTask_blankName_setsError() {
        val manager = TaskManager(
            scope = testScope,
            getAuthToken = { "mock_token" }
        )
        manager.subjectTaskName = "   "
        manager.createSubjectTask { }

        assertEquals("Please enter a task name.", manager.subjectTaskError)
    }

    @Test
    fun createSubjectTask_noSubjectSelected_setsError() {
        val manager = TaskManager(
            scope = testScope,
            getAuthToken = { "mock_token" }
        )
        manager.subjectTaskName = "Valid Task Name"
        manager.selectedSubject = null
        manager.createSubjectTask { }

        assertEquals("No subject selected. Please create a subject first!", manager.subjectTaskError)
    }

    @Test
    fun createSubjectTask_missingAuthToken_setsError() {
        val manager = TaskManager(
            scope = testScope,
            getAuthToken = { "" }
        )
        manager.subjectTaskName = "Valid Task Name"
        manager.selectedSubject = SubjectDto(subjectId = "sub_1", name = "Math", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        manager.createSubjectTask { }

        assertEquals("Missing auth token. Please sign in again.", manager.subjectTaskError)
    }

    @Test
    fun createSubjectTask_success_resetsFieldsAndTriggersSuccessCallback() {
        val sub = SubjectDto(subjectId = "s1", name = "Math", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        val createdTask = TaskDto("t1", "s1", "Math", "#8A00FF", "Homework 1", "2026-12-25", null, "medium", false, null)

        coEvery {
            TaskApiClient.createTask("token_123", "s1", "Homework 1", "2026-12-25", any(), null, "medium")
        } returns Result.success(createdTask)

        val manager = TaskManager(testScope) { "token_123" }
        manager.subjectTaskName = "Homework 1"
        manager.selectedSubject = sub
        manager.subjectDueDate = "2026-12-25"
        manager.subjectPriority = "Medium"

        var callbackCalled = false
        manager.createSubjectTask { callbackCalled = true }

        assertTrue(callbackCalled)
        assertEquals("", manager.subjectTaskName)
        assertFalse(manager.isSubjectTaskLoading)
        assertNull(manager.subjectTaskError)
    }

    @Test
    fun createSubjectTask_401Error_setsSessionExpiredMessage() {
        val sub = SubjectDto(subjectId = "s1", name = "Math", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        coEvery {
            TaskApiClient.createTask("token_123", "s1", "Homework 1", "2026-12-25", any(), null, "medium")
        } returns Result.failure(Exception("HTTP 401 Unauthorized"))

        val manager = TaskManager(testScope) { "token_123" }
        manager.subjectTaskName = "Homework 1"
        manager.selectedSubject = sub
        manager.subjectDueDate = "2026-12-25"

        manager.createSubjectTask { }

        assertEquals("Session expired. Please sign in again.", manager.subjectTaskError)
        assertFalse(manager.isSubjectTaskLoading)
    }

    @Test
    fun createSubjectTask_404Error_setsSubjectNotFoundMessage() {
        val sub = SubjectDto(subjectId = "s1", name = "Math", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        coEvery {
            TaskApiClient.createTask("token_123", "s1", "Homework 1", "2026-12-25", any(), null, "medium")
        } returns Result.failure(Exception("HTTP 404 Not Found"))

        val manager = TaskManager(testScope) { "token_123" }
        manager.subjectTaskName = "Homework 1"
        manager.selectedSubject = sub
        manager.subjectDueDate = "2026-12-25"

        manager.createSubjectTask { }

        assertEquals("Subject not found. Please choose another subject.", manager.subjectTaskError)
        assertFalse(manager.isSubjectTaskLoading)
    }

    @Test
    fun createSubjectTask_genericError_setsFailureMessage() {
        val sub = SubjectDto(subjectId = "s1", name = "Math", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        coEvery {
            TaskApiClient.createTask("token_123", "s1", "Homework 1", "2026-12-25", any(), null, "medium")
        } returns Result.failure(Exception(""))

        val manager = TaskManager(testScope) { "token_123" }
        manager.subjectTaskName = "Homework 1"
        manager.selectedSubject = sub
        manager.subjectDueDate = "2026-12-25"

        manager.createSubjectTask { }

        assertEquals("Failed to create task", manager.subjectTaskError)
        assertFalse(manager.isSubjectTaskLoading)
    }

    @Test
    fun createGroupTask_blankTitle_setsError() {
        val manager = TaskManager(
            scope = testScope,
            getAuthToken = { "mock_token" }
        )
        manager.groupTaskName = ""
        manager.createGroupTask { }

        assertEquals("Please enter a task name.", manager.groupTaskError)
    }

    @Test
    fun createGroupTask_noGroupSelected_setsError() {
        val manager = TaskManager(
            scope = testScope,
            getAuthToken = { "mock_token" }
        )
        manager.groupTaskName = "Group Task Title"
        manager.selectedGroup = null
        manager.createGroupTask { }

        assertEquals("Please select a group first.", manager.groupTaskError)
    }

    @Test
    fun createGroupTask_missingAuthToken_setsError() {
        val manager = TaskManager(
            scope = testScope,
            getAuthToken = { "" }
        )
        manager.groupTaskName = "Group Task Title"
        manager.selectedGroup = GroupDto(
            groupId = "g_1",
            name = "DSA Crew",
            subjectId = null,
            subjectName = null,
            subjectColor = null,
            inviteCode = "XYZ123",
            leaderId = "u_1",
            role = "LEADER",
            memberCount = 1,
            members = emptyList(),
            pendingTaskCount = 0,
            totalTaskCount = 0,
            createdAt = ""
        )
        manager.createGroupTask { }

        assertEquals("Missing auth token. Please sign in again.", manager.groupTaskError)
    }

    @Test
    fun createGroupTask_success_resetsFieldsAndTriggersCallback() {
        val grp = GroupDto(
            groupId = "g1",
            name = "Group A",
            subjectId = null,
            subjectName = null,
            subjectColor = null,
            inviteCode = "A1",
            leaderId = "u1",
            role = "LEADER",
            memberCount = 1,
            members = emptyList(),
            pendingTaskCount = 0,
            totalTaskCount = 0,
            createdAt = ""
        )
        coEvery {
            GroupApiClient.createGroupTask("token_123", "g1", "Team Project", "2026-12-25", any(), null, "high", emptyList())
        } returns Result.success(mockk())

        val manager = TaskManager(testScope) { "token_123" }
        manager.groupTaskName = "Team Project"
        manager.selectedGroup = grp
        manager.groupDueDate = "2026-12-25"
        manager.groupPriority = "High"

        var callbackCalled = false
        manager.createGroupTask { callbackCalled = true }

        assertTrue(callbackCalled)
        assertEquals("", manager.groupTaskName)
        assertFalse(manager.isGroupTaskSubmitting)
        assertNull(manager.groupTaskError)
    }

    @Test
    fun createGroupTask_failure_setsGroupTaskError() {
        val grp = GroupDto(
            groupId = "g1",
            name = "Group A",
            subjectId = null,
            subjectName = null,
            subjectColor = null,
            inviteCode = "A1",
            leaderId = "u1",
            role = "LEADER",
            memberCount = 1,
            members = emptyList(),
            pendingTaskCount = 0,
            totalTaskCount = 0,
            createdAt = ""
        )
        coEvery {
            GroupApiClient.createGroupTask("token_123", "g1", "Team Project", "2026-12-25", any(), null, "medium", emptyList())
        } returns Result.failure(Exception("Server Error"))

        val manager = TaskManager(testScope) { "token_123" }
        manager.groupTaskName = "Team Project"
        manager.selectedGroup = grp
        manager.groupDueDate = "2026-12-25"

        manager.createGroupTask { }

        assertEquals("Server Error", manager.groupTaskError)
        assertFalse(manager.isGroupTaskSubmitting)
    }
}

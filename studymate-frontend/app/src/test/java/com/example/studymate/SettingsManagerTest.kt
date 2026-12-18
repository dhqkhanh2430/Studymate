package com.example.studymate

import com.example.studymate.data.GroupApiClient
import com.example.studymate.data.GroupDto
import com.example.studymate.data.SettingsManager
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
import com.example.studymate.data.toStudyGroupItemUi
import com.example.studymate.data.toSubjectItemUi
import io.mockk.coEvery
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
class SettingsManagerTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setUp() {
        mockkObject(SubjectApiClient)
        mockkObject(GroupApiClient)
    }

    @After
    fun tearDown() {
        unmockkObject(SubjectApiClient)
        unmockkObject(GroupApiClient)
    }

    @Test
    fun refreshData_missingAuthToken_setsStatusMessage() {
        val manager = SettingsManager(
            scope = testScope,
            getAuthToken = { "" }
        )
        manager.refreshData()
        assertEquals("Missing auth token. Please sign in first.", manager.statusMessage)
    }

    @Test
    fun refreshData_success_populatesDtos() {
        val sampleSubjects = listOf(SubjectDto("s1", "Math", "#8B1DF6", null, 0, 0))
        val sampleGroups = listOf(GroupDto("g1", "Group 1", null, null, null, "INV", "u1", "MEMBER", 1, emptyList(), 0, 0, ""))

        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(sampleSubjects)
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.success(sampleGroups)

        val manager = SettingsManager(testScope) { "token_123" }
        manager.refreshData()

        assertFalse(manager.isLoading)
        assertEquals(1, manager.subjectDtos.size)
        assertEquals(1, manager.groupDtos.size)
        assertEquals(1, manager.uiSubjects.size)
        assertEquals(1, manager.uiGroups.size)
    }

    @Test
    fun refreshData_subjectFailure_setsStatusMessage() {
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.failure(Exception("Failed to load subjects"))
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.success(emptyList())

        val manager = SettingsManager(testScope) { "token_123" }
        manager.refreshData()

        assertFalse(manager.isLoading)
        assertEquals("Failed to load subjects", manager.statusMessage)
    }

    @Test
    fun refreshData_groupFailure_setsStatusMessage() {
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(emptyList())
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.failure(Exception("Failed to load groups"))

        val manager = SettingsManager(testScope) { "token_123" }
        manager.refreshData()

        assertFalse(manager.isLoading)
        assertEquals("Failed to load groups", manager.statusMessage)
    }

    @Test
    fun createSubject_success_callsRefreshData() {
        coEvery { SubjectApiClient.createSubject("token_123", "Physics", "#8B1DF6", "Desc") } returns Result.success(SubjectDto("s2", "Physics", "#8B1DF6", "Desc", 0, 0))
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(emptyList())
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.success(emptyList())

        val manager = SettingsManager(testScope) { "token_123" }
        manager.createSubject("Physics", "Desc", "#8B1DF6")

        assertFalse(manager.isLoading)
    }

    @Test
    fun createSubject_failure_setsStatusMessageAndResetsLoading() {
        coEvery { SubjectApiClient.createSubject("token_123", "Physics", "#8B1DF6", "Desc") } returns Result.failure(Exception("Create subject failed"))

        val manager = SettingsManager(testScope) { "token_123" }
        manager.createSubject("Physics", "Desc", "#8B1DF6")

        assertFalse(manager.isLoading)
        assertEquals("Create subject failed", manager.statusMessage)
    }

    @Test
    fun updateSubject_success_callsRefreshData() {
        coEvery { SubjectApiClient.updateSubject("token_123", "s1", "Physics Rev", "#8B1DF6", "Desc") } returns Result.success(SubjectDto("s1", "Physics Rev", "#8B1DF6", "Desc", 0, 0))
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(emptyList())
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.success(emptyList())

        val manager = SettingsManager(testScope) { "token_123" }
        manager.updateSubject("s1", "Physics Rev", "Desc", "#8B1DF6")

        assertFalse(manager.isLoading)
    }

    @Test
    fun updateSubject_failure_setsStatusMessageAndResetsLoading() {
        coEvery { SubjectApiClient.updateSubject("token_123", "s1", "Physics Rev", "#8B1DF6", "Desc") } returns Result.failure(Exception("Update subject failed"))

        val manager = SettingsManager(testScope) { "token_123" }
        manager.updateSubject("s1", "Physics Rev", "Desc", "#8B1DF6")

        assertFalse(manager.isLoading)
        assertEquals("Update subject failed", manager.statusMessage)
    }

    @Test
    fun deleteSubject_success_refreshesData() {
        coEvery { SubjectApiClient.deleteSubject("token_123", "s1") } returns Result.success(3)
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(emptyList())
        coEvery { GroupApiClient.listMyGroups("token_123") } returns Result.success(emptyList())

        val manager = SettingsManager(testScope) { "token_123" }
        manager.selectedSubjectForMenu = SubjectDto("s1", "Chemistry", "#8B1DF6", null, 0, 0)
        manager.deleteSubject("s1")

        assertFalse(manager.isLoading)
    }

    @Test
    fun deleteSubject_failure_setsStatusMessage() {
        coEvery { SubjectApiClient.deleteSubject("token_123", "s1") } returns Result.failure(Exception("Cannot delete"))

        val manager = SettingsManager(testScope) { "token_123" }
        manager.selectedSubjectForMenu = SubjectDto("s1", "Chemistry", "#8B1DF6", null, 0, 0)
        manager.deleteSubject("s1")

        assertEquals("Cannot delete", manager.statusMessage)
        assertFalse(manager.isLoading)
    }

    @Test
    fun toSubjectItemUi_convertsSubjectDtoToUi() {
        val dto = SubjectDto(
            subjectId = "sub_101",
            name = "Calculus",
            colorHex = "#8A00FF",
            description = "Math course",
            totalCount = 10,
            pendingCount = 2
        )
        val ui = dto.toSubjectItemUi()
        assertEquals("sub_101", ui.id)
        assertEquals("Calculus", ui.name)
        assertEquals("2 pending · 10 tasks", ui.taskCountText)
    }

    @Test
    fun toStudyGroupItemUi_convertsGroupDtoToUi() {
        val dto = GroupDto(
            groupId = "grp_101",
            name = "DSA Study Crew",
            subjectId = null,
            subjectName = null,
            subjectColor = null,
            inviteCode = "CODE12",
            leaderId = "u_1",
            role = "LEADER",
            memberCount = 4,
            members = emptyList(),
            pendingTaskCount = 2,
            totalTaskCount = 5,
            createdAt = ""
        )
        val ui = dto.toStudyGroupItemUi()
        assertEquals("grp_101", ui.id)
        assertEquals("DSA Study Crew", ui.name)
        assertEquals("CO", ui.badgeText)
        assertTrue(ui.membersText.contains("4 member(s)"))
    }
}

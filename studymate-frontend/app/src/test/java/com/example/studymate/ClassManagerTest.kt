package com.example.studymate

import com.example.studymate.data.ClassApiClient
import com.example.studymate.data.ClassDto
import com.example.studymate.data.ClassManager
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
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
class ClassManagerTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setUp() {
        mockkObject(SubjectApiClient)
        mockkObject(ClassApiClient)
    }

    @After
    fun tearDown() {
        unmockkObject(SubjectApiClient)
        unmockkObject(ClassApiClient)
    }

    @Test
    fun loadSubjects_success_populatesSubjectsList() {
        val sampleSubjects = listOf(
            SubjectDto(subjectId = "s1", name = "OS", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        )
        coEvery { SubjectApiClient.listSubjects("token_123") } returns Result.success(sampleSubjects)

        val manager = ClassManager(testScope) { "token_123" }
        manager.loadSubjects()

        assertEquals(1, manager.subjectsList.size)
        assertEquals("s1", manager.selectedSubject?.subjectId)
    }

    @Test
    fun createClass_blankClassName_setsError() {
        val manager = ClassManager(
            scope = testScope,
            getAuthToken = { "mock_token" }
        )
        manager.className = "   "
        manager.createClass { }

        assertEquals("Please enter a class name.", manager.createClassError)
    }

    @Test
    fun createClass_noSubjectSelected_setsError() {
        val manager = ClassManager(
            scope = testScope,
            getAuthToken = { "mock_token" }
        )
        manager.className = "Operating Systems Lab"
        manager.selectedSubject = null
        manager.createClass { }

        assertEquals("No subject selected. Please create a subject first!", manager.createClassError)
    }

    @Test
    fun createClass_noDaysSelected_setsError() {
        val manager = ClassManager(
            scope = testScope,
            getAuthToken = { "mock_token" }
        )
        manager.className = "Operating Systems Lab"
        manager.selectedSubject = SubjectDto(subjectId = "sub_1", name = "OS", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        manager.selectedDays = emptySet()
        manager.createClass { }

        assertEquals("Please select at least one day of the week.", manager.createClassError)
    }

    @Test
    fun createClass_missingToken_setsError() {
        val manager = ClassManager(
            scope = testScope,
            getAuthToken = { "" }
        )
        manager.className = "Operating Systems Lab"
        manager.selectedSubject = SubjectDto(subjectId = "sub_1", name = "OS", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        manager.selectedDays = setOf(1, 3)
        manager.createClass { }

        assertEquals("Missing auth token. Please sign in again.", manager.createClassError)
    }

    @Test
    fun createClass_success_resetsFieldsAndCallsSuccess() {
        val sub = SubjectDto(subjectId = "sub_1", name = "OS", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        val createdClass = ClassDto("c1", "sub_1", "OS", "#8B1DF6", "Operating Systems Lab", "10:00", listOf(1, 3), true)

        coEvery {
            ClassApiClient.createClass("token_123", "sub_1", "Operating Systems Lab", "10:00", listOf(1, 3), true)
        } returns Result.success(createdClass)

        val manager = ClassManager(testScope) { "token_123" }
        manager.className = "Operating Systems Lab"
        manager.selectedSubject = sub
        manager.selectedTime = "10:00"
        manager.selectedDays = setOf(1, 3)
        manager.repeatWeekly = true

        var callbackCalled = false
        manager.createClass { callbackCalled = true }

        assertTrue(callbackCalled)
        assertEquals("", manager.className)
        assertTrue(manager.selectedDays.isEmpty())
        assertFalse(manager.isCreateClassLoading)
        assertNull(manager.createClassError)
    }

    @Test
    fun createClass_failure_setsCreateClassError() {
        val sub = SubjectDto(subjectId = "sub_1", name = "OS", colorHex = "#8B1DF6", description = null, totalCount = 0, pendingCount = 0)
        coEvery {
            ClassApiClient.createClass("token_123", "sub_1", "Operating Systems Lab", "10:00", listOf(1, 3), true)
        } returns Result.failure(Exception("Creation Failed"))

        val manager = ClassManager(testScope) { "token_123" }
        manager.className = "Operating Systems Lab"
        manager.selectedSubject = sub
        manager.selectedTime = "10:00"
        manager.selectedDays = setOf(1, 3)

        manager.createClass { }

        assertEquals("Creation Failed", manager.createClassError)
        assertFalse(manager.isCreateClassLoading)
    }
}

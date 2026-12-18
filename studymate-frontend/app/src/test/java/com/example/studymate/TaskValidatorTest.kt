package com.example.studymate

import com.example.studymate.data.TaskValidator
import org.junit.Assert.*
import org.junit.Test

class TaskValidatorTest {

    // ==========================================
    // 1. TASK TITLE VALIDATION TESTS (BVA: 1 to 150 chars)
    // ==========================================

    @Test
    fun validateTaskTitle_normalValid_returnsSuccess() {
        val result = TaskValidator.validateTaskTitle("Finish PA5 demo app")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateTaskTitle_bvaMinBoundary1Char_returnsSuccess() {
        val result = TaskValidator.validateTaskTitle("A")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateTaskTitle_bvaMaxBoundary150Chars_returnsSuccess() {
        val result = TaskValidator.validateTaskTitle("T".repeat(150))
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateTaskTitle_bvaAboveMax151Chars_returnsError() {
        val result = TaskValidator.validateTaskTitle("T".repeat(151))
        assertFalse(result.isSuccess)
        assertEquals("Task title cannot exceed 150 characters.", result.errorMessage)
    }

    @Test
    fun validateTaskTitle_errorNullOrBlank_returnsError() {
        val resNull = TaskValidator.validateTaskTitle(null)
        assertFalse(resNull.isSuccess)
        assertEquals("Task title cannot be empty.", resNull.errorMessage)

        val resBlank = TaskValidator.validateTaskTitle("   ")
        assertFalse(resBlank.isSuccess)
        assertEquals("Task title cannot be empty.", resBlank.errorMessage)
    }

    // ==========================================
    // 2. DUE DATE VALIDATION TESTS (ISO YYYY-MM-DD)
    // ==========================================

    @Test
    fun validateDueDate_normalValidIsoDate_returnsSuccess() {
        val result = TaskValidator.validateDueDate("2026-12-25")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateDueDate_normalValidIsoWithTime_returnsSuccess() {
        val result = TaskValidator.validateDueDate("2026-12-25T17:00:00+07:00")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateDueDate_errorInvalidDate_returnsError() {
        val invalidDates = listOf("2026-13-01", "2026/12/25", "not-a-date", "25-12-2026")
        for (date in invalidDates) {
            val result = TaskValidator.validateDueDate(date)
            assertFalse("Failed for date: $date", result.isSuccess)
            assertEquals("Due date must be in YYYY-MM-DD format.", result.errorMessage)
        }
    }

    @Test
    fun validateDueDate_errorNullOrBlank_returnsError() {
        val result = TaskValidator.validateDueDate(null)
        assertFalse(result.isSuccess)
        assertEquals("Due date cannot be empty.", result.errorMessage)
    }

    // ==========================================
    // 3. PRIORITY VALIDATION TESTS ("low", "medium", "high")
    // ==========================================

    @Test
    fun validatePriority_normalValidPriorities_returnsSuccess() {
        val validPriorities = listOf("low", "medium", "high", "LOW", "Medium", "HIGH")
        for (p in validPriorities) {
            val result = TaskValidator.validatePriority(p)
            assertTrue("Failed for priority: $p", result.isSuccess)
        }
    }

    @Test
    fun validatePriority_errorInvalidPriority_returnsError() {
        val invalidPriorities = listOf("urgent", "critical", "normal", "1")
        for (p in invalidPriorities) {
            val result = TaskValidator.validatePriority(p)
            assertFalse("Failed for priority: $p", result.isSuccess)
            assertEquals("Priority must be 'low', 'medium', or 'high'.", result.errorMessage)
        }
    }

    @Test
    fun validatePriority_errorNullOrBlank_returnsError() {
        val result = TaskValidator.validatePriority(null)
        assertFalse(result.isSuccess)
        assertEquals("Priority cannot be empty.", result.errorMessage)
    }

    // ==========================================
    // 4. NOTE VALIDATION TESTS (BVA: Max 500 chars)
    // ==========================================

    @Test
    fun validateNote_normalValid_returnsSuccess() {
        val result = TaskValidator.validateNote("Remember to review chapters 1 to 4.")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateNote_bvaNullNote_returnsSuccess() {
        val result = TaskValidator.validateNote(null)
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateNote_bvaMaxBoundary500Chars_returnsSuccess() {
        val result = TaskValidator.validateNote("N".repeat(500))
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateNote_bvaAboveMax501Chars_returnsError() {
        val result = TaskValidator.validateNote("N".repeat(501))
        assertFalse(result.isSuccess)
        assertEquals("Note cannot exceed 500 characters.", result.errorMessage)
    }
}

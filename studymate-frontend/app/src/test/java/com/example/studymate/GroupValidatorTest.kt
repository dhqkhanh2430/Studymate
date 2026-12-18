package com.example.studymate

import com.example.studymate.data.GroupValidator
import org.junit.Assert.*
import org.junit.Test

class GroupValidatorTest {

    // ==========================================
    // 1. GROUP NAME VALIDATION TESTS (BVA: 1 to 100 chars)
    // ==========================================

    @Test
    fun validateGroupName_normalValid_returnsSuccess() {
        val result = GroupValidator.validateGroupName("DSA Study Group 2026")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateGroupName_bvaMinBoundary1Char_returnsSuccess() {
        val result = GroupValidator.validateGroupName("G")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateGroupName_bvaMaxBoundary100Chars_returnsSuccess() {
        val result = GroupValidator.validateGroupName("G".repeat(100))
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateGroupName_bvaAboveMax101Chars_returnsError() {
        val result = GroupValidator.validateGroupName("G".repeat(101))
        assertFalse(result.isSuccess)
        assertEquals("Group name cannot exceed 100 characters.", result.errorMessage)
    }

    @Test
    fun validateGroupName_errorNullOrBlank_returnsError() {
        val resNull = GroupValidator.validateGroupName(null)
        assertFalse(resNull.isSuccess)
        assertEquals("Group name cannot be empty.", resNull.errorMessage)

        val resBlank = GroupValidator.validateGroupName("   ")
        assertFalse(resBlank.isSuccess)
        assertEquals("Group name cannot be empty.", resBlank.errorMessage)
    }

    // ==========================================
    // 2. INVITE CODE VALIDATION TESTS (BVA: 4 to 20 chars)
    // ==========================================

    @Test
    fun validateInviteCode_normalValid_returnsSuccess() {
        val result = GroupValidator.validateInviteCode("A1B2C3")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateInviteCode_bvaMinBoundary4Chars_returnsSuccess() {
        val result = GroupValidator.validateInviteCode("ABCD")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateInviteCode_bvaMaxBoundary20Chars_returnsSuccess() {
        val result = GroupValidator.validateInviteCode("X".repeat(20))
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateInviteCode_bvaBelowMin3Chars_returnsError() {
        val result = GroupValidator.validateInviteCode("ABC")
        assertFalse(result.isSuccess)
        assertEquals("Invite code must be at least 4 characters.", result.errorMessage)
    }

    @Test
    fun validateInviteCode_bvaAboveMax21Chars_returnsError() {
        val result = GroupValidator.validateInviteCode("X".repeat(21))
        assertFalse(result.isSuccess)
        assertEquals("Invite code cannot exceed 20 characters.", result.errorMessage)
    }

    @Test
    fun validateInviteCode_errorNullOrBlank_returnsError() {
        val result = GroupValidator.validateInviteCode(null)
        assertFalse(result.isSuccess)
        assertEquals("Invite code cannot be empty.", result.errorMessage)
    }
}

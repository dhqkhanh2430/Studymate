package com.example.studymate

import com.example.studymate.data.AuthValidator
import com.example.studymate.data.ValidationResult
import org.junit.Assert.*
import org.junit.Test

class AuthValidatorTest {

    // ==========================================
    // 1. EMAIL VALIDATION TESTS
    // ==========================================

    @Test
    fun validateEmail_normalValidEmail_returnsSuccess() {
        val result = AuthValidator.validateEmail("student@studymate.edu.vn")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateEmail_boundary254Chars_returnsSuccess() {
        val usernamePart = "a".repeat(248)
        val email = "$usernamePart@b.com" // Exactly 254 chars
        val result = AuthValidator.validateEmail(email)
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateEmail_boundary255Chars_returnsError() {
        val usernamePart = "a".repeat(249)
        val email = "$usernamePart@b.com" // Exactly 255 chars
        val result = AuthValidator.validateEmail(email)
        assertFalse(result.isSuccess)
        assertEquals("Email exceeds maximum length of 254 characters.", result.errorMessage)
    }

    @Test
    fun validateEmail_errorNullOrBlank_returnsError() {
        val resNull = AuthValidator.validateEmail(null)
        assertFalse(resNull.isSuccess)
        assertEquals("Email cannot be empty.", resNull.errorMessage)

        val resBlank = AuthValidator.validateEmail("   ")
        assertFalse(resBlank.isSuccess)
        assertEquals("Email cannot be empty.", resBlank.errorMessage)
    }

    @Test
    fun validateEmail_errorInvalidFormat_returnsError() {
        val invalidEmails = listOf(
            "plainaddress",
            "@no-user.com",
            "user@.com",
            "user@domain..com",
            "user name@domain.com"
        )
        for (email in invalidEmails) {
            val result = AuthValidator.validateEmail(email)
            assertFalse("Failed for email: $email", result.isSuccess)
            assertEquals("Invalid email format.", result.errorMessage)
        }
    }

    // ==========================================
    // 2. USERNAME VALIDATION TESTS (BVA: 3 to 30 chars)
    // ==========================================

    @Test
    fun validateUsername_normalValid_returnsSuccess() {
        val result = AuthValidator.validateUsername("hung_study_2026")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateUsername_bvaMinBoundary3Chars_returnsSuccess() {
        val result = AuthValidator.validateUsername("abc")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateUsername_bvaMaxBoundary30Chars_returnsSuccess() {
        val result = AuthValidator.validateUsername("a".repeat(30))
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateUsername_bvaBelowMin2Chars_returnsError() {
        val result = AuthValidator.validateUsername("ab")
        assertFalse(result.isSuccess)
        assertEquals("Username must be at least 3 characters.", result.errorMessage)
    }

    @Test
    fun validateUsername_bvaAboveMax31Chars_returnsError() {
        val result = AuthValidator.validateUsername("a".repeat(31))
        assertFalse(result.isSuccess)
        assertEquals("Username cannot exceed 30 characters.", result.errorMessage)
    }

    @Test
    fun validateUsername_errorNullOrBlank_returnsError() {
        val result = AuthValidator.validateUsername(null)
        assertFalse(result.isSuccess)
        assertEquals("Username cannot be empty.", result.errorMessage)
    }

    @Test
    fun validateUsername_errorSpecialCharacters_returnsError() {
        val result = AuthValidator.validateUsername("hung@studymate!")
        assertFalse(result.isSuccess)
        assertEquals("Username can only contain letters, numbers, dots, and underscores.", result.errorMessage)
    }

    // ==========================================
    // 3. PASSWORD VALIDATION TESTS (BVA: 6 to 128 chars)
    // ==========================================

    @Test
    fun validatePassword_normalValid_returnsSuccess() {
        val result = AuthValidator.validatePassword("secretPass123")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validatePassword_bvaMinBoundary6Chars_returnsSuccess() {
        val result = AuthValidator.validatePassword("123456")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validatePassword_bvaMaxBoundary128Chars_returnsSuccess() {
        val result = AuthValidator.validatePassword("p".repeat(128))
        assertTrue(result.isSuccess)
    }

    @Test
    fun validatePassword_bvaBelowMin5Chars_returnsError() {
        val result = AuthValidator.validatePassword("12345")
        assertFalse(result.isSuccess)
        assertEquals("Password must be at least 6 characters.", result.errorMessage)
    }

    @Test
    fun validatePassword_bvaAboveMax129Chars_returnsError() {
        val result = AuthValidator.validatePassword("p".repeat(129))
        assertFalse(result.isSuccess)
        assertEquals("Password cannot exceed 128 characters.", result.errorMessage)
    }

    @Test
    fun validatePassword_errorNullOrBlank_returnsError() {
        val result = AuthValidator.validatePassword("")
        assertFalse(result.isSuccess)
        assertEquals("Password cannot be empty.", result.errorMessage)
    }

    // ==========================================
    // 4. FULL NAME VALIDATION TESTS (BVA: 1 to 100 chars)
    // ==========================================

    @Test
    fun validateFullName_normalValid_returnsSuccess() {
        val result = AuthValidator.validateFullName("Nguyen Van Hung")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateFullName_bvaMinBoundary1Char_returnsSuccess() {
        val result = AuthValidator.validateFullName("A")
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateFullName_bvaMaxBoundary100Chars_returnsSuccess() {
        val result = AuthValidator.validateFullName("x".repeat(100))
        assertTrue(result.isSuccess)
    }

    @Test
    fun validateFullName_bvaAboveMax101Chars_returnsError() {
        val result = AuthValidator.validateFullName("x".repeat(101))
        assertFalse(result.isSuccess)
        assertEquals("Full name cannot exceed 100 characters.", result.errorMessage)
    }

    @Test
    fun validateFullName_errorNullOrBlank_returnsError() {
        val result = AuthValidator.validateFullName(null)
        assertFalse(result.isSuccess)
        assertEquals("Full name cannot be empty.", result.errorMessage)
    }
}

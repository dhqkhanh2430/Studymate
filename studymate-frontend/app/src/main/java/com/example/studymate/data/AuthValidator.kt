package com.example.studymate.data

import java.util.regex.Pattern

sealed class ValidationResult {
    object Success : ValidationResult()
    data class Error(val message: String) : ValidationResult()

    val isSuccess: Boolean get() = this is Success
    val errorMessage: String? get() = (this as? Error)?.message
}

object AuthValidator {
    private val EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,6}$"
    )

    fun validateEmail(email: String?): ValidationResult {
        if (email.isNullOrBlank()) {
            return ValidationResult.Error("Email cannot be empty.")
        }
        val clean = email.trim()
        if (clean.length > 254) {
            return ValidationResult.Error("Email exceeds maximum length of 254 characters.")
        }
        if (!EMAIL_PATTERN.matcher(clean).matches()) {
            return ValidationResult.Error("Invalid email format.")
        }
        return ValidationResult.Success
    }

    fun validateUsername(username: String?): ValidationResult {
        if (username.isNullOrBlank()) {
            return ValidationResult.Error("Username cannot be empty.")
        }
        val clean = username.trim()
        if (clean.length < 3) {
            return ValidationResult.Error("Username must be at least 3 characters.")
        }
        if (clean.length > 30) {
            return ValidationResult.Error("Username cannot exceed 30 characters.")
        }
        if (!clean.matches(Regex("^[a-zA-Z0-9_.]+$"))) {
            return ValidationResult.Error("Username can only contain letters, numbers, dots, and underscores.")
        }
        return ValidationResult.Success
    }

    fun validatePassword(password: String?): ValidationResult {
        if (password.isNullOrBlank()) {
            return ValidationResult.Error("Password cannot be empty.")
        }
        if (password.length < 6) {
            return ValidationResult.Error("Password must be at least 6 characters.")
        }
        if (password.length > 128) {
            return ValidationResult.Error("Password cannot exceed 128 characters.")
        }
        return ValidationResult.Success
    }

    fun validateFullName(fullName: String?): ValidationResult {
        if (fullName.isNullOrBlank()) {
            return ValidationResult.Error("Full name cannot be empty.")
        }
        val clean = fullName.trim()
        if (clean.length < 1) {
            return ValidationResult.Error("Full name must be at least 1 character.")
        }
        if (clean.length > 100) {
            return ValidationResult.Error("Full name cannot exceed 100 characters.")
        }
        return ValidationResult.Success
    }
}

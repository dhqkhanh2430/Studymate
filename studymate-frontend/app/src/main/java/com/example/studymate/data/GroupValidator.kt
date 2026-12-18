package com.example.studymate.data

object GroupValidator {
    fun validateGroupName(name: String?): ValidationResult {
        if (name.isNullOrBlank()) {
            return ValidationResult.Error("Group name cannot be empty.")
        }
        val clean = name.trim()
        if (clean.length < 1) {
            return ValidationResult.Error("Group name must be at least 1 character.")
        }
        if (clean.length > 100) {
            return ValidationResult.Error("Group name cannot exceed 100 characters.")
        }
        return ValidationResult.Success
    }

    fun validateInviteCode(code: String?): ValidationResult {
        if (code.isNullOrBlank()) {
            return ValidationResult.Error("Invite code cannot be empty.")
        }
        val clean = code.trim().uppercase()
        if (clean.length < 4) {
            return ValidationResult.Error("Invite code must be at least 4 characters.")
        }
        if (clean.length > 20) {
            return ValidationResult.Error("Invite code cannot exceed 20 characters.")
        }
        return ValidationResult.Success
    }
}

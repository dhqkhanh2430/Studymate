package com.example.studymate.data

import java.time.LocalDate

object TaskValidator {
    fun validateTaskTitle(title: String?): ValidationResult {
        if (title.isNullOrBlank()) {
            return ValidationResult.Error("Task title cannot be empty.")
        }
        val clean = title.trim()
        if (clean.length < 1) {
            return ValidationResult.Error("Task title must be at least 1 character.")
        }
        if (clean.length > 150) {
            return ValidationResult.Error("Task title cannot exceed 150 characters.")
        }
        return ValidationResult.Success
    }

    fun validateDueDate(dueDateStr: String?): ValidationResult {
        if (dueDateStr.isNullOrBlank()) {
            return ValidationResult.Error("Due date cannot be empty.")
        }
        val clean = dueDateStr.trim().split(" ", "T").firstOrNull()?.trim().orEmpty()
        return try {
            LocalDate.parse(clean)
            ValidationResult.Success
        } catch (_: Exception) {
            ValidationResult.Error("Due date must be in YYYY-MM-DD format.")
        }
    }

    fun validatePriority(priority: String?): ValidationResult {
        if (priority.isNullOrBlank()) {
            return ValidationResult.Error("Priority cannot be empty.")
        }
        val clean = priority.trim().lowercase()
        if (clean !in setOf("low", "medium", "high")) {
            return ValidationResult.Error("Priority must be 'low', 'medium', or 'high'.")
        }
        return ValidationResult.Success
    }

    fun validateNote(note: String?): ValidationResult {
        if (note == null) return ValidationResult.Success
        val clean = note.trim()
        if (clean.length > 500) {
            return ValidationResult.Error("Note cannot exceed 500 characters.")
        }
        return ValidationResult.Success
    }
}

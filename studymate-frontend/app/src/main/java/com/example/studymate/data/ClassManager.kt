package com.example.studymate.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class ClassManager(
    private val scope: CoroutineScope,
    private val getAuthToken: () -> String
) {
    // Subject Class State
    var className by mutableStateOf("")
    var subjectsList by mutableStateOf<List<SubjectDto>>(emptyList())
    var selectedSubject by mutableStateOf<SubjectDto?>(null)
    var selectedTime by mutableStateOf("10:00")
    var selectedDays by mutableStateOf<Set<Int>>(emptySet())
    var repeatWeekly by mutableStateOf(true)
    var isCreateClassLoading by mutableStateOf(false)
    var createClassError by mutableStateOf<String?>(null)

    fun loadSubjects() {
        val token = getAuthToken()
        if (token.isBlank()) return
        scope.launch {
            SubjectApiClient.listSubjects(token).onSuccess { list ->
                subjectsList = list
                if (selectedSubject == null && list.isNotEmpty()) {
                    selectedSubject = list.first()
                }
            }
        }
    }

    fun createClass(onSuccess: () -> Unit) {
        val trimmedClassName = className.trim()
        if (trimmedClassName.isBlank()) {
            createClassError = "Please enter a class name."
            return
        }
        val targetSubject = selectedSubject
        if (targetSubject == null) {
            createClassError = "No subject selected. Please create a subject first!"
            return
        }
        val trimmedTime = selectedTime.trim()
        if (trimmedTime.isBlank()) {
            createClassError = "Please select a class time."
            return
        }
        if (selectedDays.isEmpty()) {
            createClassError = "Please select at least one day of the week."
            return
        }
        val token = getAuthToken()
        if (token.isBlank()) {
            createClassError = "Missing auth token. Please sign in again."
            return
        }

        scope.launch {
            isCreateClassLoading = true
            createClassError = null
            ClassApiClient.createClass(
                token = token,
                subjectId = targetSubject.subjectId,
                className = trimmedClassName,
                time = trimmedTime,
                daysOfWeek = selectedDays.sorted(),
                repeatWeekly = repeatWeekly
            ).onSuccess {
                isCreateClassLoading = false
                className = ""
                selectedDays = emptySet()
                onSuccess()
            }.onFailure { err ->
                isCreateClassLoading = false
                val msg = err.message.orEmpty()
                createClassError = if (msg.contains("401", ignoreCase = true)) {
                    "Session expired. Please sign in again."
                } else if (msg.contains("404", ignoreCase = true)) {
                    "Subject not found. Please choose another subject."
                } else {
                    msg.ifBlank { "Failed to create class" }
                }
            }
        }
    }
}

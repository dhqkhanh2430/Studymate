package com.example.studymate.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class ClassManager(
    private val scope: CoroutineScope,
    private val getAuthToken: () -> String,
    private val context: Context? = null
) {
    // Subject Class State
    var className by mutableStateOf("")
    var subjectsList by mutableStateOf<List<SubjectDto>>(emptyList())
    var selectedSubject by mutableStateOf<SubjectDto?>(null)
    var selectedTime by mutableStateOf("10:00")
    var endTime by mutableStateOf("11:00")
    var reminder by mutableStateOf("10 min before")
    var selectedDays by mutableStateOf<Set<Int>>(setOf(0, 2))
    var repeatWeekly by mutableStateOf(true)
    var isCreateClassLoading by mutableStateOf(false)
    var createClassError by mutableStateOf<String?>(null)

    var classesList by mutableStateOf<List<ClassDto>>(emptyList())
    var isLoadingClasses by mutableStateOf(false)

    fun loadClasses() {
        val token = getAuthToken()
        if (token.isBlank()) return
        scope.launch {
            isLoadingClasses = true
            ClassApiClient.listClasses(token).onSuccess { list ->
                classesList = list
            }
            isLoadingClasses = false
        }
    }

    fun deleteClass(classId: String, onSuccess: () -> Unit = {}) {
        val token = getAuthToken()
        if (token.isBlank()) return
        scope.launch {
            context?.let { ClassReminderScheduler.cancelClassReminder(it, classId) }
            ClassApiClient.deleteClass(token, classId).onSuccess {
                loadClasses()
                onSuccess()
            }
        }
    }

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

        val timeToSave = if (endTime.isNotBlank()) "$trimmedTime–$endTime" else trimmedTime
        val daysInts = selectedDays.map { it + 1 }.sorted()

        scope.launch {
            isCreateClassLoading = true
            createClassError = null
            ClassApiClient.createClass(
                token = token,
                subjectId = targetSubject.subjectId,
                className = trimmedClassName,
                time = timeToSave,
                daysOfWeek = daysInts,
                repeatWeekly = repeatWeekly
            ).onSuccess { createdClass ->
                isCreateClassLoading = false
                context?.let { ctx ->
                    ClassReminderScheduler.scheduleClassReminder(
                        context = ctx,
                        classId = createdClass.classId,
                        className = trimmedClassName,
                        subjectName = targetSubject.name,
                        timeStr = timeToSave,
                        daysOfWeek = daysInts,
                        reminderStr = reminder
                    )
                }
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

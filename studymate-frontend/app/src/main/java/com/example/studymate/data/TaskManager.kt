package com.example.studymate.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Locale

fun defaultTomorrowDate(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, 1)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun formatDueAtIso(dateStr: String, timeStr: String): String {
    val cleanDate = dateStr.trim().split(" ", "T").firstOrNull()?.trim() ?: LocalDate.now().toString()
    val (hour, minute) = parseTimeString(timeStr)
    val zoneOffset = java.time.ZoneId.systemDefault().rules.getOffset(java.time.Instant.now())
    val offsetFormatted = zoneOffset.id
    val tzString = if (offsetFormatted == "Z") "+00:00" else if (!offsetFormatted.contains("+") && !offsetFormatted.startsWith("-")) "+$offsetFormatted" else offsetFormatted
    return String.format(Locale.US, "%sT%02d:%02d:00%s", cleanDate, hour, minute, tzString)
}

private fun parseTimeString(t: String): Pair<Int, Int> {
    val clean = t.trim().uppercase(Locale.US)
    try {
        val isPm = clean.contains("PM")
        val isAm = clean.contains("AM")
        val digits = clean.replace(Regex("[^0-9:]"), "").trim()
        val parts = digits.split(":")
        var h = parts.getOrNull(0)?.toIntOrNull() ?: 17
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        if (isPm && h < 12) h += 12
        if (isAm && h == 12) h = 0
        return Pair(h.coerceIn(0, 23), m.coerceIn(0, 59))
    } catch (_: Exception) {
        return Pair(17, 0)
    }
}

class TaskManager(
    private val scope: CoroutineScope,
    private val getAuthToken: () -> String
) {
    // Subject Task State
    var subjectTaskName by mutableStateOf("")
    var subjectsList by mutableStateOf<List<SubjectDto>>(emptyList())
    var selectedSubject by mutableStateOf<SubjectDto?>(null)
    var subjectDueDate by mutableStateOf(LocalDate.now().toString())
    var subjectTime by mutableStateOf("5:00 PM")
    var subjectPriority by mutableStateOf("Medium")
    var subjectNotes by mutableStateOf("")
    var isSubjectTaskLoading by mutableStateOf(false)
    var subjectTaskError by mutableStateOf<String?>(null)

    // Group Task State
    var groupTaskName by mutableStateOf("")
    var groupDueDate by mutableStateOf(defaultTomorrowDate())
    var groupTime by mutableStateOf("5:00 PM")
    var groupPriority by mutableStateOf("Medium")
    var groupNotes by mutableStateOf("")
    var groupsList by mutableStateOf<List<GroupDto>>(emptyList())
    var selectedGroup by mutableStateOf<GroupDto?>(null)
    var selectedMemberIds by mutableStateOf<Set<String>>(emptySet())
    var isLoadingGroups by mutableStateOf(false)
    var isGroupTaskSubmitting by mutableStateOf(false)
    var groupTaskError by mutableStateOf<String?>(null)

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

    fun createSubjectTask(onSuccess: () -> Unit) {
        val trimmedTaskName = subjectTaskName.trim()
        if (trimmedTaskName.isBlank()) {
            subjectTaskError = "Please enter a task name."
            return
        }
        val targetSubject = selectedSubject
        if (targetSubject == null) {
            subjectTaskError = "No subject selected. Please create a subject first!"
            return
        }
        val token = getAuthToken()
        if (token.isBlank()) {
            subjectTaskError = "Missing auth token. Please sign in again."
            return
        }

        val cleanDueDate = subjectDueDate.trim().split(" ", "T").firstOrNull()?.trim() ?: subjectDueDate.trim()
        val formattedDueAt = formatDueAtIso(cleanDueDate, subjectTime)

        scope.launch {
            isSubjectTaskLoading = true
            subjectTaskError = null
            TaskApiClient.createTask(
                token = token,
                subjectId = targetSubject.subjectId,
                title = trimmedTaskName,
                dueDate = cleanDueDate,
                dueAt = formattedDueAt,
                note = subjectNotes.trim().ifBlank { null },
                priority = subjectPriority.lowercase()
            ).onSuccess {
                isSubjectTaskLoading = false
                subjectTaskName = ""
                subjectNotes = ""
                onSuccess()
            }.onFailure { err ->
                isSubjectTaskLoading = false
                val msg = err.message.orEmpty()
                subjectTaskError = if (msg.contains("401", ignoreCase = true)) {
                    "Session expired. Please sign in again."
                } else if (msg.contains("404", ignoreCase = true)) {
                    "Subject not found. Please choose another subject."
                } else {
                    msg.ifBlank { "Failed to create task" }
                }
            }
        }
    }

    fun loadGroups(initialGroupId: String? = null) {
        val token = getAuthToken()
        if (token.isBlank()) {
            groupTaskError = "Missing auth token. Please sign in again."
            return
        }
        scope.launch {
            isLoadingGroups = true
            groupTaskError = null
            GroupApiClient.listMyGroups(token)
                .onSuccess { list ->
                    groupsList = list
                    val target = if (!initialGroupId.isNullOrBlank()) {
                        list.find { it.groupId == initialGroupId } ?: list.firstOrNull()
                    } else {
                        list.firstOrNull()
                    }
                    selectedGroup = target
                    selectedMemberIds = emptySet()
                }
                .onFailure { err ->
                    groupTaskError = err.message ?: "Failed to load groups"
                }
            isLoadingGroups = false
        }
    }

    fun createGroupTask(onSuccess: () -> Unit) {
        val cleanTitle = groupTaskName.trim()
        val group = selectedGroup
        if (cleanTitle.isBlank()) {
            groupTaskError = "Please enter a task name."
            return
        }
        if (group == null) {
            groupTaskError = "Please select a group first."
            return
        }
        val token = getAuthToken()
        if (token.isBlank()) {
            groupTaskError = "Missing auth token. Please sign in again."
            return
        }

        val cleanDueDate = groupDueDate.trim().split(" ", "T").firstOrNull()?.trim() ?: groupDueDate.trim()
        val formattedDueAt = formatDueAtIso(cleanDueDate, groupTime)

        scope.launch {
            isGroupTaskSubmitting = true
            groupTaskError = null
            GroupApiClient.createGroupTask(
                token = token,
                groupId = group.groupId,
                title = cleanTitle,
                dueDate = cleanDueDate,
                dueAt = formattedDueAt,
                note = groupNotes.trim().ifBlank { null },
                priority = groupPriority.lowercase(),
                assignedTo = selectedMemberIds.toList(),
            ).onSuccess {
                isGroupTaskSubmitting = false
                groupTaskName = ""
                groupNotes = ""
                onSuccess()
            }.onFailure { err ->
                isGroupTaskSubmitting = false
                groupTaskError = err.message?.ifBlank { "Failed to create group task" } ?: "Failed to create group task"
            }
        }
    }
}

package com.example.studymate.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

data class SubjectItemUi(
    val id: String,
    val name: String,
    val taskCountText: String,
    val iconTint: Color,
    val iconBg: Color
)

data class StudyGroupItemUi(
    val id: String,
    val name: String,
    val membersText: String,
    val badgeText: String
)

fun SubjectDto.toSubjectItemUi(): SubjectItemUi {
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (_: Exception) {
        Color(0xFF8A00FF)
    }
    val taskLabel = if (totalCount > 0) {
        "$pendingCount pending · $totalCount tasks"
    } else {
        description?.takeIf { it.isNotBlank() } ?: "0 tasks"
    }
    return SubjectItemUi(
        id = subjectId,
        name = name,
        taskCountText = taskLabel,
        iconTint = parsedColor,
        iconBg = parsedColor.copy(alpha = 0.14f)
    )
}

fun GroupDto.toStudyGroupItemUi(): StudyGroupItemUi {
    val badge = if (inviteCode.isNotBlank()) inviteCode.take(2).uppercase() else name.take(2).uppercase()
    val tasksInfo = if (totalTaskCount > 0) " · $pendingTaskCount/$totalTaskCount tasks" else ""
    return StudyGroupItemUi(
        id = groupId,
        name = name,
        membersText = "$memberCount member(s)$tasksInfo",
        badgeText = badge
    )
}

class SettingsManager(
    private val scope: CoroutineScope,
    private val getAuthToken: () -> String
) {
    var subjectDtos by mutableStateOf<List<SubjectDto>>(emptyList())
        private set
    var groupDtos by mutableStateOf<List<GroupDto>>(emptyList())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var statusMessage by mutableStateOf<String?>(null)

    var showCreateDialog by mutableStateOf(false)
    var selectedSubjectForMenu by mutableStateOf<SubjectDto?>(null)
    var editingSubject by mutableStateOf<SubjectDto?>(null)
    var selectedGroupForMenu by mutableStateOf<GroupDto?>(null)

    val uiSubjects: List<SubjectItemUi>
        get() = subjectDtos.map { it.toSubjectItemUi() }

    val uiGroups: List<StudyGroupItemUi>
        get() = groupDtos.map { it.toStudyGroupItemUi() }

    fun refreshData() {
        val token = getAuthToken()
        if (token.isBlank()) {
            statusMessage = "Missing auth token. Please sign in first."
            return
        }
        scope.launch {
            isLoading = true
            statusMessage = null

            SubjectApiClient.listSubjects(token)
                .onSuccess { subjectDtos = it }
                .onFailure { err -> statusMessage = err.message ?: "Failed to load subjects" }

            GroupApiClient.listMyGroups(token)
                .onSuccess { groupDtos = it }
                .onFailure { err ->
                    if (statusMessage == null) statusMessage = err.message ?: "Failed to load groups"
                }

            isLoading = false
        }
    }

    fun createSubject(name: String, description: String, colorHex: String) {
        val token = getAuthToken()
        showCreateDialog = false
        scope.launch {
            isLoading = true
            SubjectApiClient.createSubject(
                token = token,
                name = name,
                colorHex = colorHex,
                description = description
            ).onSuccess {
                refreshData()
            }.onFailure { err ->
                isLoading = false
                statusMessage = err.message ?: "Create subject failed"
            }
        }
    }

    fun updateSubject(subjectId: String, name: String, description: String, colorHex: String) {
        val token = getAuthToken()
        editingSubject = null
        scope.launch {
            isLoading = true
            SubjectApiClient.updateSubject(
                token = token,
                subjectId = subjectId,
                name = name,
                colorHex = colorHex,
                description = description
            ).onSuccess {
                refreshData()
            }.onFailure { err ->
                isLoading = false
                statusMessage = err.message ?: "Update subject failed"
            }
        }
    }

    fun deleteSubject(subjectId: String) {
        val token = getAuthToken()
        val targetName = selectedSubjectForMenu?.name.orEmpty()
        selectedSubjectForMenu = null
        scope.launch {
            isLoading = true
            SubjectApiClient.deleteSubject(
                token = token,
                subjectId = subjectId
            ).onSuccess { deletedTasks ->
                statusMessage = "Deleted '$targetName' ($deletedTasks linked tasks removed)"
                refreshData()
            }.onFailure { err ->
                isLoading = false
                statusMessage = err.message ?: "Delete subject failed"
            }
        }
    }
}

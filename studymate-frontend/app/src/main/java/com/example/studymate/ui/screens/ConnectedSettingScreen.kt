package com.example.studymate.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
import kotlinx.coroutines.launch

private val ConnectedPurple = Color(0xFF8A00FF)
private val ConnectedPurpleSoft = Color(0xFFF3E8FF)
private val ConnectedCardBg = Color(0xFFFFFFFF)
private val ConnectedTextPrimary = Color(0xFF14111A)
private val ConnectedTextSecondary = Color(0xFF7A7587)

fun SubjectDto.toSubjectItemUi(): SubjectItemUi {
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (_: Exception) {
        ConnectedPurple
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

@Composable
fun ConnectedSettingsScreen(
    authToken: String,
    isDarkMode: Boolean = false,
    onDarkModeChanged: (Boolean) -> Unit = {},
    onBackClick: () -> Unit = {},
    onNavigateToReminderSettings: () -> Unit = {},
    groups: List<StudyGroupItemUi> = emptyList()
) {
    val scope = rememberCoroutineScope()
    var subjectDtos by remember { mutableStateOf<List<SubjectDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedSubjectForMenu by remember { mutableStateOf<SubjectDto?>(null) }
    var editingSubject by remember { mutableStateOf<SubjectDto?>(null) }
    var showReminderSettings by remember { mutableStateOf(false) }

    fun refreshSubjects() {
        if (authToken.isBlank()) {
            statusMessage = "Missing auth token. Please sign in first."
            return
        }
        scope.launch {
            isLoading = true
            SubjectApiClient.listSubjects(authToken)
                .onSuccess { list ->
                    subjectDtos = list
                    statusMessage = null
                }
                .onFailure { err ->
                    statusMessage = err.message ?: "Failed to load subjects"
                }
            isLoading = false
        }
    }

    LaunchedEffect(authToken) {
        refreshSubjects()
    }

    val uiSubjects = remember(subjectDtos) {
        subjectDtos.map { it.toSubjectItemUi() }
    }

    if (showReminderSettings) {
        ReminderSettingsScreen(
            onBackClick = { showReminderSettings = false },
            onSaveSettings = { _, _ -> showReminderSettings = false }
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            SettingsScreen(
                subjects = uiSubjects,
                groups = groups,
                initialDarkMode = isDarkMode,
                onDarkModeChanged = onDarkModeChanged,
                onBackClick = onBackClick,
                onTaskRemindersClick = {
                    showReminderSettings = true
                    onNavigateToReminderSettings()
                },
                onAddSubjectClick = {
                    statusMessage = null
                    showCreateDialog = true
                },
                onSubjectMenuClick = { item ->
                    selectedSubjectForMenu = subjectDtos.find { it.subjectId == item.id }
                }
            )

            if (isLoading || statusMessage != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = ConnectedCardBg,
                    border = BorderStroke(1.dp, ConnectedPurpleSoft),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isLoading) "Syncing subjects..." else statusMessage.orEmpty(),
                            fontSize = 12.sp,
                            color = if (
                                statusMessage?.startsWith("HTTP") == true ||
                                statusMessage?.contains("Failed") == true ||
                                statusMessage?.contains("Missing") == true
                            ) {
                                Color(0xFFD93025)
                            } else {
                                ConnectedTextPrimary
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (!isLoading && statusMessage != null) {
                            Text(
                                text = "Dismiss",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ConnectedPurple,
                                modifier = Modifier
                                    .padding(start = 12.dp)
                                    .clickable { statusMessage = null }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        SubjectEditorDialog(
            title = "New Subject",
            initialName = "",
            initialDescription = "",
            initialColorHex = "#4F46E5",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, colorHex ->
                showCreateDialog = false
                scope.launch {
                    isLoading = true
                    SubjectApiClient.createSubject(
                        token = authToken,
                        name = name,
                        colorHex = colorHex,
                        description = desc
                    ).onSuccess {
                        refreshSubjects()
                    }.onFailure { err ->
                        isLoading = false
                        statusMessage = err.message ?: "Create subject failed"
                    }
                }
            }
        )
    }

    selectedSubjectForMenu?.let { target ->
        AlertDialog(
            onDismissRequest = { selectedSubjectForMenu = null },
            title = { Text(text = target.name, fontWeight = FontWeight.Bold) },
            text = { Text(text = "Choose an action for this subject:") },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedSubjectForMenu = null
                        editingSubject = target
                    }
                ) {
                    Text("Edit", color = ConnectedPurple)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        selectedSubjectForMenu = null
                        scope.launch {
                            isLoading = true
                            SubjectApiClient.deleteSubject(
                                token = authToken,
                                subjectId = target.subjectId
                            ).onSuccess { deletedTasks ->
                                statusMessage = "Deleted '${target.name}' ($deletedTasks linked tasks removed)"
                                refreshSubjects()
                            }.onFailure { err ->
                                isLoading = false
                                statusMessage = err.message ?: "Delete subject failed"
                            }
                        }
                    }
                ) {
                    Text("Delete", color = Color(0xFFD93025))
                }
            }
        )
    }

    editingSubject?.let { target ->
        SubjectEditorDialog(
            title = "Edit Subject",
            initialName = target.name,
            initialDescription = target.description.orEmpty(),
            initialColorHex = target.colorHex,
            onDismiss = { editingSubject = null },
            onConfirm = { name, desc, colorHex ->
                editingSubject = null
                scope.launch {
                    isLoading = true
                    SubjectApiClient.updateSubject(
                        token = authToken,
                        subjectId = target.subjectId,
                        name = name,
                        colorHex = colorHex,
                        description = desc
                    ).onSuccess {
                        refreshSubjects()
                    }.onFailure { err ->
                        isLoading = false
                        statusMessage = err.message ?: "Update subject failed"
                    }
                }
            }
        )
    }
}

@Composable
private fun SubjectEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialColorHex: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var colorHex by remember { mutableStateOf(initialColorHex) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val colorPresets = listOf("#4F46E5", "#8A00FF", "#2E7D32", "#B45309", "#D53F8C")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text("Subject name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(text = "Color", fontSize = 12.sp, color = ConnectedTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colorPresets.forEach { hex ->
                        val c = Color(android.graphics.Color.parseColor(hex))
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (colorHex.equals(hex, ignoreCase = true)) 2.5.dp else 1.dp,
                                    color = if (colorHex.equals(hex, ignoreCase = true)) ConnectedTextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        fontSize = 12.sp,
                        color = Color(0xFFD93025)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        validationError = "Subject name is required."
                    } else {
                        onConfirm(trimmed, description.trim(), colorHex)
                    }
                }
            ) {
                Text("Save", color = ConnectedPurple, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ConnectedTextSecondary)
            }
        }
    )
}

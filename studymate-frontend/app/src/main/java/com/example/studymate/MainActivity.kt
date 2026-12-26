package com.example.studymate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.AuthApiClient
import com.example.studymate.data.AuthSessionStore
import com.example.studymate.data.ClassManager
import com.example.studymate.data.GroupDto
import com.example.studymate.data.PersistedSession
import com.example.studymate.data.SettingsManager
import com.example.studymate.data.StudyPostDto
import com.example.studymate.data.TaskManager
import com.example.studymate.data.ThemeStore
import com.example.studymate.ui.screens.AssistantScreen
import com.example.studymate.ui.screens.CommunityScreen
import com.example.studymate.ui.screens.CreateClassScreen
import com.example.studymate.ui.screens.CreateGroupScreen
import com.example.studymate.ui.screens.CreateSubjectScreen
import com.example.studymate.ui.screens.CreateTaskScreen
import com.example.studymate.ui.screens.CreateTaskSubjectScreen
import com.example.studymate.ui.screens.FocusManager
import com.example.studymate.ui.screens.FocusModeScreen
import com.example.studymate.ui.screens.GroupDetailDialog
import com.example.studymate.ui.screens.GroupDetailScreen
import com.example.studymate.ui.screens.GroupsScreen
import com.example.studymate.ui.screens.HomeScreen
import com.example.studymate.ui.screens.NewStudyPostScreen
import com.example.studymate.ui.screens.ReminderSettingsScreen
import com.example.studymate.ui.screens.SettingsScreen
import com.example.studymate.ui.screens.StatusToastBanner
import com.example.studymate.ui.screens.SubjectEditorDialog
import com.example.studymate.ui.screens.SignInScreen
import com.example.studymate.ui.screens.SignUpScreen
import com.example.studymate.ui.screens.StudyInsightsScreen
import com.example.studymate.ui.screens.TimelineScreen
import com.example.studymate.ui.theme.StudyMateTheme
import kotlinx.coroutines.launch
import android.app.Activity

private enum class AppRoute {
    SIGN_IN,
    SIGN_UP,
    DASHBOARD,
    SETTINGS,
    REMINDER_SETTINGS,
    TIMELINE,
    CREATE_TASK,
    CREATE_CLASS,
    CREATE_SUBJECT,
    GROUPS,
    GROUP_DETAIL,
    CREATE_GROUP,
    CREATE_GROUP_TASK,
    FOCUS_MODE,
    COMMUNITY,
    NEW_STUDY_POST,
    ASSISTANT,
    STUDY_STATS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            var isDarkMode by remember { mutableStateOf(ThemeStore.loadDarkMode(context)) }

            StudyMateTheme(darkTheme = isDarkMode) {
                StudyMateAuthFlow(
                    isDarkMode = isDarkMode,
                    onDarkModeChanged = { dark ->
                        isDarkMode = dark
                        ThemeStore.saveDarkMode(context, dark)
                    }
                )
            }
        }
    }
}

@Composable
private fun StudyMateAuthFlow(
    isDarkMode: Boolean = false,
    onDarkModeChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var savedSession by remember { mutableStateOf<PersistedSession?>(AuthSessionStore.load(context)) }
    var route by remember {
        mutableStateOf(if (savedSession?.token?.isNotBlank() == true) AppRoute.DASHBOARD else AppRoute.SIGN_IN)
    }
    var isLoading by remember { mutableStateOf(false) }
    var jsonResponseText by remember { mutableStateOf<String?>(null) }
    var apiErrorText by remember { mutableStateOf<String?>(null) }
    var selectedGroup by remember { mutableStateOf<GroupDto?>(null) }
    var selectedGroupIdForTask by remember { mutableStateOf<String?>(null) }
    var editingStudyPost by remember { mutableStateOf<StudyPostDto?>(null) }

    val focusManager = remember(savedSession?.token) {
        FocusManager(
            scope = scope,
            getAuthToken = { savedSession?.token.orEmpty() }
        )
    }

    LaunchedEffect(savedSession?.token) {
        val token = savedSession?.token.orEmpty()
        if (token.isNotBlank()) {
            AuthApiClient.validateSession(token)
                .onSuccess {
                    // Sync FCM token
                    (context as? android.app.Activity)?.let { activity ->
                        FcmHelper.syncToken(activity, token)
                    }
                }
                .onFailure {
                    AuthSessionStore.clear(context)
                    savedSession = null
                    route = AppRoute.SIGN_IN
                }
        }
    }

    when (route) {
        AppRoute.SIGN_IN -> {
            Column(modifier = Modifier.fillMaxSize()) {
                AuthResponseBanner(
                    jsonText = jsonResponseText,
                    onClear = { jsonResponseText = null },
                    onGoDashboard = { route = AppRoute.DASHBOARD }
                )

                SignInScreen(
                    isLoading = isLoading,
                    serverError = apiErrorText,
                    onSignInClick = { email, password, _ ->
                        scope.launch {
                            isLoading = true
                            apiErrorText = null
                            jsonResponseText = null
                            AuthApiClient.login(identifier = email, password = password)
                                .onSuccess { prettyJson ->
                                    jsonResponseText = prettyJson
                                    savedSession = AuthSessionStore.saveFromJson(context, prettyJson)
                                    savedSession?.token?.let { token ->
                                        (context as? Activity)?.let { activity ->
                                            FcmHelper.syncToken(activity, token)
                                        }
                                    }
                                    route = AppRoute.DASHBOARD
                                }
                                .onFailure { err ->
                                    val msg = err.message.orEmpty()
                                    apiErrorText = if (
                                        msg.contains("401", ignoreCase = true) ||
                                        msg.contains("Unauthorized", ignoreCase = true) ||
                                        msg.contains("Invalid email", ignoreCase = true)
                                    ) {
                                        "Wrong password, please try again!"
                                    } else {
                                        msg.ifBlank { "Login failed" }
                                    }
                                }
                            isLoading = false
                        }
                    },
                    onCreateAccountClick = {
                        apiErrorText = null
                        jsonResponseText = null
                        route = AppRoute.SIGN_UP
                    }
                )
            }
        }

        AppRoute.SIGN_UP -> {
            Column(modifier = Modifier.fillMaxSize()) {
                AuthResponseBanner(
                    jsonText = jsonResponseText,
                    onClear = { jsonResponseText = null },
                    onGoDashboard = { route = AppRoute.DASHBOARD }
                )

                SignUpScreen(
                    isLoading = isLoading,
                    serverError = apiErrorText,
                    onSignUpClick = { email, username, password, fullName ->
                        scope.launch {
                            isLoading = true
                            apiErrorText = null
                            jsonResponseText = null
                            AuthApiClient.register(
                                email = email,
                                username = username,
                                password = password,
                                fullName = fullName
                            )
                                .onSuccess { prettyJson ->
                                    jsonResponseText = prettyJson
                                    savedSession = AuthSessionStore.saveFromJson(context, prettyJson)
                                    savedSession?.token?.let { token ->
                                        (context as? Activity)?.let { activity ->
                                            FcmHelper.syncToken(activity, token)
                                        }
                                    }
                                    route = AppRoute.DASHBOARD
                                }
                                .onFailure { err -> apiErrorText = err.message ?: "Register failed" }
                            isLoading = false
                        }
                    },
                    onSignInClick = {
                        apiErrorText = null
                        jsonResponseText = null
                        route = AppRoute.SIGN_IN
                    }
                )
            }
        }

        AppRoute.DASHBOARD -> {
            HomeScreen(
                session = savedSession,
                onSignOut = {
                    focusManager.stopAndSaveSession(completedNaturally = false)
                    AuthSessionStore.clear(context)
                    savedSession = null
                    jsonResponseText = null
                    apiErrorText = null
                    route = AppRoute.SIGN_IN
                },
                onNavigateToSettings = { route = AppRoute.SETTINGS },
                onNavigateToTimeline = { route = AppRoute.TIMELINE },
                onNavigateToCreateTask = { route = AppRoute.CREATE_TASK },
                onNavigateToCreateClass = { route = AppRoute.CREATE_CLASS },
                onNavigateToCreateGroup = { route = AppRoute.GROUPS },
                onNavigateToCreateSubject = { route = AppRoute.CREATE_SUBJECT },
                onNavigateToAssistant = { route = AppRoute.ASSISTANT },
                onNavigateToFocusMode = { route = AppRoute.FOCUS_MODE },
                onNavigateToCommunity = { route = AppRoute.COMMUNITY },
                onNavigateToStats = { route = AppRoute.STUDY_STATS }
            )
        }

        AppRoute.SETTINGS -> {
            val settingsManager = remember(savedSession?.token) {
                SettingsManager(
                    scope = scope,
                    getAuthToken = { savedSession?.token.orEmpty() }
                )
            }

            LaunchedEffect(savedSession?.token) {
                settingsManager.refreshData()
            }

            Box(modifier = Modifier.fillMaxSize()) {
                SettingsScreen(
                    subjects = settingsManager.uiSubjects,
                    groups = settingsManager.uiGroups,
                    initialDarkMode = isDarkMode,
                    userFullName = savedSession?.user?.fullName.orEmpty(),
                    userEmail = savedSession?.user?.email.orEmpty(),
                    streakCount = savedSession?.streak?.currentStreak ?: 1,
                    onDarkModeChanged = onDarkModeChanged,
                    onBackClick = { route = AppRoute.DASHBOARD },
                    onTaskRemindersClick = { route = AppRoute.REMINDER_SETTINGS },
                    onSignOut = {
                        scope.launch {
                            val token = savedSession?.token.orEmpty()
                            if (token.isNotBlank()) {
                                try {
                                    AuthApiClient.logout(token)
                                } catch (_: Exception) {}
                            }
                            AuthSessionStore.clear(context)
                            savedSession = null
                            route = AppRoute.SIGN_IN
                        }
                    },
                    onAddSubjectClick = {
                        settingsManager.statusMessage = null
                        settingsManager.showCreateDialog = true
                    },
                    onSubjectMenuClick = { item ->
                        settingsManager.selectedSubjectForMenu =
                            settingsManager.subjectDtos.find { it.subjectId == item.id }
                    },
                    onAddGroupClick = { route = AppRoute.CREATE_GROUP },
                    onGroupMenuClick = { item ->
                        settingsManager.selectedGroupForMenu =
                            settingsManager.groupDtos.find { it.groupId == item.id }
                    }
                )

                StatusToastBanner(
                    isLoading = settingsManager.isLoading,
                    statusMessage = settingsManager.statusMessage,
                    onDismiss = { settingsManager.statusMessage = null }
                )
            }

            if (settingsManager.showCreateDialog) {
                SubjectEditorDialog(
                    title = "New Subject",
                    initialName = "",
                    initialDescription = "",
                    initialColorHex = "#4F46E5",
                    onDismiss = { settingsManager.showCreateDialog = false },
                    onConfirm = { name, desc, colorHex ->
                        settingsManager.createSubject(name, desc, colorHex)
                    }
                )
            }

            settingsManager.selectedSubjectForMenu?.let { target ->
                AlertDialog(
                    onDismissRequest = { settingsManager.selectedSubjectForMenu = null },
                    title = { Text(text = target.name, fontWeight = FontWeight.Bold) },
                    text = { Text(text = "Choose an action for this subject:") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                settingsManager.selectedSubjectForMenu = null
                                settingsManager.editingSubject = target
                            }
                        ) {
                            Text("Edit", color = Color(0xFF8A00FF))
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                settingsManager.deleteSubject(target.subjectId)
                            }
                        ) {
                            Text("Delete", color = Color(0xFFD93025))
                        }
                    }
                )
            }

            settingsManager.editingSubject?.let { target ->
                SubjectEditorDialog(
                    title = "Edit Subject",
                    initialName = target.name,
                    initialDescription = target.description.orEmpty(),
                    initialColorHex = target.colorHex,
                    onDismiss = { settingsManager.editingSubject = null },
                    onConfirm = { name, desc, colorHex ->
                        settingsManager.updateSubject(target.subjectId, name, desc, colorHex)
                    }
                )
            }

            settingsManager.selectedGroupForMenu?.let { targetGroup ->
                GroupDetailDialog(
                    group = targetGroup,
                    onDismiss = { settingsManager.selectedGroupForMenu = null },
                    onNavigateToGroupDetail = {
                        selectedGroup = targetGroup
                        settingsManager.selectedGroupForMenu = null
                        route = AppRoute.GROUP_DETAIL
                    }
                )
            }
        }

        AppRoute.REMINDER_SETTINGS -> {
            ReminderSettingsScreen(
                onBackClick = { route = AppRoute.SETTINGS }
            )
        }

        AppRoute.TIMELINE -> {
            TimelineScreen(
                authToken = savedSession?.token.orEmpty(),
                onNavigateHome = { route = AppRoute.DASHBOARD },
                onAddClick = { route = AppRoute.CREATE_TASK },
                onNavigateCommunity = { route = AppRoute.COMMUNITY }
            )
        }

        AppRoute.CREATE_TASK -> {
            val taskManager = remember(savedSession?.token) {
                TaskManager(
                    scope = scope,
                    getAuthToken = { savedSession?.token.orEmpty() }
                )
            }

            LaunchedEffect(savedSession?.token) {
                taskManager.loadSubjects()
            }

            CreateTaskSubjectScreen(
                taskName = taskManager.subjectTaskName,
                onTaskNameChange = { taskManager.subjectTaskName = it },
                subjectsList = taskManager.subjectsList,
                selectedSubject = taskManager.selectedSubject,
                onSelectSubject = { taskManager.selectedSubject = it },
                dueDate = taskManager.subjectDueDate,
                onDueDateChange = { taskManager.subjectDueDate = it },
                time = taskManager.subjectTime,
                onTimeChange = { taskManager.subjectTime = it },
                priority = taskManager.subjectPriority,
                onPriorityChange = { taskManager.subjectPriority = it },
                notes = taskManager.subjectNotes,
                onNotesChange = { taskManager.subjectNotes = it },
                isLoading = taskManager.isSubjectTaskLoading,
                errorMessage = taskManager.subjectTaskError,
                onBackClick = { route = AppRoute.DASHBOARD },
                onCloseClick = { route = AppRoute.DASHBOARD },
                onSwitchToGroupTab = { route = AppRoute.CREATE_GROUP_TASK },
                onCreateTaskClick = {
                    taskManager.createSubjectTask {
                        route = AppRoute.DASHBOARD
                    }
                }
            )
        }

        AppRoute.CREATE_CLASS -> {
            val classManager = remember(savedSession?.token) {
                ClassManager(
                    scope = scope,
                    getAuthToken = { savedSession?.token.orEmpty() }
                )
            }

            LaunchedEffect(savedSession?.token) {
                classManager.loadSubjects()
            }

            CreateClassScreen(
                className = classManager.className,
                onClassNameChange = { classManager.className = it },
                subjectsList = classManager.subjectsList,
                selectedSubject = classManager.selectedSubject,
                onSelectSubject = { classManager.selectedSubject = it },
                selectedTime = classManager.selectedTime,
                onTimeChange = { classManager.selectedTime = it },
                selectedDays = classManager.selectedDays,
                onDayToggle = { index ->
                    classManager.selectedDays = if (index in classManager.selectedDays) {
                        classManager.selectedDays - index
                    } else {
                        classManager.selectedDays + index
                    }
                },
                repeatWeekly = classManager.repeatWeekly,
                onToggleRepeat = { classManager.repeatWeekly = !classManager.repeatWeekly },
                isLoading = classManager.isCreateClassLoading,
                errorMessage = classManager.createClassError,
                onBackClick = { route = AppRoute.DASHBOARD },
                onCreateClassClick = {
                    classManager.createClass {
                        route = AppRoute.DASHBOARD
                    }
                }
            )
        }

        AppRoute.CREATE_SUBJECT -> {
            CreateSubjectScreen(
                authToken = savedSession?.token.orEmpty(),
                onBackClick = { route = AppRoute.DASHBOARD },
                onSubjectCreated = { route = AppRoute.DASHBOARD }
            )
        }

        AppRoute.GROUPS -> {
            GroupsScreen(
                authToken = savedSession?.token.orEmpty(),
                onBackClick = { route = AppRoute.DASHBOARD },
                onNavigateToCreateGroup = { route = AppRoute.CREATE_GROUP },
                onSelectGroup = { group ->
                    selectedGroup = group
                    route = AppRoute.GROUP_DETAIL
                }
            )
        }

        AppRoute.GROUP_DETAIL -> {
            val currentGroup = selectedGroup
            if (currentGroup != null) {
                GroupDetailScreen(
                    authToken = savedSession?.token.orEmpty(),
                    currentUserId = savedSession?.user?.userId.orEmpty(),
                    group = currentGroup,
                    onBackClick = { route = AppRoute.GROUPS },
                    onAssignTaskClick = { groupId ->
                        selectedGroupIdForTask = groupId
                        route = AppRoute.CREATE_GROUP_TASK
                    }
                )
            } else {
                route = AppRoute.GROUPS
            }
        }

        AppRoute.CREATE_GROUP -> {
            CreateGroupScreen(
                authToken = savedSession?.token.orEmpty(),
                onBackClick = { route = AppRoute.GROUPS },
                onNavigateToGroupTasks = { groupId ->
                    selectedGroupIdForTask = groupId
                    route = AppRoute.CREATE_GROUP_TASK
                }
            )
        }

        AppRoute.CREATE_GROUP_TASK -> {
            val taskManager = remember(savedSession?.token) {
                TaskManager(
                    scope = scope,
                    getAuthToken = { savedSession?.token.orEmpty() }
                )
            }

            LaunchedEffect(savedSession?.token, selectedGroupIdForTask) {
                taskManager.loadGroups(selectedGroupIdForTask)
            }

            CreateTaskScreen(
                taskName = taskManager.groupTaskName,
                onTaskNameChange = { taskManager.groupTaskName = it },
                dueDate = taskManager.groupDueDate,
                onDueDateChange = { taskManager.groupDueDate = it },
                time = taskManager.groupTime,
                onTimeChange = { taskManager.groupTime = it },
                priority = taskManager.groupPriority,
                onPriorityChange = { taskManager.groupPriority = it },
                notes = taskManager.groupNotes,
                onNotesChange = { taskManager.groupNotes = it },
                groups = taskManager.groupsList,
                selectedGroup = taskManager.selectedGroup,
                onSelectGroup = { group ->
                    taskManager.selectedGroup = group
                    taskManager.selectedMemberIds = emptySet()
                },
                selectedMemberIds = taskManager.selectedMemberIds,
                onToggleMemberSelect = { memberId ->
                    taskManager.selectedMemberIds = if (memberId in taskManager.selectedMemberIds) {
                        taskManager.selectedMemberIds - memberId
                    } else {
                        taskManager.selectedMemberIds + memberId
                    }
                },
                onSelectAllMembers = {
                    val all = taskManager.selectedGroup?.members.orEmpty().map { it.userId }.toSet()
                    taskManager.selectedMemberIds = all
                },
                onClearAllMembers = {
                    taskManager.selectedMemberIds = emptySet()
                },
                isLoadingGroups = taskManager.isLoadingGroups,
                isSubmitting = taskManager.isGroupTaskSubmitting,
                errorMessage = taskManager.groupTaskError,
                onRefreshGroups = { taskManager.loadGroups(selectedGroupIdForTask) },
                onBackClick = {
                    if (selectedGroup != null) {
                        route = AppRoute.GROUP_DETAIL
                    } else {
                        route = AppRoute.GROUPS
                    }
                },
                onCloseClick = { route = AppRoute.GROUPS },
                onSwitchToSubjectTab = { route = AppRoute.CREATE_TASK },
                onCreateTaskClick = {
                    taskManager.createGroupTask {
                        if (selectedGroup != null) {
                            route = AppRoute.GROUP_DETAIL
                        } else {
                            route = AppRoute.GROUPS
                        }
                    }
                }
            )
        }

        AppRoute.FOCUS_MODE -> {
            FocusModeScreen(

                focusManager = focusManager,
                authToken = savedSession?.token.orEmpty(),
                onBackClick = { route = AppRoute.DASHBOARD }
            )
        }

        AppRoute.COMMUNITY -> {
            CommunityScreen(
                authToken = savedSession?.token.orEmpty(),
                onNewPostClick = {
                    editingStudyPost = null
                    route = AppRoute.NEW_STUDY_POST
                },
                onEditPostClick = { targetPost ->
                    editingStudyPost = targetPost
                    route = AppRoute.NEW_STUDY_POST
                },
                onHomeNavClick = { route = AppRoute.DASHBOARD },
                onTimelineNavClick = { route = AppRoute.TIMELINE },
                onCommunityNavClick = { route = AppRoute.COMMUNITY }
            )
        }

        AppRoute.NEW_STUDY_POST -> {
            NewStudyPostScreen(
                session = savedSession,
                editingPost = editingStudyPost,
                onCancelClick = {
                    editingStudyPost = null
                    route = AppRoute.COMMUNITY
                },
                onPostSaved = {
                    editingStudyPost = null
                    route = AppRoute.COMMUNITY
                }
            )
        }

        AppRoute.ASSISTANT -> {
            AssistantScreen(
                authToken = savedSession?.token.orEmpty(),
                onBackClick = { route = AppRoute.DASHBOARD }
            )
        }

        AppRoute.STUDY_STATS -> {
            StudyInsightsScreen(
                authToken = savedSession?.token.orEmpty(),
                onHomeClick = { route = AppRoute.DASHBOARD },
                onTimelineClick = { route = AppRoute.TIMELINE },
                onCommunityClick = { route = AppRoute.COMMUNITY }
            )
        }
    }
}

@Composable
private fun AuthResponseBanner(
    jsonText: String?,
    onClear: () -> Unit,
    onGoDashboard: () -> Unit
) {
    if (jsonText == null) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFBF8FF),
        border = BorderStroke(1.dp, Color(0xFFDDC6FF))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Auth API Response (JSON)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6800D6)
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF1A1426)
            ) {
                Text(
                    text = jsonText,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFF3E8FF),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onClear,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Close", fontSize = 13.sp)
                }
                Button(
                    onClick = onGoDashboard,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF8A00FF),
                        contentColor = Color.White
                    )
                ) {
                    Text("Go to Dashboard", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, showSystemUi = true)
@Composable
private fun StudyMateAuthFlowPreview() {
    MaterialTheme {
        StudyMateAuthFlow()
    }
}
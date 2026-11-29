package com.example.studymate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.studymate.data.GroupDto
import com.example.studymate.data.PersistedSession
import com.example.studymate.ui.screens.ConnectedSettingsScreen
import com.example.studymate.ui.screens.CreateGroupScreen
import com.example.studymate.ui.screens.CreateSubjectScreen
import com.example.studymate.ui.screens.CreateTaskScreen
import com.example.studymate.ui.screens.CreateTaskSubjectScreen
import com.example.studymate.ui.screens.GroupDetailScreen
import com.example.studymate.ui.screens.GroupsScreen
import com.example.studymate.ui.screens.HomeScreen
import com.example.studymate.ui.screens.ReminderSettingsScreen
import com.example.studymate.ui.screens.SignInScreen
import com.example.studymate.ui.screens.SignUpScreen
import com.example.studymate.ui.screens.TimelineScreen
import kotlinx.coroutines.launch

private enum class AppRoute {
    SIGN_IN,
    SIGN_UP,
    DASHBOARD,
    SETTINGS,
    REMINDER_SETTINGS,
    TIMELINE,
    CREATE_TASK,
    CREATE_SUBJECT,
    GROUPS,
    GROUP_DETAIL,
    CREATE_GROUP,
    CREATE_GROUP_TASK
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                StudyMateAuthFlow()
            }
        }
    }
}

@Composable
private fun StudyMateAuthFlow() {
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

    LaunchedEffect(savedSession?.token) {
        val token = savedSession?.token.orEmpty()
        if (token.isNotBlank()) {
            AuthApiClient.validateSession(token).onFailure {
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
                    AuthSessionStore.clear(context)
                    savedSession = null
                    jsonResponseText = null
                    apiErrorText = null
                    route = AppRoute.SIGN_IN
                },
                onNavigateToSettings = { route = AppRoute.SETTINGS },
                onNavigateToTimeline = { route = AppRoute.TIMELINE },
                onNavigateToCreateTask = { route = AppRoute.CREATE_TASK },
                onNavigateToCreateGroup = { route = AppRoute.GROUPS },
                onNavigateToCreateSubject = { route = AppRoute.CREATE_SUBJECT }
            )
        }

        AppRoute.SETTINGS -> {
            ConnectedSettingsScreen(
                authToken = savedSession?.token.orEmpty(),
                onBackClick = { route = AppRoute.DASHBOARD },
                onNavigateToReminderSettings = {
                    route = AppRoute.REMINDER_SETTINGS
                }
            )
        }

        AppRoute.REMINDER_SETTINGS -> {
            ReminderSettingsScreen(
                onBackClick = { route = AppRoute.SETTINGS }
            )
        }

        AppRoute.TIMELINE -> {
            TimelineScreen(
                onNavigateHome = { route = AppRoute.DASHBOARD },
                onAddClick = { route = AppRoute.CREATE_TASK }
            )
        }

        AppRoute.CREATE_TASK -> {
            CreateTaskSubjectScreen(
                authToken = savedSession?.token.orEmpty(),
                onBackClick = { route = AppRoute.DASHBOARD },
                onCloseClick = { route = AppRoute.DASHBOARD },
                onTaskCreated = { route = AppRoute.DASHBOARD }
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
            CreateTaskScreen(
                authToken = savedSession?.token.orEmpty(),
                initialGroupId = selectedGroupIdForTask,
                onBackClick = {
                    if (selectedGroup != null) {
                        route = AppRoute.GROUP_DETAIL
                    } else {
                        route = AppRoute.GROUPS
                    }
                },
                onCloseClick = { route = AppRoute.GROUPS },
                onSwitchToSubjectTab = { route = AppRoute.CREATE_TASK },
                onTaskCreated = {
                    if (selectedGroup != null) {
                        route = AppRoute.GROUP_DETAIL
                    } else {
                        route = AppRoute.GROUPS
                    }
                }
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
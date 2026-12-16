package com.example.studymate.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.R
import com.example.studymate.data.GroupApiClient
import com.example.studymate.data.GroupDto
import com.example.studymate.data.GroupSubjectDto
import com.example.studymate.data.UserSearchDto
import com.example.studymate.ui.theme.StudyMateTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ClassmateItem(
    val id: String,
    val name: String,
    val subject: String,
    val initials: String,
    val avatarBgColor: Color,
    val avatarTextColor: Color,
    val isSelected: Boolean,
)

private val AvatarPalette = listOf(
    Color(0xFFFCE7F3) to Color(0xFFC026D3),
    Color(0xFFFEF9C3) to Color(0xFFD97706),
    Color(0xFFE0F2FE) to Color(0xFF0284C7),
    Color(0xFFDCFCE7) to Color(0xFF16A34A),
    Color(0xFFF3E8FF) to Color(0xFF7C3AED),
)

private fun UserSearchDto.toClassmateItem(index: Int, isSelected: Boolean): ClassmateItem {
    val displayName = fullName.ifBlank { username.ifBlank { email } }
    val initials = displayName.split(" ")
        .mapNotNull { it.firstOrNull()?.toString() }
        .take(2)
        .joinToString("")
        .uppercase()
        .ifBlank { "SM" }
    val (bg, fg) = AvatarPalette[index % AvatarPalette.size]
    val subtitle = buildString {
        if (username.isNotBlank()) append("@$username")
        if (email.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(email)
        }
    }.ifBlank { "StudyMate member" }

    return ClassmateItem(
        id = userId,
        name = displayName,
        subject = subtitle,
        initials = initials,
        avatarBgColor = bg,
        avatarTextColor = fg,
        isSelected = isSelected,
    )
}

@Composable
fun CreateGroupScreen(
    modifier: Modifier = Modifier,
    authToken: String = "",
    onBackClick: () -> Unit = {},
    onCreateGroupClick: () -> Unit = {},
    onNavigateToGroupTasks: (String?) -> Unit = {},
) {
    BackHandler {
        onBackClick()
    }

    val scope = rememberCoroutineScope()
    var groupName by remember { mutableStateOf("") }
    var subjects by remember { mutableStateOf<List<GroupSubjectDto>>(emptyList()) }
    var selectedSubject by remember { mutableStateOf<GroupSubjectDto?>(null) }
    var isLoadingSubjects by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var searchedUsers by remember { mutableStateOf<List<UserSearchDto>>(emptyList()) }
    var selectedUserIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isSearching by remember { mutableStateOf(false) }
    var isCreating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var createdGroup by remember { mutableStateOf<GroupDto?>(null) }

    LaunchedEffect(authToken) {
        if (authToken.isBlank()) return@LaunchedEffect
        isLoadingSubjects = true
        GroupApiClient.listMySubjects(authToken)
            .onSuccess { list ->
                subjects = list
                if (selectedSubject == null) {
                    selectedSubject = list.firstOrNull()
                }
            }
        isLoadingSubjects = false
    }

    LaunchedEffect(authToken, searchQuery) {
        if (authToken.isBlank()) return@LaunchedEffect
        if (searchQuery.isNotBlank()) {
            delay(250)
        }
        isSearching = true
        GroupApiClient.searchUsers(token = authToken, query = searchQuery)
            .onSuccess { users ->
                searchedUsers = users
            }
            .onFailure { err ->
                if (searchedUsers.isEmpty()) {
                    errorMessage = err.message ?: "Could not load classmates"
                }
            }
        isSearching = false
    }

    val classmates = remember(searchedUsers, selectedUserIds) {
        searchedUsers.mapIndexed { idx, user ->
            user.toClassmateItem(index = idx, isSelected = user.userId in selectedUserIds)
        }
    }

    val selectedCount = selectedUserIds.size
    val canSubmit = groupName.trim().isNotEmpty() && !isCreating

    fun handleCreateGroup() {
        val cleanName = groupName.trim()
        if (cleanName.isBlank()) {
            errorMessage = "Please enter a group name."
            return
        }
        if (authToken.isBlank()) {
            errorMessage = "Missing auth token. Please sign in again."
            return
        }
        scope.launch {
            isCreating = true
            errorMessage = null
            GroupApiClient.createGroup(
                token = authToken,
                name = cleanName,
                subjectId = selectedSubject?.subjectId,
                memberIds = selectedUserIds.toList(),
            ).onSuccess { group ->
                createdGroup = group
                onCreateGroupClick()
            }.onFailure { err ->
                errorMessage = err.message?.ifBlank { "Failed to create group" } ?: "Failed to create group"
            }
            isCreating = false
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color(0xFFFBF8FF),
        topBar = {
            TopAppBarRow(
                onBackClick = onBackClick,
                onGroupTasksClick = { onNavigateToGroupTasks(createdGroup?.groupId) },
            )
        },
        bottomBar = {
            BottomActionSection(
                enabled = canSubmit,
                isLoading = isCreating,
                onCreateGroupClick = { handleCreateGroup() },
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeaderSection()
            }

            if (createdGroup != null) {
                item {
                    val group = createdGroup!!
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Group \"${group.name}\" created!",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF166534),
                            )
                            val subjectTag = group.subjectName?.let { "Subject: $it · " }.orEmpty()
                            Text(
                                text = "${subjectTag}Invite code: ${group.inviteCode} · ${group.memberCount} member(s)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF15803D),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onBackClick,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("Done", fontSize = 13.sp)
                                }
                                Button(
                                    onClick = { onNavigateToGroupTasks(group.groupId) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B1DF6)),
                                ) {
                                    Text("Assign task", fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                GroupNameInputSection(
                    groupName = groupName,
                    onGroupNameChange = {
                        groupName = it
                        errorMessage = null
                    }
                )
            }

            item {
                SubjectSelectorSection(
                    subjects = subjects,
                    selectedSubject = selectedSubject,
                    isLoading = isLoadingSubjects,
                    onSelectSubject = { selectedSubject = it }
                )
            }

            if (errorMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFCE8E6),
                        border = BorderStroke(1.dp, Color(0xFFF5C6CB)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            fontSize = 13.sp,
                            color = Color(0xFFD93025),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            item {
                AddUsersHeaderSection(
                    selectedCount = selectedCount,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it }
                )
            }

            if (isSearching && classmates.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color(0xFF8B1DF6),
                            strokeWidth = 2.dp,
                        )
                    }
                }
            } else if (classmates.isEmpty()) {
                item {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            "No other registered classmates found yet. You can still create the group and share the invite code."
                        } else {
                            "No classmates match \"$searchQuery\"."
                        },
                        fontSize = 13.sp,
                        color = Color(0xFF7A7485),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                items(
                    items = classmates,
                    key = { it.id }
                ) { classmate ->
                    ClassmateRowItem(
                        classmate = classmate,
                        onToggleSelect = {
                            selectedUserIds = if (classmate.id in selectedUserIds) {
                                selectedUserIds - classmate.id
                            } else {
                                selectedUserIds + classmate.id
                            }
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun SubjectSelectorSection(
    subjects: List<GroupSubjectDto>,
    selectedSubject: GroupSubjectDto?,
    isLoading: Boolean,
    onSelectSubject: (GroupSubjectDto?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Subject",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (subjects.isEmpty()) "Optional" else "${subjects.size} available",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .clickable(enabled = subjects.isNotEmpty()) { expanded = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Book,
                        contentDescription = null,
                        tint = Color(0xFF8B1DF6),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    val displayLabel = when {
                        isLoading -> "Loading your subjects..."
                        selectedSubject != null -> selectedSubject.name
                        subjects.isEmpty() -> "No subjects yet (General group)"
                        else -> "Select a subject"
                    }
                    Text(
                        text = displayLabel,
                        fontSize = 15.sp,
                        color = if (selectedSubject != null) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selectedSubject != null) FontWeight.Medium else FontWeight.Normal
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "No specific subject (General)",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selectedSubject == null) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onSelectSubject(null)
                        expanded = false
                    }
                )
                subjects.forEach { subject ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = subject.name,
                                fontWeight = if (subject.subjectId == selectedSubject?.subjectId) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        onClick = {
                            onSelectSubject(subject)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TopAppBarRow(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onGroupTasksClick: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back_arrow),
                contentDescription = stringResource(id = R.string.back_content_desc),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(18.dp)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFDDC6FF), RoundedCornerShape(20.dp))
                    .clickable { onGroupTasksClick() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "GROUP TASKS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B1DF6),
                    letterSpacing = 0.8.sp
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFF5EEFF))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.new_study_group),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8B1DF6),
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
fun HeaderSection(
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF8B1DF6)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_crew_group),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(id = R.string.create_your_crew),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(id = R.string.create_crew_subtitle),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun GroupNameInputSection(
    modifier: Modifier = Modifier,
    groupName: String = "",
    onGroupNameChange: (String) -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.group_name_label),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_notebook),
                contentDescription = null,
                tint = Color(0xFFC026D3),
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (groupName.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.group_name_placeholder),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BasicTextField(
                    value = groupName,
                    onValueChange = onGroupNameChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AddUsersHeaderSection(
    modifier: Modifier = Modifier,
    selectedCount: Int = 0,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = R.string.add_users_label),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = stringResource(id = R.string.users_selected_count, selectedCount),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B1DF6)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_search),
                contentDescription = null,
                tint = Color(0xFFA59EAF),
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.search_classmates_placeholder),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ClassmateRowItem(
    classmate: ClassmateItem,
    modifier: Modifier = Modifier,
    onToggleSelect: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onToggleSelect() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(classmate.avatarBgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = classmate.initials,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = classmate.avatarTextColor
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = classmate.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = classmate.subject,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    if (classmate.isSelected) Color(0xFF8B1DF6) else Color.Transparent
                )
                .border(
                    width = if (classmate.isSelected) 0.dp else 1.5.dp,
                    color = if (classmate.isSelected) Color.Transparent else Color(0xFFE2E8F0),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (classmate.isSelected) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_checkmark),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun BottomActionSection(
    modifier: Modifier = Modifier,
    enabled: Boolean = false,
    isLoading: Boolean = false,
    onCreateGroupClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = onCreateGroupClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF8B1DF6),
                disabledContainerColor = Color(0xFFCAD5E2)
            ),
            elevation = null
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(id = R.string.create_group_button),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_right),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(id = R.string.invite_more_caption),
            fontSize = 12.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateGroupScreenPreview() {
    StudyMateTheme {
        CreateGroupScreen()
    }
}
package com.example.studymate.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.GroupDto
import com.example.studymate.data.StudyGroupItemUi
import com.example.studymate.data.SubjectDto
import com.example.studymate.data.SubjectItemUi

private val SettingsPurple = Color(0xFF8A00FF)
private val SettingsPurpleDark = Color(0xFF6B00D7)
private val SettingsPurpleSoft = Color(0xFFF3E8FF)
private val SettingsBgTop = Color(0xFFF9F3FF)
private val SettingsBgBottom = Color(0xFFFCF9FF)
private val SettingsCardBg = Color(0xFFFFFFFF)
private val SettingsCardBorder = Color(0xFFF0EBF7)
private val SettingsDivider = Color(0xFFF2EEF8)
private val SettingsTextPrimary = Color(0xFF14111A)
private val SettingsTextSecondary = Color(0xFF7A7587)
private val SettingsSegmentTrack = Color(0xFFF2ECF8)

@Composable
fun SettingsScreen(
    subjects: List<SubjectItemUi> = emptyList(),
    groups: List<StudyGroupItemUi> = emptyList(),
    initialDarkMode: Boolean = false,
    initialTaskReminders: Boolean = true,
    initialGroupUpdates: Boolean = true,
    userFullName: String = "",
    userEmail: String = "",
    streakCount: Int = 1,
    onBackClick: () -> Unit = {},
    onAddSubjectClick: () -> Unit = {},
    onSubjectMenuClick: (SubjectItemUi) -> Unit = {},
    onAddGroupClick: () -> Unit = {},
    onGroupMenuClick: (StudyGroupItemUi) -> Unit = {},
    onDarkModeChanged: (Boolean) -> Unit = {},
    onTaskRemindersChanged: (Boolean) -> Unit = {},
    onTaskRemindersClick: () -> Unit = {},
    onGroupUpdatesChanged: (Boolean) -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    BackHandler {
        onBackClick()
    }

    var isDarkMode by remember { mutableStateOf(initialDarkMode) }
    var taskReminders by remember { mutableStateOf(initialTaskReminders) }
    var groupUpdates by remember { mutableStateOf(initialGroupUpdates) }

    val isDark = isSystemInDarkTheme() || isDarkMode
    val settingsBgTop = if (isDark) Color(0xFF121018) else SettingsBgTop
    val settingsBgBottom = if (isDark) Color(0xFF1E1A26) else SettingsBgBottom
    val settingsCardBg = if (isDark) Color(0xFF1E1A26) else SettingsCardBg
    val settingsCardBorder = if (isDark) Color(0xFF494354) else SettingsCardBorder
    val settingsTextPrimary = if (isDark) Color(0xFFF4F0FA) else SettingsTextPrimary
    val settingsTextSecondary = if (isDark) Color(0xFFD0C9DB) else SettingsTextSecondary
    val settingsSegmentTrack = if (isDark) Color(0xFF2D2738) else SettingsSegmentTrack
    val settingsDivider = if (isDark) Color(0xFF2D2738) else SettingsDivider

    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(settingsBgTop, settingsBgBottom)
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // Top Bar: Back (<), Title ("Settings"), Gear Icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(42.dp)
                            .background(if (isDark) Color(0xFF2D2738) else Color(0xFFF6F0FF), RoundedCornerShape(14.dp))
                            .border(1.dp, settingsCardBorder, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                            contentDescription = "Back",
                            tint = settingsTextPrimary,
                            modifier = Modifier
                                .size(17.dp)
                                .offset(x = 2.dp)
                        )
                    }

                    Text(
                        text = "Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = settingsTextPrimary
                    )

                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = SettingsPurpleSoft
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = SettingsPurple,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // User Profile & Streak Card
                val dayLabel = if (streakCount == 1) "Day" else "Days"

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = settingsCardBg,
                    border = BorderStroke(1.dp, settingsCardBorder),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(SettingsPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (userFullName.isNotBlank()) userFullName.take(2).uppercase() else "SM",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = userFullName.ifBlank { "StudyMate Student" },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = settingsTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userEmail.ifBlank { "student@studymate.app" },
                                    fontSize = 12.sp,
                                    color = settingsTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Clean Seamless Streak Flame Badge
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) Color(0xFF2E2438) else Color(0xFFFFF4E8)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = Color(0xFFF97316),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.Center) {
                                    Text(
                                        text = "$streakCount $dayLabel",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = settingsTextPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Streak",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = settingsTextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 1: Your subjects
                SectionBlock(
                    title = "Your subjects",
                    subtitle = "Organise what you're learning",
                    onAddClick = onAddSubjectClick,
                    textPrimary = settingsTextPrimary,
                    textSecondary = settingsTextSecondary
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = settingsCardBg,
                        border = BorderStroke(1.dp, settingsCardBorder),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (subjects.isEmpty()) {
                                Text(
                                    text = "No subjects added yet",
                                    fontSize = 13.sp,
                                    color = settingsTextSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            } else {
                                subjects.forEachIndexed { index, subject ->
                                    SubjectRow(
                                        item = subject,
                                        textPrimary = settingsTextPrimary,
                                        textSecondary = settingsTextSecondary,
                                        onMenuClick = { onSubjectMenuClick(subject) }
                                    )
                                    if (index < subjects.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 1.dp,
                                            color = settingsDivider
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Your groups
                SectionBlock(
                    title = "Your groups",
                    subtitle = "Study better together",
                    onAddClick = onAddGroupClick,
                    textPrimary = settingsTextPrimary,
                    textSecondary = settingsTextSecondary
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = settingsCardBg,
                        border = BorderStroke(1.dp, settingsCardBorder),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (groups.isEmpty()) {
                                Text(
                                    text = "No groups joined yet",
                                    fontSize = 13.sp,
                                    color = settingsTextSecondary,
                                    modifier = Modifier.padding(16.dp)
                                )
                            } else {
                                groups.forEachIndexed { index, group ->
                                    StudyGroupRow(
                                        item = group,
                                        textPrimary = settingsTextPrimary,
                                        textSecondary = settingsTextSecondary,
                                        onMenuClick = { onGroupMenuClick(group) }
                                    )
                                    if (index < groups.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 1.dp,
                                            color = settingsDivider
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 3: Preferences
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Preferences",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = settingsTextPrimary
                        )
                        Text(
                            text = "Personalise your StudyMate",
                            fontSize = 12.sp,
                            color = settingsTextSecondary
                        )
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = settingsCardBg,
                        border = BorderStroke(1.dp, settingsCardBorder),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Appearance + Light / Dark Segmented Control
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    SettingsIconBadge(
                                        icon = Icons.Outlined.WbSunny,
                                        tint = SettingsPurple,
                                        bg = SettingsPurpleSoft
                                    )
                                    Column {
                                        Text(
                                            text = "Appearance",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = settingsTextPrimary
                                        )
                                        Text(
                                            text = "Choose light or dark mode",
                                            fontSize = 12.sp,
                                            color = settingsTextSecondary
                                        )
                                    }
                                }

                                AppearanceSegmentedControl(
                                    isDarkMode = isDarkMode,
                                    trackBg = settingsSegmentTrack,
                                    textPrimary = settingsTextPrimary,
                                    textSecondary = settingsTextSecondary,
                                    onSelectDarkMode = { dark ->
                                        isDarkMode = dark
                                        onDarkModeChanged(dark)
                                    }
                                )
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 1.dp,
                                color = settingsDivider
                            )

                            // Task reminders - Navigation Row
                            PreferenceNavigationRow(
                                icon = Icons.Outlined.Notifications,
                                title = "Task reminders",
                                subtitle = "Configure timing & alerts",
                                textPrimary = settingsTextPrimary,
                                textSecondary = settingsTextSecondary,
                                onClick = onTaskRemindersClick
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 1.dp,
                                color = settingsDivider
                            )

                            // Group updates
                            PreferenceToggleRow(
                                icon = Icons.Outlined.Groups,
                                title = "Group updates",
                                subtitle = "New tasks and messages",
                                checked = groupUpdates,
                                textPrimary = settingsTextPrimary,
                                textSecondary = settingsTextSecondary,
                                onCheckedChange = { checked ->
                                    groupUpdates = checked
                                    onGroupUpdatesChanged(checked)
                                }
                            )
                        }
                    }
                }

                // Sign out button
                Surface(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = settingsCardBg,
                    border = BorderStroke(1.dp, settingsCardBorder),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsIconBadge(
                            icon = Icons.Outlined.ExitToApp,
                            tint = Color(0xFFD93025),
                            bg = if (isDark) Color(0xFF4A1515) else Color(0xFFFCE8E6)
                        )
                        Column {
                            Text(
                                text = "Sign out",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD93025)
                            )
                            Text(
                                text = "Log out from your StudyMate account",
                                fontSize = 12.sp,
                                color = settingsTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun SubjectEditorDialog(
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
                Text(text = "Color", fontSize = 12.sp, color = SettingsTextSecondary)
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
                                    color = if (colorHex.equals(hex, ignoreCase = true)) SettingsTextPrimary else Color.Transparent,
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
                Text("Save", color = SettingsPurple, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SettingsTextSecondary)
            }
        }
    )
}

@Composable
fun GroupDetailDialog(
    group: GroupDto,
    onDismiss: () -> Unit,
    onNavigateToGroupDetail: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = group.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Invite code: ${group.inviteCode}",
                    fontWeight = FontWeight.SemiBold,
                    color = SettingsPurple
                )
                Text(
                    text = "Members: ${group.memberCount} · Pending tasks: ${group.pendingTaskCount}",
                    fontSize = 13.sp,
                    color = SettingsTextSecondary
                )
                if (!group.subjectName.isNullOrBlank()) {
                    Text(
                        text = "Subject: ${group.subjectName}",
                        fontSize = 13.sp,
                        color = SettingsTextSecondary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onNavigateToGroupDetail()
                }
            ) {
                Text("View Group", color = SettingsPurple, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = SettingsTextSecondary)
            }
        }
    )
}

@Composable
fun StatusToastBanner(
    isLoading: Boolean,
    statusMessage: String?,
    onDismiss: () -> Unit
) {
    if (!isLoading && statusMessage == null) return

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(14.dp),
        color = SettingsCardBg,
        border = BorderStroke(1.dp, SettingsPurpleSoft),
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
                text = if (isLoading) "Syncing settings & groups..." else statusMessage.orEmpty(),
                fontSize = 12.sp,
                color = if (
                    statusMessage?.startsWith("HTTP") == true ||
                    statusMessage?.contains("Failed") == true ||
                    statusMessage?.contains("Missing") == true
                ) {
                    Color(0xFFD93025)
                } else {
                    SettingsTextPrimary
                },
                modifier = Modifier.weight(1f)
            )
            if (!isLoading && statusMessage != null) {
                Text(
                    text = "Dismiss",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SettingsPurple,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .clickable { onDismiss() }
                )
            }
        }
    }
}

@Composable
private fun SectionBlock(
    title: String,
    subtitle: String,
    onAddClick: () -> Unit,
    textPrimary: Color = SettingsTextPrimary,
    textSecondary: Color = SettingsTextSecondary,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = textSecondary
                )
            }

            Surface(
                onClick = onAddClick,
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(10.dp),
                color = SettingsPurpleSoft
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add $title",
                        tint = SettingsPurple,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        content()
    }
}

@Composable
private fun SubjectRow(
    item: SubjectItemUi,
    textPrimary: Color = SettingsTextPrimary,
    textSecondary: Color = SettingsTextSecondary,
    onMenuClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsIconBadge(
                icon = item.iconTint.let { Icons.Outlined.Description },
                tint = item.iconTint,
                bg = item.iconBg
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.taskCountText,
                    fontSize = 12.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More options for ${item.name}",
                tint = textSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun StudyGroupRow(
    item: StudyGroupItemUi,
    textPrimary: Color = SettingsTextPrimary,
    textSecondary: Color = SettingsTextSecondary,
    onMenuClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StackedGroupAvatars(badgeText = item.badgeText)

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.membersText,
                    fontSize = 12.sp,
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(
            onClick = onMenuClick,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "More options for ${item.name}",
                tint = SettingsTextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun StackedGroupAvatars(badgeText: String) {
    Box(
        modifier = Modifier
            .width(56.dp)
            .height(34.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(0xFF7E22CE))
                .border(1.5.dp, Color.White, CircleShape)
        )
        Box(
            modifier = Modifier
                .offset(x = 12.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(0xFFC06C84))
                .border(1.5.dp, Color.White, CircleShape)
        )
        Box(
            modifier = Modifier
                .offset(x = 24.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(0xFF475569))
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun AppearanceSegmentedControl(
    isDarkMode: Boolean,
    trackBg: Color = SettingsSegmentTrack,
    textPrimary: Color = SettingsTextPrimary,
    textSecondary: Color = SettingsTextSecondary,
    onSelectDarkMode: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackBg)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .then(
                    if (!isDarkMode) {
                        Modifier
                            .shadow(2.dp, RoundedCornerShape(11.dp))
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White)
                    } else {
                        Modifier.clip(RoundedCornerShape(11.dp))
                    }
                )
                .clickable { onSelectDarkMode(false) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Light",
                fontSize = 13.sp,
                fontWeight = if (!isDarkMode) FontWeight.Bold else FontWeight.Medium,
                color = if (!isDarkMode) SettingsPurpleDark else textSecondary
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .then(
                    if (isDarkMode) {
                        Modifier
                            .shadow(2.dp, RoundedCornerShape(11.dp))
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isDarkMode) Color(0xFF3E364A) else Color.White)
                    } else {
                        Modifier.clip(RoundedCornerShape(11.dp))
                    }
                )
                .clickable { onSelectDarkMode(true) },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Dark",
                fontSize = 13.sp,
                fontWeight = if (isDarkMode) FontWeight.Bold else FontWeight.Medium,
                color = if (isDarkMode) Color.White else textSecondary
            )
        }
    }
}

@Composable
private fun PreferenceNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    textPrimary: Color = SettingsTextPrimary,
    textSecondary: Color = SettingsTextSecondary,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsIconBadge(
                    icon = icon,
                    tint = SettingsPurple,
                    bg = SettingsPurpleSoft
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = "Open $title settings",
                tint = textSecondary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    textPrimary: Color = SettingsTextPrimary,
    textSecondary: Color = SettingsTextSecondary,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsIconBadge(
                icon = icon,
                tint = SettingsPurple,
                bg = SettingsPurpleSoft
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = textPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = textSecondary
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF7E22CE),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFD8D2E3),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun SettingsIconBadge(
    icon: ImageVector,
    tint: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

private val defaultSubjects = listOf(
    SubjectItemUi(
        id = "math",
        name = "Mathematics",
        taskCountText = "4 tasks this week",
        iconTint = Color(0xFF8A00FF),
        iconBg = Color(0xFFF3E8FF)
    ),
    SubjectItemUi(
        id = "bio",
        name = "Biology",
        taskCountText = "2 tasks this week",
        iconTint = Color(0xFF2E7D32),
        iconBg = Color(0xFFE8F5E9)
    ),
    SubjectItemUi(
        id = "history",
        name = "History",
        taskCountText = "3 tasks this week",
        iconTint = Color(0xFFB45309),
        iconBg = Color(0xFFFFF4E5)
    )
)

private val defaultStudyGroups = listOf(
    StudyGroupItemUi(
        id = "study_buddies",
        name = "Study Buddies",
        membersText = "5 members",
        badgeText = "SK"
    ),
    StudyGroupItemUi(
        id = "biology_lab",
        name = "Biology Lab",
        membersText = "4 members",
        badgeText = "TA"
    )
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    MaterialTheme {
        SettingsScreen(
            subjects = defaultSubjects,
            groups = defaultStudyGroups
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsToReminderInteractivePreview() {
    var showReminderSettings by remember { mutableStateOf(false) }

    MaterialTheme {
        if (showReminderSettings) {
            ReminderSettingsScreen(
                onBackClick = { showReminderSettings = false },
                onSaveSettings = { _, _ -> showReminderSettings = false }
            )
        } else {
            SettingsScreen(
                subjects = defaultSubjects,
                groups = defaultStudyGroups,
                onTaskRemindersClick = { showReminderSettings = true }
            )
        }
    }
}


package com.example.studymate.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.GroupDto
import com.example.studymate.data.GroupMemberDto
import com.example.studymate.ui.theme.PurplePrimary
import com.example.studymate.ui.theme.TextDark
import com.example.studymate.ui.theme.TextGray
import java.time.LocalDate
import java.util.Calendar

private val MemberBadgeColors = listOf(
    Color(0xFF6B46C1),
    Color(0xFFD53F8C),
    Color(0xFF319795),
    Color(0xFFDD6B20),
    Color(0xFF4A5568),
)

@Composable
fun CreateTaskScreen(
    taskName: String = "",
    onTaskNameChange: (String) -> Unit = {},
    dueDate: String = "",
    onDueDateChange: (String) -> Unit = {},
    time: String = "5:00 PM",
    onTimeChange: (String) -> Unit = {},
    priority: String = "Medium",
    onPriorityChange: (String) -> Unit = {},
    notes: String = "",
    onNotesChange: (String) -> Unit = {},
    groups: List<GroupDto> = emptyList(),
    selectedGroup: GroupDto? = null,
    onSelectGroup: (GroupDto) -> Unit = {},
    selectedMemberIds: Set<String> = emptySet(),
    onToggleMemberSelect: (String) -> Unit = {},
    onSelectAllMembers: () -> Unit = {},
    onClearAllMembers: () -> Unit = {},
    isLoadingGroups: Boolean = false,
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onRefreshGroups: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onCloseClick: () -> Unit = {},
    onSwitchToSubjectTab: () -> Unit = {},
    onCreateTaskClick: () -> Unit = {},
) {
    BackHandler {
        onBackClick()
    }

    var groupMenuExpanded by remember { mutableStateOf(false) }

    val members: List<GroupMemberDto> = selectedGroup?.members.orEmpty()
    val allSelected = members.isNotEmpty() && selectedMemberIds.size == members.size

    val context = LocalContext.current
    val calendar = Calendar.getInstance()
    val initialYear = calendar.get(Calendar.YEAR)
    val initialMonth = calendar.get(Calendar.MONTH)
    val initialDay = calendar.get(Calendar.DAY_OF_MONTH)

    val datePickerDialog = remember(context) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
                onDueDateChange(selectedDate.toString())
            },
            initialYear,
            initialMonth,
            initialDay
        )
    }

    val timePickerDialog = remember(context) {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val isPm = hourOfDay >= 12
                val hour12 = if (hourOfDay % 12 == 0) 12 else hourOfDay % 12
                val minuteFormatted = String.format(java.util.Locale.getDefault(), "%02d", minute)
                val amPm = if (isPm) "PM" else "AM"
                onTimeChange("$hour12:$minuteFormatted $amPm")
            },
            17,
            0,
            false
        )
    }

    val textDark = MaterialTheme.colorScheme.onBackground
    val textGray = MaterialTheme.colorScheme.onSurfaceVariant
    val cardSurface = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(cardSurface)
                        .border(1.dp, cardBorder, RoundedCornerShape(50))
                        .clickable { onBackClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Back", tint = textDark)
                }

                Text(text = "Create group task", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textDark)

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(cardSurface)
                        .border(1.dp, cardBorder, RoundedCornerShape(50))
                        .clickable { onCloseClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = textDark)
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Button(
                    onClick = onCreateTaskClick,
                    enabled = !isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = "Create task", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFCE8E6),
                    border = BorderStroke(1.dp, Color(0xFFF5C6CB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        fontSize = 13.sp,
                        color = Color(0xFFD93025),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(text = "Task name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textDark)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = taskName,
                onValueChange = onTaskNameChange,
                placeholder = { Text("e.g. Review presentation slides", color = textGray) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                )
            )

            TaskCategorySegmentedTab(
                selectedTab = 1,
                onTabSelected = { tab ->
                    if (tab == 0) {
                        onSwitchToSubjectTab()
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Choose group dropdown box
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Choose group", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textDark)
                Row(
                    modifier = Modifier.clickable { onRefreshGroups() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Refresh", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardSurface)
                        .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                        .clickable(enabled = groups.isNotEmpty()) { groupMenuExpanded = true }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val label = when {
                        isLoadingGroups -> "Loading your groups..."
                        selectedGroup != null -> {
                            val subj = selectedGroup.subjectName?.let { " · $it" }.orEmpty()
                            "${selectedGroup.name}$subj (${selectedGroup.inviteCode})"
                        }
                        else -> "No groups found — create one first"
                    }
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        color = if (selectedGroup != null) textDark else textGray,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (isLoadingGroups) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PurplePrimary)
                    } else {
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = textGray)
                    }
                }

                DropdownMenu(
                    expanded = groupMenuExpanded,
                    onDismissRequest = { groupMenuExpanded = false }
                ) {
                    groups.forEach { group ->
                        val subj = group.subjectName?.let { " · $it" }.orEmpty()
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${group.name}$subj (${group.memberCount} members)",
                                    fontWeight = if (group.groupId == selectedGroup?.groupId) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSelectGroup(group)
                                groupMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Due date & Time (Calendar & Time Picker Dialogs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Due date", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textDark)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardSurface)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .clickable { datePickerDialog.show() }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = null,
                            tint = PurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = dueDate.ifBlank { LocalDate.now().toString() },
                            fontSize = 13.sp,
                            color = textDark,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Time", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textDark)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(cardSurface)
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .clickable { timePickerDialog.show() }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = PurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = time.ifBlank { "5:00 PM" },
                            fontSize = 13.sp,
                            color = textDark,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Priority
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(text = "Priority", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textDark)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Low", "Medium", "High").forEach { level ->
                        val active = priority.equals(level, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) Color(0xFFF3E8FF) else cardSurface)
                                .border(
                                    1.dp,
                                    if (active) PurplePrimary else cardBorder,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onPriorityChange(level) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = level,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) PurplePrimary else textGray,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Assign to section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Assign to", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textDark)
                    Text(text = "${selectedMemberIds.size} people selected", fontSize = 11.sp, color = textGray)
                }
                if (members.isNotEmpty()) {
                    Text(
                        text = if (allSelected) "Clear all" else "Select all",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PurplePrimary,
                        modifier = Modifier.clickable {
                            if (allSelected) {
                                onClearAllMembers()
                            } else {
                                onSelectAllMembers()
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isLoadingGroups && members.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = PurplePrimary)
            } else if (members.isEmpty()) {
                Text(
                    text = "No members available in this group yet.",
                    fontSize = 12.sp,
                    color = textGray,
                )
            } else {
                members.chunked(2).forEachIndexed { rowIndex, rowMembers ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMembers.forEachIndexed { colIndex, member ->
                            val colorIdx = (rowIndex * 2 + colIndex) % MemberBadgeColors.size
                            val displayName = member.fullName.ifBlank { member.username }
                            val initials = displayName.split(" ")
                                .mapNotNull { it.firstOrNull()?.toString() }
                                .take(2)
                                .joinToString("")
                                .uppercase()
                                .ifBlank { "SM" }
                            val isSelected = member.userId in selectedMemberIds

                            MemberCard(
                                name = displayName,
                                initials = initials,
                                bg = MemberBadgeColors[colorIdx],
                                isSelected = isSelected,
                                cardSurface = cardSurface,
                                cardBorder = cardBorder,
                                textDark = textDark,
                                onToggle = { onToggleMemberSelect(member.userId) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowMembers.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(text = "Notes (optional)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = textDark)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                placeholder = { Text("Add instructions or links...", color = textGray, fontSize = 13.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                )
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun MemberCard(
    name: String,
    initials: String,
    bg: Color,
    isSelected: Boolean,
    cardSurface: Color = MaterialTheme.colorScheme.surface,
    cardBorder: Color = MaterialTheme.colorScheme.outline,
    textDark: Color = MaterialTheme.colorScheme.onBackground,
    onToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) PurpleLightBg else cardSurface)
            .border(1.dp, if (isSelected) PurplePrimary else cardBorder, RoundedCornerShape(14.dp))
            .clickable { onToggle() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = initials, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = textDark, maxLines = 1)
        }
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = PurplePrimary)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateTaskPreview() {
    CreateTaskScreen()
}

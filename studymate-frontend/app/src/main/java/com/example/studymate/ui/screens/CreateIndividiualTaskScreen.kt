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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.R
import com.example.studymate.data.SubjectDto
import com.example.studymate.ui.theme.StudyMateTheme
import com.example.studymate.ui.theme.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar

@Composable
fun CreateTaskSubjectScreen(
    modifier: Modifier = Modifier,
    taskName: String = "",
    onTaskNameChange: (String) -> Unit = {},
    subjectsList: List<SubjectDto> = emptyList(),
    selectedSubject: SubjectDto? = null,
    onSelectSubject: (SubjectDto) -> Unit = {},
    dueDate: String = "",
    onDueDateChange: (String) -> Unit = {},
    time: String = "5:00 PM",
    onTimeChange: (String) -> Unit = {},
    priority: String = "Medium",
    onPriorityChange: (String) -> Unit = {},
    notes: String = "",
    onNotesChange: (String) -> Unit = {},
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onBackClick: () -> Unit = {},
    onCloseClick: () -> Unit = {},
    onSwitchToGroupTab: () -> Unit = {},
    onCreateTaskClick: () -> Unit = {}
) {
    BackHandler {
        onBackClick()
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showSubjectMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Date & Time Picker Dialogs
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

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CreateTaskTopBar(
                onBackClick = onBackClick,
                onCloseClick = onCloseClick,
            )
        },
        bottomBar = {
            CreateTaskBottomBar(
                isLoading = isLoading,
                onCreateTaskClick = onCreateTaskClick
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TaskNameInputSection(
                taskName = taskName,
                onTaskNameChange = onTaskNameChange
            )

            TaskCategorySegmentedTab(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    if (tab == 1) {
                        onSwitchToGroupTab()
                    }
                }
            )

            if (selectedTab == 0) {
                Box {
                    ChooseSubjectSection(
                        selectedSubject = selectedSubject?.name ?: if (subjectsList.isEmpty()) "No subjects found (Click to select)" else "Select a subject",
                        onSubjectClick = { showSubjectMenu = true }
                    )

                    DropdownMenu(
                        expanded = showSubjectMenu,
                        onDismissRequest = { showSubjectMenu = false }
                    ) {
                        if (subjectsList.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("No subjects available (Create one first)") },
                                onClick = { showSubjectMenu = false }
                            )
                        } else {
                            subjectsList.forEach { sub ->
                                DropdownMenuItem(
                                    text = { Text(sub.name, fontWeight = if (sub.subjectId == selectedSubject?.subjectId) FontWeight.Bold else FontWeight.Normal) },
                                    onClick = {
                                        onSelectSubject(sub)
                                        showSubjectMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                ChooseSubjectSection(
                    selectedSubject = "Group Study Task",
                    onSubjectClick = { }
                )
            }

            DateTimeSection(
                dueDate = dueDate,
                time = time,
                onDueDateClick = { datePickerDialog.show() },
                onTimeClick = { timePickerDialog.show() }
            )

            PrioritySection(
                selectedPriority = priority,
                onPrioritySelected = onPriorityChange
            )

            NotesInputSection(
                notes = notes,
                onNotesChange = onNotesChange
            )

            if (errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFCE8E6),
                    border = BorderStroke(1.dp, Color(0xFFF5C6CB)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        fontSize = 13.sp,
                        color = Color(0xFFD93025),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun CreateTaskTopBar(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onCloseClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Outlined.ChevronLeft,
                contentDescription = stringResource(R.string.back_content_desc),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(24.dp)
            )
        }

        Text(
            text = stringResource(R.string.create_task_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        IconButton(
            onClick = onCloseClick,
            modifier = Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.surface, CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.close_content_desc),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun TaskNameInputSection(
    taskName: String,
    onTaskNameChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.task_name_label),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = taskName,
            onValueChange = onTaskNameChange,
            placeholder = { Text("e.g. Finish PA5 demo app", color = TextGray) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = PurplePrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                unfocusedTextColor = MaterialTheme.colorScheme.onBackground
            ),
            singleLine = true
        )
    }
}

@Composable
fun TaskCategorySegmentedTab(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF0EDF5))
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selectedTab == 0) Color.White else Color.Transparent)
                .clickable { onTabSelected(0) }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.tab_subject),
                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selectedTab == 0) PurplePrimary else TextGray,
                fontSize = 14.sp
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selectedTab == 1) Color.White else Color.Transparent)
                .clickable { onTabSelected(1) }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.tab_group),
                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selectedTab == 1) PurplePrimary else TextGray,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun ChooseSubjectSection(
    selectedSubject: String,
    modifier: Modifier = Modifier,
    onSubjectClick: () -> Unit = {}
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.choose_subject_label),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .clickable { onSubjectClick() }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedSubject,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DateTimeSection(
    dueDate: String,
    time: String,
    modifier: Modifier = Modifier,
    onDueDateClick: () -> Unit = {},
    onTimeClick: () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.due_date_label),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .clickable { onDueDateClick() }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.DateRange,
                    contentDescription = null,
                    tint = PurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = dueDate,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.time_label),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .clickable { onTimeClick() }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = PurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = time,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun PrioritySection(
    selectedPriority: String,
    onPrioritySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val priorities = listOf(
        PriorityOption("Low", stringResource(R.string.priority_low), Color(0xFF4CAF50)),
        PriorityOption("Medium", stringResource(R.string.priority_medium), Color(0xFFFFA000)),
        PriorityOption("High", stringResource(R.string.priority_high), Color(0xFFE53935))
    )

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.priority_label),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            priorities.forEach { option ->
                val isSelected = option.key.equals(selectedPriority, ignoreCase = true)
                PriorityChip(
                    option = option,
                    isSelected = isSelected,
                    onClick = { onPrioritySelected(option.key) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private data class PriorityOption(
    val key: String,
    val label: String,
    val dotColor: Color
)

@Composable
private fun PriorityChip(
    option: PriorityOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val borderColor = if (isSelected) PurplePrimary else MaterialTheme.colorScheme.outline
    val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onBackground

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(option.dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = option.label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
fun NotesInputSection(
    notes: String,
    onNotesChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.notes_label),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.notes_optional),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFFA59EBA)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            placeholder = {
                Text(
                    text = stringResource(R.string.notes_placeholder),
                    color = Color(0xFFA59EBA),
                    fontSize = 14.sp
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = PurplePrimary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                unfocusedTextColor = MaterialTheme.colorScheme.onBackground
            )
        )
    }
}

@Composable
fun CreateTaskBottomBar(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    onCreateTaskClick: () -> Unit = {}
) {
    val buttonGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFF7C14D8), Color(0xFFA828F5))
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(buttonGradient)
                .clickable { onCreateTaskClick() },
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
            } else {
                Text(
                    text = stringResource(R.string.create_task_button),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateTaskSubjectScreenPreview() {
    StudyMateTheme {
        CreateTaskSubjectScreen()
    }
}

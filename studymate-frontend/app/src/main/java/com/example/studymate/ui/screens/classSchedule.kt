package com.example.studymate.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import com.example.studymate.ui.screens.parseTaskDueDate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.ClassApiClient
import com.example.studymate.data.ClassDto
import com.example.studymate.data.ClassReminderScheduler
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
import com.example.studymate.data.TaskApiClient
import com.example.studymate.data.TaskDto
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ScheduleV2PurplePrimary = Color(0xFF7D00F5)
private val ScheduleV2PurpleDark = Color(0xFF5D00C4)
private val ScheduleV2PurpleSoft = Color(0xFFF3E8FF)
private val ScheduleV2PurpleCard = Color(0xFFF2E9FC)
private val ScheduleV2PurpleDot = Color(0xFFD9BEFF)
private val ScheduleV2BgTop = Color(0xFFFCF9FF)
private val ScheduleV2BgBottom = Color(0xFFF7F2FF)
private val ScheduleV2TextPrimary = Color(0xFF14121A)
private val ScheduleV2TextSecondary = Color(0xFF6E6A7C)
private val ScheduleV2CardWhite = Color(0xFFFFFFFF)
private val ScheduleV2CardBorder = Color(0xFFECE6F4)
private val ScheduleV2AmberCard = Color(0xFFFFF3DC)
private val ScheduleV2AmberAccent = Color(0xFFD98A1C)
private val ScheduleV2DeleteRed = Color(0xFFD9385A)
private val ScheduleV2DisabledBtnBg = Color(0xFFE6E1EE)
private val ScheduleV2DisabledBtnText = Color(0xFF9892A4)

private enum class ScheduleV2Kind(val badge: String) {
    CLASS("CLASS"),
    TASK("TASK")
}

private data class ScheduleV2Day(
    val shortName: String,
    val dayNumber: Int,
    val fullDate: String,
    val date: LocalDate
)

private data class ScheduleV2Entry(
    val id: String,
    val classId: String?,
    val timeSlot: String,
    val kind: ScheduleV2Kind,
    val title: String,
    val subtitle: String
)

@Composable
fun ClassScheduleScreen(
    authToken: String = "",
    onHomeClick: () -> Unit = {},
    onTimelineClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {},
    onSaveClass: (
        subject: String,
        startTime: String,
        endTime: String,
        repeat: String,
        days: List<Int>,
        reminder: String
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    BackHandler {
        onHomeClick()
    }

    val scope = rememberCoroutineScope()
    var referenceDate by remember { mutableStateOf(LocalDate.now()) }

    var fetchedClasses by remember { mutableStateOf<List<ClassDto>>(emptyList()) }
    var fetchedSubjects by remember { mutableStateOf<List<SubjectDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    fun refreshData() {
        if (authToken.isBlank()) return
        scope.launch {
            isLoading = true
            ClassApiClient.listClasses(authToken).onSuccess { fetchedClasses = it }
            SubjectApiClient.listSubjects(authToken).onSuccess { fetchedSubjects = it }
            isLoading = false
        }
    }

    LaunchedEffect(authToken) {
        refreshData()
    }

    val startOfWeek = remember(referenceDate) { referenceDate.with(DayOfWeek.MONDAY) }
    val daysOfWeek = remember(startOfWeek) {
        (0..6).map { dayOffset ->
            val d = startOfWeek.plusDays(dayOffset.toLong())
            val shortName = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(3)
            val fullDateLabel = d.format(DateTimeFormatter.ofPattern("EEEE, d MMM"))
            ScheduleV2Day(shortName = shortName, dayNumber = d.dayOfMonth, fullDate = fullDateLabel, date = d)
        }
    }

    val monthLabel = remember(referenceDate) {
        referenceDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }

    var selectedDayIdx by remember(referenceDate) {
        val today = LocalDate.now()
        val idx = daysOfWeek.indexOfFirst { it.date == today }
        mutableIntStateOf(if (idx >= 0) idx else 0)
    }

    var isFormVisible by remember { mutableStateOf(false) }

    val activeDay = daysOfWeek.getOrElse(selectedDayIdx) { daysOfWeek.first() }
    val activeDayOfWeekInt = activeDay.date.dayOfWeek.value // 1 = Mon, 7 = Sun

    val currentDayClasses = remember(fetchedClasses, activeDayOfWeekInt) {
        fetchedClasses.filter { activeDayOfWeekInt in it.daysOfWeek }
    }

    val entries = remember(currentDayClasses) {
        currentDayClasses.map { classDto ->
            ScheduleV2Entry(
                id = "class_${classDto.classId}",
                classId = classDto.classId,
                timeSlot = classDto.time,
                kind = ScheduleV2Kind.CLASS,
                title = classDto.className.ifBlank { classDto.subjectName },
                subtitle = "${classDto.time} · ${classDto.subjectName}"
            )
        }.sortedBy { it.timeSlot }
    }

    val context = LocalContext.current

    val dayChipLabels = remember { listOf("M", "T", "W", "T", "F", "S", "S") }
    val selectedDayChips = remember(selectedDayIdx) { mutableStateListOf(selectedDayIdx) }
    val reminders = remember { listOf("5 min before", "10 min before", "15 min before", "30 min before") }

    val subjectsOptions = remember(fetchedSubjects) {
        if (fetchedSubjects.isNotEmpty()) fetchedSubjects.map { it.name }
        else listOf("Mathematics", "Biology", "History")
    }

    var classNameInput by remember { mutableStateOf("") }
    var subject by remember(subjectsOptions) { mutableStateOf(subjectsOptions.first()) }
    var startTime by remember { mutableStateOf("10:00") }
    var endTime by remember { mutableStateOf("11:00") }
    var reminder by remember { mutableStateOf("10 min before") }

    val startTimePickerDialog = remember(context, startTime) {
        val parts = startTime.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 10
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                startTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
            },
            h,
            m,
            true
        )
    }

    val endTimePickerDialog = remember(context, endTime) {
        val parts = endTime.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 11
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                endTime = String.format(Locale.US, "%02d:%02d", hourOfDay, minute)
            },
            h,
            m,
            true
        )
    }

    var selectedFormDate by remember { mutableStateOf(LocalDate.now()) }

    val datePickerDialog = remember(context, selectedFormDate) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = LocalDate.of(year, month + 1, dayOfMonth)
                selectedFormDate = picked
                val dayOfWeekIdx = picked.dayOfWeek.value - 1
                selectedDayChips.clear()
                selectedDayChips.add(dayOfWeekIdx)
            },
            selectedFormDate.year,
            selectedFormDate.monthValue - 1,
            selectedFormDate.dayOfMonth
        )
    }

    val formDateLabel = remember(selectedFormDate) {
        selectedFormDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
    }

    val classCount = entries.count { it.kind == ScheduleV2Kind.CLASS }
    val taskCount = entries.count { it.kind == ScheduleV2Kind.TASK }

    val repeatSummaryText = remember(selectedDayChips.toList(), activeDay.fullDate) {
        val names = selectedDayChips.sorted().mapNotNull { idx ->
            when (idx) {
                0 -> "Mon"
                1 -> "Tue"
                2 -> "Wed"
                3 -> "Thu"
                4 -> "Fri"
                5 -> "Sat"
                6 -> "Sun"
                else -> null
            }
        }
        val joined = if (names.isEmpty()) "No days selected" else "Every ${names.joinToString(" & ")}"
        "$joined · Weekly schedule"
    }

    val isDark = isSystemInDarkTheme()
    val scheduleBgTop = MaterialTheme.colorScheme.background
    val scheduleBgBottom = MaterialTheme.colorScheme.background
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardWhite = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline
    val purpleSoft = MaterialTheme.colorScheme.surfaceVariant
    val purpleCard = MaterialTheme.colorScheme.surfaceVariant
    val purplePrimary = MaterialTheme.colorScheme.primary
    val amberCard = if (isDark) Color(0xFF382A1A) else ScheduleV2AmberCard

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            HomeBottomBar(
                selectedTabIndex = 1,
                onHomeClick = onHomeClick,
                onTimelineClick = onTimelineClick,
                onCommunityClick = onCommunityClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(scheduleBgTop, scheduleBgBottom)
                    )
                )
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 14.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "STUDYMATE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = textSecondary
                            )
                            Text(
                                text = "Class schedule",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                        }

                        Button(
                            onClick = { isFormVisible = !isFormVisible },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScheduleV2PurplePrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isFormVisible) "Close form" else "Add class",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Month + Arrows + Day/Week
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = monthLabel,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous week",
                                tint = purplePrimary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        referenceDate = referenceDate.minusWeeks(1)
                                    }
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next week",
                                tint = purplePrimary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        referenceDate = referenceDate.plusWeeks(1)
                                    }
                            )
                        }
                    }
                }

                // 7-day strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        daysOfWeek.forEachIndexed { idx, day ->
                            val isSelected = idx == selectedDayIdx
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) {
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    purplePrimary,
                                                    ScheduleV2PurpleDark
                                                )
                                            )
                                        } else {
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Transparent)
                                            )
                                        }
                                    )
                                    .clickable { selectedDayIdx = idx }
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = day.shortName,
                                    fontSize = 11.sp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else textSecondary
                                )
                                Text(
                                    text = day.dayNumber.toString(),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else textPrimary
                                )
                            }
                        }
                    }
                }

                // Date summary line
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeDay.fullDate,
                            fontSize = 13.sp,
                            color = textSecondary
                        )
                        Text(
                            text = when (classCount) {
                                0 -> "0 classes"
                                1 -> "1 class"
                                else -> "$classCount classes"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondary
                        )
                    }
                }

                // Your timeline header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Class timeline",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textPrimary
                        )
                    }
                }

                // Timeline entries
                if (entries.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = ScheduleV2CardWhite,
                            border = BorderStroke(1.dp, ScheduleV2CardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No classes scheduled for this day",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ScheduleV2TextPrimary
                                )
                                Text(
                                    text = "Tap + Add class above to schedule a new class.",
                                    fontSize = 13.sp,
                                    color = ScheduleV2TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(
                        count = entries.size,
                        key = { index -> entries[index].id }
                    ) { index ->
                        val item = entries[index]
                        ScheduleV2EntryCard(
                            item = item,
                            onEdit = {
                                isFormVisible = true
                                subject = item.title
                            },
                            onDelete = {
                                if (item.classId != null && authToken.isNotBlank()) {
                                    scope.launch {
                                        ClassReminderScheduler.cancelClassReminder(context, item.classId)
                                        ClassApiClient.deleteClass(authToken, item.classId).onSuccess {
                                            refreshData()
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                // Add a class form card
                if (isFormVisible) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            shape = RoundedCornerShape(26.dp),
                            color = cardWhite,
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "Add a class",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "Plan once. Stay on track every week.",
                                            fontSize = 13.sp,
                                            color = textSecondary
                                        )
                                    }
                                    Text(
                                        text = "Cancel",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = purplePrimary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { isFormVisible = false }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Class name",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    OutlinedTextField(
                                        value = classNameInput,
                                        onValueChange = { classNameInput = it },
                                        placeholder = { Text("e.g. Biology lecture", color = textSecondary) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = textPrimary,
                                            unfocusedTextColor = textPrimary,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedBorderColor = purplePrimary,
                                            unfocusedBorderColor = cardBorder
                                        )
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Subject",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    ScheduleV2SelectField(
                                        value = subject,
                                        options = subjectsOptions,
                                        onSelect = { subject = it }
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Start date",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    ScheduleV2PickerField(
                                        value = formDateLabel,
                                        icon = Icons.Outlined.DateRange,
                                        onClick = { datePickerDialog.show() }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Start time",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        ScheduleV2PickerField(
                                            value = startTime,
                                            icon = Icons.Outlined.Schedule,
                                            onClick = { startTimePickerDialog.show() }
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "End time",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        ScheduleV2PickerField(
                                            value = endTime,
                                            icon = Icons.Outlined.Schedule,
                                            onClick = { endTimePickerDialog.show() }
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Repeats (Weekly)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        dayChipLabels.forEachIndexed { idx, letter ->
                                            val checked = selectedDayChips.contains(idx)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (checked) {
                                                            purplePrimary
                                                        } else {
                                                            purpleSoft
                                                        }
                                                    )
                                                    .clickable {
                                                        if (checked) {
                                                            selectedDayChips.remove(idx)
                                                        } else {
                                                            selectedDayChips.add(idx)
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = letter,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (checked) {
                                                        Color.White
                                                    } else {
                                                        textSecondary
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = repeatSummaryText,
                                        fontSize = 12.sp,
                                        color = textSecondary
                                    )
                                }

                                ScheduleV2ReminderField(
                                    value = reminder,
                                    options = reminders,
                                    onSelect = { reminder = it }
                                )

                                Button(
                                    onClick = {
                                        if (authToken.isNotBlank()) {
                                            val targetSubject = fetchedSubjects.find { it.name == subject }
                                            val targetSubjectId = targetSubject?.subjectId.orEmpty()
                                            val classNameToUse = classNameInput.trim().ifBlank { subject.ifBlank { targetSubject?.name.orEmpty() } }
                                            val daysInts = selectedDayChips.map { it + 1 }.sorted()

                                            if (targetSubjectId.isNotBlank()) {
                                                scope.launch {
                                                    ClassApiClient.createClass(
                                                        token = authToken,
                                                        subjectId = targetSubjectId,
                                                        className = classNameToUse,
                                                        time = "$startTime–$endTime",
                                                        daysOfWeek = daysInts,
                                                        repeatWeekly = true
                                                    ).onSuccess { createdClass ->
                                                        ClassReminderScheduler.scheduleClassReminder(
                                                            context = context,
                                                            classId = createdClass.classId,
                                                            className = classNameToUse,
                                                            subjectName = subject,
                                                            timeStr = "$startTime–$endTime",
                                                            daysOfWeek = daysInts,
                                                            reminderStr = reminder
                                                        )
                                                        refreshData()
                                                        isFormVisible = false
                                                        classNameInput = ""
                                                        selectedDayChips.clear()
                                                        selectedDayChips.add(selectedDayIdx)
                                                        onSaveClass(
                                                            classNameToUse,
                                                            startTime,
                                                            endTime,
                                                            "Weekly",
                                                            daysInts,
                                                            reminder
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = purplePrimary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(
                                        text = "Save class",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleV2PickerField(
    value: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val cardBg = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val purplePrimary = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textPrimary
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = purplePrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ScheduleV2EntryCard(
    item: ScheduleV2Entry,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isClass = item.kind == ScheduleV2Kind.CLASS
    val isDark = isSystemInDarkTheme()
    val containerColor = if (isClass) MaterialTheme.colorScheme.surfaceVariant else if (isDark) Color(0xFF382A1A) else ScheduleV2AmberCard
    val accentColor = if (isClass) MaterialTheme.colorScheme.primary else ScheduleV2AmberAccent
    val icon = if (isClass) Icons.AutoMirrored.Outlined.MenuBook else Icons.Outlined.Description
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = item.timeSlot,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = textSecondary,
            modifier = Modifier
                .width(44.dp)
                .padding(top = 18.dp)
        )

        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = containerColor
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = item.kind.badge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = accentColor
                        )
                    }

                    Text(
                        text = item.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = item.subtitle,
                        fontSize = 12.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isClass) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Delete",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ScheduleV2DeleteRed,
                            modifier = Modifier.clickable(onClick = onDelete)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleV2SelectField(
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val cardBg = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(14.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    fontSize = 14.sp,
                    color = textPrimary
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(cardBg)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(text = opt, color = textPrimary) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ScheduleV2ReminderField(
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val containerColor = MaterialTheme.colorScheme.surfaceVariant
    val cardBg = MaterialTheme.colorScheme.surface
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val purplePrimary = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(16.dp),
            color = containerColor
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        tint = purplePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Remind me",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = value,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = purplePrimary
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = purplePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(cardBg)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(text = opt, color = textPrimary) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}



@Preview(showBackground = true, widthDp = 412, heightDp = 1520)
@Composable
fun ClassScheduleScreenPreview() {
    MaterialTheme {
        ClassScheduleScreen()
    }
}

package com.example.studymate.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
import com.example.studymate.data.TaskApiClient
import com.example.studymate.data.TaskDto
import com.example.studymate.data.formatDueAtIso
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val TimelinePurplePrimary = Color(0xFF7D00F5)
private val TimelinePurpleDark = Color(0xFF5D00C4)
private val TimelinePurpleSoft = Color(0xFFF3E8FF)
private val TimelinePurpleBorder = Color(0xFFD8B8FF)
private val TimelineMintBg = Color(0xFFE9F8EE)
private val TimelineMintTint = Color(0xFF2E9E5B)
private val TimelinePeachBg = Color(0xFFFFF1E5)
private val TimelinePeachTint = Color(0xFFD97724)
private val TimelinePinkBg = Color(0xFFFCEBFF)
private val TimelineFocusBg = Color(0xFFFFEAF6)
private val TimelineFocusTint = Color(0xFFD62B8A)

enum class TimelineKind {
    CHECK,
    BREAK,
    GROUP,
    SUBJECT,
    FOCUS
}

data class TimelineDayItem(
    val dayShort: String,
    val dayNumber: Int,
    val fullDateLabel: String,
    val date: LocalDate,
    val hasTasks: Boolean = false
)

data class TimelineSlotItem(
    val id: Int,
    val taskId: String = "",
    val time: String,
    val durationLabel: String,
    val title: String,
    val subtitle: String,
    val kind: TimelineKind,
    val isCompleted: Boolean = false,
    val isHighlighted: Boolean = false,
    val customColor: Color? = null
)

data class ParsedTaskDate(
    val date: LocalDate?,
    val timeLabel: String
)

fun parseTaskDueDate(dueDateStr: String?): ParsedTaskDate {
    if (dueDateStr.isNullOrBlank()) {
        return ParsedTaskDate(null, "All day")
    }
    val raw = dueDateStr.trim()

    val ymdPattern = Regex("""^(\d{4})-(\d{1,2})-(\d{1,2})(?:[T ](\d{1,2})(?::(\d{2}))?(?::\d{2})?\s*(AM|PM|am|pm|h)?)?""")
    val matchYmd = ymdPattern.find(raw)
    if (matchYmd != null) {
        val year = matchYmd.groupValues[1].toIntOrNull() ?: 2026
        val month = matchYmd.groupValues[2].toIntOrNull() ?: 1
        val day = matchYmd.groupValues[3].toIntOrNull() ?: 1
        val datePart = try { LocalDate.of(year, month, day) } catch (_: Exception) { null }

        val hourStr = matchYmd.groupValues[4]
        val minStr = matchYmd.groupValues[5]
        val amPmStr = matchYmd.groupValues[6]

        val timeLabel = if (!hourStr.isNullOrBlank()) {
            var h = hourStr.toIntOrNull() ?: 0
            val m = minStr.toIntOrNull() ?: 0
            if (amPmStr.equals("PM", ignoreCase = true) && h < 12) h += 12
            if (amPmStr.equals("AM", ignoreCase = true) && h == 12) h = 0
            String.format(Locale.US, "%02d:%02d", h, m)
        } else {
            "All day"
        }
        return ParsedTaskDate(datePart, timeLabel)
    }

    val dateOnly = try { LocalDate.parse(raw) } catch (_: Exception) { null }
    return ParsedTaskDate(dateOnly, "All day")
}

fun TaskDto.toTimelineSlot(): TimelineSlotItem {
    val parsed = parseTaskDueDate(dueDate)
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (_: Exception) {
        TimelinePurplePrimary
    }

    return TimelineSlotItem(
        id = taskId.hashCode(),
        taskId = taskId,
        time = parsed.timeLabel,
        durationLabel = priority.lowercase().replaceFirstChar { it.uppercase() },
        title = title,
        subtitle = note?.takeIf { it.isNotBlank() } ?: "$subjectName · Priority: ${priority.uppercase()}",
        kind = TimelineKind.SUBJECT,
        isCompleted = isCompleted,
        isHighlighted = !isCompleted && priority.equals("high", ignoreCase = true),
        customColor = parsedColor
    )
}

@Composable
fun TimelineScreen(
    authToken: String = "",
    onNavigateHome: () -> Unit = {},
    onAddClick: () -> Unit = {},
    onNavigateCommunity: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    BackHandler {
        onNavigateHome()
    }

    val scope = rememberCoroutineScope()
    var fetchedTasks by remember { mutableStateOf<List<TaskDto>>(emptyList()) }
    var subjectsList by remember { mutableStateOf<List<SubjectDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var editingTask by remember { mutableStateOf<TaskDto?>(null) }
    var deletingTask by remember { mutableStateOf<TaskDto?>(null) }

    fun refreshTasks() {
        if (authToken.isBlank()) return
        scope.launch {
            isLoading = true
            TaskApiClient.listTasks(authToken).onSuccess { list ->
                fetchedTasks = list
            }
            isLoading = false
        }
    }

    fun loadSubjects() {
        if (authToken.isBlank()) return
        scope.launch {
            SubjectApiClient.listSubjects(authToken).onSuccess { list ->
                subjectsList = list
            }
        }
    }

    LaunchedEffect(authToken) {
        refreshTasks()
        loadSubjects()
    }

    val context = LocalContext.current
    val datePickerDialog = remember(context, selectedDate) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                selectedDate = LocalDate.of(year, month + 1, dayOfMonth)
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        )
    }

    val weekDays = remember(selectedDate, fetchedTasks) {
        val startOfWeek = selectedDate.with(DayOfWeek.MONDAY)
        val taskDates = fetchedTasks.mapNotNull { parseTaskDueDate(it.dueDate).date }.toSet()

        (0..6).map { dayOffset ->
            val d = startOfWeek.plusDays(dayOffset.toLong())
            TimelineDayItem(
                dayShort = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(3),
                dayNumber = d.dayOfMonth,
                fullDateLabel = d.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                date = d,
                hasTasks = taskDates.contains(d)
            )
        }
    }

    var sortByPriority by remember { mutableStateOf(false) }

    val monthLabel = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }

    val slots = remember(fetchedTasks, selectedDate, sortByPriority) {
        if (fetchedTasks.isNotEmpty()) {
            val matching = fetchedTasks.filter { task ->
                val parsed = parseTaskDueDate(task.dueDate)
                parsed.date == null || parsed.date == selectedDate
            }
            val sorted = if (sortByPriority) {
                matching.sortedWith(
                    compareBy<TaskDto> { task ->
                        if (task.isCompleted) 1 else 0
                    }.thenBy { task ->
                        when (task.priority.lowercase()) {
                            "high" -> 1
                            "medium" -> 2
                            "low" -> 3
                            else -> 2
                        }
                    }.thenBy { task ->
                        task.dueDate
                    }
                )
            } else {
                matching.sortedBy { if (it.isCompleted) 1 else 0 }
            }
            sorted.map { it.toTimelineSlot() }
        } else {
            defaultTimelineSlots
        }
    }

    val completedCount = slots.count { it.isCompleted }
    val totalCount = slots.size.coerceAtLeast(1)
    val progressFraction = completedCount.toFloat() / totalCount.toFloat()
    val fullDateTitle = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy"))
    }

    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardWhite = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline
    val lineGray = MaterialTheme.colorScheme.surfaceVariant

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                shape = RoundedCornerShape(18.dp),
                containerColor = TimelinePurplePrimary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add timeline item",
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        bottomBar = {
            HomeBottomBar(
                selectedTabIndex = 1,
                onHomeClick = onNavigateHome,
                onTimelineClick = { refreshTasks() },
                onCommunityClick = onNavigateCommunity
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: STUDYMATE + Timeline + Profile Avatar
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
                                text = "Timeline",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { refreshTasks() },
                                shape = CircleShape,
                                color = cardWhite,
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.BarChart,
                                        contentDescription = "Refresh tasks",
                                        tint = TimelinePurplePrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(TimelinePurplePrimary, TimelinePurpleDark)
                                        )
                                    )
                                    .clickable(onClick = onProfileClick),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "AM",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Month Selector + 7-Day Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Previous week",
                                    tint = textSecondary,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            selectedDate = selectedDate.minusWeeks(1)
                                        }
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Next week",
                                    tint = textSecondary,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            selectedDate = selectedDate.plusWeeks(1)
                                        }
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { datePickerDialog.show() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DateRange,
                                    contentDescription = "Select date",
                                    tint = TimelinePurplePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = monthLabel,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                if (selectedDate == LocalDate.now()) {
                                    Surface(
                                        color = TimelinePurpleSoft,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Today",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TimelinePurplePrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedDate = LocalDate.now() },
                                        color = TimelinePurplePrimary,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "Go to Today",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = cardWhite,
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                weekDays.forEach { day ->
                                    val isSelected = day.date == selectedDate
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (isSelected) {
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            TimelinePurplePrimary,
                                                            TimelinePurpleDark
                                                        )
                                                    )
                                                } else {
                                                    Brush.verticalGradient(
                                                        colors = listOf(Color.Transparent, Color.Transparent)
                                                    )
                                                }
                                            )
                                            .clickable { selectedDate = day.date }
                                            .padding(vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = day.dayShort,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else textSecondary
                                        )
                                        Text(
                                            text = day.dayNumber.toString(),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else textPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) Color.White
                                                    else if (day.hasTasks) TimelinePurplePrimary
                                                    else Color.Transparent
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // PLAN / SCHEDULE Header + Date + Sort Pill + Progress Ring
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (selectedDate == LocalDate.now()) "TODAY'S PLAN (${slots.size})" else "SCHEDULE (${slots.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = textSecondary
                                )

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { sortByPriority = !sortByPriority },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (sortByPriority) TimelinePurplePrimary else cardWhite,
                                    border = BorderStroke(
                                        1.dp,
                                        if (sortByPriority) TimelinePurplePrimary else cardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (sortByPriority) "Priority" else "Time created",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (sortByPriority) Color.White else textSecondary
                                        )
                                    }
                                }
                            }

                            Text(
                                text = fullDateTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                        }

                        TimelineProgressRing(
                            progress = progressFraction,
                            label = "$completedCount/$totalCount",
                            textPrimary = textPrimary
                        )
                    }
                }

                // Timeline Slots List
                if (fetchedTasks.isNotEmpty() && slots.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = cardWhite,
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = TimelinePurplePrimary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "No tasks for this day",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "Enjoy your day or tap + to schedule a task",
                                    fontSize = 13.sp,
                                    color = textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(slots, key = { index, item -> item.taskId.ifBlank { item.id.toString() } + index }) { index, slot ->
                        TimelineRowWithAxis(
                            slot = slot,
                            isLast = index == slots.lastIndex,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            lineGray = lineGray,
                            onToggleComplete = {
                                if (authToken.isNotBlank() && slot.taskId.isNotBlank()) {
                                    scope.launch {
                                        TaskApiClient.toggleTask(authToken, slot.taskId).onSuccess {
                                            refreshTasks()
                                        }
                                    }
                                }
                            },
                            onEditTask = {
                                val target = fetchedTasks.find { it.taskId == slot.taskId }
                                if (target != null) {
                                    editingTask = target
                                }
                            },
                            onDeleteTask = {
                                val target = fetchedTasks.find { it.taskId == slot.taskId }
                                if (target != null) {
                                    deletingTask = target
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    editingTask?.let { task ->
        EditTaskDialog(
            task = task,
            subjects = subjectsList,
            onDismiss = { editingTask = null },
            onConfirm = { title, subjectId, dueDate, dueAt, note, priority ->
                editingTask = null
                scope.launch {
                    TaskApiClient.updateTask(
                        token = authToken,
                        taskId = task.taskId,
                        title = title,
                        subjectId = subjectId,
                        dueDate = dueDate,
                        dueAt = dueAt,
                        note = note,
                        priority = priority
                    ).onSuccess {
                        refreshTasks()
                    }
                }
            }
        )
    }

    deletingTask?.let { task ->
        AlertDialog(
            onDismissRequest = { deletingTask = null },
            containerColor = cardWhite,
            title = {
                Text(text = "Delete task?", fontWeight = FontWeight.Bold, color = textPrimary)
            },
            text = {
                Text(text = "Are you sure you want to delete '${task.title}'? This action cannot be undone.", color = textSecondary)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val idToDelete = task.taskId
                        deletingTask = null
                        scope.launch {
                            TaskApiClient.deleteTask(authToken, idToDelete).onSuccess {
                                refreshTasks()
                            }
                        }
                    }
                ) {
                    Text("Delete", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTask = null }) {
                    Text("Cancel", color = textSecondary)
                }
            }
        )
    }
}

@Composable
private fun TimelineProgressRing(
    progress: Float,
    label: String,
    textPrimary: Color
) {
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 4.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = TimelinePurpleSoft,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            drawArc(
                color = TimelinePurplePrimary,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textPrimary
        )
    }
}

@Composable
private fun TimelineRowWithAxis(
    slot: TimelineSlotItem,
    isLast: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    cardWhite: Color,
    cardBorder: Color,
    lineGray: Color,
    onToggleComplete: () -> Unit,
    onEditTask: () -> Unit,
    onDeleteTask: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        // Time column
        Column(
            modifier = Modifier
                .width(60.dp)
                .padding(top = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = slot.time,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = textPrimary,
                maxLines = 1
            )
            Text(
                text = slot.durationLabel,
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Vertical axis & node dot
        Column(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .size(if (slot.isHighlighted) 12.dp else 9.dp)
                    .clip(CircleShape)
                    .background(
                        if (slot.isHighlighted || slot.isCompleted) {
                            slot.customColor ?: TimelinePurplePrimary
                        } else {
                            textSecondary.copy(alpha = 0.55f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (slot.isHighlighted) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .weight(1f)
                        .padding(top = 4.dp)
                        .background(lineGray)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Task Card
        val (badgeBg, badgeTint, badgeIcon) = when (slot.kind) {
            TimelineKind.CHECK -> Triple(TimelineMintBg, TimelineMintTint, Icons.Outlined.CheckCircle)
            TimelineKind.BREAK -> Triple(TimelinePeachBg, TimelinePeachTint, Icons.Outlined.Coffee)
            TimelineKind.GROUP -> Triple(TimelinePinkBg, TimelinePurplePrimary, Icons.Outlined.Groups)
            TimelineKind.SUBJECT -> Triple(slot.customColor?.copy(alpha = 0.15f) ?: TimelinePurpleSoft, slot.customColor ?: TimelinePurplePrimary, Icons.AutoMirrored.Outlined.MenuBook)
            TimelineKind.FOCUS -> Triple(TimelineFocusBg, TimelineFocusTint, Icons.Outlined.CenterFocusStrong)
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onToggleComplete),
            shape = RoundedCornerShape(20.dp),
            color = cardWhite,
            border = BorderStroke(
                width = if (slot.isHighlighted) 1.5.dp else 1.dp,
                color = if (slot.isHighlighted) TimelinePurpleBorder else cardBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = slot.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slot.subtitle,
                        fontSize = 12.sp,
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (slot.isCompleted) Icons.Outlined.CheckCircle else Icons.Rounded.MoreVert,
                            contentDescription = "Task options",
                            tint = if (slot.isCompleted) TimelineMintTint else textSecondary.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(cardWhite)
                    ) {
                        if (slot.taskId.isNotBlank()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Edit task",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = null,
                                        tint = TimelinePurplePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditTask()
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete task",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFDC2626)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteTask()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditTaskDialog(
    task: TaskDto,
    subjects: List<SubjectDto>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, subjectId: String, dueDate: String, dueAt: String, note: String, priority: String) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(task.title) }
    var selectedSubjectId by remember { mutableStateOf(task.subjectId) }
    var dueDate by remember { mutableStateOf(task.dueDate.split(" ", "T").firstOrNull() ?: LocalDate.now().toString()) }
    var timeStr by remember { mutableStateOf("5:00 PM") }
    var note by remember { mutableStateOf(task.note.orEmpty()) }
    var priority by remember { mutableStateOf(task.priority) }
    var subjectMenuExpanded by remember { mutableStateOf(false) }

    val datePickerDialog = remember(context) {
        val initialDate = try { LocalDate.parse(dueDate) } catch (_: Exception) { LocalDate.now() }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                dueDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
            },
            initialDate.year,
            initialDate.monthValue - 1,
            initialDate.dayOfMonth
        )
    }

    val timePickerDialog = remember(context) {
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                val amPm = if (hourOfDay >= 12) "PM" else "AM"
                val h12 = if (hourOfDay % 12 == 0) 12 else hourOfDay % 12
                timeStr = String.format(Locale.US, "%d:%02d %s", h12, minute, amPm)
            },
            17, 0, false
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Edit Task", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Subject dropdown
                if (subjects.isNotEmpty()) {
                    val selSubj = subjects.find { it.subjectId == selectedSubjectId } ?: subjects.first()
                    Text(text = "Subject", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selSubj.name,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { subjectMenuExpanded = true }
                        )
                        DropdownMenu(
                            expanded = subjectMenuExpanded,
                            onDismissRequest = { subjectMenuExpanded = false }
                        ) {
                            subjects.forEach { sub ->
                                DropdownMenuItem(
                                    text = { Text(sub.name) },
                                    onClick = {
                                        selectedSubjectId = sub.subjectId
                                        subjectMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Date & Time pickers
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { datePickerDialog.show() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = dueDate, fontSize = 12.sp, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { timePickerDialog.show() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = timeStr, fontSize = 12.sp, maxLines = 1)
                    }
                }

                // Priority pills
                Text(text = "Priority", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("low", "medium", "high").forEach { p ->
                        val isSel = priority.equals(p, ignoreCase = true)
                        FilterChip(
                            selected = isSel,
                            onClick = { priority = p },
                            label = { Text(p.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }) }
                        )
                    }
                }

                // Notes / Description
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank()) {
                        val formattedDueAt = formatDueAtIso(dueDate, timeStr)
                        onConfirm(title.trim(), selectedSubjectId, dueDate, formattedDueAt, note.trim(), priority)
                    }
                }
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private val defaultTimelineSlots = listOf(
    TimelineSlotItem(
        id = 1,
        time = "08:30",
        durationLabel = "45 min",
        title = "Calculus practice",
        subtitle = "Chapter 8 · Exercise set",
        kind = TimelineKind.CHECK,
        isCompleted = true
    ),
    TimelineSlotItem(
        id = 2,
        time = "10:00",
        durationLabel = "20 min",
        title = "Morning break",
        subtitle = "Recharge and reset",
        kind = TimelineKind.BREAK,
        isCompleted = true
    ),
    TimelineSlotItem(
        id = 3,
        time = "11:15",
        durationLabel = "60 min",
        title = "DSA group",
        subtitle = "Library · Room 204",
        kind = TimelineKind.GROUP,
        isCompleted = false,
        isHighlighted = true
    ),
    TimelineSlotItem(
        id = 4,
        time = "14:30",
        durationLabel = "45 min",
        title = "OOP revision",
        subtitle = "Inheritance Chapter",
        kind = TimelineKind.SUBJECT,
        isCompleted = false
    ),
    TimelineSlotItem(
        id = 5,
        time = "17:00",
        durationLabel = "30 min",
        title = "Focus session",
        subtitle = "Essay outline · Deep work",
        kind = TimelineKind.FOCUS,
        isCompleted = false
    )
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun TimelineScreenPreview() {
    TimelineScreen()
}

package com.example.studymate.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.studymate.data.TaskApiClient
import com.example.studymate.data.TaskDto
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
private val TimelineBgTop = Color(0xFFFCF9FF)
private val TimelineBgBottom = Color(0xFFF7F1FF)
private val TimelineTextPrimary = Color(0xFF14121A)
private val TimelineTextSecondary = Color(0xFF6E6A7C)
private val TimelineCardWhite = Color(0xFFFFFFFF)
private val TimelineCardBorder = Color(0xFFEDE7F5)
private val TimelineLineGray = Color(0xFFE4DFEE)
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
        val minStr = matchYmd.groupValues[5].ifEmpty { "00" }
        val amPmOrH = matchYmd.groupValues[6]

        val timeLabel = if (hourStr.isNotEmpty()) {
            val hourInt = hourStr.toIntOrNull() ?: 0
            val formattedHour = String.format(Locale.getDefault(), "%02d", hourInt)
            if (amPmOrH.equals("h", ignoreCase = true)) {
                "$formattedHour:$minStr"
            } else if (amPmOrH.isNotEmpty()) {
                "$formattedHour:$minStr ${amPmOrH.uppercase(Locale.getDefault())}"
            } else {
                "$formattedHour:$minStr"
            }
        } else {
            "All day"
        }
        return ParsedTaskDate(datePart, timeLabel)
    }

    val dmyPattern = Regex("""^(\d{1,2})/(\d{1,2})/(\d{4})(?:\s+(\d{1,2})(?::(\d{2}))?\s*(AM|PM|am|pm|h)?)?""")
    val matchDmy = dmyPattern.find(raw)
    if (matchDmy != null) {
        val day = matchDmy.groupValues[1].toIntOrNull() ?: 1
        val month = matchDmy.groupValues[2].toIntOrNull() ?: 1
        val year = matchDmy.groupValues[3].toIntOrNull() ?: 2026
        val datePart = try { LocalDate.of(year, month, day) } catch (_: Exception) { null }

        val hourStr = matchDmy.groupValues[4]
        val minStr = matchDmy.groupValues[5].ifEmpty { "00" }
        val amPmOrH = matchDmy.groupValues[6]

        val timeLabel = if (hourStr.isNotEmpty()) {
            val hourInt = hourStr.toIntOrNull() ?: 0
            val formattedHour = String.format(Locale.getDefault(), "%02d", hourInt)
            if (amPmOrH.equals("h", ignoreCase = true)) {
                "$formattedHour:$minStr"
            } else if (amPmOrH.isNotEmpty()) {
                "$formattedHour:$minStr ${amPmOrH.uppercase(Locale.getDefault())}"
            } else {
                "$formattedHour:$minStr"
            }
        } else {
            "All day"
        }
        return ParsedTaskDate(datePart, timeLabel)
    }

    val parsedIso = try { LocalDate.parse(raw.take(10)) } catch (_: Exception) { null }
    return ParsedTaskDate(parsedIso, "Due")
}

fun TaskDto.toTimelineSlot(): TimelineSlotItem {
    val parsedColor = try {
        Color(android.graphics.Color.parseColor(colorHex))
    } catch (_: Exception) {
        TimelinePurplePrimary
    }
    val parsedDate = parseTaskDueDate(dueDate)
    val subtitleText = buildString {
        if (!subjectName.isNullOrBlank()) append(subjectName)
        if (!dueDate.isNullOrBlank()) {
            if (isNotEmpty()) append(" · ")
            append("Due: ").append(dueDate)
        }
        if (!note.isNullOrBlank()) {
            if (isNotEmpty()) append(" · ")
            append(note)
        }
    }
    return TimelineSlotItem(
        id = taskId.hashCode(),
        taskId = taskId,
        time = parsedDate.timeLabel,
        durationLabel = priority.replaceFirstChar { it.uppercase(Locale.getDefault()) },
        title = title,
        subtitle = subtitleText.ifBlank { "No notes" },
        kind = TimelineKind.SUBJECT,
        isCompleted = isCompleted,
        isHighlighted = priority.equals("high", ignoreCase = true),
        customColor = parsedColor
    )
}

@Composable
fun TimelineScreen(
    authToken: String = "",
    onSearchClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onAddClick: () -> Unit = {},
    onNavigateHome: () -> Unit = {},
    onNavigateProgress: () -> Unit = {},
    onNavigateCommunity: () -> Unit = {}
) {
    BackHandler {
        onNavigateHome()
    }

    val scope = rememberCoroutineScope()
    var fetchedTasks by remember { mutableStateOf<List<TaskDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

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

    LaunchedEffect(authToken) {
        refreshTasks()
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

    val monthLabel = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }

    val slots = remember(fetchedTasks, selectedDate) {
        if (fetchedTasks.isNotEmpty()) {
            val matching = fetchedTasks.filter { task ->
                val parsed = parseTaskDueDate(task.dueDate)
                parsed.date == null || parsed.date == selectedDate
            }
            matching.map { it.toTimelineSlot() }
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
                onTimelineClick = {},
                onCommunityClick = onNavigateCommunity
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(TimelineBgTop, TimelineBgBottom)
                    )
                )
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 12.dp,
                    bottom = 88.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: STUDYMATE + Timeline + Search + AM Badge
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "STUDYMATE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = TimelineTextSecondary
                            )
                            Text(
                                text = "Timeline",
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TimelineTextPrimary
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onSearchClick),
                                shape = CircleShape,
                                color = TimelineCardWhite,
                                border = BorderStroke(1.dp, TimelineCardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search timeline",
                                        tint = TimelineTextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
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

                // Month Selector + Perfectly Fitted 7-Day Strip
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
                                    tint = TimelineTextSecondary,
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
                                    tint = TimelineTextSecondary,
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
                                    color = TimelineTextPrimary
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
                            color = TimelineCardWhite,
                            border = BorderStroke(1.dp, TimelineCardBorder)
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
                                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else TimelineTextSecondary
                                        )
                                        Text(
                                            text = day.dayNumber.toString(),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else TimelineTextPrimary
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

                // PLAN / SCHEDULE Header + Date + Progress Ring
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (selectedDate == LocalDate.now()) "TODAY'S PLAN (${slots.size})" else "SCHEDULE (${slots.size})",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = TimelineTextSecondary
                            )
                            Text(
                                text = fullDateTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TimelineTextPrimary
                            )
                        }

                        TimelineProgressRing(
                            progress = progressFraction,
                            label = "$completedCount/$totalCount"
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
                            color = TimelineCardWhite,
                            border = BorderStroke(1.dp, TimelineCardBorder)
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
                                    color = TimelineTextPrimary
                                )
                                Text(
                                    text = "Enjoy your day or tap + to schedule a task",
                                    fontSize = 13.sp,
                                    color = TimelineTextSecondary,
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
                            onToggleComplete = {
                                if (authToken.isNotBlank() && slot.taskId.isNotBlank()) {
                                    scope.launch {
                                        TaskApiClient.toggleTask(authToken, slot.taskId).onSuccess {
                                            refreshTasks()
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineProgressRing(
    progress: Float,
    label: String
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
            color = TimelineTextPrimary
        )
    }
}

@Composable
private fun TimelineRowWithAxis(
    slot: TimelineSlotItem,
    isLast: Boolean,
    onToggleComplete: () -> Unit
) {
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
                color = TimelineTextPrimary,
                maxLines = 1
            )
            Text(
                text = slot.durationLabel,
                fontSize = 11.sp,
                color = TimelineTextSecondary,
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
                            TimelineTextSecondary.copy(alpha = 0.55f)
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
                        .background(TimelineLineGray)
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
            color = TimelineCardWhite,
            border = BorderStroke(
                width = if (slot.isHighlighted) 1.5.dp else 1.dp,
                color = if (slot.isHighlighted) TimelinePurpleBorder else TimelineCardBorder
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
                        color = TimelineTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = slot.subtitle,
                        fontSize = 12.sp,
                        color = TimelineTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (slot.isCompleted) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Completed",
                        tint = TimelineMintTint,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More options",
                        tint = TimelineTextSecondary.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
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

@Composable
private fun TimelineBottomBar(
    selectedTabIndex: Int,
    onHomeClick: () -> Unit,
    onTimelineClick: () -> Unit,
    onCommunityClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = TimelineCardWhite,
        border = BorderStroke(1.dp, TimelineCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimelineNavItem(
                label = "Home",
                selected = selectedTabIndex == 0,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                onClick = onHomeClick
            )
            TimelineNavItem(
                label = "Timeline",
                selected = selectedTabIndex == 1,
                selectedIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                onClick = onTimelineClick
            )
            TimelineNavItem(
                label = "Community",
                selected = selectedTabIndex == 2,
                selectedIcon = Icons.Rounded.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                onClick = onCommunityClick
            )
        }
    }
}

@Composable
private fun TimelineNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) TimelinePurpleSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) TimelinePurplePrimary else TimelineTextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) TimelinePurplePrimary else TimelineTextSecondary
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun TimelineScreenPreview() {
    TimelineScreen()
}

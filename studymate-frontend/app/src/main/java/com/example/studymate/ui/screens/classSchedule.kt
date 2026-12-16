package com.example.studymate.ui.screens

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
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

private enum class ScheduleV2Repeat(val label: String) {
    ONCE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly")
}

private data class ScheduleV2Day(
    val shortName: String,
    val dayNumber: Int,
    val fullDate: String
)

private data class ScheduleV2Entry(
    val id: Int,
    val timeSlot: String,
    val kind: ScheduleV2Kind,
    val title: String,
    val subtitle: String
)

@Composable
fun ClassScheduleScreen(
    onHomeClick: () -> Unit = {},
    onTimelineClick: () -> Unit = {},
    onProgressClick: () -> Unit = {},
    onSaveClass: (
        subject: String,
        startTime: String,
        endTime: String,
        repeat: String,
        days: List<Int>,
        reminder: String
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    val daysOfWeek = remember {
        listOf(
            ScheduleV2Day("Mon", 23, "Monday, 23 Nov"),
            ScheduleV2Day("Tue", 24, "Tuesday, 24 Nov"),
            ScheduleV2Day("Wed", 25, "Wednesday, 25 Nov"),
            ScheduleV2Day("Thu", 26, "Thursday, 26 Nov"),
            ScheduleV2Day("Fri", 27, "Friday, 27 Nov"),
            ScheduleV2Day("Sat", 28, "Saturday, 28 Nov"),
            ScheduleV2Day("Sun", 29, "Sunday, 29 Nov")
        )
    }

    var selectedDayIdx by remember { mutableIntStateOf(2) }
    var isWeekMode by remember { mutableStateOf(false) }
    var isFormVisible by remember { mutableStateOf(true) }

    val entries = remember {
        mutableStateListOf(
            ScheduleV2Entry(
                id = 1,
                timeSlot = "09:00",
                kind = ScheduleV2Kind.CLASS,
                title = "Data Structures",
                subtitle = "09:00–10:30 · Room B204 · Mon, Wed"
            ),
            ScheduleV2Entry(
                id = 2,
                timeSlot = "11:00",
                kind = ScheduleV2Kind.CLASS,
                title = "Linear Algebra",
                subtitle = "11:00–12:00 · Room A102 · Wed, Fri"
            ),
            ScheduleV2Entry(
                id = 3,
                timeSlot = "14:00",
                kind = ScheduleV2Kind.TASK,
                title = "Submit problem set",
                subtitle = "Due 14:00 · Linear Algebra"
            )
        )
    }

    val subjects = remember {
        listOf("Calculus", "Data Structures", "Linear Algebra", "Operating Systems")
    }
    val times = remember {
        listOf("08:00", "09:00", "10:00", "10:30", "11:00", "12:30", "13:30", "14:00")
    }
    val reminders = remember {
        listOf("5 min before", "10 min before", "15 min before", "30 min before")
    }
    val dayChipLabels = remember { listOf("M", "T", "W", "T", "F", "S", "S") }

    var subject by remember { mutableStateOf("Calculus") }
    var startTime by remember { mutableStateOf("10:00") }
    var endTime by remember { mutableStateOf("11:00") }
    var repeatMode by remember { mutableStateOf(ScheduleV2Repeat.WEEKLY) }
    val selectedDayChips = remember { mutableStateListOf(0, 2) } // M & W
    var reminder by remember { mutableStateOf("10 min before") }

    val classCount = entries.count { it.kind == ScheduleV2Kind.CLASS }
    val taskCount = entries.count { it.kind == ScheduleV2Kind.TASK }
    val activeDay = daysOfWeek[selectedDayIdx]

    val hasConflict = startTime == "10:00" && endTime == "11:00" && selectedDayChips.contains(2)

    val repeatSummaryText = remember(repeatMode, selectedDayChips.toList(), activeDay.fullDate) {
        when (repeatMode) {
            ScheduleV2Repeat.ONCE -> "Once on ${activeDay.fullDate} 2026"
            ScheduleV2Repeat.DAILY -> "Every day · From 25 Nov 2026"
            ScheduleV2Repeat.WEEKLY -> {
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
                val joined = if (names.isEmpty()) "No days" else "Every ${names.joinToString(" & ")}"
                "$joined · From 25 Nov 2026"
            }
        }
    }

    val isDark = isSystemInDarkTheme()
    val scheduleBgTop = if (isDark) Color(0xFF121018) else ScheduleV2BgTop
    val scheduleBgBottom = if (isDark) Color(0xFF1E1A26) else ScheduleV2BgBottom

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            ScheduleV2BottomBar(
                onHomeClick = onHomeClick,
                onTimelineClick = onTimelineClick,
                onProgressClick = onProgressClick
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
                                color = ScheduleV2TextSecondary
                            )
                            Text(
                                text = "Class schedule",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ScheduleV2TextPrimary
                            )
                        }

                        Button(
                            onClick = { isFormVisible = true },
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
                                text = "Add class",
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
                                text = "November 2026",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ScheduleV2TextPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous",
                                tint = ScheduleV2PurplePrimary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (selectedDayIdx > 0) selectedDayIdx -= 1
                                    }
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next",
                                tint = ScheduleV2PurplePrimary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        if (selectedDayIdx < daysOfWeek.lastIndex) selectedDayIdx += 1
                                    }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(ScheduleV2PurpleSoft)
                                .padding(3.dp)
                        ) {
                            listOf(false to "Day", true to "Week").forEach { (weekFlag, label) ->
                                val active = isWeekMode == weekFlag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (active) ScheduleV2CardWhite else Color.Transparent)
                                        .clickable { isWeekMode = weekFlag }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) ScheduleV2PurplePrimary else ScheduleV2TextSecondary
                                    )
                                }
                            }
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
                                                    ScheduleV2PurplePrimary,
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
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else ScheduleV2TextSecondary
                                )
                                Text(
                                    text = day.dayNumber.toString(),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else ScheduleV2TextPrimary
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
                            color = ScheduleV2TextSecondary
                        )
                        Text(
                            text = "$classCount classes · $taskCount task",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = ScheduleV2TextSecondary
                        )
                    }
                }

                // Your timeline header + Class / Task dots
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your timeline",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ScheduleV2TextPrimary
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(ScheduleV2PurpleDot)
                                )
                                Text(
                                    text = "Class",
                                    fontSize = 12.sp,
                                    color = ScheduleV2TextSecondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(ScheduleV2AmberCard)
                                )
                                Text(
                                    text = "Task",
                                    fontSize = 12.sp,
                                    color = ScheduleV2TextSecondary
                                )
                            }
                        }
                    }
                }

                // Timeline entries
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
                        onDelete = { entries.removeAt(index) }
                    )
                }

                // Add a class form card
                if (isFormVisible) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            shape = RoundedCornerShape(26.dp),
                            color = ScheduleV2CardWhite,
                            border = BorderStroke(1.dp, ScheduleV2CardBorder)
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
                                            color = ScheduleV2TextPrimary
                                        )
                                        Text(
                                            text = "Plan once. Stay on track every week.",
                                            fontSize = 13.sp,
                                            color = ScheduleV2TextSecondary
                                        )
                                    }
                                    Text(
                                        text = "Cancel",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = ScheduleV2PurplePrimary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { isFormVisible = false }
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Subject",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ScheduleV2TextPrimary
                                    )
                                    ScheduleV2SelectField(
                                        value = subject,
                                        options = subjects,
                                        onSelect = { subject = it }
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
                                            color = ScheduleV2TextPrimary
                                        )
                                        ScheduleV2SelectField(
                                            value = startTime,
                                            options = times,
                                            onSelect = { startTime = it }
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
                                            color = ScheduleV2TextPrimary
                                        )
                                        ScheduleV2SelectField(
                                            value = endTime,
                                            options = times,
                                            onSelect = { endTime = it }
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Repeats",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ScheduleV2TextPrimary
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ScheduleV2PurpleSoft)
                                            .padding(3.dp)
                                    ) {
                                        ScheduleV2Repeat.entries.forEach { mode ->
                                            val active = repeatMode == mode
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(
                                                        if (active) ScheduleV2CardWhite else Color.Transparent
                                                    )
                                                    .clickable { repeatMode = mode }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = mode.label,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (active) {
                                                        ScheduleV2PurplePrimary
                                                    } else {
                                                        ScheduleV2TextSecondary
                                                    }
                                                )
                                            }
                                        }
                                    }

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
                                                            ScheduleV2PurplePrimary
                                                        } else {
                                                            ScheduleV2PurpleSoft.copy(alpha = 0.65f)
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
                                                        ScheduleV2TextSecondary
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = repeatSummaryText,
                                        fontSize = 12.sp,
                                        color = ScheduleV2TextSecondary
                                    )
                                }

                                ScheduleV2ReminderField(
                                    value = reminder,
                                    options = reminders,
                                    onSelect = { reminder = it }
                                )

                                if (hasConflict) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = ScheduleV2AmberCard,
                                        border = BorderStroke(1.dp, ScheduleV2AmberAccent.copy(alpha = 0.25f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = ScheduleV2AmberAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "Schedule conflict",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = ScheduleV2AmberAccent
                                                )
                                            }
                                            Text(
                                                text = "Overlaps Data Structures by 30 min.",
                                                fontSize = 12.sp,
                                                color = ScheduleV2TextSecondary
                                            )
                                            Text(
                                                text = "Wed, 25 Nov · 10:00–10:30",
                                                fontSize = 12.sp,
                                                color = ScheduleV2TextSecondary
                                            )
                                            Text(
                                                text = "Next available: 12:30–13:30",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = ScheduleV2AmberAccent,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .clickable {
                                                        startTime = "12:30"
                                                        endTime = "13:30"
                                                    }
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (!hasConflict) {
                                            entries.add(
                                                ScheduleV2Entry(
                                                    id = (entries.maxOfOrNull { it.id } ?: 0) + 1,
                                                    timeSlot = startTime,
                                                    kind = ScheduleV2Kind.CLASS,
                                                    title = subject,
                                                    subtitle = "$startTime–$endTime · $reminder"
                                                )
                                            )
                                            onSaveClass(
                                                subject,
                                                startTime,
                                                endTime,
                                                repeatMode.label,
                                                selectedDayChips.sorted(),
                                                reminder
                                            )
                                        }
                                    },
                                    enabled = !hasConflict,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ScheduleV2PurplePrimary,
                                        contentColor = Color.White,
                                        disabledContainerColor = ScheduleV2DisabledBtnBg,
                                        disabledContentColor = ScheduleV2DisabledBtnText
                                    )
                                ) {
                                    Text(
                                        text = "Save class",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = if (hasConflict) {
                                        "Change the time to resolve this conflict."
                                    } else {
                                        "Ready to add to your weekly schedule."
                                    },
                                    fontSize = 12.sp,
                                    color = ScheduleV2TextSecondary,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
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
    val containerColor = if (isClass) ScheduleV2PurpleCard else ScheduleV2AmberCard
    val accentColor = if (isClass) ScheduleV2PurplePrimary else ScheduleV2AmberAccent
    val icon = if (isClass) Icons.AutoMirrored.Outlined.MenuBook else Icons.Outlined.Description

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = item.timeSlot,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = ScheduleV2TextSecondary,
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
                        color = ScheduleV2TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = item.subtitle,
                        fontSize = 12.sp,
                        color = ScheduleV2TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isClass) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Edit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ScheduleV2PurplePrimary,
                            modifier = Modifier.clickable(onClick = onEdit)
                        )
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

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(14.dp),
            color = ScheduleV2CardWhite,
            border = BorderStroke(1.dp, ScheduleV2CardBorder)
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
                    color = ScheduleV2TextPrimary
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = ScheduleV2TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(ScheduleV2CardWhite)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(text = opt, color = ScheduleV2TextPrimary) },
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

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { expanded = true },
            shape = RoundedCornerShape(16.dp),
            color = ScheduleV2PurpleCard.copy(alpha = 0.75f)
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
                        tint = ScheduleV2PurplePrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Remind me",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ScheduleV2TextPrimary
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
                        color = ScheduleV2PurplePrimary
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = ScheduleV2PurplePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(ScheduleV2CardWhite)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(text = opt, color = ScheduleV2TextPrimary) },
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
private fun ScheduleV2BottomBar(
    onHomeClick: () -> Unit,
    onTimelineClick: () -> Unit,
    onProgressClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ScheduleV2CardWhite,
        border = BorderStroke(1.dp, ScheduleV2CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScheduleV2NavTab(
                label = "Home",
                selected = false,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                onClick = onHomeClick
            )
            ScheduleV2NavTab(
                label = "Timeline",
                selected = true,
                selectedIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                onClick = onTimelineClick
            )
            ScheduleV2NavTab(
                label = "Progress",
                selected = false,
                selectedIcon = Icons.Rounded.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                onClick = onProgressClick
            )
        }
    }
}

@Composable
private fun ScheduleV2NavTab(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ScheduleV2PurpleSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) ScheduleV2PurplePrimary else ScheduleV2TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ScheduleV2PurplePrimary else ScheduleV2TextSecondary
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 1520)
@Composable
fun ClassScheduleScreenPreview() {
    MaterialTheme {
        ClassScheduleScreen()
    }
}
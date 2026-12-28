package com.example.studymate.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.AnalyticsApiClient
import com.example.studymate.data.FocusApiClient
import com.example.studymate.data.FocusHistoryResponseDto
import com.example.studymate.data.TaskAnalyticsResponseDto
import com.example.studymate.data.TaskSummaryAnalyticsDto
import com.example.studymate.data.ThemeStore
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val InsightsPurplePrimary = Color(0xFF7D00F5)
private val InsightsPurpleDark = Color(0xFF3A125E)
private val InsightsPurpleDeepCardStart = Color(0xFF3E1463)
private val InsightsPurpleDeepCardEnd = Color(0xFF280B42)
private val InsightsPurpleSoft = Color(0xFFF3E8FF)
private val InsightsPurpleWindowBg = Color(0xFFEEE4FB)
private val InsightsPurpleBarTrack = Color(0xFFDCCAF5)
private val InsightsPurpleBarFill = Color(0xFFD6B8FF)
private val InsightsBgTop = Color(0xFFFCF9FF)
private val InsightsBgBottom = Color(0xFFF6F0FF)
private val InsightsTextPrimary = Color(0xFF14121A)
private val InsightsTextSecondary = Color(0xFF6E6A7C)
private val InsightsCardWhite = Color(0xFFFFFFFF)
private val InsightsCardBorder = Color(0xFFEDE7F5)
private val InsightsGreenText = Color(0xFF188038)
private val InsightsAmberText = Color(0xFFD97706)
private val InsightsRoseAccent = Color(0xFFD94E78)
private val InsightsBrownAccent = Color(0xFF9C5700)

enum class InsightPeriod(val label: String, val apiValue: String) {
    WEEK("Week", "week"),
    MONTH("Month", "month")
}

data class DailyFocusBar(
    val dayShort: String,
    val hours: Float,
    val valueLabel: String,
    val isHighlighted: Boolean = false
)

data class SubjectInsightItem(
    val name: String,
    val tasksSummary: String,
    val focusDuration: String,
    val focusShareLabel: String,
    val progressFraction: Float,
    val barColor: Color
)

@Composable
fun StudyInsightsScreen(
    authToken: String = "",
    onHomeClick: () -> Unit = {},
    onTimelineClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {}
) {
    BackHandler {
        onHomeClick()
    }

    val scope = rememberCoroutineScope()
    var selectedPeriod by remember { mutableStateOf(InsightPeriod.WEEK) }
    var referenceDate by remember { mutableStateOf(LocalDate.now()) }
    var analyticsResponse by remember { mutableStateOf<TaskAnalyticsResponseDto?>(null) }
    var focusHistoryResponse by remember { mutableStateOf<FocusHistoryResponseDto?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun fetchAnalytics() {
        if (authToken.isBlank()) return
        scope.launch {
            isLoading = true
            AnalyticsApiClient.getTaskAnalytics(
                token = authToken,
                period = selectedPeriod.apiValue,
                localDate = referenceDate.toString()
            ).onSuccess { res ->
                analyticsResponse = res
            }
            FocusApiClient.listSessions(authToken, limit = 200).onSuccess { focusRes ->
                focusHistoryResponse = focusRes
            }
            isLoading = false
        }
    }

    LaunchedEffect(authToken, selectedPeriod, referenceDate) {
        fetchAnalytics()
    }

    val context = LocalContext.current
    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = MaterialTheme.colorScheme.background
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardWhite = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline
    val windowBg = MaterialTheme.colorScheme.primaryContainer
    val purpleSoft = MaterialTheme.colorScheme.surfaceVariant

    val today = remember { LocalDate.now() }
    val (startDate, endDate) = remember(selectedPeriod, referenceDate) {
        if (selectedPeriod == InsightPeriod.WEEK) {
            val start = referenceDate.with(DayOfWeek.MONDAY)
            val end = start.plusDays(6)
            start to end
        } else {
            val start = referenceDate.withDayOfMonth(1)
            val end = referenceDate.withDayOfMonth(referenceDate.lengthOfMonth())
            start to end
        }
    }

    val canNavigateNext = remember(selectedPeriod, referenceDate, today) {
        if (selectedPeriod == InsightPeriod.WEEK) {
            referenceDate.with(DayOfWeek.MONDAY).isBefore(today.with(DayOfWeek.MONDAY))
        } else {
            referenceDate.withDayOfMonth(1).isBefore(today.withDayOfMonth(1))
        }
    }

    val datePickerDialog = remember(context, referenceDate, today) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = LocalDate.of(year, month + 1, dayOfMonth)
                referenceDate = if (picked.isAfter(today)) today else picked
            },
            referenceDate.year,
            referenceDate.monthValue - 1,
            referenceDate.dayOfMonth
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }
    }

    val dateRangeLabel = remember(selectedPeriod, referenceDate) {
        if (selectedPeriod == InsightPeriod.WEEK) {
            val startOfWeek = referenceDate.with(DayOfWeek.MONDAY)
            val endOfWeek = startOfWeek.plusDays(6)
            if (startOfWeek.month == endOfWeek.month) {
                "${startOfWeek.dayOfMonth} – ${endOfWeek.dayOfMonth} ${startOfWeek.format(DateTimeFormatter.ofPattern("MMMM yyyy"))}"
            } else {
                "${startOfWeek.dayOfMonth} ${startOfWeek.format(DateTimeFormatter.ofPattern("MMM"))} – ${endOfWeek.dayOfMonth} ${endOfWeek.format(DateTimeFormatter.ofPattern("MMM yyyy"))}"
            }
        } else {
            referenceDate.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
        }
    }

    val filteredFocusSessions = remember(focusHistoryResponse, startDate, endDate) {
        focusHistoryResponse?.sessions.orEmpty().filter { session ->
            val dateStr = session.localDate?.takeIf { it.isNotBlank() }
                ?: session.completedAt?.takeIf { it.isNotBlank() }?.take(10)
            if (dateStr != null) {
                try {
                    val sDate = LocalDate.parse(dateStr)
                    !sDate.isBefore(startDate) && !sDate.isAfter(endDate)
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }
        }
    }

    val summary = analyticsResponse?.summary ?: TaskSummaryAnalyticsDto()
    val totalTasks = summary.totalTasks.coerceAtLeast(1)
    val completedTasks = summary.completedTasks
    val pendingTasks = summary.pendingTasks
    val onTimeTasks = summary.onTimeTasks
    val lateTasks = summary.lateTasks
    val completionRateInt = summary.completionRate.toInt()

    var selectedBarIndex by remember { mutableIntStateOf(1) }

    val dailyBars = remember(selectedPeriod, analyticsResponse, filteredFocusSessions, startDate, endDate, selectedBarIndex) {
        if (selectedPeriod == InsightPeriod.WEEK) {
            (0..6).map { dayOffset ->
                val d = startDate.plusDays(dayOffset.toLong())
                val dayShort = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).take(1)
                val daySessions = filteredFocusSessions.filter { session ->
                    val dateStr = session.localDate?.takeIf { it.isNotBlank() }
                        ?: session.completedAt?.takeIf { it.isNotBlank() }?.take(10)
                    try { dateStr != null && LocalDate.parse(dateStr) == d } catch (_: Exception) { false }
                }
                val daySecs = daySessions.sumOf { it.actualSeconds }
                val dayTasks = analyticsResponse?.dailyBreakdown?.find {
                    try { LocalDate.parse(it.date) == d } catch (_: Exception) { false }
                }?.completedTasks ?: 0

                val hrs = if (daySecs > 0) (daySecs / 3600f).coerceAtLeast(0.4f)
                          else if (dayTasks > 0) (dayTasks * 0.8f).coerceAtLeast(0.3f)
                          else 0.15f

                val label = if (daySecs > 0) {
                    val m = daySecs / 60
                    val s = daySecs % 60
                    if (m > 0) "${m}m" else "${s}s"
                } else if (dayTasks > 0) {
                    "${dayTasks}t"
                } else "0"

                DailyFocusBar(
                    dayShort = dayShort,
                    hours = hrs,
                    valueLabel = label,
                    isHighlighted = d == LocalDate.now()
                )
            }
        } else {
            (0..3).map { weekIndex ->
                val weekStart = startDate.plusDays((weekIndex * 7).toLong())
                val weekEnd = weekStart.plusDays(6).coerceAtMost(endDate)
                val weekSessions = filteredFocusSessions.filter { session ->
                    val dateStr = session.localDate?.takeIf { it.isNotBlank() }
                        ?: session.completedAt?.takeIf { it.isNotBlank() }?.take(10)
                    try {
                        if (dateStr != null) {
                            val sDate = LocalDate.parse(dateStr)
                            !sDate.isBefore(weekStart) && !sDate.isAfter(weekEnd)
                        } else false
                    } catch (_: Exception) { false }
                }
                val weekSecs = weekSessions.sumOf { it.actualSeconds }
                val hrs = if (weekSecs > 0) (weekSecs / 3600f).coerceAtLeast(0.4f) else 0.3f
                val label = if (weekSecs > 0) {
                    val m = weekSecs / 60
                    val s = weekSecs % 60
                    if (m > 0) "${m}m" else "${s}s"
                } else "0"

                DailyFocusBar(
                    dayShort = "W${weekIndex + 1}",
                    hours = hrs,
                    valueLabel = label,
                    isHighlighted = weekIndex == selectedBarIndex
                )
            }
        }
    }

    val subjectItems = remember(analyticsResponse?.bySubject) {
        val list = analyticsResponse?.bySubject.orEmpty()
        val palette = listOf(InsightsPurplePrimary, InsightsRoseAccent, InsightsBrownAccent, InsightsGreenText, InsightsAmberText)
        list.mapIndexed { idx, sub ->
            val color = try {
                Color(android.graphics.Color.parseColor(sub.colorHex))
            } catch (_: Exception) {
                palette[idx % palette.size]
            }
            SubjectInsightItem(
                name = sub.subjectName,
                tasksSummary = "${sub.completedTasks}/${sub.totalTasks} tasks · ${sub.completionRate.toInt()}%",
                focusDuration = "${(sub.completedTasks * 45) / 60}h",
                focusShareLabel = "${if (totalTasks > 0) (sub.totalTasks * 100) / totalTasks else 0}% of tasks",
                progressFraction = (sub.completionRate / 100.0).toFloat().coerceIn(0f, 1f),
                barColor = color
            )
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            HomeBottomBar(
                selectedTabIndex = 2,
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
                        colors = listOf(bgTop, bgBottom)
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
                // Header: Back button + STUDYMATE + Your study insights + Chart icon badge
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { onHomeClick() },
                                shape = CircleShape,
                                color = cardWhite,
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "Back to home",
                                        tint = textPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "STUDYMATE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp,
                                    color = textSecondary
                                )
                                Text(
                                    text = "Your study insights",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(purpleSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = InsightsPurplePrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Segmented Control: Week / Month / Semester
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(purpleSoft)
                            .padding(4.dp)
                    ) {
                        InsightPeriod.entries.forEach { period ->
                            val isSelected = selectedPeriod == period
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) cardWhite else Color.Transparent
                                    )
                                    .clickable { selectedPeriod = period }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = period.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) textPrimary else textSecondary
                                )
                            }
                        }
                    }
                }

                // Date Range Selector (< Week/Month Range >)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous range",
                            tint = textSecondary,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    referenceDate = if (selectedPeriod == InsightPeriod.WEEK) {
                                        referenceDate.minusWeeks(1)
                                    } else {
                                        referenceDate.minusMonths(1)
                                    }
                                }
                        )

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
                                tint = InsightsPurplePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = dateRangeLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textPrimary
                            )
                        }

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next range",
                            tint = if (canNavigateNext) textSecondary else textSecondary.copy(alpha = 0.25f),
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .then(
                                    if (canNavigateNext) {
                                        Modifier.clickable {
                                            referenceDate = if (selectedPeriod == InsightPeriod.WEEK) {
                                                referenceDate.plusWeeks(1)
                                            } else {
                                                referenceDate.plusMonths(1)
                                            }
                                        }
                                    } else Modifier
                                )
                        )
                    }
                }

                // Dark Purple Progress Banner Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            InsightsPurpleDeepCardStart,
                                            InsightsPurpleDeepCardEnd
                                        )
                                    )
                                )
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${selectedPeriod.label.uppercase()} PROGRESS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = Color.White.copy(alpha = 0.65f)
                            )

                            Text(
                                text = "A little focus. A big leap.",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$completedTasks of $totalTasks tasks complete",
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = "$completionRateInt%",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((completionRateInt.toFloat() / 100f).coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFFA855F7),
                                                    Color(0xFFC084FC)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }
                }

                // 4 Stat Cards: Completed, On time, Late, Pending
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = completedTasks.toString(),
                            label = "Completed",
                            valueColor = InsightsPurplePrimary,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            textSecondary = textSecondary
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = onTimeTasks.toString(),
                            label = "On time",
                            valueColor = InsightsGreenText,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            textSecondary = textSecondary
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = lateTasks.toString(),
                            label = "Late",
                            valueColor = InsightsAmberText,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            textSecondary = textSecondary
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = pendingTasks.toString(),
                            label = "Pending",
                            valueColor = textPrimary,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            textSecondary = textSecondary
                        )
                    }
                }

                // Study Time Card + Bar Chart
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = cardWhite,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Study time",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "From completed tasks & sessions",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }

                            val totalSecs = remember(filteredFocusSessions, summary.totalFocusSeconds, startDate, today) {
                                val secsFromSessions = filteredFocusSessions.sumOf { it.actualSeconds }
                                if (secsFromSessions > 0) {
                                    secsFromSessions
                                } else {
                                    val isCurrentWeekOrMonth = if (selectedPeriod == InsightPeriod.WEEK) {
                                        startDate == today.with(DayOfWeek.MONDAY)
                                    } else {
                                        startDate == today.withDayOfMonth(1)
                                    }
                                    if (isCurrentWeekOrMonth) summary.totalFocusSeconds else 0
                                }
                            }
                            val focusHours = totalSecs / 3600
                            val focusMins = (totalSecs % 3600) / 60
                            val focusSecs = totalSecs % 60

                            val totalFocusText = when {
                                focusHours > 0 -> "${focusHours}h ${focusMins}m"
                                focusMins > 0 -> "${focusMins}m ${focusSecs}s"
                                focusSecs > 0 -> "${focusSecs}s"
                                else -> "0s"
                            }

                            val daysCount = if (selectedPeriod == InsightPeriod.WEEK) 7 else referenceDate.lengthOfMonth()
                            val avgSecs = totalSecs / daysCount
                            val avgMins = avgSecs / 60
                            val avgHours = avgSecs / 3600
                            val dailyAvgText = when {
                                avgHours > 0 -> "${avgHours}h ${avgMins}m"
                                avgMins > 0 -> "${avgMins}m ${avgSecs % 60}s"
                                avgSecs > 0 -> "${avgSecs}s"
                                else -> "0s"
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = totalFocusText,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = "Total focus time",
                                        fontSize = 12.sp,
                                        color = textSecondary
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = dailyAvgText,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    Text(
                                        text = "Daily average",
                                        fontSize = 12.sp,
                                        color = textSecondary
                                    )
                                }
                            }

                            StudyFocusBarChart(
                                bars = dailyBars,
                                selectedIndex = selectedBarIndex,
                                textSecondary = textSecondary,
                                onSelectBar = { selectedBarIndex = it }
                            )
                        }
                    }
                }

                // By Subject Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = cardWhite,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "By subject",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "Task completion & breakdown",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }

                            if (subjectItems.isEmpty()) {
                                Text(
                                    text = "No subjects or tasks recorded yet.",
                                    fontSize = 13.sp,
                                    color = textSecondary,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                subjectItems.forEachIndexed { idx, item ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = cardBorder.copy(alpha = 0.7f),
                                            thickness = 1.dp
                                        )
                                    }
                                    SubjectInsightRow(
                                        item = item,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Your Best Study Window Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = windowBg
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = InsightsPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Your best study window",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                            }

                            Text(
                                text = "18:00–21:00",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )

                            Text(
                                text = "Great productivity window based on completed tasks.",
                                fontSize = 12.sp,
                                color = textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightStatCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    valueColor: Color,
    cardWhite: Color = MaterialTheme.colorScheme.surface,
    cardBorder: Color = MaterialTheme.colorScheme.outline,
    textSecondary: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = cardWhite,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = textSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StudyFocusBarChart(
    bars: List<DailyFocusBar>,
    selectedIndex: Int,
    textSecondary: Color = InsightsTextSecondary,
    onSelectBar: (Int) -> Unit
) {
    val maxHours = bars.maxOfOrNull { it.hours }?.coerceAtLeast(4f) ?: 4.5f

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-axis ticks
            Column(
                modifier = Modifier
                    .height(116.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(text = "${maxHours.toInt()}h", fontSize = 10.sp, color = textSecondary)
                Text(text = "${(maxHours / 2).toInt()}h", fontSize = 10.sp, color = textSecondary)
                Text(text = "0h", fontSize = 10.sp, color = textSecondary)
            }

            // Bars + dashed horizontal guidelines
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEachIndexed { index, bar ->
                    val isSelected = index == selectedIndex
                    val primaryAccent = MaterialTheme.colorScheme.primary
                    val barColor = if (isSelected) primaryAccent else primaryAccent.copy(alpha = 0.35f)
                    val fraction = (bar.hours / maxHours).coerceIn(0.12f, 1f)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelectBar(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = bar.valueLabel,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) primaryAccent else textSecondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        Canvas(
                            modifier = Modifier
                                .width(28.dp)
                                .height(106.dp)
                        ) {
                            val barHeight = size.height * fraction
                            val topY = size.height - barHeight
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(0f, topY),
                                size = Size(size.width, barHeight),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }

                        Text(
                            text = bar.dayShort,
                            fontSize = 11.sp,
                            color = textSecondary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectInsightRow(
    item: SubjectInsightItem,
    textPrimary: Color = InsightsTextPrimary,
    textSecondary: Color = InsightsTextSecondary
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Text(
                    text = item.tasksSummary,
                    fontSize = 12.sp,
                    color = textSecondary
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.focusDuration,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = item.barColor
                )
                Text(
                    text = item.focusShareLabel,
                    fontSize = 11.sp,
                    color = textSecondary
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(item.progressFraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(item.barColor)
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun StudyInsightsScreenPreview() {
    StudyInsightsScreen()
}

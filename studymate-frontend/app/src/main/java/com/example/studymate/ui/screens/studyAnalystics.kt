package com.example.studymate.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import com.example.studymate.data.ThemeStore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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

enum class InsightPeriod(val label: String) {
    WEEK("Week"),
    MONTH("Month")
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
    onHomeClick: () -> Unit = {},
    onTimelineClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {}
) {
    BackHandler {
        onHomeClick()
    }

    val context = LocalContext.current
    val isDark = remember(context) { ThemeStore.loadDarkMode(context) } || isSystemInDarkTheme()
    val bgTop = if (isDark) Color(0xFF110722) else InsightsBgTop
    val bgBottom = if (isDark) Color(0xFF1C0A38) else InsightsBgBottom
    val textPrimary = if (isDark) Color(0xFFFFFFFF) else InsightsTextPrimary
    val textSecondary = if (isDark) Color(0xFFCFBFFA) else InsightsTextSecondary
    val cardWhite = if (isDark) Color(0xFF1E1238) else InsightsCardWhite
    val cardBorder = if (isDark) Color(0xFF382361) else InsightsCardBorder
    val windowBg = if (isDark) Color(0xFF2B184F) else InsightsPurpleWindowBg
    val purpleSoft = if (isDark) Color(0xFF2E1A52) else InsightsPurpleSoft

    var selectedPeriod by remember { mutableStateOf(InsightPeriod.WEEK) }
    var referenceDate by remember { mutableStateOf(LocalDate.now()) }

    val datePickerDialog = remember(context, referenceDate) {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                referenceDate = LocalDate.of(year, month + 1, dayOfMonth)
            },
            referenceDate.year,
            referenceDate.monthValue - 1,
            referenceDate.dayOfMonth
        )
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

    val dailyBars = remember(selectedPeriod, referenceDate) {
        if (selectedPeriod == InsightPeriod.WEEK) {
            val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
            val baseHours = listOf(2.0f, 3.0f, 2.5f, 4.0f, 3.5f, 2.0f, 1.5f)
            dayLetters.mapIndexed { idx, day ->
                DailyFocusBar(
                    dayShort = day,
                    hours = baseHours[idx],
                    valueLabel = if (baseHours[idx] % 1f == 0f) baseHours[idx].toInt().toString() else baseHours[idx].toString(),
                    isHighlighted = idx == 3
                )
            }
        } else {
            val weekLabels = listOf("W1", "W2", "W3", "W4")
            val baseHours = listOf(18.5f, 22.0f, 20.5f, 16.0f)
            weekLabels.mapIndexed { idx, wLabel ->
                DailyFocusBar(
                    dayShort = wLabel,
                    hours = baseHours[idx],
                    valueLabel = "${baseHours[idx].toInt()}h",
                    isHighlighted = idx == 1
                )
            }
        }
    }
    var selectedBarIndex by remember { mutableIntStateOf(1) }

    val subjects = remember {
        listOf(
            SubjectInsightItem(
                name = "Data Structures",
                tasksSummary = "10/12 tasks · 83%",
                focusDuration = "8h",
                focusShareLabel = "43% of focus",
                progressFraction = 0.72f,
                barColor = InsightsPurplePrimary
            ),
            SubjectInsightItem(
                name = "Linear Algebra",
                tasksSummary = "8/10 tasks · 80%",
                focusDuration = "6h 30m",
                focusShareLabel = "35% of focus",
                progressFraction = 0.64f,
                barColor = InsightsRoseAccent
            ),
            SubjectInsightItem(
                name = "Calculus",
                tasksSummary = "6/8 tasks · 75%",
                focusDuration = "4h",
                focusShareLabel = "22% of focus",
                progressFraction = 0.56f,
                barColor = InsightsBrownAccent
            )
        )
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

                // Segmented Control: Week / Month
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
                                    fontSize = 14.sp,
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
                            tint = textSecondary,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable {
                                    referenceDate = if (selectedPeriod == InsightPeriod.WEEK) {
                                        referenceDate.plusWeeks(1)
                                    } else {
                                        referenceDate.plusMonths(1)
                                    }
                                }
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
                                text = if (selectedPeriod == InsightPeriod.WEEK) "THIS WEEK'S PROGRESS" else "THIS MONTH'S PROGRESS",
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
                                    text = if (selectedPeriod == InsightPeriod.WEEK) "24 of 30 tasks complete" else "88 of 105 tasks complete",
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = if (selectedPeriod == InsightPeriod.WEEK) "80%" else "84%",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            // Progress bar track + purple gradient fill
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(if (selectedPeriod == InsightPeriod.WEEK) 0.8f else 0.84f)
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
                            value = if (selectedPeriod == InsightPeriod.WEEK) "24" else "88",
                            label = "Completed",
                            valueColor = InsightsPurplePrimary,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            textSecondary = textSecondary
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = if (selectedPeriod == InsightPeriod.WEEK) "21" else "78",
                            label = "On time",
                            valueColor = InsightsGreenText,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            textSecondary = textSecondary
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = if (selectedPeriod == InsightPeriod.WEEK) "3" else "10",
                            label = "Late",
                            valueColor = InsightsAmberText,
                            cardWhite = cardWhite,
                            cardBorder = cardBorder,
                            textSecondary = textSecondary
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = if (selectedPeriod == InsightPeriod.WEEK) "6" else "17",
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
                                    text = "From completed focus sessions",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = if (selectedPeriod == InsightPeriod.WEEK) "18h 30m" else "77h 00m",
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
                                        text = if (selectedPeriod == InsightPeriod.WEEK) "2h 39m" else "2h 34m",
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

                            Text(
                                text = if (selectedPeriod == InsightPeriod.WEEK) "+3h vs. previous week" else "+12h vs. previous month",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InsightsGreenText
                            )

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
                                    text = "Task completion & study time",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }

                            subjects.forEachIndexed { idx, item ->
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

                // Your Best Study Window Card (18:00-21:00)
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
                                text = "42% of your focus time happens in the evening.",
                                fontSize = 12.sp,
                                color = textSecondary
                            )

                            // 4 segments: Morning, Afternoon, Evening, Night
                            val windows = listOf(
                                "Morning" to false,
                                "Afternoon" to false,
                                "Evening" to true,
                                "Night" to false
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                windows.forEach { (label, active) ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) InsightsPurplePrimary else InsightsPurpleBarTrack
                                                )
                                        )
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                            color = if (active) InsightsPurplePrimary else textSecondary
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
}

@Composable
private fun InsightStatCard(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    valueColor: Color,
    cardWhite: Color = Color(0xFF1E1238),
    cardBorder: Color = Color(0xFF382361),
    textSecondary: Color = Color(0xFFCFBFFA)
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
                    val barColor = if (isSelected) InsightsPurplePrimary else InsightsPurpleBarFill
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
                            color = if (isSelected) InsightsPurplePrimary else textSecondary,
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
                    color = InsightsTextSecondary
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(InsightsPurpleSoft)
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

@Composable
private fun StudyInsightsBottomBar(
    onHomeClick: () -> Unit,
    onTimelineClick: () -> Unit,
    onCommunityClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = InsightsCardWhite,
        border = BorderStroke(1.dp, InsightsCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudyInsightsNavTab(
                label = "Home",
                selected = false,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                onClick = onHomeClick
            )
            StudyInsightsNavTab(
                label = "Timeline",
                selected = false,
                selectedIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                onClick = onTimelineClick
            )
            StudyInsightsNavTab(
                label = "Community",
                selected = false,
                selectedIcon = Icons.Rounded.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                onClick = onCommunityClick
            )
        }
    }
}

@Composable
private fun StudyInsightsNavTab(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) InsightsPurpleSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) InsightsPurplePrimary else InsightsTextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) InsightsPurplePrimary else InsightsTextSecondary
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun StudyInsightsScreenPreview() {
    StudyInsightsScreen()
}

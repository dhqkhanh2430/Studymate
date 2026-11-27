package com.example.studymate.ui.screens
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    MONTH("Month"),
    SEMESTER("Semester")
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
    onProgressClick: () -> Unit = {}
) {
    var selectedPeriod by remember { mutableStateOf(InsightPeriod.WEEK) }
    var periodIndex by remember { mutableIntStateOf(1) }

    val dateRanges = remember {
        listOf(
            "9–15 November 2026",
            "16–22 November 2026",
            "23–29 November 2026"
        )
    }

    val dailyBars = remember {
        listOf(
            DailyFocusBar("M", 2.0f, "2"),
            DailyFocusBar("T", 3.0f, "3"),
            DailyFocusBar("W", 2.5f, "2.5"),
            DailyFocusBar("T", 4.0f, "4", isHighlighted = true),
            DailyFocusBar("F", 3.5f, "3.5"),
            DailyFocusBar("S", 2.0f, "2"),
            DailyFocusBar("S", 1.5f, "1.5")
        )
    }
    var selectedBarIndex by remember { mutableIntStateOf(3) }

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
            StudyInsightsBottomBar(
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
                        colors = listOf(InsightsBgTop, InsightsBgBottom)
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
                // Header: STUDYMATE + Your study insights + Chart icon badge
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
                                color = InsightsTextSecondary
                            )
                            Text(
                                text = "Your study insights",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InsightsTextPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(InsightsPurpleSoft),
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
                            .background(InsightsPurpleSoft)
                            .padding(4.dp)
                    ) {
                        InsightPeriod.entries.forEach { period ->
                            val isSelected = selectedPeriod == period
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) InsightsCardWhite else Color.Transparent
                                    )
                                    .clickable { selectedPeriod = period }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = period.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) InsightsTextPrimary else InsightsTextSecondary
                                )
                            }
                        }
                    }
                }

                // Date Range Selector (< 16–22 November 2026 >)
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
                            tint = InsightsTextSecondary,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (periodIndex > 0) periodIndex -= 1
                                }
                        )

                        Text(
                            text = dateRanges[periodIndex],
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = InsightsTextPrimary
                        )

                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next range",
                            tint = InsightsTextSecondary,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (periodIndex < dateRanges.lastIndex) periodIndex += 1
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
                                text = "THIS WEEK'S PROGRESS",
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
                                    text = "24 of 30 tasks complete",
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = "80%",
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
                                        .fillMaxWidth(0.8f)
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

                // 4 Stat Cards: Completed (24), On time (21), Late (3), Pending (6)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = "24",
                            label = "Completed",
                            valueColor = InsightsPurplePrimary
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = "21",
                            label = "On time",
                            valueColor = InsightsGreenText
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = "3",
                            label = "Late",
                            valueColor = InsightsAmberText
                        )
                        InsightStatCard(
                            modifier = Modifier.weight(1f),
                            value = "6",
                            label = "Pending",
                            valueColor = InsightsTextPrimary
                        )
                    }
                }

                // Study Time Card + Bar Chart
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = InsightsCardWhite,
                        border = BorderStroke(1.dp, InsightsCardBorder)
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
                                    color = InsightsTextPrimary
                                )
                                Text(
                                    text = "From completed focus sessions",
                                    fontSize = 12.sp,
                                    color = InsightsTextSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "18h 30m",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = InsightsTextPrimary
                                    )
                                    Text(
                                        text = "Total focus time",
                                        fontSize = 12.sp,
                                        color = InsightsTextSecondary
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "2h 39m",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = InsightsTextPrimary
                                    )
                                    Text(
                                        text = "Daily average",
                                        fontSize = 12.sp,
                                        color = InsightsTextSecondary
                                    )
                                }
                            }

                            Text(
                                text = "+3h vs. previous week",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = InsightsGreenText
                            )

                            StudyFocusBarChart(
                                bars = dailyBars,
                                selectedIndex = selectedBarIndex,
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
                        color = InsightsCardWhite,
                        border = BorderStroke(1.dp, InsightsCardBorder)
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
                                    color = InsightsTextPrimary
                                )
                                Text(
                                    text = "Task completion & study time",
                                    fontSize = 12.sp,
                                    color = InsightsTextSecondary
                                )
                            }

                            subjects.forEachIndexed { idx, item ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        color = InsightsCardBorder.copy(alpha = 0.7f),
                                        thickness = 1.dp
                                    )
                                }
                                SubjectInsightRow(item = item)
                            }
                        }
                    }
                }

                // Your Best Study Window Card (18:00-21:00)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = InsightsPurpleWindowBg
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
                                    color = InsightsTextPrimary
                                )
                            }

                            Text(
                                text = "18:00–21:00",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InsightsTextPrimary
                            )

                            Text(
                                text = "42% of your focus time happens in the evening.",
                                fontSize = 12.sp,
                                color = InsightsTextSecondary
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
                                            color = if (active) InsightsPurplePrimary else InsightsTextSecondary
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
    valueColor: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = InsightsCardWhite,
        border = BorderStroke(1.dp, InsightsCardBorder)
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
                color = InsightsTextSecondary,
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
    onSelectBar: (Int) -> Unit
) {
    val maxHours = 4.5f

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-axis ticks (4h, 2h, 0h)
            Column(
                modifier = Modifier
                    .height(116.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(text = "4h", fontSize = 10.sp, color = InsightsTextSecondary)
                Text(text = "2h", fontSize = 10.sp, color = InsightsTextSecondary)
                Text(text = "0h", fontSize = 10.sp, color = InsightsTextSecondary)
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
                            color = if (isSelected) InsightsPurplePrimary else InsightsTextSecondary,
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
                            color = InsightsTextSecondary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectInsightRow(item: SubjectInsightItem) {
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
                    color = InsightsTextPrimary
                )
                Text(
                    text = item.tasksSummary,
                    fontSize = 12.sp,
                    color = InsightsTextSecondary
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
    onProgressClick: () -> Unit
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
                label = "Progress",
                selected = true,
                selectedIcon = Icons.Rounded.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                onClick = onProgressClick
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
    MaterialTheme {
        StudyInsightsScreen()
    }
}
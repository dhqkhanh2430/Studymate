package com.example.studymate.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.PersistedSession
import com.example.studymate.data.TaskApiClient
import com.example.studymate.data.TaskCountsDto

val PurplePrimary = Color(0xFF8B1DF6)
val PurpleLightBg = Color(0xFFF5EEFF)

data class QuickActionItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color
)

@Composable
fun HomeScreen(
    session: PersistedSession? = null,
    onSignOut: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToTimeline: () -> Unit = {},
    onNavigateToCreateTask: () -> Unit = {},
    onNavigateToCreateClass: () -> Unit = {},
    onNavigateToClassSchedule: () -> Unit = {},
    onNavigateToCreateGroup: () -> Unit = {},
    onNavigateToCreateSubject: () -> Unit = {},
    onNavigateToAssistant: () -> Unit = {},
    onNavigateToFocusMode: () -> Unit = {},
    onNavigateToCommunity: () -> Unit = {},
    onNavigateToStats: () -> Unit = {}
) {
    val textDark = MaterialTheme.colorScheme.onBackground
    val textGray = MaterialTheme.colorScheme.onSurfaceVariant

    val displayName = session?.user?.fullName?.ifBlank { session.user.username }
        ?.takeIf { it.isNotBlank() } ?: "Hưng"

    val userInitials = remember(session) {
        val name = session?.user?.fullName?.ifBlank { session.user.username }.orEmpty()
        if (name.isNotBlank()) {
            name.split(" ")
                .mapNotNull { it.firstOrNull()?.toString() }
                .take(2)
                .joinToString("")
                .uppercase()
        } else {
            "AM"
        }
    }

    val streakCount = session?.streak?.currentStreak ?: 1

    var taskCounts by remember { mutableStateOf<TaskCountsDto?>(null) }
    var totalUpcomingTasks by remember { mutableIntStateOf(0) }

    LaunchedEffect(session?.token) {
        val token = session?.token.orEmpty()
        if (token.isNotBlank()) {
            TaskApiClient.getUpcomingTasks(token).onSuccess { res ->
                taskCounts = res.counts
                totalUpcomingTasks = res.counts.within1Week
            }
        }
    }

    val quickActions = listOf(
        QuickActionItem("Class schedule", "Weekly schedule", Icons.Outlined.DateRange, Color(0xFF8B1DF6), Color(0xFFF3E8FF)),
        QuickActionItem("Create task", "Plan task", Icons.Outlined.Add, Color(0xFF5A67D8), Color(0xFFEBF4FF)),
        QuickActionItem("Create class", "Add new class", Icons.Outlined.DateRange, Color(0xFF8B1DF6), Color(0xFFF3E8FF)),
        QuickActionItem("Timeline", "View schedule", Icons.Outlined.FormatListBulleted, Color(0xFF8B1DF6), Color(0xFFF3E8FF)),
        QuickActionItem("Groups", "Study together", Icons.Outlined.Groups, Color(0xFFD53F8C), Color(0xFFFFF5F7)),
        QuickActionItem("Create subject", "Add subject", Icons.Outlined.Book, Color(0xFFDD6B20), Color(0xFFFFFAF0)),
        QuickActionItem("Assistant", "Ask AI", Icons.Outlined.AutoAwesome, Color(0xFF6B46C1), Color(0xFFF3E8FF)),
        QuickActionItem("Focus mode", "Focus session", Icons.Outlined.CenterFocusWeak, Color(0xFFB83280), Color(0xFFFFF5F7)),
        QuickActionItem("Stats", "Track progress", Icons.Outlined.BarChart, Color(0xFF319795), Color(0xFFE6FFFA)),
        QuickActionItem("Settings", "Preferences", Icons.Outlined.Settings, Color(0xFF4A5568), Color(0xFFF7FAFC))
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAssistant,
                shape = CircleShape,
                containerColor = PurplePrimary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Ask AI Assistant",
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        bottomBar = {
            HomeBottomBar(
                selectedTabIndex = 0,
                onHomeClick = { },
                onTimelineClick = onNavigateToTimeline,
                onCommunityClick = onNavigateToCommunity
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = "STUDYMATE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PurplePrimary, letterSpacing = 1.sp)
                    Text(
                        text = "Good morning,",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = textGray
                    )
                    Text(
                        text = displayName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = textDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onNavigateToSettings() },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = Color(0xFFED8936),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$streakCount",
                                fontWeight = FontWeight.Bold,
                                color = textDark,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PurplePrimary)
                            .clickable { onNavigateToSettings() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = userInitials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Progress Banner for Current Week
            val thisWeekCount = taskCounts?.within1Week ?: 0
            val overdueCount = taskCounts?.overdue ?: 0

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF7B1FA2), Color(0xFF9C27B0))))
                    .clickable { onNavigateToTimeline() }
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "THIS WEEK'S PROGRESS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (thisWeekCount) {
                                0 -> "No deadlines this week!"
                                1 -> "1 task due this week"
                                else -> "$thisWeekCount tasks due this week"
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            val fillRatio = if (thisWeekCount == 0) 1f else 0.5f
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillRatio)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$thisWeekCount due this week · $overdueCount overdue",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                        val pct = if (thisWeekCount == 0) 1f else 0.5f
                        CircularProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxSize(),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeWidth = 5.dp,
                        )
                        Text(
                            text = if (thisWeekCount == 0) "100%" else "${(pct * 100).toInt()}%",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Actions Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Quick actions", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textDark)
                    Text(text = "Everything you need, right here", fontSize = 13.sp, color = textGray)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onNavigateToStats() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BarChart,
                        contentDescription = "Stats",
                        tint = PurplePrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(text = "Stats", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Grid Quick Actions
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(quickActions) { item ->
                    QuickActionCard(
                        item = item,
                        onClick = {
                            when (item.title.trim()) {
                                "Settings" -> onNavigateToSettings()
                                "Timeline" -> onNavigateToTimeline()
                                "Create task" -> onNavigateToCreateTask()
                                "Create class" -> onNavigateToCreateClass()
                                "Class schedule", "Class Schedule", "Class" -> onNavigateToClassSchedule()
                                "Groups" -> onNavigateToCreateGroup()
                                "Create subject" -> onNavigateToCreateSubject()
                                "Assistant" -> onNavigateToAssistant()
                                "Focus mode", "Focus Mode", "Focus" -> onNavigateToFocusMode()
                                "FSP" -> onNavigateToCommunity()
                                "Stats" -> onNavigateToStats()
                                else -> onNavigateToFocusMode()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionCard(
    item: QuickActionItem,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(item.iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = null, tint = item.iconTint, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = item.title,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.subtitle,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HomeBottomBar(
    selectedTabIndex: Int = 0,
    onHomeClick: () -> Unit = {},
    onTimelineClick: () -> Unit = {},
    onCommunityClick: () -> Unit = {}
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 8.dp) {
        NavigationBarItem(
            selected = selectedTabIndex == 0,
            onClick = onHomeClick,
            icon = {
                Icon(
                    imageVector = if (selectedTabIndex == 0) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = "Home"
                )
            },
            label = {
                Text(
                    text = "Home",
                    fontSize = 11.sp,
                    fontWeight = if (selectedTabIndex == 0) FontWeight.Bold else FontWeight.SemiBold
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PurplePrimary,
                selectedTextColor = PurplePrimary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            )
        )
        NavigationBarItem(
            selected = selectedTabIndex == 1,
            onClick = onTimelineClick,
            icon = {
                Icon(
                    imageVector = if (selectedTabIndex == 1) Icons.AutoMirrored.Rounded.FormatListBulleted else Icons.AutoMirrored.Outlined.FormatListBulleted,
                    contentDescription = "Timeline"
                )
            },
            label = {
                Text(
                    text = "Timeline",
                    fontSize = 11.sp,
                    fontWeight = if (selectedTabIndex == 1) FontWeight.Bold else FontWeight.Normal
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PurplePrimary,
                selectedTextColor = PurplePrimary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            )
        )
        NavigationBarItem(
            selected = selectedTabIndex == 2,
            onClick = onCommunityClick,
            icon = {
                Icon(
                    imageVector = if (selectedTabIndex == 2) Icons.Rounded.Groups else Icons.Outlined.Groups,
                    contentDescription = "Community"
                )
            },
            label = {
                Text(
                    text = "Community",
                    fontSize = 11.sp,
                    fontWeight = if (selectedTabIndex == 2) FontWeight.Bold else FontWeight.Normal
                )
            },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PurplePrimary,
                selectedTextColor = PurplePrimary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            )
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen()
}

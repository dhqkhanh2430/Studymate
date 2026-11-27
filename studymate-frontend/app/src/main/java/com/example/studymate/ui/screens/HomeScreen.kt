package com.example.studymate.ui.screens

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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val PurplePrimary = Color(0xFF8B1DF6)
val PurpleLightBg = Color(0xFFF5EEFF)
val TextDark = Color(0xFF141118)
val TextGray = Color(0xFF7A7485)
val CardBorder = Color(0xFFF0EDF5)

data class QuickActionItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color
)

@Composable
fun HomeScreen() {
    val quickActions = listOf(
        QuickActionItem("Timeline", "View your day", Icons.Outlined.FormatListBulleted, Color(0xFF8B1DF6), Color(0xFFF3E8FF)),
        QuickActionItem("Create task", "Plan something", Icons.Outlined.Add, Color(0xFF5A67D8), Color(0xFFEBF4FF)),
        QuickActionItem("Create group", "Study together", Icons.Outlined.Groups, Color(0xFFD53F8C), Color(0xFFFFF5F7)),
        QuickActionItem("Create subject", "Add a new subject", Icons.Outlined.Book, Color(0xFFDD6B20), Color(0xFFFFFAF0)),
        QuickActionItem("Assistant", "Ask StudyMate", Icons.Outlined.AutoAwesome, Color(0xFF6B46C1), Color(0xFFF3E8FF)),
        QuickActionItem("Focus mode", "Start a session", Icons.Outlined.CenterFocusWeak, Color(0xFFB83280), Color(0xFFFFF5F7)),
        QuickActionItem("FSP", "Studyscrolling", Icons.Outlined.Description, Color(0xFF38A169), Color(0xFFF0FFF4)),
        QuickActionItem("Stats", "Track progress", Icons.Outlined.BarChart, Color(0xFF319795), Color(0xFFE6FFFA)),
        QuickActionItem("Settings", "Make it yours", Icons.Outlined.Settings, Color(0xFF4A5568), Color(0xFFF7FAFC))
    )

    Scaffold(
        containerColor = Color(0xFFFCFAFF),
        bottomBar = { HomeBottomBar() }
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "STUDYMATE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PurplePrimary, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = "Good morning, Hưng", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextDark)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFFF8EB))
                            .border(1.dp, Color(0xFFFEEBC8), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFED8936), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "7", fontWeight = FontWeight.Bold, color = TextDark, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PurplePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "AM", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Progress Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF7B1FA2), Color(0xFF9C27B0))))
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "TODAY'S PROGRESS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Keep the momentum going", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.6f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "3 of 5 tasks complete", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                    }

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                        CircularProgressIndicator(
                            progress = { 0.6f },
                            modifier = Modifier.fillMaxSize(),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            strokeWidth = 5.dp,
                        )
                        Text(text = "60%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                    Text(text = "Quick actions", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(text = "Everything you need, right here", fontSize = 13.sp, color = TextGray)
                }
                Text(text = "Edit", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = PurplePrimary, modifier = Modifier.clickable { })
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
                    QuickActionCard(item = item)
                }
            }
        }
    }
}

@Composable
fun QuickActionCard(item: QuickActionItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.dp, CardBorder, RoundedCornerShape(20.dp))
            .clickable { }
            .padding(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(item.iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(item.icon, contentDescription = null, tint = item.iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(text = item.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark, maxLines = 1)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = item.subtitle, fontSize = 11.sp, color = TextGray, maxLines = 1)
    }
}

@Composable
fun HomeBottomBar() {
    NavigationBar(containerColor = Color.White, tonalElevation = 8.dp) {
        NavigationBarItem(
            selected = true,
            onClick = { },
            icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
            label = { Text("Home", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = PurplePrimary, selectedTextColor = PurplePrimary, indicatorColor = PurpleLightBg)
        )
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Outlined.FormatListBulleted, contentDescription = null) },
            label = { Text("Timeline", fontSize = 11.sp) }
        )
        NavigationBarItem(
            selected = false,
            onClick = { },
            icon = { Icon(Icons.Outlined.BarChart, contentDescription = null) },
            label = { Text("Progress", fontSize = 11.sp) }
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen()
}
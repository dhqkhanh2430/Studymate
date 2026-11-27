package com.example.studymate.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val ReminderPurplePrimary = Color(0xFF8A00FF)
private val ReminderPurpleDark = Color(0xFF6600CC)
private val ReminderPurpleSoft = Color(0xFFF3E8FF)
private val ReminderPurpleBorder = Color(0xFFDCC2FF)
private val ReminderBgTop = Color(0xFFFCF9FF)
private val ReminderBgBottom = Color(0xFFF6EEFF)
private val ReminderTextPrimary = Color(0xFF14121A)
private val ReminderTextSecondary = Color(0xFF6F6A7E)
private val ReminderCardWhite = Color(0xFFFFFFFF)
private val ReminderCardBorder = Color(0xFFECE6F4)

private val ReminderTimingOptions = listOf(
    "15 minutes before",
    "30 minutes before",
    "1 hour before",
    "2 hours before",
    "1 day before",
    "3 days before"
)

data class ReminderRuleItem(
    val id: Int,
    val timing: String
)

@Composable
fun ReminderSettingsScreen(
    onBackClick: () -> Unit = {},
    onBellClick: () -> Unit = {},
    onSaveSettings: (enabled: Boolean, timings: List<String>) -> Unit = { _, _ -> }
) {
    var remindersEnabled by remember { mutableStateOf(true) }
    var nextId by remember { mutableStateOf(3) }
    val reminderRules = remember {
        mutableStateListOf(
            ReminderRuleItem(id = 1, timing = "1 hour before"),
            ReminderRuleItem(id = 2, timing = "1 day before")
        )
    }
    var savedBannerText by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(ReminderBgTop, ReminderBgBottom)
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBackClick),
                        shape = CircleShape,
                        color = ReminderCardWhite,
                        border = BorderStroke(1.dp, ReminderCardBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = ReminderTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBellClick),
                        shape = CircleShape,
                        color = ReminderCardWhite,
                        border = BorderStroke(1.dp, ReminderCardBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsNone,
                                contentDescription = "Notification status",
                                tint = ReminderPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Hero Icon Badge
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(ReminderPurplePrimary, ReminderPurpleDark)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsNone,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Title & Description
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "STAY ON TRACK",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = ReminderPurplePrimary
                    )
                    Text(
                        text = "Never miss a deadline",
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ReminderTextPrimary
                    )
                    Text(
                        text = "Choose when you want a nudge before upcoming classes, tasks, and study plans.",
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = ReminderTextSecondary
                    )
                }

                // Enable Reminders Toggle Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = ReminderCardWhite,
                    border = BorderStroke(1.dp, ReminderCardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ReminderPurpleSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = ReminderPurplePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable reminders",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = ReminderTextPrimary
                            )
                            Text(
                                text = if (remindersEnabled) {
                                    "Reminders are turned on"
                                } else {
                                    "Reminders are turned off"
                                },
                                fontSize = 13.sp,
                                color = ReminderTextSecondary
                            )
                        }

                        Switch(
                            checked = remindersEnabled,
                            onCheckedChange = {
                                remindersEnabled = it
                                savedBannerText = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ReminderPurplePrimary,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = ReminderPurpleBorder
                            )
                        )
                    }
                }

                // Reminder Timing Section Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Reminder timing",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ReminderTextPrimary
                        )
                        Text(
                            text = "Add more than one if you need extra notice",
                            fontSize = 13.sp,
                            color = ReminderTextSecondary
                        )
                    }

                    val activeCount = if (remindersEnabled) reminderRules.size else 0
                    Text(
                        text = "$activeCount active",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ReminderPurplePrimary
                    )
                }

                // Reminder Timing Rows
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    reminderRules.forEachIndexed { index, item ->
                        ReminderTimingRowCard(
                            indexNumber = index + 1,
                            selectedTiming = item.timing,
                            enabled = remindersEnabled,
                            canDelete = reminderRules.size > 1,
                            onSelectTiming = { newTiming ->
                                reminderRules[index] = item.copy(timing = newTiming)
                                savedBannerText = null
                            },
                            onDelete = {
                                if (reminderRules.size > 1) {
                                    reminderRules.removeAt(index)
                                    savedBannerText = null
                                }
                            }
                        )
                    }
                }

                // Add Another Reminder Dashed/Outlined Button
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = remindersEnabled) {
                            val defaultNext = ReminderTimingOptions.firstOrNull { opt ->
                                reminderRules.none { it.timing == opt }
                            } ?: "30 minutes before"
                            reminderRules.add(ReminderRuleItem(id = nextId++, timing = defaultNext))
                            savedBannerText = null
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = if (remindersEnabled) ReminderPurpleSoft.copy(alpha = 0.55f) else ReminderCardWhite.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, ReminderPurpleBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (remindersEnabled) ReminderPurplePrimary else ReminderTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add another reminder",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (remindersEnabled) ReminderPurplePrimary else ReminderTextSecondary
                        )
                    }
                }

                if (savedBannerText != null) {
                    Text(
                        text = savedBannerText.orEmpty(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = ReminderPurplePrimary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.weight(1f, fill = false))

                // Save Settings Button
                Button(
                    onClick = {
                        val timings = reminderRules.map { it.timing }
                        onSaveSettings(remindersEnabled, timings)
                        savedBannerText = if (remindersEnabled) {
                            "Đã lưu ${timings.size} mốc nhắc nhở."
                        } else {
                            "Đã lưu trạng thái tắt nhắc nhở."
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ReminderPurplePrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Text(
                        text = "Save settings",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = "You can change these settings anytime",
                    fontSize = 12.sp,
                    color = ReminderTextSecondary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ReminderTimingRowCard(
    indexNumber: Int,
    selectedTiming: String,
    enabled: Boolean,
    canDelete: Boolean,
    onSelectTiming: (String) -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) ReminderCardWhite else ReminderCardWhite.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, ReminderCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(ReminderPurpleSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = indexNumber.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ReminderPurplePrimary
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = enabled) { expanded = true }
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedTiming,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (enabled) ReminderTextPrimary else ReminderTextSecondary
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose timing",
                        tint = if (enabled) ReminderPurplePrimary else ReminderTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(ReminderCardWhite)
                ) {
                    ReminderTimingOptions.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option,
                                    fontWeight = if (option == selectedTiming) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (option == selectedTiming) ReminderPurplePrimary else ReminderTextPrimary
                                )
                            },
                            onClick = {
                                onSelectTiming(option)
                                expanded = false
                            }
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = "Remove reminder",
                tint = if (enabled && canDelete) ReminderTextSecondary else ReminderTextSecondary.copy(alpha = 0.35f),
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled && canDelete, onClick = onDelete)
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ReminderSettingsScreenPreview() {
    MaterialTheme {
        ReminderSettingsScreen()
    }
}
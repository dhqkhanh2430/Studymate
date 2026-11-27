package com.example.studymate.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val FocusPurplePrimary = Color(0xFF7C00F5)
private val FocusPurpleDark = Color(0xFF5A00C2)
private val FocusPurpleSoftBg = Color(0xFFF3EBFF)
private val FocusPurpleBorderLight = Color(0xFFE5D4FF)
private val FocusBgGradientTop = Color(0xFFFDFBFF)
private val FocusBgGradientBottom = Color(0xFFF7F2FF)
private val FocusTextPrimary = Color(0xFF121214)
private val FocusTextSecondary = Color(0xFF6E6A7C)
private val FocusCardWhite = Color(0xFFFFFFFF)
private val FocusSubtleBorder = Color(0xFFECE8F3)

enum class FocusTargetType(val label: String) {
    SUBJECT("Subject"),
    TASK("Task")
}

enum class BackgroundSound(val label: String, val icon: ImageVector) {
    NONE("None", Icons.AutoMirrored.Rounded.VolumeOff),
    LOFI("Lo-fi", Icons.Rounded.MusicNote),
    RAIN("Rain", Icons.Rounded.WaterDrop),
    CAFE("Café", Icons.Rounded.LocalCafe)
}

@Composable
fun FocusSessionScreen(
    onBackClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    subjects: List<String> = listOf("Computer Science", "Linear Algebra", "Operating Systems", "Data Science"),
    tasks: List<String> = listOf("Finish xv6 lab", "Review SQL joins", "StudyMate UI Compose")
) {
    val presetMinutes = listOf(25, 45, 60)
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    var targetType by remember { mutableStateOf(FocusTargetType.SUBJECT) }
    var selectedSubject by remember { mutableStateOf(subjects.firstOrNull() ?: "Computer Science") }
    var selectedTask by remember { mutableStateOf(tasks.firstOrNull() ?: "Finish xv6 lab") }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var selectedSound by remember { mutableStateOf(BackgroundSound.RAIN) }

    LaunchedEffect(selectedMinutes) {
        if (!isRunning) {
            remainingSeconds = selectedMinutes * 60
        }
    }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning) {
            if (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            } else {
                isRunning = false
                remainingSeconds = selectedMinutes * 60
            }
        }
    }

    val totalSeconds = (selectedMinutes * 60).coerceAtLeast(1)
    val progress = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val formattedTime = remember(remainingSeconds) {
        val mins = remainingSeconds / 60
        val secs = remainingSeconds % 60
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }

    val activeOptions = if (targetType == FocusTargetType.SUBJECT) subjects else tasks
    val currentSelection = if (targetType == FocusTargetType.SUBJECT) selectedSubject else selectedTask

    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(FocusBgGradientTop, FocusBgGradientBottom)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FocusCircleIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBackClick
                    )
                    FocusCircleIconButton(
                        icon = Icons.Rounded.Schedule,
                        contentDescription = "Focus history",
                        iconTint = FocusPurplePrimary,
                        onClick = onHistoryClick
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "STUDY MODE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = FocusPurplePrimary
                    )
                    Text(
                        text = "Make this time count",
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = FocusTextPrimary
                    )
                    Text(
                        text = "Choose what to focus on, set your timer, and remove distractions.",
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = FocusTextSecondary
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = FocusPurplePrimary.copy(alpha = 0.08f),
                            spotColor = FocusPurplePrimary.copy(alpha = 0.12f)
                        ),
                    shape = RoundedCornerShape(28.dp),
                    color = FocusCardWhite,
                    border = BorderStroke(1.dp, FocusSubtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        FocusCircularTimerRing(
                            progress = progress,
                            formattedTime = formattedTime,
                            statusText = if (isRunning) "FOCUSING..." else "READY TO FOCUS",
                            size = 216.dp,
                            strokeWidth = 14.dp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            presetMinutes.forEach { minutes ->
                                val isSelected = selectedMinutes == minutes
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSelected) FocusPurplePrimary else FocusPurpleSoftBg)
                                        .clickable {
                                            isRunning = false
                                            selectedMinutes = minutes
                                            remainingSeconds = minutes * 60
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$minutes min",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else FocusTextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Focus on",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = FocusTextPrimary
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(FocusPurpleSoftBg)
                            .padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FocusTargetType.entries.forEach { type ->
                            val selected = targetType == type
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) FocusCardWhite else Color.Transparent)
                                    .clickable {
                                        targetType = type
                                        dropdownExpanded = false
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) FocusPurplePrimary else FocusTextSecondary
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { dropdownExpanded = true },
                        shape = RoundedCornerShape(18.dp),
                        color = FocusCardWhite,
                        border = BorderStroke(1.dp, FocusSubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.5.dp, FocusPurplePrimary, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (targetType == FocusTargetType.SUBJECT) {
                                            Icons.Outlined.MenuBook
                                        } else {
                                            Icons.Rounded.CheckCircleOutline
                                        },
                                        contentDescription = null,
                                        tint = FocusPurplePrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = currentSelection,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = FocusTextPrimary
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select ${targetType.label}",
                                tint = FocusPurplePrimary
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier.background(FocusCardWhite)
                    ) {
                        activeOptions.forEach { item ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = item,
                                        fontWeight = if (item == currentSelection) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (item == currentSelection) FocusPurplePrimary else FocusTextPrimary
                                    )
                                },
                                onClick = {
                                    if (targetType == FocusTargetType.SUBJECT) {
                                        selectedSubject = item
                                    } else {
                                        selectedTask = item
                                    }
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Background sound",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = FocusTextPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = FocusPurplePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Optional",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = FocusPurplePrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BackgroundSound.entries.forEach { sound ->
                        val isSelected = selectedSound == sound
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedSound = sound },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) FocusPurpleSoftBg.copy(alpha = 0.75f) else FocusCardWhite,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) FocusPurpleBorderLight else FocusSubtleBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = sound.icon,
                                    contentDescription = sound.label,
                                    tint = if (isSelected) FocusPurplePrimary else FocusTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = sound.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) FocusPurplePrimary else FocusTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { isRunning = !isRunning },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(18.dp),
                            ambientColor = FocusPurplePrimary.copy(alpha = 0.25f),
                            spotColor = FocusPurplePrimary.copy(alpha = 0.35f)
                        ),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusPurplePrimary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isRunning) "Pause focus session" else "Start focus session",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun FocusCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    iconTint: Color = FocusTextPrimary
) {
    Surface(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = FocusCardWhite.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, FocusSubtleBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FocusCircularTimerRing(
    progress: Float,
    formattedTime: String,
    statusText: String,
    size: Dp,
    strokeWidth: Dp
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(
                width = this.size.width - strokePx,
                height = this.size.height - strokePx
            )
            val topLeft = Offset(inset, inset)

            drawArc(
                color = FocusPurpleSoftBg,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(FocusPurplePrimary, FocusPurpleDark, FocusPurplePrimary)
                ),
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = formattedTime,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = FocusTextPrimary
            )
            Text(
                text = statusText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
                color = FocusPurplePrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FocusSessionScreenPreview() {
    MaterialTheme {
        FocusSessionScreen()
    }
}
package com.example.studymate.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.R
import com.example.studymate.ui.theme.StudyMateTheme

private val PurplePrimaryColor = Color(0xFF8B1DF6)
private val TextDarkColor = Color(0xFF141118)
private val TextGrayColor = Color(0xFF7A7485)
private val BorderLightColor = Color(0xFFF0EDF5)

@Composable
fun CreateClassScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onCreateClassClick: () -> Unit = {}
) {
    var className by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("") }
    var selectedTime by remember { mutableStateOf("") }
    var selectedDays by remember { mutableStateOf(setOf<Int>()) }
    var repeatWeekly by remember { mutableStateOf(true) }

    Scaffold(
        modifier = modifier,
        containerColor = Color(0xFFFCFAFF),
        topBar = {
            CreateClassTopBar(
                onBackClick = onBackClick
            )
        },
        bottomBar = {
            CreateClassBottomBar(
                onCreateClassClick = onCreateClassClick
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            CreateClassHeaderIcon()

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.plan_your_week),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = PurplePrimaryColor,
                letterSpacing = 1.2.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(R.string.add_new_class),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TextDarkColor
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.add_class_subtitle),
                fontSize = 13.sp,
                color = TextGrayColor,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.class_name_label),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDarkColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = className,
                onValueChange = { className = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.class_name_placeholder),
                        color = TextGrayColor,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_class_notebook),
                        contentDescription = null,
                        tint = PurplePrimaryColor,
                        modifier = Modifier.size(20.dp)
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimaryColor,
                    unfocusedBorderColor = BorderLightColor,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = TextDarkColor,
                    unfocusedTextColor = TextDarkColor
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.subject_label),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDarkColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SelectSubjectDropdown(
                        selectedSubject = selectedSubject,
                        onSubjectClick = { selectedSubject = "Biology" }
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.class_time_label),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDarkColor
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SelectTimeField(
                        selectedTime = selectedTime,
                        onTimeClick = { selectedTime = "10:00" }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.days_of_week_label),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDarkColor
            )

            Spacer(modifier = Modifier.height(8.dp))

            DaysOfWeekSelector(
                selectedDays = selectedDays,
                onDayToggle = { index ->
                    selectedDays = if (selectedDays.contains(index)) {
                        selectedDays - index
                    } else {
                        selectedDays + index
                    }
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            RepeatWeeklyCard(
                repeatWeekly = repeatWeekly,
                onToggleRepeat = { repeatWeekly = !repeatWeekly }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CreateClassTopBar(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, BorderLightColor, CircleShape)
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back_arrow),
                contentDescription = stringResource(R.string.back_content_desc),
                tint = TextDarkColor,
                modifier = Modifier.size(16.dp)
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFAF0F6))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = stringResource(R.string.page_indicator),
                color = PurplePrimaryColor,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CreateClassHeaderIcon(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF8B1DF6),
                        Color(0xFFD53F8C)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_calendar_event),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun SelectSubjectDropdown(
    modifier: Modifier = Modifier,
    selectedSubject: String = "",
    onSubjectClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, BorderLightColor, RoundedCornerShape(16.dp))
            .clickable { onSubjectClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedSubject.ifEmpty { stringResource(R.string.subject_placeholder) },
                color = if (selectedSubject.isEmpty()) TextGrayColor else TextDarkColor,
                fontSize = 14.sp
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = PurplePrimaryColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SelectTimeField(
    modifier: Modifier = Modifier,
    selectedTime: String = "",
    onTimeClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, BorderLightColor, RoundedCornerShape(16.dp))
            .clickable { onTimeClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedTime.ifEmpty { stringResource(R.string.time_placeholder) },
                color = TextDarkColor,
                fontSize = 14.sp
            )
            Icon(
                painter = painterResource(R.drawable.ic_clock),
                contentDescription = null,
                tint = TextDarkColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun DaysOfWeekSelector(
    modifier: Modifier = Modifier,
    selectedDays: Set<Int> = emptySet(),
    onDayToggle: (Int) -> Unit = {}
) {
    val days = listOf("M", "T", "W", "T", "F", "S", "S")

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        days.forEachIndexed { index, day ->
            val isSelected = selectedDays.contains(index)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSelected) PurplePrimaryColor.copy(alpha = 0.12f) else Color.White
                    )
                    .border(
                        1.dp,
                        if (isSelected) PurplePrimaryColor else BorderLightColor,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onDayToggle(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = day,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected) PurplePrimaryColor else TextDarkColor
                )
            }
        }
    }
}

@Composable
private fun RepeatWeeklyCard(
    modifier: Modifier = Modifier,
    repeatWeekly: Boolean = true,
    onToggleRepeat: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, BorderLightColor, RoundedCornerShape(18.dp))
            .clickable { onToggleRepeat() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.repeat_weekly_label),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.repeat_weekly_subtitle),
                    fontSize = 12.sp,
                    color = TextGrayColor
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (repeatWeekly) PurplePrimaryColor else Color(0xFFE5E7EB)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (repeatWeekly) {
                    Icon(
                        painter = painterResource(R.drawable.ic_checkmark),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateClassBottomBar(
    modifier: Modifier = Modifier,
    onCreateClassClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = onCreateClassClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(27.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE8EEF5)
            )
        ) {
            Text(
                text = stringResource(R.string.create_class_button),
                color = Color(0xFF94A3B8),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.create_class_caption),
            color = TextGrayColor,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateClassScreenPreview() {
    StudyMateTheme {
        CreateClassScreen()
    }
}
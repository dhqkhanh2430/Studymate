package com.example.studymate.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.ui.theme.PurplePrimary
import com.example.studymate.ui.theme.TextDark
import com.example.studymate.ui.theme.TextGray

@Composable
fun CreateTaskScreen(onCloseClick: () -> Unit = {}) {
    var taskName by remember { mutableStateOf("Review presentation slides") }
    var selectedTab by remember { mutableIntStateOf(1) } // 0: Subject, 1: Group
    var priority by remember { mutableStateOf("Medium") }
    var notes by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color(0xFFFCFAFF),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFF0EDF5), RoundedCornerShape(50))
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Back", tint = TextDark)
                }

                Text(text = "Create task", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextDark)

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFF0EDF5), RoundedCornerShape(50))
                        .clickable { onCloseClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = TextDark)
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Button(
                    onClick = { },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                ) {
                    Text(text = "Create task", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
        ) {
            // Task name input
            Text(text = "Task name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = taskName,
                onValueChange = { taskName = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Color(0xFFF0EDF5),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Tab chọn Subject / Group
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF0EDF5))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedTab == 0) Color.White else Color.Transparent)
                        .clickable { selectedTab = 0 }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Subject", fontWeight = FontWeight.SemiBold, color = if (selectedTab == 0) TextDark else TextGray, fontSize = 13.sp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selectedTab == 1) Color.White else Color.Transparent)
                        .clickable { selectedTab = 1 }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Group", fontWeight = FontWeight.SemiBold, color = if (selectedTab == 1) PurplePrimary else TextGray, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Choose group dropdown box
            Text(text = "Choose group", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, Color(0xFFF0EDF5), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "History study group", fontSize = 14.sp, color = TextDark, fontWeight = FontWeight.Medium)
                Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = TextGray)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Assign to section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Assign to", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                    Text(text = "2 people selected", fontSize = 11.sp, color = TextGray)
                }
                Text(text = "Select all", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = PurplePrimary)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Lưới thành viên (Alex Morgan, Maya Chen...)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MemberCard(name = "Alex Morgan", initials = "AM", bg = Color(0xFF6B46C1), isSelected = true, modifier = Modifier.weight(1f))
                MemberCard(name = "Maya Chen", initials = "MC", bg = Color(0xFFD53F8C), isSelected = true, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MemberCard(name = "Noah Williams", initials = "NW", bg = Color(0xFF4A5568), isSelected = false, modifier = Modifier.weight(1f))
                MemberCard(name = "Sofia Patel", initials = "SP", bg = Color(0xFFDD6B20), isSelected = false, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun MemberCard(name: String, initials: String, bg: Color, isSelected: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) Color(0xFFF3E8FF) else Color.White)
            .border(1.dp, if (isSelected) PurplePrimary else Color(0xFFF0EDF5), RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = initials, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark, maxLines = 1)
        }
        Checkbox(
            checked = isSelected,
            onCheckedChange = { },
            colors = CheckboxDefaults.colors(checkedColor = PurplePrimary)
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateTaskPreview() {
    CreateTaskScreen()
}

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

@Composable
fun CreateSubjectScreen(onBackClick: () -> Unit = {}) {
    var subjectName by remember { mutableStateOf("") }
    var noteDetails by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color(0xFFFCFAFF),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Nút quay lại
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFF0EDF5), RoundedCornerShape(50))
                        .clickable { onBackClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Back", tint = TextDark)
                }

                // Badge 1/1
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFEEF4))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = "1/1", color = Color(0xFFD53F8C), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

            }
        },
        bottomBar = {
            // Nút Create subject ở đáy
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEAE6F2))
                ) {
                    Text(
                        text = "Create subject +",
                        color = Color(0xFF9E95AD),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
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
            // Icon hộp sách tím
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(BrushIconBg()),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "ORGANIZE YOUR LEARNING",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = PurplePrimary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Create a new subject",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Add a name and a few notes so everything you study stays easy to find.",
                fontSize = 13.sp,
                color = TextGray
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Ô nhập Subject name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Subject name", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextDark)
                Text(text = "Required", fontSize = 12.sp, color = TextGray)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = subjectName,
                onValueChange = { subjectName = it },
                placeholder = { Text("e.g. Biology", color = TextGray) },
                leadingIcon = {
                    Icon(Icons.Outlined.Book, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(20.dp))
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Color(0xFFF0EDF5),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Ô nhập Note details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Note details", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextDark)
                Text(text = "${noteDetails.length}/300", fontSize = 12.sp, color = TextGray)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = noteDetails,
                onValueChange = { if (it.length <= 300) noteDetails = it },
                placeholder = { Text("Add topics, goals, or anything you want to remember...", color = TextGray, fontSize = 13.sp) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurplePrimary,
                    unfocusedBorderColor = Color(0xFFF0EDF5),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                supportingText = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, tint = PurplePrimary, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "You can update these notes anytime", fontSize = 11.sp, color = TextGray)
                    }
                }
            )
        }
    }
}

// Hàm phụ tạo màu gradient cho icon
@Composable
fun BrushIconBg() = androidx.compose.ui.graphics.Brush.linearGradient(
    colors = listOf(Color(0xFF8B1DF6), Color(0xFFD53F8C))
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateSubjectPreview() {
    CreateSubjectScreen()
}
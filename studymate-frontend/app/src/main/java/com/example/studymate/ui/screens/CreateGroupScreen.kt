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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.R
import com.example.studymate.ui.theme.StudyMateTheme

data class ClassmateItem(
    val id: String,
    val name: String,
    val subject: String,
    val initials: String,
    val avatarBgColor: Color,
    val avatarTextColor: Color,
    val isSelected: Boolean,
)

@Composable
fun CreateGroupScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onCreateGroupClick: () -> Unit = {},
) {
    var groupName by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var classmates by remember {
        mutableStateOf(
            listOf(
                ClassmateItem(
                    id = "1",
                    name = "Maya Chen",
                    subject = "Biology",
                    initials = "MC",
                    avatarBgColor = Color(0xFFFCE7F3),
                    avatarTextColor = Color(0xFFC026D3),
                    isSelected = true,
                ),
                ClassmateItem(
                    id = "2",
                    name = "Noah Williams",
                    subject = "Chemistry",
                    initials = "NW",
                    avatarBgColor = Color(0xFFFEF9C3),
                    avatarTextColor = Color(0xFFD97706),
                    isSelected = false,
                ),
                ClassmateItem(
                    id = "3",
                    name = "Sofia Patel",
                    subject = "Biology",
                    initials = "SP",
                    avatarBgColor = Color(0xFFE0F2FE),
                    avatarTextColor = Color(0xFF0284C7),
                    isSelected = true,
                ),
                ClassmateItem(
                    id = "4",
                    name = "Leo Martin",
                    subject = "Physics",
                    initials = "LM",
                    avatarBgColor = Color(0xFFDCFCE7),
                    avatarTextColor = Color(0xFF16A34A),
                    isSelected = false,
                ),
            )
        )
    }

    val selectedCount = classmates.count { it.isSelected }

    Scaffold(
        modifier = modifier,
        containerColor = Color(0xFFFBF8FF),
        topBar = {
            TopAppBarRow(onBackClick = onBackClick)
        },
        bottomBar = {
            BottomActionSection(onCreateGroupClick = onCreateGroupClick)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HeaderSection()
            }
            item {
                GroupNameInputSection(
                    groupName = groupName,
                    onGroupNameChange = { groupName = it }
                )
            }
            item {
                AddUsersHeaderSection(
                    selectedCount = selectedCount,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it }
                )
            }
            items(
                items = classmates.filter {
                    searchQuery.isEmpty() ||
                            it.name.contains(searchQuery, ignoreCase = true) ||
                            it.subject.contains(searchQuery, ignoreCase = true)
                },
                key = { it.id }
            ) { classmate ->
                ClassmateRowItem(
                    classmate = classmate,
                    onToggleSelect = {
                        classmates = classmates.map { item ->
                            if (item.id == classmate.id) item.copy(isSelected = !item.isSelected) else item
                        }
                    }
                )
            }
            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun TopAppBarRow(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(1.dp, Color(0xFFF0EDF5), CircleShape)
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_back_arrow),
                contentDescription = stringResource(id = R.string.back_content_desc),
                tint = Color(0xFF141118),
                modifier = Modifier.size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFF5EEFF))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.new_study_group),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B1DF6),
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun HeaderSection(
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF8B1DF6)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_crew_group),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(id = R.string.create_your_crew),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF141118)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(id = R.string.create_crew_subtitle),
            fontSize = 14.sp,
            color = Color(0xFF7A7485),
            lineHeight = 20.sp
        )
    }
}

@Composable
fun GroupNameInputSection(
    modifier: Modifier = Modifier,
    groupName: String = "",
    onGroupNameChange: (String) -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.group_name_label),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF141118)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFF0EDF5), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_notebook),
                contentDescription = null,
                tint = Color(0xFFC026D3),
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (groupName.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.group_name_placeholder),
                        fontSize = 15.sp,
                        color = Color(0xFFA59EAF)
                    )
                }

                BasicTextField(
                    value = groupName,
                    onValueChange = onGroupNameChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        color = Color(0xFF141118),
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AddUsersHeaderSection(
    modifier: Modifier = Modifier,
    selectedCount: Int = 0,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = R.string.add_users_label),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF141118)
            )

            Text(
                text = stringResource(id = R.string.users_selected_count, selectedCount),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B1DF6)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFF0EDF5), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_search),
                contentDescription = null,
                tint = Color(0xFFA59EAF),
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.search_classmates_placeholder),
                        fontSize = 15.sp,
                        color = Color(0xFFA59EAF)
                    )
                }

                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        color = Color(0xFF141118)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ClassmateRowItem(
    classmate: ClassmateItem,
    modifier: Modifier = Modifier,
    onToggleSelect: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onToggleSelect() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(classmate.avatarBgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = classmate.initials,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = classmate.avatarTextColor
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = classmate.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF141118)
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = classmate.subject,
                fontSize = 13.sp,
                color = Color(0xFF7A7485)
            )
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    if (classmate.isSelected) Color(0xFF8B1DF6) else Color.Transparent
                )
                .border(
                    width = if (classmate.isSelected) 0.dp else 1.5.dp,
                    color = if (classmate.isSelected) Color.Transparent else Color(0xFFE2E8F0),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (classmate.isSelected) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_checkmark),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun BottomActionSection(
    modifier: Modifier = Modifier,
    onCreateGroupClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = onCreateGroupClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFCAD5E2)
            ),
            elevation = null
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(id = R.string.create_group_button),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_right),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(id = R.string.invite_more_caption),
            fontSize = 12.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CreateGroupScreenPreview() {
    StudyMateTheme {
        CreateGroupScreen()
    }
}

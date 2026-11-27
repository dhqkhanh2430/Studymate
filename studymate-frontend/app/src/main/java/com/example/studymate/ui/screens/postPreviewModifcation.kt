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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PostReviewPurplePrimary = Color(0xFF7D00F5)
private val PostReviewPurpleDarkStart = Color(0xFF3E1463)
private val PostReviewPurpleDarkEnd = Color(0xFF280B42)
private val PostReviewPurpleSoft = Color(0xFFF3E8FF)
private val PostReviewBgTop = Color(0xFFFCF9FF)
private val PostReviewBgBottom = Color(0xFFF6F0FF)
private val PostReviewTextPrimary = Color(0xFF14121A)
private val PostReviewTextSecondary = Color(0xFF6E6A7C)
private val PostReviewCardWhite = Color(0xFFFFFFFF)
private val PostReviewCardBorder = Color(0xFFEDE7F5)
private val PostReviewAmberBg = Color(0xFFFFF4E0)
private val PostReviewAmberText = Color(0xFFD98A1C)
private val PostReviewRoseBg = Color(0xFFFCE7F0)
private val PostReviewRoseText = Color(0xFFD6336C)
private val PostReviewThumbLeftBg = Color(0xFFEDE9FE)
private val PostReviewThumbRightBg = Color(0xFFFEF3C7)

data class ReviewPostItem(
    val code: String,
    val author: String,
    val submittedAgo: String,
    val subject: String,
    val status: String,
    val title: String,
    val body: String,
    val imageCount: Int,
    val assignedLabel: String,
    val assignedCounter: String
)

@Composable
fun PostReviewScreen(
    onApprovePost: (postCode: String, note: String) -> Unit = { _, _ -> },
    onRejectPost: (postCode: String, reason: String, note: String) -> Unit = { _, _, _ -> },
    onInspectImage: (imageIndex: Int) -> Unit = {},
    onSelectNextPost: () -> Unit = {},
    onSelectBottomTab: (tabIndex: Int) -> Unit = {}
) {
    var selectedQueueTab by remember { mutableIntStateOf(0) } // 0: Assigned to me, 1: Unassigned
    var selectedBottomTab by remember { mutableIntStateOf(0) } // 0: Queue, 1: History, 2: Community

    val currentPost = remember {
        ReviewPostItem(
            code = "#SM-0248",
            author = "Hưng",
            submittedAgo = "Submitted 8m ago",
            subject = "Data Structures",
            status = "Pending review",
            title = "Binary trees, finally clicked!",
            body = "I made a quick visual guide to level-order traversal. Sketching the queue after each step helped me understand BFS. Sharing my notes in case they help someone else!",
            imageCount = 2,
            assignedLabel = "Assigned to Linh (you)",
            assignedCounter = "1 of 2 assigned"
        )
    }

    val rejectReasons = remember {
        listOf(
            "Image quality",
            "Off-topic / incorrect notes",
            "Incomplete explanation",
            "Duplicate post"
        )
    }
    var selectedReason by remember { mutableStateOf("Image quality") }
    var reasonMenuExpanded by remember { mutableStateOf(false) }
    var moderatorNote by remember {
        mutableStateOf("Image 2 is too blurry to read. Please upload a clearer photo of your notes.")
    }
    var decisionBanner by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            PostReviewBottomBar(
                selectedIndex = selectedBottomTab,
                onSelect = { idx ->
                    selectedBottomTab = idx
                    onSelectBottomTab(idx)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(PostReviewBgTop, PostReviewBgBottom)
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: STUDYMATE · MODERATOR + Post review + Avatar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "STUDYMATE · MODERATOR",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = PostReviewTextSecondary
                            )
                            Text(
                                text = "Post review",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PostReviewTextPrimary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PostReviewPurpleSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "L",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PostReviewPurplePrimary
                            )
                        }
                    }
                }

                // Dark Purple Queue Summary Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            PostReviewPurpleDarkStart,
                                            PostReviewPurpleDarkEnd
                                        )
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "KEEP OUR SPACE HELPFUL",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                            Text(
                                text = "4 posts awaiting review",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "2 assigned to you · Oldest submissions first",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                // Queue Filter Tabs: Assigned to me · 2 | Unassigned · 2
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(PostReviewPurpleSoft)
                            .padding(3.dp)
                    ) {
                        val tabs = listOf("Assigned to me · 2", "Unassigned · 2")
                        tabs.forEachIndexed { idx, label ->
                            val isSelected = selectedQueueTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        if (isSelected) PostReviewCardWhite else Color.Transparent
                                    )
                                    .clickable { selectedQueueTab = idx }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) PostReviewTextPrimary else PostReviewTextSecondary
                                )
                            }
                        }
                    }
                }

                // Post Submission Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = PostReviewCardWhite,
                        border = BorderStroke(1.dp, PostReviewCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Author row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(PostReviewPurpleSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "H",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PostReviewPurplePrimary
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = currentPost.author,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PostReviewTextPrimary
                                    )
                                    Text(
                                        text = "${currentPost.submittedAgo} · ${currentPost.code}",
                                        fontSize = 11.sp,
                                        color = PostReviewTextSecondary
                                    )
                                }
                            }

                            // Subject & Pending review badges
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PostReviewPurpleSoft
                                ) {
                                    Text(
                                        text = currentPost.subject,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PostReviewPurplePrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PostReviewAmberBg
                                ) {
                                    Text(
                                        text = currentPost.status,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PostReviewAmberText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Post title & description
                            Text(
                                text = currentPost.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PostReviewTextPrimary
                            )
                            Text(
                                text = currentPost.body,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = PostReviewTextSecondary
                            )

                            // 2 Note Image Thumbnails
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                NoteThumbnailPlaceholder(
                                    modifier = Modifier.weight(1f),
                                    label = "Note 1 · BFS Tree",
                                    containerColor = PostReviewThumbLeftBg,
                                    onClick = { onInspectImage(1) }
                                )
                                NoteThumbnailPlaceholder(
                                    modifier = Modifier.weight(1f),
                                    label = "Note 2 · Queue Steps",
                                    containerColor = PostReviewThumbRightBg,
                                    onClick = { onInspectImage(2) }
                                )
                            }

                            Text(
                                text = "${currentPost.imageCount} images · Tap an image to inspect",
                                fontSize = 11.sp,
                                color = PostReviewTextSecondary
                            )

                            HorizontalDivider(color = PostReviewCardBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentPost.assignedLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PostReviewPurplePrimary
                                )
                                Text(
                                    text = currentPost.assignedCounter,
                                    fontSize = 11.sp,
                                    color = PostReviewTextSecondary
                                )
                            }
                        }
                    }
                }

                // Review Decision Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = PostReviewCardWhite,
                        border = BorderStroke(1.dp, PostReviewCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Review decision",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PostReviewTextPrimary
                                )
                                Text(
                                    text = "Approval publishes to Community. Either decision notifies the author.",
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = PostReviewTextSecondary
                                )
                            }

                            // Reason if rejecting + Required to reject badge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Reason if rejecting",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PostReviewTextPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PostReviewRoseBg
                                ) {
                                    Text(
                                        text = "Required to reject",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PostReviewRoseText,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            // Reason Dropdown
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { reasonMenuExpanded = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = PostReviewCardWhite,
                                    border = BorderStroke(1.dp, PostReviewCardBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedReason,
                                            fontSize = 13.sp,
                                            color = PostReviewTextPrimary
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = PostReviewTextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = reasonMenuExpanded,
                                    onDismissRequest = { reasonMenuExpanded = false },
                                    modifier = Modifier.background(PostReviewCardWhite)
                                ) {
                                    rejectReasons.forEach { option ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option,
                                                    fontSize = 13.sp,
                                                    color = PostReviewTextPrimary
                                                )
                                            },
                                            onClick = {
                                                selectedReason = option
                                                reasonMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Feedback Note Field
                            OutlinedTextField(
                                value = moderatorNote,
                                onValueChange = { moderatorNote = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp),
                                shape = RoundedCornerShape(14.dp),
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = PostReviewTextPrimary
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = PostReviewCardWhite,
                                    unfocusedContainerColor = PostReviewCardWhite,
                                    focusedBorderColor = PostReviewPurplePrimary,
                                    unfocusedBorderColor = PostReviewCardBorder,
                                    cursorColor = PostReviewPurplePrimary
                                )
                            )

                            Text(
                                text = "Shared privately with the author",
                                fontSize = 11.sp,
                                color = PostReviewTextSecondary
                            )

                            if (decisionBanner != null) {
                                Text(
                                    text = decisionBanner.orEmpty(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PostReviewPurplePrimary
                                )
                            }

                            // Reject post & Approve post buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onRejectPost(currentPost.code, selectedReason, moderatorNote)
                                        decisionBanner = "Rejected ${currentPost.code} ($selectedReason)."
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, PostReviewCardBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = PostReviewCardWhite,
                                        contentColor = PostReviewTextPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "Reject post",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Button(
                                    onClick = {
                                        onApprovePost(currentPost.code, moderatorNote)
                                        decisionBanner = "Approved ${currentPost.code} for Community."
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PostReviewPurplePrimary,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "Approve post",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Up next in your queue
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Up next in your queue",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = PostReviewTextPrimary
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(onClick = onSelectNextPost),
                            shape = RoundedCornerShape(18.dp),
                            color = PostReviewCardWhite,
                            border = BorderStroke(1.dp, PostReviewCardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(PostReviewPurpleSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "M",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PostReviewPurplePrimary
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Mai Nguyễn · 5m ago",
                                        fontSize = 11.sp,
                                        color = PostReviewTextSecondary
                                    )
                                    Text(
                                        text = "How do you revise for finals?",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PostReviewTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Study tips · Assigned to you",
                                        fontSize = 11.sp,
                                        color = PostReviewPurplePrimary
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Open next post",
                                    tint = PostReviewTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteThumbnailPlaceholder(
    modifier: Modifier = Modifier,
    label: String,
    containerColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, PostReviewCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = label,
                tint = PostReviewPurplePrimary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = PostReviewTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PostReviewBottomBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = PostReviewCardWhite,
        border = BorderStroke(1.dp, PostReviewCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PostReviewNavItem(
                label = "Queue",
                selected = selectedIndex == 0,
                selectedIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                onClick = { onSelect(0) }
            )
            PostReviewNavItem(
                label = "History",
                selected = selectedIndex == 1,
                selectedIcon = Icons.Rounded.History,
                unselectedIcon = Icons.Outlined.Description,
                onClick = { onSelect(1) }
            )
            PostReviewNavItem(
                label = "Community",
                selected = selectedIndex == 2,
                selectedIcon = Icons.Rounded.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                onClick = { onSelect(2) }
            )
        }
    }
}

@Composable
private fun PostReviewNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) PostReviewPurpleSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) PostReviewPurplePrimary else PostReviewTextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PostReviewPurplePrimary else PostReviewTextSecondary
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 1600)
@Composable
fun PostReviewScreenPreview() {
    MaterialTheme {
        PostReviewScreen()
    }
}
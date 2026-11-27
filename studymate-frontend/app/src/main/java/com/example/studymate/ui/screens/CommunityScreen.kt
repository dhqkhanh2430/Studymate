package com.example.studymate.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CommunityPurplePrimary = Color(0xFF7D00F5)
private val CommunityPurpleSoft = Color(0xFFF3E8FF)
private val CommunityPurplePill = Color(0xFFEDE2FC)
private val CommunityBgTop = Color(0xFFFCF9FF)
private val CommunityBgBottom = Color(0xFFF7F2FF)
private val CommunityTextPrimary = Color(0xFF14121A)
private val CommunityTextSecondary = Color(0xFF6E6A7C)
private val CommunityCardWhite = Color(0xFFFFFFFF)
private val CommunityCardBorder = Color(0xFFEDE7F5)
private val CommunityAmberIcon = Color(0xFFD97706)
private val CommunityGreenIcon = Color(0xFF15803D)
private val CommunityRedIcon = Color(0xFFDC2626)

data class CommunityCommentItem(
    val id: Int,
    val author: String,
    val initials: String,
    val avatarBg: Color,
    val content: String,
    val timeAgo: String
)

@Composable
fun CommunityScreen(
    onNewPostClick: () -> Unit = {},
    onViewAllUpdatesClick: () -> Unit = {},
    onEditResubmitClick: () -> Unit = {},
    onHomeNavClick: () -> Unit = {},
    onCommunityNavClick: () -> Unit = {},
    onProgressNavClick: () -> Unit = {}
) {
    val subjectOptions = remember {
        listOf("All subjects", "Data Structures", "Calculus", "Linear Algebra", "Operating Systems")
    }
    var selectedSubject by remember { mutableStateOf("All subjects") }
    var subjectMenuExpanded by remember { mutableStateOf(false) }

    // 0: Latest, 1: My posts · 3
    var activeFilterTab by remember { mutableIntStateOf(0) }

    var isLiked by remember { mutableStateOf(true) }
    var likeCount by remember { mutableIntStateOf(24) }
    var commentDraft by remember { mutableStateOf("") }

    val comments = remember {
        mutableStateListOf(
            CommunityCommentItem(
                id = 1,
                author = "Linh Trần",
                initials = "LT",
                avatarBg = Color(0xFFE0E7FF),
                content = "I use a queue sketch too — so helpful!",
                timeAgo = "5m ago"
            )
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            CommunityBottomNavBar(
                onHomeClick = onHomeNavClick,
                onCommunityClick = onCommunityNavClick,
                onProgressClick = onProgressNavClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(CommunityBgTop, CommunityBgBottom)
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
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header: STUDYMATE + Community + (+ New post)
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
                                color = CommunityPurplePrimary
                            )
                            Text(
                                text = "Community",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CommunityTextPrimary
                            )
                        }

                        Button(
                            onClick = onNewPostClick,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CommunityPurplePrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New post",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Filter Chips Row: All subjects v | Latest | My posts · 3
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // All subjects dropdown
                        Box(modifier = Modifier.weight(1.25f)) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { subjectMenuExpanded = true },
                                shape = RoundedCornerShape(14.dp),
                                color = CommunityCardWhite,
                                border = BorderStroke(1.dp, CommunityCardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedSubject,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = CommunityTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = CommunityTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = subjectMenuExpanded,
                                onDismissRequest = { subjectMenuExpanded = false },
                                modifier = Modifier.background(CommunityCardWhite)
                            ) {
                                subjectOptions.forEach { subject ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = subject,
                                                fontSize = 13.sp,
                                                color = CommunityTextPrimary
                                            )
                                        },
                                        onClick = {
                                            selectedSubject = subject
                                            subjectMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Latest pill
                        Surface(
                            modifier = Modifier
                                .weight(0.85f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeFilterTab = 0 },
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeFilterTab == 0) CommunityPurplePrimary else CommunityCardWhite,
                            border = if (activeFilterTab == 0) null else BorderStroke(1.dp, CommunityCardBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Latest",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeFilterTab == 0) Color.White else CommunityTextPrimary
                                )
                            }
                        }

                        // My posts · 3 pill
                        Surface(
                            modifier = Modifier
                                .weight(1.05f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeFilterTab = 1 },
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeFilterTab == 1) CommunityPurplePrimary else CommunityPurplePill
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "My posts · 3",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeFilterTab == 1) Color.White else CommunityPurplePrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Your post updates Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Your post updates",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CommunityTextPrimary
                            )
                            Text(
                                text = "View all",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CommunityPurplePrimary,
                                modifier = Modifier.clickable(onClick = onViewAllUpdatesClick)
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = CommunityCardWhite,
                            border = BorderStroke(1.dp, CommunityCardBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                CommunityPostUpdateRow(
                                    icon = Icons.Outlined.AccessTime,
                                    iconTint = CommunityAmberIcon,
                                    title = "Binary trees, finally clicked!",
                                    subtitle = "Pending review · Submitted 8m ago"
                                )

                                HorizontalDivider(
                                    color = CommunityCardBorder.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )

                                CommunityPostUpdateRow(
                                    icon = Icons.Outlined.Check,
                                    iconTint = CommunityGreenIcon,
                                    title = "Your recursion guide is live",
                                    subtitle = "Approved · 12m ago · View in feed"
                                )

                                HorizontalDivider(
                                    color = CommunityCardBorder.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )

                                CommunityPostUpdateRow(
                                    icon = Icons.Outlined.Close,
                                    iconTint = CommunityRedIcon,
                                    title = "Your calculus notes need changes",
                                    subtitle = "Rejected · Image 2 is too blurry to read.",
                                    actionLabel = "Edit & resubmit",
                                    onActionClick = onEditResubmitClick
                                )
                            }
                        }
                    }
                }

                // Community Feed Post Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = CommunityCardWhite,
                        border = BorderStroke(1.dp, CommunityCardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Author Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CommunityAvatarCircle(
                                        initials = "MN",
                                        bgColor = Color(0xFFFFE8D6),
                                        size = 42.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "Mai Nguyễn",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CommunityTextPrimary
                                        )
                                        Text(
                                            text = "20m ago · Published",
                                            fontSize = 12.sp,
                                            color = CommunityTextSecondary
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "More options",
                                        tint = CommunityTextSecondary
                                    )
                                }
                            }

                            // Subject Tag
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CommunityPurpleSoft
                            ) {
                                Text(
                                    text = "Data Structures",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CommunityPurplePrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            // Title & Description
                            Text(
                                text = "BFS without the confusion",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CommunityTextPrimary
                            )

                            Text(
                                text = "Drawing the queue at each step made breadth-first search click for me. How do you remember the order?",
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = Color(0xFF332C3D)
                            )

                            // Notebook Illustration Canvas (AVL Tree Example + 1/1 badge)
                            CommunityNotebookSketchCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                            )

                            // Likes & Comments Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.clickable {
                                        isLiked = !isLiked
                                        likeCount += if (isLiked) 1 else -1
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Like post",
                                        tint = if (isLiked) CommunityPurplePrimary else CommunityTextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "$likeCount likes",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isLiked) CommunityPurplePrimary else CommunityTextSecondary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = "Comments",
                                        tint = CommunityTextSecondary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "${comments.size} ${if (comments.size == 1) "comment" else "comments"}",
                                        fontSize = 13.sp,
                                        color = CommunityTextSecondary
                                    )
                                }
                            }

                            HorizontalDivider(color = CommunityCardBorder.copy(alpha = 0.8f))

                            // Comment List
                            comments.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CommunityAvatarCircle(
                                        initials = item.initials,
                                        bgColor = item.avatarBg,
                                        size = 34.dp
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = item.author,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CommunityTextPrimary
                                        )
                                        Text(
                                            text = item.content,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            color = Color(0xFF332C3D)
                                        )
                                        Text(
                                            text = "Reply · ${item.timeAgo}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CommunityPurplePrimary,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .clickable {
                                                    commentDraft = "@${item.author} "
                                                }
                                        )
                                    }
                                }
                            }

                            // Comment Input Field
                            OutlinedTextField(
                                value = commentDraft,
                                onValueChange = { commentDraft = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                placeholder = {
                                    Text(
                                        text = "Add a thoughtful comment...",
                                        fontSize = 13.sp,
                                        color = CommunityTextSecondary
                                    )
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            val clean = commentDraft.trim()
                                            if (clean.isNotEmpty()) {
                                                comments.add(
                                                    CommunityCommentItem(
                                                        id = comments.size + 1,
                                                        author = "You",
                                                        initials = "YO",
                                                        avatarBg = CommunityPurpleSoft,
                                                        content = clean,
                                                        timeAgo = "Just now"
                                                    )
                                                )
                                                commentDraft = ""
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Send comment",
                                            tint = CommunityPurplePrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CommunityCardWhite,
                                    unfocusedContainerColor = CommunityCardWhite,
                                    focusedBorderColor = CommunityPurplePrimary,
                                    unfocusedBorderColor = CommunityCardBorder,
                                    cursorColor = CommunityPurplePrimary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityPostUpdateRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CommunityTextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = CommunityTextSecondary
            )
            if (actionLabel != null) {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CommunityPurplePrimary,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable(onClick = onActionClick)
                )
            }
        }
    }
}

@Composable
private fun CommunityAvatarCircle(
    initials: String,
    bgColor: Color,
    size: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = CommunityTextPrimary
        )
    }
}

@Composable
private fun CommunityNotebookSketchCard(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFAF7F2))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val grid = 22.dp.toPx()

            var gx = 0f
            while (gx < w) {
                drawLine(Color(0xFFEAE3D5), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += grid
            }
            var gy = 0f
            while (gy < h) {
                drawLine(Color(0xFFEAE3D5), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += grid
            }

            val spiralX = 12.dp.toPx()
            var sy = 14.dp.toPx()
            while (sy < h - 14.dp.toPx()) {
                drawRoundRect(
                    color = Color(0xFF8E8896),
                    topLeft = Offset(spiralX - 7.dp.toPx(), sy),
                    size = Size(14.dp.toPx(), 5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                sy += 15.dp.toPx()
            }

            val edgeColor = Color(0xFF6E6778)
            val stroke = Stroke(width = 1.8.dp.toPx())

            drawLine(edgeColor, Offset(w * 0.34f, h * 0.24f), Offset(w * 0.28f, h * 0.42f), 2f)
            drawLine(edgeColor, Offset(w * 0.34f, h * 0.24f), Offset(w * 0.44f, h * 0.42f), 2f)
            drawLine(edgeColor, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.23f, h * 0.62f), 2f)
            drawLine(edgeColor, Offset(w * 0.28f, h * 0.42f), Offset(w * 0.34f, h * 0.62f), 2f)
            drawLine(edgeColor, Offset(w * 0.44f, h * 0.42f), Offset(w * 0.50f, h * 0.62f), 2f)

            val nodes = listOf(
                Offset(w * 0.34f, h * 0.24f),
                Offset(w * 0.28f, h * 0.42f),
                Offset(w * 0.44f, h * 0.42f),
                Offset(w * 0.23f, h * 0.62f),
                Offset(w * 0.34f, h * 0.62f),
                Offset(w * 0.50f, h * 0.62f)
            )
            nodes.forEach { pt ->
                drawCircle(Color(0xFFFAFAFA), radius = 12.dp.toPx(), center = pt)
                drawCircle(Color(0xFF544E60), radius = 12.dp.toPx(), center = pt, style = stroke)
            }

            // Purple pen on right
            val penLeft = w - 24.dp.toPx()
            drawRoundRect(
                color = Color(0xFF6D28D9),
                topLeft = Offset(penLeft, 18.dp.toPx()),
                size = Size(14.dp.toPx(), h - 36.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 42.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Nodes 20, 40, 60, 80",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF423B4E)
            )
            Text(
                text = "are leaves · Height: 3",
                fontSize = 10.sp,
                color = Color(0xFF6B6476)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "AVL Tree Example",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF423B4E)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 36.dp, bottom = 12.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC1E1630))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "1/1",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun CommunityBottomNavBar(
    onHomeClick: () -> Unit,
    onCommunityClick: () -> Unit,
    onProgressClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CommunityCardWhite,
        border = BorderStroke(1.dp, CommunityCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CommunityNavTab(
                label = "Home",
                selected = false,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                onClick = onHomeClick
            )
            CommunityNavTab(
                label = "Community",
                selected = true,
                selectedIcon = Icons.Rounded.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                onClick = onCommunityClick
            )
            CommunityNavTab(
                label = "Progress",
                selected = false,
                selectedIcon = Icons.Rounded.BarChart,
                unselectedIcon = Icons.Outlined.BarChart,
                onClick = onProgressClick
            )
        }
    }
}

@Composable
private fun CommunityNavTab(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) CommunityPurpleSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) CommunityPurplePrimary else CommunityTextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) CommunityPurplePrimary else CommunityTextSecondary
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 1220)
@Composable
fun CommunityScreenPreview() {
    MaterialTheme {
        CommunityScreen()
    }
}
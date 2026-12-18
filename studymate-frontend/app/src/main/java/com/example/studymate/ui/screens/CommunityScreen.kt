package com.example.studymate.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.studymate.data.PostCommentDto
import com.example.studymate.data.PostNotificationDto
import com.example.studymate.data.PostReportDto
import com.example.studymate.data.StudyPostApiClient
import com.example.studymate.data.StudyPostDto
import com.example.studymate.data.SubjectApiClient
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

private val CommunityPurplePrimary = Color(0xFF7D00F5)
private val CommunityPurpleSoft = Color(0xFFF3E8FF)
private val CommunityPurplePill = Color(0xFFEDE2FC)
private val CommunityBgTop = Color(0xFFFCF9FF)
private val CommunityBgBottom = Color(0xFFF7F2FF)
private val CommunityTextPrimary = Color(0xFF14121A)
private val CommunityTextSecondary = Color(0xFF6E6A7C)
private val CommunityCardWhite = Color(0xFFFFFFFF)
private val CommunityCardBorder = Color(0xFFEDE7F5)

private data class ReplyTargetState(
    val rootCommentId: String,
    val targetCommentId: String,
    val targetAuthorName: String
)

private fun decodeBase64ToImageBitmap(b64: String): ImageBitmap? {
    return try {
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun formatRelativeTime(isoString: String): String {
    if (isoString.isBlank()) return "Just now"
    return try {
        val created = Instant.parse(isoString)
        val diff = Duration.between(created, Instant.now())
        val mins = diff.toMinutes()
        when {
            mins < 1 -> "Just now"
            mins < 60 -> "${mins}m ago"
            diff.toHours() < 24 -> "${diff.toHours()}h ago"
            else -> "${diff.toDays()}d ago"
        }
    } catch (_: Exception) {
        "Recently"
    }
}

@Composable
fun CommunityScreen(
    authToken: String = "",
    onNewPostClick: () -> Unit = {},
    onEditPostClick: (StudyPostDto) -> Unit = {},
    onHomeNavClick: () -> Unit = {},
    onTimelineNavClick: () -> Unit = {},
    onCommunityNavClick: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    BackHandler {
        onHomeNavClick()
    }

    var subjectOptions by remember {
        mutableStateOf(
            listOf("All subjects", "Data Structures", "Calculus", "Linear Algebra", "Operating Systems", "Study tips")
        )
    }
    var selectedSubject by remember { mutableStateOf("All subjects") }
    var subjectMenuExpanded by remember { mutableStateOf(false) }

    // 0: Latest, 1: My groups, 2: My posts
    var activeFilterTab by remember { mutableIntStateOf(0) }
    var myPostsCount by remember { mutableIntStateOf(0) }
    var myGroupPostsCount by remember { mutableIntStateOf(0) }
    var postsList by remember { mutableStateOf<List<StudyPostDto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var joiningPostId by remember { mutableStateOf<String?>(null) }
    var statusToastText by remember { mutableStateOf<String?>(null) }

    // Notifications state
    var notifications by remember { mutableStateOf<List<PostNotificationDto>>(emptyList()) }
    var unreadNotifCount by remember { mutableIntStateOf(0) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var isLoadingNotifications by remember { mutableStateOf(false) }

    // Report & Admin Review state
    var reportingPost by remember { mutableStateOf<StudyPostDto?>(null) }
    var showAdminReportsDialog by remember { mutableStateOf(false) }
    var reportsList by remember { mutableStateOf<List<PostReportDto>>(emptyList()) }
    var pendingReportsCount by remember { mutableIntStateOf(0) }
    var isLoadingReports by remember { mutableStateOf(false) }
    var resolvingReportId by remember { mutableStateOf<String?>(null) }

    var fullScreenImages by remember { mutableStateOf<List<String>?>(null) }
    var fullScreenInitialPage by remember { mutableIntStateOf(0) }

    val commentDrafts = remember { mutableStateMapOf<String, String>() }
    val activeReplyTargets = remember { mutableStateMapOf<String, ReplyTargetState?>() }

    fun loadNotificationsAndReports(silent: Boolean = true) {
        if (authToken.isBlank()) return
        scope.launch {
            if (!silent) isLoadingNotifications = true
            StudyPostApiClient.listNotifications(authToken).onSuccess { res ->
                notifications = res.notifications
                unreadNotifCount = res.unreadCount
            }
            if (!silent) isLoadingNotifications = false
        }
        scope.launch {
            StudyPostApiClient.listPostReports(authToken, "ALL").onSuccess { res ->
                reportsList = res.reports
                pendingReportsCount = res.pendingCount
            }
        }
    }

    fun loadReportsList() {
        if (authToken.isBlank()) return
        scope.launch {
            isLoadingReports = true
            StudyPostApiClient.listPostReports(authToken, "ALL").onSuccess { res ->
                reportsList = res.reports
                pendingReportsCount = res.pendingCount
            }
            isLoadingReports = false
        }
    }

    fun loadFeed() {
        if (authToken.isBlank()) return
        scope.launch {
            isLoading = true
            errorMessage = null
            val tabKey = when (activeFilterTab) {
                1 -> "groups"
                2 -> "mine"
                else -> "latest"
            }
            StudyPostApiClient.listPosts(
                token = authToken,
                tab = tabKey,
                subject = selectedSubject
            ).onSuccess { res ->
                postsList = res.posts
                myPostsCount = res.myPostsCount
                myGroupPostsCount = res.myGroupPostsCount
            }.onFailure { err ->
                errorMessage = err.message ?: "Could not load community posts"
            }
            isLoading = false
        }
    }

    LaunchedEffect(authToken) {
        if (authToken.isBlank()) return@LaunchedEffect
        SubjectApiClient.listSubjects(authToken).onSuccess { subjects ->
            val merged = buildList {
                add("All subjects")
                subjects.forEach { if (!contains(it.name)) add(it.name) }
                listOf("Data Structures", "Calculus", "Linear Algebra", "Operating Systems", "Study tips").forEach {
                    if (!contains(it)) add(it)
                }
            }
            subjectOptions = merged
        }
        while (isActive) {
            loadNotificationsAndReports(silent = true)
            delay(15_000L)
        }
    }

    LaunchedEffect(authToken, activeFilterTab, selectedSubject) {
        loadFeed()
    }

    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = MaterialTheme.colorScheme.background
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val cardWhite = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline
    val purpleSoft = MaterialTheme.colorScheme.surfaceVariant

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            HomeBottomBar(
                selectedTabIndex = 2,
                onHomeClick = onHomeNavClick,
                onTimelineClick = onTimelineNavClick,
                onCommunityClick = onCommunityNavClick
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(bgTop, bgBottom)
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
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onHomeNavClick),
                                shape = CircleShape,
                                color = cardWhite,
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Exit to Home",
                                        tint = textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "STUDYMATE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = CommunityPurplePrimary
                                )
                                Text(
                                    text = "Community",
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Nút Admin Review Reports
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            showAdminReportsDialog = true
                                            loadReportsList()
                                        },
                                    shape = CircleShape,
                                    color = if (pendingReportsCount > 0) Color(0xFFFEF2F2) else cardWhite,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (pendingReportsCount > 0) Color(0xFFFECACA) else cardBorder
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (pendingReportsCount > 0) {
                                                Icons.Rounded.AdminPanelSettings
                                            } else {
                                                Icons.Outlined.AdminPanelSettings
                                            },
                                            contentDescription = "Admin Reports",
                                            tint = if (pendingReportsCount > 0) Color(0xFFDC2626) else textPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                if (pendingReportsCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-2).dp)
                                            .size(17.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFDC2626)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (pendingReportsCount > 9) "9+" else "$pendingReportsCount",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            // Nút Chuông thông báo
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            showNotificationsDialog = true
                                            loadNotificationsAndReports(silent = false)
                                        },
                                    shape = CircleShape,
                                    color = if (unreadNotifCount > 0) purpleSoft else cardWhite,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (unreadNotifCount > 0) Color(0xFFD8B4FE) else cardBorder
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (unreadNotifCount > 0) {
                                                Icons.Rounded.NotificationsActive
                                            } else {
                                                Icons.Outlined.Notifications
                                            },
                                            contentDescription = "Notifications",
                                            tint = if (unreadNotifCount > 0) CommunityPurplePrimary else textPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }

                                if (unreadNotifCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-2).dp)
                                            .size(17.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE11D48)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unreadNotifCount > 9) "9+" else "$unreadNotifCount",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = onNewPostClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CommunityPurplePrimary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Post",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Banner thông báo trạng thái report / xóa bài
                if (statusToastText != null) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF0FDF4),
                            border = BorderStroke(1.dp, Color(0xFFBBF7D0))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = statusToastText.orEmpty(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF166534)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = Color(0xFF166534),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { statusToastText = null }
                                )
                            }
                        }
                    }
                }

                // Filter Chips Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { subjectMenuExpanded = true },
                                shape = RoundedCornerShape(14.dp),
                                color = cardWhite,
                                border = BorderStroke(1.dp, cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = selectedSubject,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textPrimary,
                                        maxLines = 1
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = subjectMenuExpanded,
                                onDismissRequest = { subjectMenuExpanded = false },
                                modifier = Modifier.background(cardWhite)
                            ) {
                                subjectOptions.forEach { subject ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = subject,
                                                fontSize = 13.sp,
                                                fontWeight = if (subject == selectedSubject) FontWeight.Bold else FontWeight.Normal,
                                                color = if (subject == selectedSubject) CommunityPurplePrimary else textPrimary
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

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeFilterTab = 0 },
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeFilterTab == 0) CommunityPurplePrimary else cardWhite,
                            border = if (activeFilterTab == 0) null else BorderStroke(1.dp, cardBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Latest",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeFilterTab == 0) Color.White else textPrimary
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeFilterTab = 1 },
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeFilterTab == 1) CommunityPurplePrimary else cardWhite,
                            border = if (activeFilterTab == 1) null else BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = if (activeFilterTab == 1) Color.White else Color(0xFFD53F8C),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "My groups · $myGroupPostsCount",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeFilterTab == 1) Color.White else textPrimary,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { activeFilterTab = 2 },
                            shape = RoundedCornerShape(14.dp),
                            color = if (activeFilterTab == 2) CommunityPurplePrimary else CommunityPurplePill
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "My posts · $myPostsCount",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeFilterTab == 2) Color.White else CommunityPurplePrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = CommunityPurplePrimary)
                        }
                    }
                } else if (errorMessage != null) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFECACA))
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                fontSize = 13.sp,
                                color = Color(0xFFDC2626),
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else if (postsList.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = CommunityCardWhite,
                            border = BorderStroke(1.dp, CommunityCardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when (activeFilterTab) {
                                        1 -> "No posts in your groups yet"
                                        2 -> "You haven't posted yet"
                                        else -> "No study posts yet"
                                    },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CommunityTextPrimary
                                )
                                Text(
                                    text = if (activeFilterTab == 1) {
                                        "Share notes directly with your study group by choosing \"Group only\" when creating a post."
                                    } else {
                                        "Tap + Post to share your study notes with the community."
                                    },
                                    fontSize = 13.sp,
                                    color = CommunityTextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(postsList, key = { it.postId }) { post ->
                        CommunityFeedPostCard(
                            post = post,
                            isJoiningGroup = joiningPostId == post.postId,
                            commentDraft = commentDrafts[post.postId].orEmpty(),
                            replyTarget = activeReplyTargets[post.postId],
                            onCommentDraftChange = { commentDrafts[post.postId] = it },
                            onSelectReplyTarget = { target ->
                                activeReplyTargets[post.postId] = target
                            },
                            onImageClick = { pageIndex ->
                                fullScreenImages = post.imagesBase64
                                fullScreenInitialPage = pageIndex
                            },
                            onJoinGroupClick = {
                                if (authToken.isBlank() || joiningPostId != null) return@CommunityFeedPostCard
                                scope.launch {
                                    joiningPostId = post.postId
                                    StudyPostApiClient.joinGroupFromPost(authToken, post.postId)
                                        .onSuccess { updated ->
                                            postsList = postsList.map {
                                                if (it.postId == updated.postId) updated else it
                                            }
                                            myGroupPostsCount += 1
                                        }
                                    joiningPostId = null
                                }
                            },
                            onToggleLike = {
                                if (authToken.isBlank()) return@CommunityFeedPostCard
                                scope.launch {
                                    StudyPostApiClient.toggleLike(authToken, post.postId)
                                        .onSuccess { updated ->
                                            postsList = postsList.map {
                                                if (it.postId == updated.postId) updated else it
                                            }
                                        }
                                }
                            },
                            onSendComment = {
                                val clean = commentDrafts[post.postId].orEmpty().trim()
                                if (clean.isEmpty() || authToken.isBlank()) return@CommunityFeedPostCard
                                val replyTarget = activeReplyTargets[post.postId]
                                scope.launch {
                                    StudyPostApiClient.addComment(
                                        token = authToken,
                                        postId = post.postId,
                                        content = clean,
                                        parentCommentId = replyTarget?.rootCommentId,
                                        targetCommentId = replyTarget?.targetCommentId,
                                        replyToAuthorName = replyTarget?.targetAuthorName
                                    ).onSuccess { updated ->
                                        commentDrafts[post.postId] = ""
                                        activeReplyTargets[post.postId] = null
                                        postsList = postsList.map {
                                            if (it.postId == updated.postId) updated else it
                                        }
                                    }
                                }
                            },
                            onEditClick = { onEditPostClick(post) },
                            onDeleteClick = {
                                if (authToken.isBlank()) return@CommunityFeedPostCard
                                scope.launch {
                                    StudyPostApiClient.deletePost(authToken, post.postId)
                                        .onSuccess {
                                            postsList = postsList.filterNot { it.postId == post.postId }
                                            myPostsCount = (myPostsCount - 1).coerceAtLeast(0)
                                        }
                                }
                            },
                            onReportClick = {
                                reportingPost = post
                            }
                        )
                    }
                }
            }
        }
    }

    // Hộp thoại Report bài viết vi phạm (User A báo cáo bài User B)
    reportingPost?.let { targetPost ->
        ReportPostDialog(
            post = targetPost,
            onDismiss = { reportingPost = null },
            onSubmit = { reason, details ->
                scope.launch {
                    StudyPostApiClient.reportPost(
                        token = authToken,
                        postId = targetPost.postId,
                        reason = reason,
                        details = details
                    ).onSuccess { msg ->
                        reportingPost = null
                        statusToastText = msg
                        loadNotificationsAndReports(silent = true)
                    }.onFailure { err ->
                        reportingPost = null
                        statusToastText = err.message ?: "Could not submit report"
                    }
                }
            }
        )
    }

    // Hộp thoại Admin xét duyệt danh sách báo cáo vi phạm
    if (showAdminReportsDialog) {
        AdminReportsDialog(
            reports = reportsList,
            isLoading = isLoadingReports,
            resolvingReportId = resolvingReportId,
            onDismiss = { showAdminReportsDialog = false },
            onResolve = { report, action, note ->
                scope.launch {
                    resolvingReportId = report.reportId
                    StudyPostApiClient.resolvePostReport(
                        token = authToken,
                        reportId = report.reportId,
                        action = action,
                        adminNote = note
                    ).onSuccess { msg ->
                        statusToastText = msg
                        loadReportsList()
                        if (action == "REMOVE_POST") {
                            loadFeed()
                        }
                    }
                    resolvingReportId = null
                }
            }
        )
    }

    // Hộp thoại xem thông báo
    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = CommunityCardWhite,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notifications",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = CommunityTextPrimary
                    )
                    if (unreadNotifCount > 0) {
                        Text(
                            text = "Mark all read",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CommunityPurplePrimary,
                            modifier = Modifier.clickable {
                                scope.launch {
                                    StudyPostApiClient.markNotificationsRead(authToken).onSuccess {
                                        unreadNotifCount = 0
                                        notifications = notifications.map { it.copy(isRead = true) }
                                    }
                                }
                            }
                        )
                    }
                }
            },
            text = {
                if (isLoadingNotifications) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CommunityPurplePrimary, modifier = Modifier.size(24.dp))
                    }
                } else if (notifications.isEmpty()) {
                    Text(
                        text = "No notifications yet. Interactions on your posts and comments will appear here.",
                        fontSize = 13.sp,
                        color = CommunityTextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.notificationId }) { notif ->
                            val isRemoval = notif.type == "POST_REMOVED"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    isRemoval -> Color(0xFFFEF2F2)
                                    !notif.isRead -> CommunityPurpleSoft.copy(alpha = 0.65f)
                                    else -> Color(0xFFFAF8FC)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = when {
                                        isRemoval -> Color(0xFFFECACA)
                                        !notif.isRead -> Color(0xFFD8B4FE)
                                        else -> CommunityCardBorder
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notif.isRead) {
                                            scope.launch {
                                                StudyPostApiClient.markNotificationsRead(authToken, notif.notificationId)
                                                    .onSuccess {
                                                        unreadNotifCount = (unreadNotifCount - 1).coerceAtLeast(0)
                                                        notifications = notifications.map {
                                                            if (it.notificationId == notif.notificationId) {
                                                                it.copy(isRead = true)
                                                            } else {
                                                                it
                                                            }
                                                        }
                                                    }
                                            }
                                        }
                                        showNotificationsDialog = false
                                        loadFeed()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    CommunityAvatarCircle(
                                        initials = notif.actorInitials,
                                        bgColor = when {
                                            isRemoval -> Color(0xFFFEE2E2)
                                            notif.type == "POST_LIKE" -> Color(0xFFFFE4E6)
                                            else -> Color(0xFFE0E7FF)
                                        },
                                        size = 34.dp
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = notif.message,
                                            fontSize = 13.sp,
                                            fontWeight = if (!notif.isRead) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isRemoval) Color(0xFF991B1B) else CommunityTextPrimary
                                        )
                                        if (notif.previewText.isNotBlank()) {
                                            Text(
                                                text = "\"${notif.previewText}\"",
                                                fontSize = 12.sp,
                                                color = CommunityTextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = formatRelativeTime(notif.createdAt),
                                            fontSize = 11.sp,
                                            color = if (isRemoval) Color(0xFFDC2626) else CommunityPurplePrimary
                                        )
                                    }

                                    if (!notif.isRead) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (isRemoval) Color(0xFFDC2626) else CommunityPurplePrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Close", color = CommunityPurplePrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    fullScreenImages?.let { images ->
        FullScreenPostImageViewer(
            imagesBase64 = images,
            initialPage = fullScreenInitialPage,
            onDismiss = { fullScreenImages = null }
        )
    }
}

@Composable
private fun ReportPostDialog(
    post: StudyPostDto,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = remember {
        listOf(
            "Spam or irrelevant advertising",
            "Harassment, hate speech, or offensive content",
            "Inappropriate / NSFW content",
            "Plagiarism or misleading academic info",
            "Off-topic / not study-related"
        )
    }
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var detailsText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CommunityCardWhite,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEF2F2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = "Report Post",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = CommunityTextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Why are you reporting \"${post.title}\" by ${post.authorName}?",
                    fontSize = 13.sp,
                    color = CommunityTextSecondary
                )

                reasons.forEach { reason ->
                    val isSelected = selectedReason == reason
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedReason = reason },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) Color(0xFFFEF2F2) else Color(0xFFFAF8FC),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) Color(0xFFDC2626) else CommunityCardBorder
                        )
                    ) {
                        Text(
                            text = reason,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color(0xFF991B1B) else CommunityTextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = detailsText,
                    onValueChange = { if (it.length <= 300) detailsText = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    placeholder = {
                        Text(
                            text = "Additional details for admin (optional)...",
                            fontSize = 12.sp,
                            color = CommunityTextSecondary
                        )
                    },
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, detailsText) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White
                )
            ) {
                Text("Submit Report", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = CommunityTextSecondary)
            }
        }
    )
}

@Composable
private fun AdminReportsDialog(
    reports: List<PostReportDto>,
    isLoading: Boolean,
    resolvingReportId: String?,
    onDismiss: () -> Unit,
    onResolve: (report: PostReportDto, action: String, note: String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CommunityCardWhite,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Admin Report Review",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = CommunityTextPrimary
                )
            }
        },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CommunityPurplePrimary, modifier = Modifier.size(24.dp))
                }
            } else if (reports.isEmpty()) {
                Text(
                    text = "No reported posts yet. Community looks clean!",
                    fontSize = 13.sp,
                    color = CommunityTextSecondary
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(reports, key = { it.reportId }) { report ->
                        val isPending = report.status == "PENDING"
                        val isBusy = resolvingReportId == report.reportId

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isPending) Color(0xFFFFFBFB) else Color(0xFFFAF8FC),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isPending) Color(0xFFFECACA) else CommunityCardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when (report.status) {
                                            "PENDING" -> Color(0xFFFEF3C7)
                                            "REMOVED" -> Color(0xFFFEE2E2)
                                            else -> Color(0xFFDCFCE7)
                                        }
                                    ) {
                                        Text(
                                            text = report.status,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when (report.status) {
                                                "PENDING" -> Color(0xFFD97706)
                                                "REMOVED" -> Color(0xFFDC2626)
                                                else -> Color(0xFF15803D)
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }

                                    Text(
                                        text = formatRelativeTime(report.createdAt),
                                        fontSize = 11.sp,
                                        color = CommunityTextSecondary
                                    )
                                }

                                Text(
                                    text = "Reason: ${report.reason}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626)
                                )

                                if (report.details.isNotBlank()) {
                                    Text(
                                        text = "Note from ${report.reporterName}: \"${report.details}\"",
                                        fontSize = 12.sp,
                                        color = CommunityTextSecondary
                                    )
                                } else {
                                    Text(
                                        text = "Reported by ${report.reporterName}",
                                        fontSize = 11.sp,
                                        color = CommunityTextSecondary
                                    )
                                }

                                // Khung trích nội dung bài viết bị báo cáo
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, CommunityCardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${report.postAuthorName} · ${report.postSubjectName}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CommunityPurplePrimary
                                        )
                                        Text(
                                            text = report.postTitle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CommunityTextPrimary
                                        )
                                        Text(
                                            text = report.postContent,
                                            fontSize = 12.sp,
                                            color = CommunityTextSecondary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (isPending) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onResolve(report, "DISMISS", "") },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text("Dismiss", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = { onResolve(report, "REMOVE_POST", "") },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFDC2626),
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(vertical = 6.dp)
                                        ) {
                                            Text("Remove post", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = CommunityPurplePrimary, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun CommunityFeedPostCard(
    post: StudyPostDto,
    isJoiningGroup: Boolean,
    commentDraft: String,
    replyTarget: ReplyTargetState?,
    cardWhite: Color = MaterialTheme.colorScheme.surface,
    cardBorder: Color = MaterialTheme.colorScheme.outline,
    textPrimary: Color = MaterialTheme.colorScheme.onBackground,
    textSecondary: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    purpleSoft: Color = MaterialTheme.colorScheme.primaryContainer,
    onCommentDraftChange: (String) -> Unit,
    onSelectReplyTarget: (ReplyTargetState?) -> Unit,
    onImageClick: (Int) -> Unit,
    onJoinGroupClick: () -> Unit,
    onToggleLike: () -> Unit,
    onSendComment: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onReportClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val rootComments = remember(post.comments) {
        val allIds = post.comments.map { it.commentId }.toSet()
        post.comments.filter { it.parentCommentId.isNullOrBlank() || it.parentCommentId !in allIds }
    }
    val repliesByRootId = remember(post.comments) {
        post.comments
            .filter { !it.parentCommentId.isNullOrBlank() }
            .groupBy { it.parentCommentId!! }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = cardWhite,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        initials = post.authorInitials,
                        bgColor = if (post.isOwner) CommunityPurpleSoft else Color(0xFFFFE8D6),
                        size = 42.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = post.authorName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        val statusSuffix = when {
                            post.status == "DRAFT" -> "Draft"
                            post.visibility == "GROUP" -> "Group only"
                            else -> "Published"
                        }
                        Text(
                            text = "${formatRelativeTime(post.createdAt)} · $statusSuffix",
                            fontSize = 12.sp,
                            color = when {
                                post.status == "DRAFT" -> Color(0xFFD97706)
                                post.visibility == "GROUP" -> Color(0xFFD53F8C)
                                else -> textSecondary
                            }
                        )
                    }
                }

                // Menu •••: Chủ bài có Edit/Delete, người khác có Report post
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Post options",
                            tint = textSecondary
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(cardWhite)
                    ) {
                        if (post.isOwner) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (post.status == "DRAFT") "Edit & publish" else "Edit post",
                                        fontSize = 13.sp,
                                        color = textPrimary
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onEditClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Delete post",
                                        fontSize = 13.sp,
                                        color = Color(0xFFDC2626)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteClick()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Flag,
                                            contentDescription = null,
                                            tint = Color(0xFFDC2626),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Report post",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFDC2626)
                                        )
                                    }
                                },
                                onClick = {
                                    menuExpanded = false
                                    onReportClick()
                                }
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = purpleSoft
                ) {
                    Text(
                        text = post.subjectName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CommunityPurplePrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                if (post.visibility == "GROUP" && !post.groupName.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF5F7),
                        border = BorderStroke(1.dp, Color(0xFFFED7E2))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = Color(0xFFD53F8C),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = post.groupName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD53F8C)
                            )
                        }
                    }
                }

                if (post.status == "DRAFT") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFEF3C7)
                    ) {
                        Text(
                            text = "Draft",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD97706),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Text(
                text = post.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textPrimary
            )

            Text(
                text = post.content,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = textPrimary
            )

            if (post.imagesBase64.isNotEmpty()) {
                PostImagesCarousel(
                    imagesBase64 = post.imagesBase64,
                    onImageClick = onImageClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!post.groupId.isNullOrBlank() && !post.groupName.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFFAF6FF),
                    border = BorderStroke(1.dp, Color(0xFFE5D4FF))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFF5F7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = Color(0xFFD53F8C),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = post.groupName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CommunityTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Study Group · ${post.groupMemberCount} members",
                                    fontSize = 11.sp,
                                    color = CommunityTextSecondary
                                )
                            }
                        }

                        if (post.isGroupMember) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFDCFCE7)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF15803D),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Joined",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF15803D)
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onJoinGroupClick,
                                enabled = !isJoiningGroup,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CommunityPurplePrimary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                if (isJoiningGroup) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Join group",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (post.status == "PUBLISHED") {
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
                        modifier = Modifier.clickable(onClick = onToggleLike)
                    ) {
                        Icon(
                            imageVector = if (post.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Like post",
                            tint = if (post.isLiked) CommunityPurplePrimary else CommunityTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${post.likeCount} ${if (post.likeCount == 1) "like" else "likes"}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (post.isLiked) CommunityPurplePrimary else CommunityTextSecondary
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
                            text = "${post.comments.size} ${if (post.comments.size == 1) "comment" else "comments"}",
                            fontSize = 13.sp,
                            color = CommunityTextSecondary
                        )
                    }
                }

                HorizontalDivider(color = CommunityCardBorder.copy(alpha = 0.8f))

                rootComments.forEach { rootItem ->
                    val threadReplies = repliesByRootId[rootItem.commentId].orEmpty()
                    CommentThreadBlock(
                        rootComment = rootItem,
                        replies = threadReplies,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        cardWhite = cardWhite,
                        cardBorder = cardBorder,
                        onReplyToRoot = {
                            onSelectReplyTarget(
                                ReplyTargetState(
                                    rootCommentId = rootItem.commentId,
                                    targetCommentId = rootItem.commentId,
                                    targetAuthorName = rootItem.authorName
                                )
                            )
                        },
                        onReplyToChild = { child ->
                            onSelectReplyTarget(
                                ReplyTargetState(
                                    rootCommentId = rootItem.commentId,
                                    targetCommentId = child.commentId,
                                    targetAuthorName = child.authorName
                                )
                            )
                        }
                    )
                }

                if (replyTarget != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = CommunityPurpleSoft.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, Color(0xFFE5D4FF))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                                    contentDescription = null,
                                    tint = CommunityPurplePrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Replying to ${replyTarget.targetAuthorName}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CommunityPurplePrimary
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel reply",
                                tint = CommunityTextSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onSelectReplyTarget(null) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = onCommentDraftChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            text = if (replyTarget != null) {
                                "Reply to ${replyTarget.targetAuthorName}..."
                            } else {
                                "Add a thoughtful comment..."
                            },
                            fontSize = 13.sp,
                            color = CommunityTextSecondary
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = onSendComment) {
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

@Composable
private fun CommentThreadBlock(
    rootComment: PostCommentDto,
    replies: List<PostCommentDto>,
    textPrimary: Color = MaterialTheme.colorScheme.onBackground,
    textSecondary: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    cardWhite: Color = MaterialTheme.colorScheme.surface,
    cardBorder: Color = MaterialTheme.colorScheme.outline,
    onReplyToRoot: () -> Unit,
    onReplyToChild: (PostCommentDto) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CommunityAvatarCircle(
                initials = rootComment.authorInitials,
                bgColor = Color(0xFFE0E7FF),
                size = 34.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = rootComment.authorName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = "· ${formatRelativeTime(rootComment.createdAt)}",
                        fontSize = 11.sp,
                        color = textSecondary
                    )
                }
                Text(
                    text = rootComment.content,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = textPrimary
                )
                Text(
                    text = "Reply",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CommunityPurplePrimary,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clickable(onClick = onReplyToRoot)
                )
            }
        }

        if (replies.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color(0xFFD8C2FA))
                )

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = cardWhite,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        replies.forEach { reply ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CommunityAvatarCircle(
                                    initials = reply.authorInitials,
                                    bgColor = CommunityPurpleSoft,
                                    size = 28.dp
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = reply.authorName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                        Text(
                                            text = "· ${formatRelativeTime(reply.createdAt)}",
                                            fontSize = 11.sp,
                                            color = textSecondary
                                        )
                                    }

                                    val formattedReplyText = buildAnnotatedString {
                                        val mention = reply.replyToAuthorName?.trim().orEmpty()
                                        if (mention.isNotEmpty() && !reply.content.startsWith("@$mention")) {
                                            withStyle(
                                                SpanStyle(
                                                    color = CommunityPurplePrimary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            ) {
                                                append(mention)
                                                append(" ")
                                            }
                                        }
                                        append(reply.content)
                                    }

                                    Text(
                                        text = formattedReplyText,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        color = textPrimary
                                    )

                                    Text(
                                        text = "Reply",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CommunityPurplePrimary,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .clickable { onReplyToChild(reply) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PostImagesCarousel(
    imagesBase64: List<String>,
    onImageClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val decodedBitmaps = remember(imagesBase64) {
        imagesBase64.map { decodeBase64ToImageBitmap(it) }
    }

    if (imagesBase64.size == 1) {
        val bitmap = decodedBitmaps.firstOrNull()
        if (bitmap != null) {
            val ratio = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat())
                .coerceIn(0.62f, 2.2f)

            Box(
                modifier = modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF3F0F7))
                    .clickable { onImageClick(0) }
            ) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Study note 1",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .heightIn(max = 460.dp)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC1E1630))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tap to view full",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { imagesBase64.size })
    val tallestRatio = remember(decodedBitmaps) {
        decodedBitmaps.filterNotNull()
            .minOfOrNull { it.width.toFloat() / it.height.coerceAtLeast(1).toFloat() }
            ?.coerceIn(0.68f, 1.8f) ?: 1.1f
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF3F0F7))
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(tallestRatio)
                .heightIn(max = 440.dp)
        ) { page ->
            val bitmap = decodedBitmaps.getOrNull(page)
            if (bitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onImageClick(page) },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Study note ${page + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCC1E1630))
                .clickable { onImageClick(pagerState.currentPage) }
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ZoomIn,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${pagerState.currentPage + 1}/${imagesBase64.size}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
fun FullScreenPostImageViewer(
    imagesBase64: List<String>,
    initialPage: Int = 0,
    onDismiss: () -> Unit
) {
    if (imagesBase64.isEmpty()) return

    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, imagesBase64.lastIndex),
        pageCount = { imagesBase64.size }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF20D0A14))
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                var scale by remember(page) { mutableFloatStateOf(1f) }
                var offset by remember(page) { mutableStateOf(Offset.Zero) }

                val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                    val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                    scale = nextScale
                    offset = if (nextScale > 1f) {
                        offset + panChange
                    } else {
                        Offset.Zero
                    }
                }

                val bitmap = remember(imagesBase64[page]) {
                    decodeBase64ToImageBitmap(imagesBase64[page])
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.4f
                                    }
                                }
                            )
                        }
                        .transformable(state = transformState, enabled = scale > 1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Full screen study note ${page + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x66FFFFFF)
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${imagesBase64.size} · Double-tap to zoom",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x66FFFFFF))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close full screen",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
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
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = CommunityTextPrimary
        )
    }
}

@Composable
private fun CommunityBottomNavBar(
    onHomeClick: () -> Unit,
    onTimelineClick: () -> Unit,
    onCommunityClick: () -> Unit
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
                label = "Timeline",
                selected = false,
                selectedIcon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                onClick = onTimelineClick
            )
            CommunityNavTab(
                label = "Community",
                selected = true,
                selectedIcon = Icons.Rounded.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                onClick = onCommunityClick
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

@Preview(showBackground = true, widthDp = 412, heightDp = 900)
@Composable
fun CommunityScreenPreview() {
    MaterialTheme {
        CommunityScreen()
    }
}
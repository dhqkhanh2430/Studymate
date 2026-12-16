package com.example.studymate.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.R
import com.example.studymate.data.PersistedSession
import com.example.studymate.data.PostGroupOptionDto
import com.example.studymate.data.StudyPostApiClient
import com.example.studymate.data.StudyPostDto
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
import com.example.studymate.ui.theme.StudyMateTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private fun encodeImageUriToBase64(context: Context, uri: Uri): String? {
    return try {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val original = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        val maxSide = 1280
        val scale = minOf(
            1f,
            maxSide.toFloat() / original.width.coerceAtLeast(1),
            maxSide.toFloat() / original.height.coerceAtLeast(1)
        )
        val targetW = (original.width * scale).toInt().coerceAtLeast(1)
        val targetH = (original.height * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 78, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun NewStudyPostScreen(
    modifier: Modifier = Modifier,
    session: PersistedSession? = null,
    editingPost: StudyPostDto? = null,
    onCancelClick: () -> Unit = {},
    onPostSaved: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authToken = session?.token.orEmpty()

    val displayName = session?.user?.fullName?.ifBlank { session.user.username }
        ?.takeIf { it.isNotBlank() } ?: "Student"
    val userInitials = remember(displayName) {
        displayName.split(" ")
            .mapNotNull { it.firstOrNull()?.toString() }
            .take(2)
            .joinToString("")
            .uppercase()
            .ifBlank { "ST" }
    }

    val defaultSubjectNames = remember {
        listOf("Data Structures", "Calculus", "Linear Algebra", "Operating Systems", "Study tips")
    }
    var userSubjects by remember { mutableStateOf<List<SubjectDto>>(emptyList()) }
    var selectedSubjectName by remember(editingPost) {
        mutableStateOf(editingPost?.subjectName ?: "Data Structures")
    }
    var selectedSubjectId by remember(editingPost) {
        mutableStateOf(editingPost?.subjectId)
    }
    var subjectMenuExpanded by remember { mutableStateOf(false) }

    // Liên kết Group (Tính năng 1 & 2)
    var userGroups by remember { mutableStateOf<List<PostGroupOptionDto>>(emptyList()) }
    var visibilityMode by remember(editingPost) {
        mutableStateOf(editingPost?.visibility ?: "PUBLIC")
    }
    var selectedGroup by remember(editingPost) {
        mutableStateOf(
            if (editingPost?.groupId != null) {
                PostGroupOptionDto(
                    groupId = editingPost.groupId,
                    name = editingPost.groupName ?: "Study Group",
                    description = "",
                    memberCount = editingPost.groupMemberCount
                )
            } else {
                null
            }
        )
    }
    var groupMenuExpanded by remember { mutableStateOf(false) }

    var titleText by remember(editingPost) {
        mutableStateOf(editingPost?.title.orEmpty())
    }
    var contentText by remember(editingPost) {
        mutableStateOf(editingPost?.content.orEmpty())
    }
    val attachedImagesBase64 = remember(editingPost) {
        mutableStateListOf<String>().apply {
            addAll(editingPost?.imagesBase64.orEmpty().take(3))
        }
    }

    var previewFullScreenIndex by remember { mutableStateOf<Int?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(authToken) {
        if (authToken.isBlank()) return@LaunchedEffect
        SubjectApiClient.listSubjects(authToken).onSuccess { list ->
            userSubjects = list
            if (editingPost == null && list.isNotEmpty()) {
                selectedSubjectName = list.first().name
                selectedSubjectId = list.first().subjectId
            }
        }
        StudyPostApiClient.listMyGroups(authToken).onSuccess { groups ->
            userGroups = groups
            if (selectedGroup != null) {
                selectedGroup = groups.find { it.groupId == selectedGroup?.groupId } ?: selectedGroup
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val remainingSlots = (3 - attachedImagesBase64.size).coerceAtLeast(0)
        if (remainingSlots == 0) return@rememberLauncherForActivityResult

        scope.launch {
            val encodedList = withContext(Dispatchers.IO) {
                uris.take(remainingSlots).mapNotNull { uri ->
                    encodeImageUriToBase64(context, uri)
                }
            }
            attachedImagesBase64.addAll(encodedList)
        }
    }

    fun submitPost(targetStatus: String) {
        val cleanTitle = titleText.trim()
        val cleanContent = contentText.trim()
        if (cleanTitle.isEmpty()) {
            errorText = "Please enter a post title."
            return
        }
        if (cleanContent.isEmpty()) {
            errorText = "Please enter your post content."
            return
        }
        if (visibilityMode == "GROUP" && selectedGroup == null) {
            errorText = "Please choose a study group for a Group-only post."
            return
        }
        if (authToken.isBlank()) {
            errorText = "Session expired. Please sign in again."
            return
        }

        scope.launch {
            isSubmitting = true
            errorText = null
            val result = if (editingPost != null) {
                StudyPostApiClient.updatePost(
                    token = authToken,
                    postId = editingPost.postId,
                    subjectId = selectedSubjectId,
                    subjectName = selectedSubjectName,
                    title = cleanTitle,
                    content = cleanContent,
                    imagesBase64 = attachedImagesBase64.toList(),
                    status = targetStatus,
                    visibility = visibilityMode,
                    groupId = selectedGroup?.groupId
                )
            } else {
                StudyPostApiClient.createPost(
                    token = authToken,
                    subjectId = selectedSubjectId,
                    subjectName = selectedSubjectName,
                    title = cleanTitle,
                    content = cleanContent,
                    imagesBase64 = attachedImagesBase64.toList(),
                    status = targetStatus,
                    visibility = visibilityMode,
                    groupId = selectedGroup?.groupId
                )
            }

            result.onSuccess {
                isSubmitting = false
                onPostSaved()
            }.onFailure { err ->
                isSubmitting = false
                errorText = err.message ?: "Failed to save post"
            }
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            NewStudyPostHeader(
                isEditing = editingPost != null,
                onCancelClick = onCancelClick
            )

            UserPostProfileRow(
                displayName = displayName,
                initials = userInitials,
                subtitle = if (visibilityMode == "GROUP" && selectedGroup != null) {
                    "Posting to ${selectedGroup?.name}"
                } else {
                    "Posting to Public Community"
                }
            )

            // Subject Selector Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Subject",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B1326)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .background(Color(0xFFFAFAFC), shape = RoundedCornerShape(14.dp))
                                .border(1.dp, Color(0xFFEFECEF), shape = RoundedCornerShape(14.dp))
                                .clickable { subjectMenuExpanded = true }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_notebook),
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = selectedSubjectName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1B1326),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_down),
                                contentDescription = null,
                                tint = Color(0xFF6B7280),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = subjectMenuExpanded,
                            onDismissRequest = { subjectMenuExpanded = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            val combinedOptions = buildList<Pair<String, String?>> {
                                userSubjects.forEach { add(it.name to it.subjectId) }
                                defaultSubjectNames.forEach { defName ->
                                    if (none { it.first.equals(defName, ignoreCase = true) }) {
                                        add(defName to null)
                                    }
                                }
                            }
                            combinedOptions.forEach { (name, id) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = name,
                                            fontWeight = if (name == selectedSubjectName) FontWeight.Bold else FontWeight.Normal,
                                            color = if (name == selectedSubjectName) Color(0xFF8B1DF6) else Color(0xFF1B1326)
                                        )
                                    },
                                    onClick = {
                                        selectedSubjectName = name
                                        selectedSubjectId = id
                                        subjectMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Audience & Study Group Link Card (Tính năng 1 & 2)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Audience & Study Group",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B1326)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isPublic = visibilityMode == "PUBLIC"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { visibilityMode = "PUBLIC" },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isPublic) Color(0xFFF3E8FF) else Color(0xFFFAFAFC),
                            border = BorderStroke(
                                width = if (isPublic) 1.5.dp else 1.dp,
                                color = if (isPublic) Color(0xFF8B1DF6) else Color(0xFFEFECEF)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = if (isPublic) Color(0xFF8B1DF6) else Color(0xFF6B7280),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Public",
                                    fontSize = 13.sp,
                                    fontWeight = if (isPublic) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isPublic) Color(0xFF8B1DF6) else Color(0xFF1B1326)
                                )
                            }
                        }

                        val isGroupOnly = visibilityMode == "GROUP"
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    visibilityMode = "GROUP"
                                    if (selectedGroup == null && userGroups.isNotEmpty()) {
                                        selectedGroup = userGroups.first()
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isGroupOnly) Color(0xFFF3E8FF) else Color(0xFFFAFAFC),
                            border = BorderStroke(
                                width = if (isGroupOnly) 1.5.dp else 1.dp,
                                color = if (isGroupOnly) Color(0xFF8B1DF6) else Color(0xFFEFECEF)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Groups,
                                    contentDescription = null,
                                    tint = if (isGroupOnly) Color(0xFF8B1DF6) else Color(0xFF6B7280),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Group only",
                                    fontSize = 13.sp,
                                    fontWeight = if (isGroupOnly) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isGroupOnly) Color(0xFF8B1DF6) else Color(0xFF1B1326)
                                )
                            }
                        }
                    }

                    // Chọn nhóm để gắn vào bài (Public = thẻ mời Join group; Group only = đăng nội bộ nhóm)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .background(Color(0xFFFAFAFC), shape = RoundedCornerShape(14.dp))
                                .border(1.dp, Color(0xFFEFECEF), shape = RoundedCornerShape(14.dp))
                                .clickable { groupMenuExpanded = true }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = Color(0xFFD53F8C),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = selectedGroup?.let { "${it.name} (${it.memberCount} members)" }
                                    ?: if (visibilityMode == "GROUP") "Select a study group..." else "No study group attached (optional)",
                                fontSize = 13.sp,
                                fontWeight = if (selectedGroup != null) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selectedGroup != null) Color(0xFF1B1326) else Color(0xFF6B7280),
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF6B7280),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = groupMenuExpanded,
                            onDismissRequest = { groupMenuExpanded = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            if (visibilityMode == "PUBLIC") {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "None (no group invite card)",
                                            fontSize = 13.sp,
                                            color = Color(0xFF6B7280)
                                        )
                                    },
                                    onClick = {
                                        selectedGroup = null
                                        groupMenuExpanded = false
                                    }
                                )
                            }

                            if (userGroups.isEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "You haven't joined any groups yet",
                                            fontSize = 13.sp,
                                            color = Color(0xFF9CA3AF)
                                        )
                                    },
                                    onClick = { groupMenuExpanded = false }
                                )
                            } else {
                                userGroups.forEach { grp ->
                                    val isChosen = grp.groupId == selectedGroup?.groupId
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${grp.name} · ${grp.memberCount} members",
                                                fontSize = 13.sp,
                                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isChosen) Color(0xFF8B1DF6) else Color(0xFF1B1326)
                                            )
                                        },
                                        onClick = {
                                            selectedGroup = grp
                                            groupMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (visibilityMode == "GROUP") {
                            "Only members of this study group can view and comment on this post."
                        } else if (selectedGroup != null) {
                            "A \"Join group\" invite card for ${selectedGroup?.name} will appear on your public post."
                        } else {
                            "Attach one of your study groups so readers can join with one tap."
                        },
                        fontSize = 12.sp,
                        color = Color(0xFF6B7280),
                        lineHeight = 17.sp
                    )
                }
            }

            // Your Post Input Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        text = "Your post",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B1326)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = titleText,
                        onValueChange = { if (it.length <= 150) titleText = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = {
                            Text(
                                text = "Post title (e.g., Binary trees, finally clicked!)",
                                fontSize = 14.sp,
                                color = Color(0xFF9CA3AF)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFFAFAFC),
                            unfocusedContainerColor = Color(0xFFFAFAFC),
                            focusedBorderColor = Color(0xFF8B1DF6),
                            unfocusedBorderColor = Color(0xFFEFECEF)
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = contentText,
                        onValueChange = { if (it.length <= 500) contentText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        shape = RoundedCornerShape(14.dp),
                        placeholder = {
                            Text(
                                text = "Share your study notes, tips, or ask a question...",
                                fontSize = 14.sp,
                                color = Color(0xFF9CA3AF)
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFFAFAFC),
                            unfocusedContainerColor = Color(0xFFFAFAFC),
                            focusedBorderColor = Color(0xFF8B1DF6),
                            unfocusedBorderColor = Color(0xFFEFECEF)
                        )
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFFF3F0F7))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Keep it kind & helpful",
                            fontSize = 13.sp,
                            color = Color(0xFF9CA3AF)
                        )
                        Text(
                            text = "${contentText.length}/500",
                            fontSize = 13.sp,
                            color = if (contentText.length >= 480) Color(0xFFD97706) else Color(0xFF9CA3AF)
                        )
                    }
                }
            }

            // Images Section
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Images",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B1326)
                        )
                        Text(
                            text = "${attachedImagesBase64.size}/3",
                            fontSize = 14.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        attachedImagesBase64.forEachIndexed { idx, base64Str ->
                            Base64ImageThumbnail(
                                base64Str = base64Str,
                                onPreviewClick = { previewFullScreenIndex = idx },
                                onRemove = { attachedImagesBase64.removeAt(idx) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (attachedImagesBase64.size < 3) {
                            AddImagePlaceholder(
                                onAddClick = { imagePickerLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Tap an image to preview full screen · Up to 3 images",
                        fontSize = 12.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }
            }

            if (errorText != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFEF2F2),
                    border = BorderStroke(1.dp, Color(0xFFFECACA))
                ) {
                    Text(
                        text = errorText.orEmpty(),
                        fontSize = 13.sp,
                        color = Color(0xFFDC2626),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            ActionButtonsGroup(
                isSubmitting = isSubmitting,
                onSubmitClick = { submitPost("PUBLISHED") },
                onSaveDraftClick = { submitPost("DRAFT") }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    previewFullScreenIndex?.let { startIndex ->
        FullScreenPostImageViewer(
            imagesBase64 = attachedImagesBase64.toList(),
            initialPage = startIndex,
            onDismiss = { previewFullScreenIndex = null }
        )
    }
}

@Composable
fun NewStudyPostHeader(
    modifier: Modifier = Modifier,
    isEditing: Boolean = false,
    onCancelClick: () -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "COMMUNITY",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF8B1DF6),
            letterSpacing = 1.5.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isEditing) "Edit study post" else "New study post",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1326)
            )
            Text(
                text = "Cancel",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF8B1DF6),
                modifier = Modifier.clickable { onCancelClick() }
            )
        }
    }
}

@Composable
fun UserPostProfileRow(
    modifier: Modifier = Modifier,
    displayName: String = "Student",
    initials: String = "ST",
    subtitle: String = "Posting to Community"
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFFF3E8FF)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF8B1DF6)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = displayName,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1B1326)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = Color(0xFF6B7280)
            )
        }
    }
}

@Composable
private fun Base64ImageThumbnail(
    base64Str: String,
    modifier: Modifier = Modifier,
    onPreviewClick: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    val imageBitmap = remember(base64Str) {
        try {
            val bytes = Base64.decode(base64Str, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    Box(
        modifier = modifier
            .height(125.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF3F0F7))
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(14.dp))
            .clickable { onPreviewClick() },
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = "Selected study note",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .padding(6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color(0xCC1B1326))
                .clickable { onRemove() }
                .align(Alignment.TopEnd),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove image",
                tint = Color.White,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
fun AddImagePlaceholder(
    modifier: Modifier = Modifier,
    onAddClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .height(125.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFAFAFD))
            .clickable { onAddClick() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(
                width = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            )
            drawRoundRect(
                color = Color(0xFFD1D5DB),
                size = size,
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = stroke
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = Color(0xFF8B1DF6),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Add image",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF8B1DF6)
            )
        }
    }
}

@Composable
fun ActionButtonsGroup(
    modifier: Modifier = Modifier,
    isSubmitting: Boolean = false,
    onSubmitClick: () -> Unit = {},
    onSaveDraftClick: () -> Unit = {}
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onSubmitClick,
            enabled = !isSubmitting,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(27.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF8B1DF6),
                contentColor = Color.White
            )
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Publish post",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        TextButton(
            onClick = onSaveDraftClick,
            enabled = !isSubmitting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Save draft",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF8B1DF6)
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFAF8FC, heightDp = 1150)
@Composable
fun NewStudyPostScreenPreview() {
    StudyMateTheme {
        NewStudyPostScreen()
    }
}
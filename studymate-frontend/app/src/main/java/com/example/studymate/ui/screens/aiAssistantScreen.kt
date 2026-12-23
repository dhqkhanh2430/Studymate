package com.example.studymate.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.ChatApiClient
import com.example.studymate.data.ChatMessageDto
import com.example.studymate.ui.theme.*
import kotlinx.coroutines.launch

data class AssistantSuggestion(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
fun AssistantScreen(
    authToken: String = "",
    onMenuClick: () -> Unit = {},
    onBackClick: () -> Unit = onMenuClick,
    onNewChatClick: () -> Unit = {}
) {
    BackHandler {
        onBackClick()
    }

    val bgContainer = MaterialTheme.colorScheme.background
    val cardSurface = MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outline
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val purpleLightBg = MaterialTheme.colorScheme.primaryContainer
    val purplePrimary = MaterialTheme.colorScheme.primary

    val scope = rememberCoroutineScope()
    var promptText by remember { mutableStateOf("") }
    var messagesList by remember { mutableStateOf<List<ChatMessageDto>>(emptyList()) }

    var isLoadingHistory by remember { mutableStateOf(false) }
    var isSendingMessage by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    fun loadLatestHistory() {
        if (authToken.isBlank()) return
        scope.launch {
            isLoadingHistory = true
            ChatApiClient.getChatHistory(authToken).onSuccess { list ->
                messagesList = list
            }.onFailure { err ->
                errorMessage = err.message
            }
            isLoadingHistory = false
        }
    }

    LaunchedEffect(authToken) {
        loadLatestHistory()
    }

    val context = LocalContext.current
    var attachedFileName by remember { mutableStateOf<String?>(null) }
    var attachedFileText by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val cursor = context.contentResolver.query(uri, null, null, null, null)
                var fileName = "Attached Note"
                if (cursor != null && cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        fileName = cursor.getString(nameIndex) ?: "Attached Note"
                    }
                    cursor.close()
                }
                val contentText = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                }.orEmpty()

                attachedFileName = fileName
                attachedFileText = if (contentText.isNotBlank()) contentText else "File: $fileName"
            } catch (e: Exception) {
                errorMessage = "Could not read file: ${e.message}"
            }
        }
    }

    fun handleSendMessage(textToSend: String) {
        val clean = textToSend.trim()
        val hasFile = !attachedFileName.isNullOrBlank()
        if ((clean.isBlank() && !hasFile) || isSendingMessage) return

        val displayContent = if (hasFile) "📄 Attached: $attachedFileName\n$clean" else clean
        val payloadMessage = if (hasFile) {
            "[Attached File: $attachedFileName]\n${attachedFileText.orEmpty()}\n\n$clean"
        } else {
            clean
        }

        val userTempMsg = ChatMessageDto(
            messageId = "temp_${System.currentTimeMillis()}",
            role = "user",
            content = displayContent
        )
        messagesList = messagesList + userTempMsg
        promptText = ""
        attachedFileName = null
        attachedFileText = null
        isSendingMessage = true
        errorMessage = null

        scope.launch {
            if (authToken.isNotBlank()) {
                ChatApiClient.sendMessage(authToken, payloadMessage).onSuccess { res ->
                    messagesList = messagesList.filterNot { it.messageId.startsWith("temp_") } + listOf(
                        res.userMessage.copy(content = displayContent),
                        res.botMessage
                    )
                }.onFailure { err ->
                    errorMessage = err.message ?: "AI service unavailable"
                    val errorBotMsg = ChatMessageDto(
                        messageId = "err_${System.currentTimeMillis()}",
                        role = "assistant",
                        content = "Sorry, I couldn't process your request (${err.message}). Please try again."
                    )
                    messagesList = messagesList + errorBotMsg
                }
            } else {
                val dummyBotMsg = ChatMessageDto(
                    messageId = "demo_${System.currentTimeMillis()}",
                    role = "assistant",
                    content = "Hello! I received your attached file. Sign in to analyze your study notes with AI!"
                )
                messagesList = messagesList + dummyBotMsg
            }
            isSendingMessage = false
            if (messagesList.isNotEmpty()) {
                listState.animateScrollToItem(messagesList.size - 1)
            }
        }
    }

    val suggestions = listOf(
        AssistantSuggestion("Explain a concept", "Break down a difficult topic", Icons.Outlined.Lightbulb),
        AssistantSuggestion("Create a study plan", "Plan tasks for upcoming deadlines", Icons.Outlined.HelpOutline),
        AssistantSuggestion("Summarize my tasks", "Check pending assignments & priorities", Icons.Outlined.Description)
    )

    Scaffold(
        containerColor = bgContainer,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        fontSize = 12.sp,
                        color = Color(0xFFD93025),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // Input Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(4.dp, RoundedCornerShape(24.dp), spotColor = purplePrimary.copy(alpha = 0.08f))
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardSurface)
                        .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
                        .padding(14.dp)
                ) {
                    if (!attachedFileName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = purpleLightBg,
                            border = BorderStroke(1.dp, purplePrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = purplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = attachedFileName.orEmpty(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove attached file",
                                    tint = textSecondary,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            attachedFileName = null
                                            attachedFileText = null
                                        }
                                )
                            }
                        }
                    }

                    TextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = {
                            Text(
                                text = "Ask StudyMate AI anything...",
                                color = textSecondary,
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            cursorColor = purplePrimary
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { filePickerLauncher.launch("*/*") }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AttachFile,
                                contentDescription = "Add files",
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (!attachedFileName.isNullOrBlank()) "Change note" else "Attach notes",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = textPrimary
                            )
                        }

                        val hasInput = (promptText.isNotBlank() || !attachedFileName.isNullOrBlank()) && !isSendingMessage
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (hasInput) purplePrimary else cardBorder)
                                .clickable(enabled = hasInput) { handleSendMessage(promptText) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSendingMessage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = "Send",
                                    tint = if (hasInput) Color.White else textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Study AI can make mistakes. Check important information.",
                    fontSize = 11.sp,
                    color = textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Top Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(cardSurface)
                        .border(1.dp, cardBorder, CircleShape)
                        .clickable { onBackClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = "StudyMate AI",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )

                // Button: New Conversation (+)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(purplePrimary)
                        .clickable {
                            messagesList = emptyList()
                            promptText = ""
                            errorMessage = null
                            onNewChatClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New Conversation",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoadingHistory) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = purplePrimary, modifier = Modifier.size(28.dp))
                }
            } else if (messagesList.isEmpty()) {
                // Empty state / Welcome Banner
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .shadow(16.dp, RoundedCornerShape(22.dp), spotColor = purplePrimary)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF7B1FA2), Color(0xFFD500F9))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Study AI",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "YOUR PERSONAL STUDY COMPANION",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = purplePrimary,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Welcome, how can I assist you with your study?",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary,
                    textAlign = TextAlign.Center,
                    lineHeight = 28.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Ask a question, explore a topic, or review your schedule.",
                    fontSize = 13.sp,
                    color = textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    suggestions.forEach { item ->
                        SuggestionCard(
                            item = item,
                            cardSurface = cardSurface,
                            cardBorder = cardBorder,
                            textPrimary = textPrimary,
                            textSecondary = textSecondary,
                            purpleLightBg = purpleLightBg,
                            purplePrimary = purplePrimary,
                            onClick = { handleSendMessage(item.title) }
                        )
                    }
                }
            } else {
                // Active Chat Thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messagesList, key = { it.messageId.ifBlank { System.currentTimeMillis().toString() } }) { msg ->
                        ChatMessageBubble(
                            message = msg,
                            cardSurface = cardSurface,
                            cardBorder = cardBorder,
                            textPrimary = textPrimary,
                            purpleLightBg = purpleLightBg,
                            purplePrimary = purplePrimary
                        )
                    }

                    if (isSendingMessage) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = purplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "StudyMate AI is thinking...",
                                    fontSize = 12.sp,
                                    color = textSecondary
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
fun ChatMessageBubble(
    message: ChatMessageDto,
    cardSurface: Color = MaterialTheme.colorScheme.surface,
    cardBorder: Color = MaterialTheme.colorScheme.outline,
    textPrimary: Color = MaterialTheme.colorScheme.onBackground,
    purpleLightBg: Color = MaterialTheme.colorScheme.primaryContainer,
    purplePrimary: Color = MaterialTheme.colorScheme.primary
) {
    val isUser = message.role.equals("user", ignoreCase = true)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(purpleLightBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = purplePrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) purplePrimary else cardSurface,
            border = if (!isUser) BorderStroke(1.dp, cardBorder) else null,
            shadowElevation = if (!isUser) 2.dp else 0.dp,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = message.content,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = if (isUser) Color.White else textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
fun SuggestionCard(
    item: AssistantSuggestion,
    cardSurface: Color = MaterialTheme.colorScheme.surface,
    cardBorder: Color = MaterialTheme.colorScheme.outline,
    textPrimary: Color = MaterialTheme.colorScheme.onBackground,
    textSecondary: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    purpleLightBg: Color = MaterialTheme.colorScheme.primaryContainer,
    purplePrimary: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardSurface)
            .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(purpleLightBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = purplePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )
                Text(
                    text = item.subtitle,
                    fontSize = 12.sp,
                    color = textSecondary
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            tint = purplePrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

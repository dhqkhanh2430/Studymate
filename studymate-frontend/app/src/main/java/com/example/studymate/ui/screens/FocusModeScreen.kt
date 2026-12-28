    package com.example.studymate.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.example.studymate.data.ThemeStore
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studymate.data.FocusApiClient
import com.example.studymate.data.FocusSessionDto
import com.example.studymate.data.SubjectApiClient
import com.example.studymate.data.SubjectDto
import com.example.studymate.data.SubjectFocusSummaryDto
import com.example.studymate.data.TaskApiClient
import com.example.studymate.data.TaskDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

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

enum class BackgroundSound(
    val label: String,
    val rawResName: String?,
    val icon: ImageVector
) {
    NONE("None", null, Icons.AutoMirrored.Rounded.VolumeOff),
    LOFI("Lo-fi", "lofi", Icons.Rounded.MusicNote),
    RAIN("Rain", "rain", Icons.Rounded.WaterDrop),
    CAFE("Café", "cafe", Icons.Rounded.LocalCafe),
    FIREPLACE("Fireplace", "fireplace", Icons.Rounded.LocalFireDepartment),
    FOREST("Forest", "forest", Icons.Rounded.Park),
    WAVES("Waves", "waves", Icons.Rounded.Waves),
    CUSTOM_FILE("My Audio", null, Icons.Rounded.AudioFile)
}

data class FocusCompletionInfo(
    val targetTitle: String,
    val subjectName: String?,
    val completedMinutes: Int
)

private fun formatStudyDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return when {
        hours > 0 -> "${hours}h ${mins}m"
        mins > 0 -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

private fun resolveAudioDisplayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                cursor.getString(nameIdx)?.substringBeforeLast(".")
            } else null
        } ?: uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".") ?: "Custom Audio"
    } catch (_: Exception) {
        "Custom Audio"
    }
}

private fun playCompletionChime() {
    try {
        val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
        toneGen.startTone(ToneGenerator.TONE_PROP_ACK, 450)
    } catch (_: Exception) {
    }
}

private class AmbientAudioEngine {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var currentVolume: Float = 0.75f

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
        try {
            mediaPlayer?.setVolume(currentVolume, currentVolume)
        } catch (_: Exception) {
        }
    }

    fun start(
        sound: BackgroundSound,
        volume: Float,
        context: Context?,
        customAudioUri: Uri?,
        scope: CoroutineScope
    ) {
        stop()
        currentVolume = volume.coerceIn(0f, 1f)
        if (sound == BackgroundSound.NONE) return

        // 1. Nếu người dùng chọn file nhạc từ thiết bị
        if (sound == BackgroundSound.CUSTOM_FILE && context != null && customAudioUri != null) {
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    setDataSource(context, customAudioUri)
                    isLooping = true
                    setVolume(currentVolume, currentVolume)
                    prepare()
                    start()
                }
                mediaPlayer = mp
                return
            } catch (_: Exception) {
                // Nếu file không đọc được thì chuyển sang âm thanh tổng hợp nhẹ
            }
        }

        // 2. Ưu tiên phát file trong res/raw nếu nhóm đã chép file .mp3 vào
        if (context != null && !sound.rawResName.isNullOrBlank()) {
            val resId = context.resources.getIdentifier(sound.rawResName, "raw", context.packageName)
            if (resId != 0) {
                try {
                    val mp = MediaPlayer.create(context, resId)?.apply {
                        isLooping = true
                        setVolume(currentVolume, currentVolume)
                        start()
                    }
                    if (mp != null) {
                        mediaPlayer = mp
                        return
                    }
                } catch (_: Exception) {
                }
            }
        }

        // 3. Bộ tổng hợp âm thanh nền trực tiếp qua AudioTrack (không cần file ngoài)
        playJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()

            val buffer = ShortArray(minBuffer / 2)
            var brownState = 0.0
            var crackleDecay = 0.0
            var phase = 0L

            val chords = listOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88),
                doubleArrayOf(220.00, 261.63, 329.63, 392.00),
                doubleArrayOf(174.61, 220.00, 261.63, 329.63),
                doubleArrayOf(196.00, 246.94, 293.66, 329.63)
            )

            while (isActive) {
                val vol = currentVolume
                for (i in buffer.indices) {
                    val t = phase.toDouble() / sampleRate
                    val rawSample = when (sound) {
                        BackgroundSound.RAIN -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            brownState = (brownState + 0.04 * white) / 1.04
                            (brownState * 0.55 + white * 0.06)
                        }
                        BackgroundSound.CAFE -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            brownState = (brownState + 0.02 * white) / 1.02
                            val murmur = sin(2.0 * PI * 110.0 * t) * 0.03 * sin(2.0 * PI * 0.35 * t)
                            (brownState * 0.75 + murmur)
                        }
                        BackgroundSound.LOFI, BackgroundSound.CUSTOM_FILE -> {
                            val chordIdx = ((t / 3.0).toInt()) % chords.size
                            val chord = chords[chordIdx]
                            val beatEnv = 0.65 + 0.35 * sin(2.0 * PI * (1.0 / 3.0) * t - PI / 2)
                            var sum = 0.0
                            for (freq in chord) {
                                sum += sin(2.0 * PI * freq * t)
                            }
                            val vinyl = Random.nextDouble(-0.015, 0.015)
                            (sum / chord.size) * 0.28 * beatEnv + vinyl
                        }
                        BackgroundSound.FIREPLACE -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            brownState = (brownState + 0.015 * white) / 1.015
                            if (Random.nextDouble() < 0.0012) {
                                crackleDecay = Random.nextDouble(0.35, 0.75)
                            }
                            val crackle = crackleDecay * Random.nextDouble(-1.0, 1.0)
                            crackleDecay *= 0.96
                            (brownState * 0.65 + crackle * 0.35)
                        }
                        BackgroundSound.FOREST -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            brownState = (brownState + 0.025 * white) / 1.025
                            val windSwell = 0.45 + 0.35 * sin(2.0 * PI * 0.14 * t)
                            val cricketGate = if (sin(2.0 * PI * 0.4 * t) > 0.65) 1.0 else 0.0
                            val cricket = sin(2.0 * PI * 3800.0 * t) *
                                (0.5 + 0.5 * sin(2.0 * PI * 28.0 * t)) * 0.022 * cricketGate
                            (brownState * 0.55 * windSwell + cricket)
                        }
                        BackgroundSound.WAVES -> {
                            val white = Random.nextDouble(-1.0, 1.0)
                            brownState = (brownState + 0.03 * white) / 1.03
                            val waveEnv = 0.30 + 0.70 * ((0.5 + 0.5 * sin(2.0 * PI * 0.11 * t)).let { it * it })
                            (brownState * 0.70 + white * 0.04) * waveEnv
                        }
                        BackgroundSound.NONE -> 0.0
                    }
                    val scaled = (rawSample * vol).coerceIn(-0.95, 0.95)
                    buffer[i] = (scaled * Short.MAX_VALUE).toInt().toShort()
                    phase++
                }
                track.write(buffer, 0, buffer.size)
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null

        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }
}

class FocusManager(
    private val scope: CoroutineScope,
    private val getAuthToken: () -> String
) {
    private val audioEngine = AmbientAudioEngine()
    private var timerJob: Job? = null
    private var appContext: Context? = null

    var selectedMinutes by mutableIntStateOf(25)
    var remainingSeconds by mutableIntStateOf(25 * 60)
    var isSessionStarted by mutableStateOf(false)
    var isRunning by mutableStateOf(false)

    var subjectDtos by mutableStateOf<List<SubjectDto>>(emptyList())
    var taskDtos by mutableStateOf<List<TaskDto>>(emptyList())
    var isLoadingTargets by mutableStateOf(false)

    var targetType by mutableStateOf(FocusTargetType.SUBJECT)
    var selectedSubjectDto by mutableStateOf<SubjectDto?>(null)
    var selectedTaskDto by mutableStateOf<TaskDto?>(null)
    var fallbackSubject by mutableStateOf("Computer Science")
    var fallbackTask by mutableStateOf("Finish xv6 lab")

    var selectedSound by mutableStateOf(BackgroundSound.RAIN)
    var soundVolume by mutableFloatStateOf(0.75f)
    var customAudioUri by mutableStateOf<Uri?>(null)
    var customAudioName by mutableStateOf<String?>(null)

    var statusBannerText by mutableStateOf<String?>(null)
    var completionCelebration by mutableStateOf<FocusCompletionInfo?>(null)

    var historySessions by mutableStateOf<List<FocusSessionDto>>(emptyList())
    var subjectFocusSummaries by mutableStateOf<List<SubjectFocusSummaryDto>>(emptyList())
    var totalFocusSeconds by mutableIntStateOf(0)
    var totalFocusMinutes by mutableIntStateOf(0)
    var isLoadingHistory by mutableStateOf(false)

    fun attachContext(context: Context) {
        appContext = context.applicationContext
    }

    fun loadTargets() {
        val token = getAuthToken()
        if (token.isBlank()) return
        scope.launch {
            isLoadingTargets = true
            SubjectApiClient.listSubjects(token).onSuccess { list ->
                subjectDtos = list
                if (selectedSubjectDto == null) selectedSubjectDto = list.firstOrNull()
            }
            TaskApiClient.listTasks(token).onSuccess { list ->
                val pending = list.filter { !it.isCompleted }
                taskDtos = pending.ifEmpty { list }
                if (selectedTaskDto == null) selectedTaskDto = taskDtos.firstOrNull()
            }
            isLoadingTargets = false
        }
        loadHistory()
    }

    fun loadHistory() {
        val token = getAuthToken()
        if (token.isBlank()) return
        scope.launch {
            isLoadingHistory = true
            FocusApiClient.listSessions(token).onSuccess { res ->
                historySessions = res.sessions
                subjectFocusSummaries = res.bySubject
                totalFocusSeconds = res.totalSeconds
                totalFocusMinutes = res.totalMinutes
            }
            isLoadingHistory = false
        }
    }

    fun getSummaryForSubject(subjectId: String?, subjectName: String): SubjectFocusSummaryDto? {
        if (!subjectId.isNullOrBlank()) {
            subjectFocusSummaries.find { it.subjectId == subjectId }?.let { return it }
        }
        return subjectFocusSummaries.find {
            it.subjectName.equals(subjectName.trim(), ignoreCase = true)
        }
    }

    fun selectMinutes(minutes: Int) {
        if (isSessionStarted) return
        val safeMins = minutes.coerceIn(1, 180)
        selectedMinutes = safeMins
        remainingSeconds = safeMins * 60
    }

    fun selectSound(sound: BackgroundSound) {
        selectedSound = sound
        if (isSessionStarted && isRunning) {
            audioEngine.start(sound, soundVolume, appContext, customAudioUri, scope)
        }
    }

    fun setCustomAudio(context: Context, uri: Uri) {
        appContext = context.applicationContext
        customAudioUri = uri
        customAudioName = resolveAudioDisplayName(context, uri)
        selectedSound = BackgroundSound.CUSTOM_FILE
        if (isSessionStarted && isRunning) {
            audioEngine.start(selectedSound, soundVolume, appContext, customAudioUri, scope)
        }
    }

    fun updateVolume(newVolume: Float) {
        soundVolume = newVolume.coerceIn(0f, 1f)
        audioEngine.setVolume(soundVolume)
    }

    fun activeSoundLabel(): String {
        return if (selectedSound == BackgroundSound.CUSTOM_FILE) {
            customAudioName?.take(18) ?: "My Audio"
        } else {
            selectedSound.label
        }
    }

    fun startSession() {
        statusBannerText = null
        completionCelebration = null
        remainingSeconds = selectedMinutes * 60
        isSessionStarted = true
        isRunning = true
        startLoopAndAudio()
    }

    fun togglePauseResume() {
        if (!isSessionStarted) return
        isRunning = !isRunning
        if (isRunning) {
            startLoopAndAudio()
        } else {
            timerJob?.cancel()
            timerJob = null
            audioEngine.stop()
        }
    }

    private fun startLoopAndAudio() {
        timerJob?.cancel()
        audioEngine.start(selectedSound, soundVolume, appContext, customAudioUri, scope)
        timerJob = scope.launch {
            while (isActive && isRunning && remainingSeconds > 0) {
                delay(1000L)
                if (isRunning && remainingSeconds > 0) {
                    remainingSeconds -= 1
                }
            }
            if (remainingSeconds <= 0 && isSessionStarted) {
                stopAndSaveSession(completedNaturally = true)
            }
        }
    }

    fun stopAndSaveSession(completedNaturally: Boolean) {
        val finishedMinutes = selectedMinutes
        val totalPlannedSeconds = finishedMinutes * 60
        val elapsedSeconds = (totalPlannedSeconds - remainingSeconds).coerceAtLeast(1)

        timerJob?.cancel()
        timerJob = null
        audioEngine.stop()

        isRunning = false
        isSessionStarted = false
        remainingSeconds = selectedMinutes * 60

        val (typeKey, targetId, targetTitle) = when (targetType) {
            FocusTargetType.SUBJECT -> Triple(
                "subject",
                selectedSubjectDto?.subjectId,
                selectedSubjectDto?.name ?: fallbackSubject
            )
            FocusTargetType.TASK -> Triple(
                "task",
                selectedTaskDto?.taskId,
                selectedTaskDto?.title ?: fallbackTask
            )
        }

        val resolvedSubjName = if (targetType == FocusTargetType.SUBJECT) {
            selectedSubjectDto?.name ?: fallbackSubject
        } else {
            selectedTaskDto?.subjectName
        }

        val resolvedSubjId = if (targetType == FocusTargetType.SUBJECT) {
            selectedSubjectDto?.subjectId
        } else {
            selectedTaskDto?.subjectId
        }

        if (completedNaturally) {
            playCompletionChime()
            completionCelebration = FocusCompletionInfo(
                targetTitle = targetTitle,
                subjectName = resolvedSubjName,
                completedMinutes = finishedMinutes
            )
        }

        val token = getAuthToken()
        if (token.isNotBlank() && (completedNaturally || elapsedSeconds >= 5)) {
            scope.launch {
                FocusApiClient.saveSession(
                    token = token,
                    targetType = typeKey,
                    targetId = targetId,
                    targetTitle = targetTitle,
                    plannedMinutes = finishedMinutes,
                    actualSeconds = if (completedNaturally) totalPlannedSeconds else elapsedSeconds,
                    backgroundSound = activeSoundLabel(),
                    status = if (completedNaturally) "COMPLETED" else "STOPPED_EARLY",
                    subjectId = resolvedSubjId,
                    subjectName = resolvedSubjName,
                    localDate = java.time.LocalDate.now().toString()
                ).onSuccess {
                    statusBannerText = if (completedNaturally) {
                        "Congratulations! Completed $finishedMinutes min on $targetTitle."
                    } else {
                        "Session ended (${formatStudyDuration(elapsedSeconds)} saved)."
                    }
                    loadHistory()
                }
            }
        }
    }
}

@Composable
fun FocusModeScreen(
    focusManager: FocusManager? = null,
    authToken: String = "",
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = focusManager ?: remember(authToken) {
        FocusManager(scope = scope, getAuthToken = { authToken })
    }

    LaunchedEffect(context) {
        manager.attachContext(context)
        if (manager.subjectDtos.isEmpty() && manager.taskDtos.isEmpty()) {
            manager.loadTargets()
        } else if (manager.subjectFocusSummaries.isEmpty()) {
            manager.loadHistory()
        }
    }

    FocusSessionScreen(
        manager = manager,
        onBackClick = onBackClick
    )
}

@Composable
fun FocusSessionScreen(
    manager: FocusManager,
    onBackClick: () -> Unit = {},
    subjects: List<String> = listOf("Computer Science", "Linear Algebra", "Operating Systems", "Data Science"),
    tasks: List<String> = listOf("Finish xv6 lab", "Review SQL joins", "StudyMate UI Compose")
) {
    val context = LocalContext.current
    val presetMinutes = listOf(25, 45, 60)
    val isCustomPreset = manager.selectedMinutes !in presetMinutes

    var dropdownExpanded by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            manager.setCustomAudio(context, uri)
        }
    }

    BackHandler {
        onBackClick()
    }

    val totalSeconds = (manager.selectedMinutes * 60).coerceAtLeast(1)
    val progress = (manager.remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    val formattedTime = remember(manager.remainingSeconds) {
        val mins = manager.remainingSeconds / 60
        val secs = manager.remainingSeconds % 60
        String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
    }

    val currentSelection = when {
        manager.isLoadingTargets -> "Loading..."
        manager.targetType == FocusTargetType.SUBJECT -> manager.selectedSubjectDto?.name ?: manager.fallbackSubject
        else -> manager.selectedTaskDto?.title ?: manager.fallbackTask
    }

    val activeSubjectId = if (manager.targetType == FocusTargetType.SUBJECT) {
        manager.selectedSubjectDto?.subjectId
    } else {
        manager.selectedTaskDto?.subjectId
    }
    val activeSubjectName = if (manager.targetType == FocusTargetType.SUBJECT) {
        manager.selectedSubjectDto?.name ?: manager.fallbackSubject
    } else {
        manager.selectedTaskDto?.subjectName.orEmpty()
    }
    val activeSubjectSummary = remember(
        manager.subjectFocusSummaries,
        activeSubjectId,
        activeSubjectName
    ) {
        if (activeSubjectName.isBlank()) null
        else manager.getSummaryForSubject(activeSubjectId, activeSubjectName)
    }

    val focusBgTop = MaterialTheme.colorScheme.background
    val focusBgBottom = MaterialTheme.colorScheme.background
    val focusTextPrimary = MaterialTheme.colorScheme.onBackground
    val focusTextSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val focusCardWhite = MaterialTheme.colorScheme.surface
    val focusSubtleBorder = MaterialTheme.colorScheme.outline
    val focusSoftBg = MaterialTheme.colorScheme.surfaceVariant

    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(focusBgTop, focusBgBottom)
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
                        cardWhite = focusCardWhite,
                        subtleBorder = focusSubtleBorder,
                        iconTint = focusTextPrimary,
                        onClick = onBackClick
                    )
                    FocusCircleIconButton(
                        icon = Icons.Rounded.Schedule,
                        contentDescription = "Focus history",
                        cardWhite = focusCardWhite,
                        subtleBorder = focusSubtleBorder,
                        iconTint = FocusPurplePrimary,
                        onClick = {
                            showHistoryDialog = true
                            manager.loadHistory()
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (!manager.isSessionStarted) "STUDY MODE" else if (manager.isRunning) "SESSION IN PROGRESS" else "SESSION PAUSED",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = FocusPurplePrimary
                    )
                    Text(
                        text = if (!manager.isSessionStarted) "Make this time count" else "Stay in the zone",
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = focusTextPrimary
                    )
                    Text(
                        text = if (!manager.isSessionStarted) {
                            "Choose what to focus on, set your timer, and remove distractions."
                        } else if (manager.isRunning) {
                            "Your focus timer is running. Keep going—you are doing great."
                        } else {
                            "Timer paused. Resume whenever you're ready."
                        },
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = focusTextSecondary
                    )
                }

                if (manager.statusBannerText != null && !manager.isSessionStarted) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF0FDF4),
                        border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = manager.statusBannerText.orEmpty(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF166534)
                            )
                        }
                    }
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
                    color = focusCardWhite,
                    border = BorderStroke(1.dp, focusSubtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = !manager.isSessionStarted) {
                                    showCustomDurationDialog = true
                                }
                        ) {
                            FocusCircularTimerRing(
                                progress = progress,
                                formattedTime = formattedTime,
                                statusText = when {
                                    !manager.isSessionStarted -> "TAP TO CUSTOMIZE"
                                    manager.isRunning -> "STAY FOCUSED"
                                    else -> "PAUSED"
                                },
                                textPrimary = focusTextPrimary,
                                size = 216.dp,
                                strokeWidth = 14.dp
                            )
                        }

                        if (!manager.isSessionStarted) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presetMinutes.forEach { minutes ->
                                    val isSelected = manager.selectedMinutes == minutes
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelected) FocusPurplePrimary else focusSoftBg)
                                            .clickable { manager.selectMinutes(minutes) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$minutes min",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else focusTextSecondary
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isCustomPreset) FocusPurplePrimary else focusSoftBg)
                                        .border(
                                            width = 1.dp,
                                            color = if (isCustomPreset) FocusPurplePrimary else FocusPurpleBorderLight,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { showCustomDurationDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "Custom duration",
                                            tint = if (isCustomPreset) Color.White else FocusPurplePrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isCustomPreset) "${manager.selectedMinutes}m" else "Custom",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isCustomPreset) Color.White else FocusPurplePrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!manager.isSessionStarted) {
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
                            color = focusTextPrimary
                        )

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(focusSoftBg)
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FocusTargetType.entries.forEach { type ->
                                val selected = manager.targetType == type
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) focusCardWhite else Color.Transparent)
                                        .clickable {
                                            manager.targetType = type
                                            dropdownExpanded = false
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = type.label,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) FocusPurplePrimary else focusTextSecondary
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
                            color = focusCardWhite,
                            border = BorderStroke(1.dp, focusSubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 15.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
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
                                            imageVector = if (manager.targetType == FocusTargetType.SUBJECT) {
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
                                        color = focusTextPrimary,
                                        maxLines = 1
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Select ${manager.targetType.label}",
                                    tint = FocusPurplePrimary
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(FocusCardWhite)
                        ) {
                            if (manager.targetType == FocusTargetType.SUBJECT) {
                                if (manager.subjectDtos.isNotEmpty()) {
                                    manager.subjectDtos.forEach { subj ->
                                        val isItemSelected = subj.subjectId == manager.selectedSubjectDto?.subjectId
                                        val subjTime = manager.getSummaryForSubject(subj.subjectId, subj.name)
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = subj.name,
                                                        fontWeight = if (isItemSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (isItemSelected) FocusPurplePrimary else FocusTextPrimary
                                                    )
                                                    if (subjTime != null && subjTime.totalSeconds > 0) {
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Text(
                                                            text = formatStudyDuration(subjTime.totalSeconds),
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = FocusPurplePrimary
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                manager.selectedSubjectDto = subj
                                                dropdownExpanded = false
                                            }
                                        )
                                    }
                                } else {
                                    subjects.forEach { item ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = item,
                                                    fontWeight = if (item == manager.fallbackSubject) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (item == manager.fallbackSubject) FocusPurplePrimary else FocusTextPrimary
                                                )
                                            },
                                            onClick = {
                                                manager.fallbackSubject = item
                                                dropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            } else {
                                if (manager.taskDtos.isNotEmpty()) {
                                    manager.taskDtos.forEach { task ->
                                        val isItemSelected = task.taskId == manager.selectedTaskDto?.taskId
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = task.title,
                                                    fontWeight = if (isItemSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (isItemSelected) FocusPurplePrimary else FocusTextPrimary
                                                )
                                            },
                                            onClick = {
                                                manager.selectedTaskDto = task
                                                dropdownExpanded = false
                                            }
                                        )
                                    }
                                } else {
                                    tasks.forEach { item ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = item,
                                                    fontWeight = if (item == manager.fallbackTask) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (item == manager.fallbackTask) FocusPurplePrimary else FocusTextPrimary
                                                )
                                            },
                                            onClick = {
                                                manager.fallbackTask = item
                                                dropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (activeSubjectName.isNotBlank()) {
                        val studiedSeconds = activeSubjectSummary?.totalSeconds ?: 0
                        val sessionCount = activeSubjectSummary?.sessionCount ?: 0
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = FocusPurpleSoftBg.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, FocusPurpleBorderLight)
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
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = FocusPurplePrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = "Studied ($activeSubjectName)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = FocusTextSecondary,
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = if (studiedSeconds > 0) {
                                        "${formatStudyDuration(studiedSeconds)} · $sessionCount sessions"
                                    } else {
                                        "0m yet"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FocusPurplePrimary
                                )
                            }
                        }
                    }

                    // Tiêu đề chọn nguồn âm thanh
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
                                text = "8 modes · Pick audio",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = FocusPurplePrimary
                            )
                        }
                    }

                    // Dải chọn các chế độ âm thanh (cuộn ngang mượt)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(BackgroundSound.entries) { sound ->
                            val isSelected = manager.selectedSound == sound
                            val displayTitle = if (sound == BackgroundSound.CUSTOM_FILE && manager.customAudioName != null) {
                                manager.customAudioName!!.take(10)
                            } else {
                                sound.label
                            }

                            Surface(
                                modifier = Modifier
                                    .width(82.dp)
                                    .height(70.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (sound == BackgroundSound.CUSTOM_FILE) {
                                            audioPickerLauncher.launch("audio/*")
                                        } else {
                                            manager.selectSound(sound)
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) FocusPurpleSoftBg.copy(alpha = 0.85f) else FocusCardWhite,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) FocusPurplePrimary else FocusSubtleBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = sound.icon,
                                        contentDescription = sound.label,
                                        tint = if (isSelected) FocusPurplePrimary else FocusTextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = displayTitle,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) FocusPurplePrimary else FocusTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Thanh điều chỉnh âm lượng khi đã chọn âm thanh
                    if (manager.selectedSound != BackgroundSound.NONE) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = FocusCardWhite,
                            border = BorderStroke(1.dp, FocusSubtleBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                                    contentDescription = null,
                                    tint = FocusTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Slider(
                                    value = manager.soundVolume,
                                    onValueChange = { manager.updateVolume(it) },
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = FocusPurplePrimary,
                                        activeTrackColor = FocusPurplePrimary,
                                        inactiveTrackColor = FocusPurpleSoftBg
                                    )
                                )
                                Text(
                                    text = "${(manager.soundVolume * 100).toInt()}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FocusPurplePrimary,
                                    modifier = Modifier.width(36.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = { manager.startSession() },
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
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start focus session",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = FocusCardWhite,
                        border = BorderStroke(1.dp, FocusSubtleBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(FocusPurpleSoftBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (manager.targetType == FocusTargetType.SUBJECT) {
                                            Icons.Outlined.MenuBook
                                        } else {
                                            Icons.Rounded.CheckCircleOutline
                                        },
                                        contentDescription = null,
                                        tint = FocusPurplePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = manager.targetType.label,
                                        fontSize = 12.sp,
                                        color = FocusTextSecondary
                                    )
                                    Text(
                                        text = currentSelection,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FocusTextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(FocusPurpleSoftBg.copy(alpha = 0.7f))
                                    .border(1.dp, FocusPurpleBorderLight, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = manager.selectedSound.icon,
                                    contentDescription = null,
                                    tint = FocusPurplePrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = manager.activeSoundLabel(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FocusPurplePrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { manager.togglePauseResume() },
                            modifier = Modifier
                                .weight(1f)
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
                                imageVector = if (manager.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (manager.isRunning) "Pause session" else "Resume session",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { manager.stopAndSaveSession(completedNaturally = false) },
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFFFFF1F2),
                            border = BorderStroke(1.dp, Color(0xFFFECDD3))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "End session",
                                    tint = Color(0xFFE11D48),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Pause when needed, or end the session early",
                        fontSize = 12.sp,
                        color = FocusTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showCustomDurationDialog) {
        CustomFocusDurationDialog(
            initialMinutes = manager.selectedMinutes,
            onDismiss = { showCustomDurationDialog = false },
            onConfirm = { newMinutes ->
                manager.selectMinutes(newMinutes)
                showCustomDurationDialog = false
            }
        )
    }

    manager.completionCelebration?.let { info ->
        val dialogBg = MaterialTheme.colorScheme.surface
        val textPrimary = MaterialTheme.colorScheme.onBackground
        val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
        val purpleSoft = MaterialTheme.colorScheme.surfaceVariant
        val purplePrimary = MaterialTheme.colorScheme.primary
        val cardBorder = MaterialTheme.colorScheme.outline

        AlertDialog(
            onDismissRequest = { manager.completionCelebration = null },
            containerColor = dialogBg,
            shape = RoundedCornerShape(26.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(purpleSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = purplePrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Congratulations!",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "You completed ${info.completedMinutes} minutes of deep focus on",
                        fontSize = 14.sp,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = purpleSoft,
                        border = BorderStroke(1.dp, cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = info.targetTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = purplePrimary,
                                textAlign = TextAlign.Center
                            )
                            if (!info.subjectName.isNullOrBlank() &&
                                !info.subjectName.equals(info.targetTitle, ignoreCase = true)
                            ) {
                                Text(
                                    text = "Subject: ${info.subjectName}",
                                    fontSize = 12.sp,
                                    color = textSecondary
                                )
                            }
                        }
                    }
                    Text(
                        text = "Your study time has been recorded. Keep up the great momentum!",
                        fontSize = 13.sp,
                        color = textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { manager.completionCelebration = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = purplePrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Awesome!",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    if (showHistoryDialog) {
        val dialogBg = MaterialTheme.colorScheme.surface
        val textPrimary = MaterialTheme.colorScheme.onBackground
        val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
        val purpleSoft = MaterialTheme.colorScheme.surfaceVariant
        val purplePrimary = MaterialTheme.colorScheme.primary
        val cardBorder = MaterialTheme.colorScheme.outline

        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            containerColor = dialogBg,
            title = {
                Text(
                    text = "Focus Summary (${formatStudyDuration(manager.totalFocusSeconds)})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = textPrimary
                )
            },
            text = {
                if (manager.isLoadingHistory) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = purplePrimary, modifier = Modifier.size(24.dp))
                    }
                } else if (manager.historySessions.isEmpty() && manager.subjectFocusSummaries.isEmpty()) {
                    Text(
                        text = "No completed focus sessions yet. Start your first timer!",
                        fontSize = 13.sp,
                        color = textSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (manager.subjectFocusSummaries.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Total by Subject",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = purplePrimary
                                )
                            }
                            items(manager.subjectFocusSummaries) { subj ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = purpleSoft,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = subj.subjectName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${formatStudyDuration(subj.totalSeconds)} (${subj.sessionCount})",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = purplePrimary
                                        )
                                    }
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Recent Sessions",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                            }
                        }

                        items(manager.historySessions, key = { it.sessionId }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = dialogBg,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = item.targetTitle,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val subjBadge = item.subjectName?.let { "$it · " }.orEmpty()
                                    Text(
                                        text = "$subjBadge${formatStudyDuration(item.actualSeconds)} · ${item.backgroundSound} · ${item.localDate.orEmpty()}",
                                        fontSize = 12.sp,
                                        color = textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) {
                    Text("Close", color = purplePrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun CustomFocusDurationDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var inputText by remember { mutableStateOf(initialMinutes.toString()) }
    val parsedValue = inputText.trim().toIntOrNull()
    val isValid = parsedValue != null && parsedValue in 1..180
    val quickOptions = listOf(10, 15, 30, 90, 120)

    val dialogBg = MaterialTheme.colorScheme.surface
    val textPrimary = MaterialTheme.colorScheme.onBackground
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val purpleSoft = MaterialTheme.colorScheme.surfaceVariant
    val purplePrimary = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogBg,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Custom Focus Timer",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Set your focus duration between 1 and 180 minutes.",
                    fontSize = 13.sp,
                    color = textSecondary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val cur = inputText.toIntOrNull() ?: initialMinutes
                                inputText = (cur - 5).coerceAtLeast(1).toString()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = purpleSoft
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "-5",
                                fontWeight = FontWeight.Bold,
                                color = purplePrimary,
                                fontSize = 14.sp
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { raw ->
                            if (raw.length <= 3 && raw.all { it.isDigit() }) {
                                inputText = raw
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        isError = inputText.isNotEmpty() && !isValid,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = purplePrimary,
                            unfocusedBorderColor = purplePrimary.copy(alpha = 0.5f),
                            focusedLabelColor = purplePrimary,
                            unfocusedLabelColor = purplePrimary.copy(alpha = 0.7f)
                        )
                    )

                    Surface(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val cur = inputText.toIntOrNull() ?: initialMinutes
                                inputText = (cur + 5).coerceAtMost(180).toString()
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = purpleSoft
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "+5",
                                fontWeight = FontWeight.Bold,
                                color = purplePrimary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickOptions.forEach { mins ->
                        val active = parsedValue == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) purplePrimary else purpleSoft)
                                .clickable { inputText = mins.toString() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${mins}m",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else purplePrimary
                            )
                        }
                    }
                }

                if (inputText.isNotEmpty() && !isValid) {
                    Text(
                        text = "Please enter a number from 1 to 180.",
                        fontSize = 12.sp,
                        color = Color(0xFFD93025)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedValue?.let { onConfirm(it) } },
                enabled = isValid,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = purplePrimary,
                    contentColor = Color.White
                )
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = textSecondary)
            }
        }
    )
}

@Composable
private fun FocusCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    cardWhite: Color = Color(0xFF1E1238),
    subtleBorder: Color = Color(0xFF382361),
    iconTint: Color = Color(0xFFFFFFFF)
) {
    Surface(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = cardWhite.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, subtleBorder)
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
    textPrimary: Color = Color(0xFFFFFFFF),
    size: Dp,
    strokeWidth: Dp
) {
    val trackColor = Color(0xFF2E1A52)

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(
                width = this.size.width - strokePx,
                height = this.size.height - strokePx
            )
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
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
                color = textPrimary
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
        FocusModeScreen()
    }
}
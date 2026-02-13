// app/src/main/java/com/example/pixqandroid/ui/chat/ChatScreen.kt
@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class
)

package com.example.pixqandroid.ui.chat

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.net.Uri
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.pixqandroid.R
import com.example.pixqandroid.TypingSignalRepository
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.pixqandroid.data.AppPrefs
import com.example.pixqandroid.data.chat.PixQApi
import com.example.pixqandroid.data.firebase.FirebaseRepo
import com.example.pixqandroid.model.ChatMediaType
import com.example.pixqandroid.ui.theme.PixQTeal
import com.example.pixqandroid.model.ChatMessage
import com.example.pixqandroid.model.MessageReaction
import com.example.pixqandroid.model.Conversation
import com.example.pixqandroid.model.DashPost
import com.example.pixqandroid.model.MessageSync
import com.example.pixqandroid.model.PixQSettings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Matches your Home premium cards
private val PremiumShadowElevation = 8.dp
private val PremiumCardAlpha = 0.96f

@Composable
fun ChatScreen(
    conversationId: Int,
    navFriendName: String = "",
    navFriendUid: String = "",
    navFirebaseId: String = "",
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenDashComposer: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
    val myDisplayName = remember { AppPrefs.getName(context).ifBlank { "Me" } }

    // Resolve the Firebase conversation ID: prefer nav arg, then cache, then fallback
    val firebaseConvoId = remember(conversationId, navFirebaseId) {
        navFirebaseId.ifBlank {
            FirebaseRepo.getFirebaseConvoId(conversationId) ?: conversationId.toString()
        }
    }

    var conversation by remember {
        val cached = FirebaseRepo.getCachedConversation(conversationId)
        mutableStateOf(
            when {
                // Cache has full data — use it
                cached != null && cached.friendName.isNotBlank() -> cached
                // Nav args have the data — build from them
                navFriendName.isNotBlank() -> Conversation(
                    id = conversationId,
                    friendName = navFriendName,
                    friendUid = navFriendUid,
                    firebaseId = navFirebaseId
                )
                // Cache exists but friendName is empty — use it, will be enriched below
                cached != null -> cached
                // Nothing available — empty placeholder
                else -> Conversation(id = conversationId, friendName = "")
            }
        )
    }

    // If friendName is still empty, fetch conversation from Firebase directly,
    // then fall back to looking up the friend's user profile
    LaunchedEffect(conversationId) {
        if (conversation.friendName.isBlank() && firebaseConvoId.isNotBlank()) {
            FirebaseRepo.fetchSingleConversation(firebaseConvoId) { fetched ->
                if (fetched != null && fetched.friendName.isNotBlank()) {
                    conversation = fetched
                } else if (fetched != null && fetched.friendUid.isNotBlank()) {
                    // Last resort: look up friend's profile by UID
                    FirebaseRepo.readUserProfile(fetched.friendUid) { profile ->
                        if (profile != null && profile.name.isNotBlank()) {
                            conversation = fetched.copy(friendName = profile.name)
                        }
                    }
                }
            }
        }
    }

    // Online presence of the friend (1-on-1 chats only)
    var isFriendOnline by remember { mutableStateOf(false) }
    val friendUid = conversation.friendUid

    DisposableEffect(friendUid) {
        if (friendUid.isBlank() || conversation.isGroup) {
            onDispose {}
        } else {
            val listener = FirebaseRepo.listenPresence(friendUid) { online ->
                isFriendOnline = online
            }
            onDispose {
                FirebaseRepo.stopListeningPresence(friendUid, listener)
            }
        }
    }

    val perChatDashHidden = PixQSettings.isDashboardsHiddenForChat(conversationId)
    val dashboardsHidden = PixQSettings.hideDashboardsEverywhere || perChatDashHidden

    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }

    fun nextId(): Int = (messages.maxOfOrNull { it.id } ?: 0) + 1
    fun nowTime(): String = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    fun nowMs(): Long = System.currentTimeMillis()

    fun consumeMessage(id: Int) {
        messages = messages.filterNot { it.id == id }
    }

    // Real-time Firebase message listener
    val typingRepo = remember { TypingSignalRepository() }

    // Mark conversation as read when opened
    LaunchedEffect(firebaseConvoId) {
        PixQApi.updateReadCursor(firebaseConvoId)
    }

    DisposableEffect(firebaseConvoId) {
        val msgListener = PixQApi.listenMessages(firebaseConvoId) { firebaseMessages ->
            if (firebaseMessages.isNotEmpty()) {
                messages = firebaseMessages
                // Mark as read whenever new messages arrive while chat is open
                PixQApi.updateReadCursor(firebaseConvoId)
            }
        }

        onDispose {
            PixQApi.stopListeningMessages(firebaseConvoId, msgListener)
            // Clear typing when leaving
            if (currentUid.isNotBlank()) {
                typingRepo.setTyping(firebaseConvoId, currentUid, false)
            }
        }
    }

    val dashOwners: List<String> = remember(conversationId, conversation.friendName) {
        val base = mutableListOf("Me")
        if (conversation.isGroup) base.addAll(conversation.participants.map { it.displayName })
        else if (conversation.friendName.isNotBlank()) base.add(conversation.friendName)
        base
    }

    val dashHasNewDot = remember(conversationId, dashOwners) {
        mutableStateMapOf<Int, Boolean>().apply {
            dashOwners.forEachIndexed { idx, _ -> put(idx, idx != 0) }
        }
    }

    var selectedDashIndex by remember { mutableStateOf(0) }
    var showDashViewer by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showAttachMenu by remember { mutableStateOf(false) }

    fun markMessageSync(localId: Int, newSync: MessageSync) {
        messages = messages.map { if (it.id == localId) it.copy(sync = newSync) else it }
    }

    fun uploadAndSendMedia(uri: Uri, mediaType: ChatMediaType, mimeType: String, mediaName: String? = null) {
        val localId = nextId()
        messages = messages + ChatMessage(
            id = localId,
            fromMe = true,
            text = "",
            time = nowTime(),
            mediaUri = uri,
            mediaType = mediaType,
            mediaName = mediaName,
            sync = MessageSync.PENDING,
            viewOnce = PixQSettings.disappearingMessagesEnabled
        )
        PixQApi.uploadMedia(firebaseConvoId, uri, mimeType) { downloadUrl ->
            if (downloadUrl != null) {
                FirebaseRepo.sendMessage(
                    convoId = firebaseConvoId,
                    text = "",
                    senderUid = currentUid,
                    senderName = myDisplayName,
                    mediaUrl = downloadUrl,
                    mediaType = mediaType.name,
                    mediaName = mediaName,
                    viewOnce = PixQSettings.disappearingMessagesEnabled
                ) { msgId ->
                    markMessageSync(localId, if (msgId != null) MessageSync.SENT else MessageSync.FAILED)
                }
            } else {
                markMessageSync(localId, MessageSync.FAILED)
            }
        }
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uploadAndSendMedia(uri, ChatMediaType.IMAGE, "image/*")
        }
    }

    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uploadAndSendMedia(uri, ChatMediaType.VIDEO, "video/*")
        }
    }

    val maxFileSizeBytes = 25L * 1024 * 1024 // 25 MB

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val fileSize = runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: 0L
            }.getOrDefault(0L)

            if (fileSize > maxFileSizeBytes) {
                Toast.makeText(context, "File too large (max 25 MB)", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }

            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val name = getDisplayNameForUri(context, uri) ?: (uri.lastPathSegment ?: "File")
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull() ?: "application/octet-stream"
            uploadAndSendMedia(uri, ChatMediaType.FILE, mime, name)
        }
    }

    val takePhoto =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            handleTakePhotoResult(context, res)?.let { uri ->
                uploadAndSendMedia(uri, ChatMediaType.IMAGE, "image/jpeg")
            }
        }

    val takeVideo =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val uri = res.data?.data
            if (uri != null) {
                uploadAndSendMedia(uri, ChatMediaType.VIDEO, "video/mp4")
            }
        }

    var isRecording by remember { mutableStateOf(false) }
    var recordingFilePath by remember { mutableStateOf<String?>(null) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingStartMs by remember { mutableStateOf<Long?>(null) }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var currentlyPlayingId by remember { mutableStateOf<Int?>(null) }
    var playbackPositionSec by remember { mutableStateOf(0) }

    val MIN_RECORD_MS = 900L

    fun safeReleaseRecorder() {
        try { mediaRecorder?.reset() } catch (_: Exception) {}
        try { mediaRecorder?.release() } catch (_: Exception) {}
        mediaRecorder = null
    }

    fun startRecordingInternal() {
        if (isRecording) return
        try {
            val outFile = File(context.cacheDir, "voice_${nowMs()}.m4a")
            safeReleaseRecorder()

            val recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            recordingFilePath = outFile.absolutePath
            recordingStartMs = nowMs()
            isRecording = true
        } catch (e: Exception) {
            Log.e("PixQRec", "startRecording failed", e)
            isRecording = false
            val path = recordingFilePath
            safeReleaseRecorder()
            recordingFilePath = null
            recordingStartMs = null
            if (path != null) runCatching { File(path).delete() }
        }
    }

    var pendingStartAfterPermission by remember { mutableStateOf(false) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingStartAfterPermission
        pendingStartAfterPermission = false
        if (granted && shouldStart) startRecordingInternal()
    }

    fun attemptStartRecording() {
        if (isRecording) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) startRecordingInternal()
        else {
            pendingStartAfterPermission = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun sendVoiceToFirebase(localId: Int, path: String, durationSec: Int) {
        PixQApi.uploadVoice(firebaseConvoId, File(path)) { audioUrl ->
            if (audioUrl != null) {
                FirebaseRepo.sendMessage(
                    convoId = firebaseConvoId,
                    text = "Voice Pix",
                    senderUid = currentUid,
                    senderName = myDisplayName,
                    audioUrl = audioUrl,
                    audioDurationSec = durationSec,
                    viewOnce = PixQSettings.disappearingMessagesEnabled
                ) { msgId ->
                    markMessageSync(localId, if (msgId != null) MessageSync.SENT else MessageSync.FAILED)
                }
            } else {
                markMessageSync(localId, MessageSync.FAILED)
            }
        }
    }

    fun stopRecordingAndSaveMessage() {
        val recorder = mediaRecorder ?: return
        val startedAt = recordingStartMs ?: nowMs()
        val elapsed = nowMs() - startedAt

        if (elapsed < MIN_RECORD_MS) {
            try { recorder.stop() } catch (_: Exception) {}
            safeReleaseRecorder()
            isRecording = false
            val path = recordingFilePath
            recordingFilePath = null
            recordingStartMs = null
            if (path != null) runCatching { File(path).delete() }
            return
        }

        try { recorder.stop() } catch (_: Exception) {}
        safeReleaseRecorder()
        isRecording = false

        val path = recordingFilePath ?: return
        recordingFilePath = null
        recordingStartMs = null

        val durationSec = (elapsed / 1000).toInt().coerceAtLeast(1)
        val localId = nextId()
        val msg = ChatMessage(
            id = localId,
            fromMe = true,
            text = "Voice Pix",
            time = nowTime(),
            audioPath = path,
            audioDurationSec = durationSec,
            sync = MessageSync.PENDING,
            viewOnce = PixQSettings.disappearingMessagesEnabled
        )
        messages = messages + msg

        // Upload voice and send via Firebase
        sendVoiceToFirebase(localId, path, durationSec)
    }

    fun stopPlayback() {
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        currentlyPlayingId = null
        playbackPositionSec = 0
    }

    fun playVoice(message: ChatMessage) {
        val raw = message.audioPath ?: return
        stopPlayback()

        val localFile = File(raw)
        val source = when {
            raw.startsWith("http://") || raw.startsWith("https://") -> raw
            localFile.exists() -> localFile.absolutePath
            else -> raw
        }

        var mp: MediaPlayer? = null
        try {
            mp = MediaPlayer().apply {
                setDataSource(source)
                setOnPreparedListener { player ->
                    player.start()
                    currentlyPlayingId = message.id
                    playbackPositionSec = 0
                }
                setOnCompletionListener {
                    stopPlayback()
                    if (message.viewOnce) {
                        scope.launch(Dispatchers.Main) { consumeMessage(message.id) }
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayback()
                    Toast.makeText(context, "Could not play voice", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e("PixQVoice", "playVoice failed", e)
            Toast.makeText(context, "Could not play voice", Toast.LENGTH_SHORT).show()
            try { mp?.release() } catch (_: Exception) {}
            mediaPlayer = null
            currentlyPlayingId = null
        }
    }

    LaunchedEffect(currentlyPlayingId, mediaPlayer) {
        while (currentlyPlayingId != null) {
            val mp = mediaPlayer ?: break
            if (mp.isPlaying) playbackPositionSec = mp.currentPosition / 1000
            delay(250)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { mediaRecorder?.stop() } catch (_: Exception) {}
            safeReleaseRecorder()
            stopPlayback()
        }
    }

    var input by remember { mutableStateOf("") }
    var composerFocused by remember { mutableStateOf(false) }

    // ── Long-press menu, reactions, reply, delete, emoji picker, typing ──
    var longPressedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var replyingToMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var typingText by remember { mutableStateOf("") }
    var lastSentTime by remember { mutableStateOf(System.currentTimeMillis()) }

    fun addReaction(message: ChatMessage, emoji: String) {
        messages = messages.map { msg ->
            if (msg.id == message.id) {
                val existing = msg.reactions.toMutableList()
                val myExisting = existing.indexOfFirst { it.emoji == emoji && it.fromMe }
                if (myExisting >= 0) existing.removeAt(myExisting)
                else existing.add(MessageReaction(emoji = emoji, fromMe = true))
                msg.copy(reactions = existing)
            } else msg
        }
    }

    fun enterReplyMode(message: ChatMessage) { replyingToMessage = message }
    fun cancelReply() { replyingToMessage = null }

    fun deleteForMe(message: ChatMessage) {
        messages = messages.filterNot { it.id == message.id }
    }

    fun deleteForEveryone(message: ChatMessage) {
        messages = messages.map { msg ->
            if (msg.id == message.id) msg.copy(
                isDeleted = true, text = "", reactions = emptyList(),
                replyToId = null, replyToText = null, mediaUri = null, audioPath = null
            ) else msg
        }
        scope.launch(Dispatchers.IO) {
            runCatching {
                FirebaseRepo.deleteMessageForEveryone(firebaseConvoId, message.id.toString())
            }
        }
    }

    fun toggleEmojiPicker() {
        showEmojiPicker = !showEmojiPicker
        if (showEmojiPicker) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    // Real typing indicator via Firebase
    DisposableEffect(firebaseConvoId) {
        val listener = typingRepo.listenForTyping(
            conversationId = firebaseConvoId,
            onUpdate = { typingUsers ->
                val others = typingUsers.filter { uid -> uid != currentUid }
                typingText = if (others.isEmpty()) "" else {
                    val names = others.take(2).joinToString(", ")
                    "$names is typing\u2026"
                }
            }
        )
        onDispose {
            typingRepo.stopListeningForTyping(firebaseConvoId, listener)
        }
    }

    fun sendText() {
        val t = input.trim()
        if (t.isBlank()) return
        input = ""
        lastSentTime = System.currentTimeMillis()

        // Stop typing indicator
        if (currentUid.isNotBlank()) {
            typingRepo.setTyping(firebaseConvoId, currentUid, false)
        }

        val replyTo = replyingToMessage
        replyingToMessage = null

        val localId = nextId()
        val msg = ChatMessage(
            id = localId,
            fromMe = true,
            text = t,
            time = nowTime(),
            sync = MessageSync.PENDING,
            viewOnce = PixQSettings.disappearingMessagesEnabled,
            replyToId = replyTo?.id,
            replyToText = replyTo?.text?.take(100),
            replyToSenderName = if (replyTo?.fromMe == true) "You" else replyTo?.senderName
        )
        messages = messages + msg

        // Send via Firebase
        PixQApi.sendTextMessage(
            convoId = firebaseConvoId,
            text = t,
            senderName = myDisplayName,
            replyToId = replyTo?.id?.toString(),
            replyToText = replyTo?.text?.take(100),
            replyToSenderName = if (replyTo?.fromMe == true) "You" else replyTo?.senderName,
            viewOnce = PixQSettings.disappearingMessagesEnabled
        ) { msgId ->
            if (msgId != null) {
                markMessageSync(localId, MessageSync.SENT)
            } else {
                markMessageSync(localId, MessageSync.FAILED)
            }
        }
    }

    // Track viewport height to auto-scroll when keyboard opens
    var lastViewportHeight by remember { mutableIntStateOf(0) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            delay(80)
            listState.scrollToItem(messages.lastIndex)
        }
    }

    // Auto-scroll to bottom when keyboard opens (viewport shrinks due to adjustResize)
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.viewportSize.height }
            .collect { newHeight ->
                val prev = lastViewportHeight
                lastViewportHeight = newHeight
                if (prev > 0 && newHeight < prev && messages.isNotEmpty()) {
                    listState.scrollToItem(messages.lastIndex)
                }
            }
    }

    var showReportDialog by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showBlockDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                PremiumTopBar(
                    title = conversation.displayTitle(),
                    friendInitial = conversation.friendName.firstOrNull()?.uppercase() ?: "?",
                    isOnline = isFriendOnline,
                    isGroup = conversation.isGroup,
                    typingText = typingText,
                    onBack = onBack,
                    onVideo = { Toast.makeText(context, "Video calls coming soon", Toast.LENGTH_SHORT).show() },
                    onCall = { Toast.makeText(context, "Voice calls coming soon", Toast.LENGTH_SHORT).show() },
                    onNudge = {
                        triggerNudge(context)
                        // Send nudge as a system message via Firebase
                        FirebaseRepo.sendNudge(
                            convoId = firebaseConvoId,
                            senderUid = currentUid,
                            senderName = myDisplayName
                        )
                    },
                    onPostDash = {
                        onOpenDashComposer(firebaseConvoId)
                    },
                    onToggleDashboards = {
                        PixQSettings.setDashboardsHiddenForChat(conversationId, !perChatDashHidden, context)
                    },
                    dashboardsHiddenForThisChat = perChatDashHidden,
                    onReport = { showReportDialog = true },
                    onBlock = { showBlockDialog = true },
                    onSearchChat = { showSearchDialog = true },
                    onToggleNotifications = {
                        val newVal = !PixQSettings.notificationsEnabled
                        PixQSettings.notificationsEnabled = newVal
                        AppPrefs.setNotificationsEnabled(context, newVal)
                    },
                    notificationsEnabled = PixQSettings.notificationsEnabled,
                    onToggleAppearOffline = {
                        PixQSettings.appearOfflineEverywhere = !PixQSettings.appearOfflineEverywhere
                    },
                    appearOffline = PixQSettings.appearOfflineEverywhere,
                    showDashboards = !dashboardsHidden,
                    dashLabels = dashOwners,
                    selectedDashIndex = selectedDashIndex,
                    hasDashNewDot = { idx -> dashHasNewDot[idx] == true },
                    onDashSelect = { idx ->
                        selectedDashIndex = idx
                        dashHasNewDot[idx] = false
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        scope.launch {
                            delay(120)
                            showDashViewer = true
                        }
                    }
                )
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {

            // Message list takes remaining space
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    top = 14.dp,
                    bottom = 14.dp
                )
            ) {
                itemsIndexed(
                    messages,
                    key = { _, m -> m.id }
                ) { _, msg ->
                    MessageBubblePremium(
                        message = msg,
                        isPlaying = (currentlyPlayingId == msg.id),
                        playbackPositionSec =
                            if (currentlyPlayingId == msg.id) playbackPositionSec else null,
                        onPlayVoice = { playVoice(msg) },
                        onStopVoice = { stopPlayback() },
                        onOpenMedia = { uri ->
                            openAttachment(context, uri)
                            if (msg.viewOnce) consumeMessage(msg.id)
                        },
                        onConsumeViewOnce = { id -> consumeMessage(id) },
                        onLongPress = { longPressedMessage = it },
                        onReactionTapped = { m, emoji -> addReaction(m, emoji) },
                        isFriendOnline = isFriendOnline
                    )
                }
            }

            // ── Reply preview bar ──
            AnimatedVisibility(visible = replyingToMessage != null) {
                replyingToMessage?.let { replyMsg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(36.dp)
                                    .background(PixQTeal, RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Replying to ${if (replyMsg.fromMe) "yourself" else (replyMsg.senderName ?: "them")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PixQTeal
                                )
                                Text(
                                    text = replyMsg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { cancelReply() }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Cancel reply", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                ChatComposerRow(
                    input = input,
                    onInputChange = { newInput ->
                        if (newInput.length <= 5000) {
                            input = newInput
                            // Signal typing to peers
                            if (currentUid.isNotBlank()) {
                                typingRepo.setTyping(firebaseConvoId, currentUid, newInput.isNotBlank())
                            }
                        }
                    },
                    composerFocused = composerFocused,
                    onComposerFocusedChange = { composerFocused = it },
                    isRecording = isRecording,
                    showEmojiPicker = showEmojiPicker,
                    onToggleEmojiPicker = { toggleEmojiPicker() },
                    onSendText = { sendText() },
                    onAttach = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        showAttachMenu = true
                    },
                    onStartOrStopVoice = {
                        if (input.isNotBlank()) {
                            sendText()
                        } else {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            if (isRecording) stopRecordingAndSaveMessage()
                            else attemptStartRecording()
                        }
                    }
                )
            }

            // ── Emoji picker panel ──
            AnimatedVisibility(visible = showEmojiPicker) {
                EmojiPickerPanel(
                    onEmojiSelected = { emoji -> input = input + emoji },
                    onDismiss = { showEmojiPicker = false }
                )
            }
        }

        if (showAttachMenu) {
            AttachDialog(
                onDismiss = { showAttachMenu = false },
                onTakePhoto = {
                    showAttachMenu = false
                    takePhoto.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                },
                onTakeVideo = {
                    showAttachMenu = false
                    takeVideo.launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE))
                },
                onPickPhoto = {
                    showAttachMenu = false
                    pickPhoto.launch("image/*")
                },
                onPickVideo = {
                    showAttachMenu = false
                    pickVideo.launch("video/*")
                },
                onPickFile = {
                    showAttachMenu = false
                    pickFile.launch(arrayOf("*/*"))
                }
            )
        }

        if (showSearchDialog) {
            SearchChatDialog(
                onDismiss = { showSearchDialog = false },
                onSearch = { keyword ->
                    showSearchDialog = false
                    val query = keyword.lowercase()
                    val idx = messages.indexOfFirst { it.text.lowercase().contains(query) }
                    if (idx >= 0) {
                        scope.launch { listState.animateScrollToItem(idx) }
                    }
                }
            )
        }

        if (showBlockDialog) {
            BlockDialog(
                isGroup = conversation.isGroup,
                participants = if (conversation.isGroup) {
                    conversation.participants.map { it.displayName }
                } else {
                    listOf(conversation.friendName)
                },
                onDismiss = { showBlockDialog = false },
                onBlock = { blockedNames ->
                    showBlockDialog = false
                    val label = blockedNames.joinToString(", ")
                    Toast.makeText(context, "Blocked: $label", Toast.LENGTH_SHORT).show()
                    // Wire to Firebase block
                    scope.launch(Dispatchers.IO) {
                        // For 1-on-1 chats, block the friend
                        if (!conversation.isGroup) {
                            // We need the peer's UID — use a simplified approach
                            // The firebaseConvoId participants contain UIDs
                            PixQApi.blockUser(firebaseConvoId)
                        }
                    }
                }
            )
        }

        if (showReportDialog) {
            ReportDialog(
                onDismiss = { showReportDialog = false },
                onSubmit = { details ->
                    showReportDialog = false
                    scope.launch(Dispatchers.IO) {
                        runCatching {
                            FirebaseRepo.reportChat(
                                reporterUid = currentUid,
                                convoId = firebaseConvoId,
                                reason = details
                            )
                        }
                    }
                }
            )
        }

        // ── Long-press message action overlay ──
        longPressedMessage?.let { msg ->
            MessageActionOverlay(
                message = msg,
                onDismiss = { longPressedMessage = null },
                onReaction = { emoji -> addReaction(msg, emoji) },
                onReply = { enterReplyMode(msg) },
                onDeleteForMe = { deleteForMe(msg) },
                onDeleteForEveryone = if (msg.fromMe) ({ deleteForEveryone(msg) }) else null
            )
        }

        if (showDashViewer) {
            ModalBottomSheet(
                onDismissRequest = { showDashViewer = false },
                sheetState = sheetState,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                DashboardViewerSheet(
                    title = dashOwners.getOrNull(selectedDashIndex) ?: "Dash",
                    convoId = firebaseConvoId,
                    currentUid = currentUid,
                    onClose = { showDashViewer = false },
                    onEditDash = { dash ->
                        showDashViewer = false
                        onOpenDashComposer(firebaseConvoId)
                    }
                )
            }
        }
    }
}

@Composable
private fun ChatComposerRow(
    input: String,
    onInputChange: (String) -> Unit,
    composerFocused: Boolean,
    onComposerFocusedChange: (Boolean) -> Unit,
    isRecording: Boolean,
    showEmojiPicker: Boolean = false,
    onToggleEmojiPicker: () -> Unit = {},
    onSendText: () -> Unit,
    onAttach: () -> Unit,
    onStartOrStopVoice: () -> Unit
) {
    val canSend = input.isNotBlank()

    // ── Animated border: subtle → teal glow on focus → red glow when recording ──
    val borderColor by animateColorAsState(
        targetValue = when {
            isRecording -> Color(0xFFE53935).copy(alpha = 0.55f)
            composerFocused -> MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)
        },
        animationSpec = tween(300),
        label = "border"
    )

    // ── Action button color: surfaceVariant → teal (send) → red (recording) ──
    val actionBgColor by animateColorAsState(
        targetValue = when {
            isRecording -> Color(0xFFE53935)
            canSend -> PixQTeal
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(250),
        label = "actionBg"
    )

    // ── Pulsing red dot for recording indicator ──
    val infiniteTransition = rememberInfiniteTransition(label = "rec")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (isRecording) 10.dp else 6.dp,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── Attach button (fades out during recording) ──
            AnimatedVisibility(visible = !isRecording) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        IconButton(onClick = onAttach) {
                            Icon(
                                imageVector = Icons.Filled.AttachFile,
                                contentDescription = "Attach",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                }
            }

            // ── Centre: text field OR recording indicator ──
            if (isRecording) {
                Spacer(Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE53935).copy(alpha = pulseAlpha))
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Recording\u2026",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFE53935).copy(alpha = 0.85f),
                    modifier = Modifier.weight(1f)
                )
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            RoundedCornerShape(22.dp)
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = onInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { onComposerFocusedChange(it.isFocused) },
                        singleLine = true,
                        cursorBrush = SolidColor(PixQTeal),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        decorationBox = { inner ->
                            if (input.isBlank()) {
                                Text(
                                    text = "Message",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = 0.55f
                                    )
                                )
                            }
                            inner()
                        }
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            // ── Emoji toggle button ──
            AnimatedVisibility(visible = !isRecording) {
                IconButton(onClick = onToggleEmojiPicker, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (showEmojiPicker) Icons.Filled.Keyboard else Icons.Filled.EmojiEmotions,
                        contentDescription = if (showEmojiPicker) "Keyboard" else "Emoji",
                        modifier = Modifier.size(22.dp),
                        tint = if (showEmojiPicker) PixQTeal else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            // ── Action button with crossfade between mic / send / stop ──
            Surface(
                shape = CircleShape,
                color = actionBgColor,
                shadowElevation = if (canSend || isRecording) 4.dp else 0.dp,
                modifier = Modifier.size(42.dp)
            ) {
                IconButton(onClick = { if (canSend) onSendText() else onStartOrStopVoice() }) {
                    Crossfade(
                        targetState = when {
                            canSend -> "send"
                            isRecording -> "stop"
                            else -> "mic"
                        },
                        animationSpec = tween(200),
                        label = "actionIcon"
                    ) { state ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            when (state) {
                                "send" -> Icon(
                                    Icons.Filled.Send,
                                    contentDescription = "Send",
                                    modifier = Modifier.size(20.dp),
                                    tint = Color.White
                                )
                                "stop" -> Icon(
                                    Icons.Filled.Stop,
                                    contentDescription = "Stop",
                                    modifier = Modifier.size(22.dp),
                                    tint = Color.White
                                )
                                else -> Icon(
                                    Icons.Filled.Mic,
                                    contentDescription = "Voice",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* =============================================================================
   TOP BAR (your existing)
   ============================================================================= */

@Composable
private fun PremiumTopBar(
    title: String,
    friendInitial: String = "?",
    isOnline: Boolean = false,
    isGroup: Boolean = false,
    typingText: String = "",
    onBack: () -> Unit,
    onVideo: () -> Unit,
    onCall: () -> Unit,
    onNudge: () -> Unit,
    onPostDash: () -> Unit = {},
    onToggleDashboards: () -> Unit,
    dashboardsHiddenForThisChat: Boolean,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onSearchChat: () -> Unit,
    onToggleNotifications: () -> Unit,
    notificationsEnabled: Boolean,
    onToggleAppearOffline: () -> Unit,
    appearOffline: Boolean,
    showDashboards: Boolean,
    dashLabels: List<String>,
    selectedDashIndex: Int,
    hasDashNewDot: (Int) -> Boolean,
    onDashSelect: (Int) -> Unit
) {
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val statusTopDp = (statusTopPx.toFloat() / density.density).dp

    var showMoreMenu by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusTopDp)
        ) {
            val iconTint = MaterialTheme.colorScheme.onSurface

            // ── Row: Back + Title + Dropdown ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = iconTint)
                }

                Spacer(Modifier.width(4.dp))

                // Profile circle with initial + online dot
                if (!isGroup) {
                    Box(modifier = Modifier.size(40.dp)) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = PixQTeal.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, PixQTeal.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = friendInitial,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PixQTeal
                                )
                            }
                        }
                        // Green online dot
                        if (isOnline) {
                            Surface(
                                modifier = Modifier
                                    .size(12.dp)
                                    .align(Alignment.BottomEnd),
                                shape = CircleShape,
                                color = Color(0xFF4CAF50),
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.background)
                            ) {}
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedVisibility(visible = typingText.isNotEmpty()) {
                        Text(
                            text = typingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = PixQTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Box {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(
                                Icons.Filled.MoreVert,
                                contentDescription = "More",
                                modifier = Modifier.size(20.dp),
                                tint = iconTint
                            )
                        }
                    }

                    MaterialTheme(
                        colorScheme = MaterialTheme.colorScheme.copy(
                            surface = MaterialTheme.colorScheme.surface,
                            onSurface = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.surface,
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            DropdownMenuItem(
                                text = { Text("Video call") },
                                onClick = { showMoreMenu = false; onVideo() },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Voice call") },
                                onClick = { showMoreMenu = false; onCall() },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Call,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            )
                            Spacer(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(1.dp)
                                    .background(
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                    )
                            )
                            DropdownMenuItem(
                                text = { Text("Search chat") },
                                onClick = { showMoreMenu = false; onSearchChat() },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Nudge") },
                                onClick = { showMoreMenu = false; onNudge() },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Vibration,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Post Dash") },
                                onClick = { showMoreMenu = false; onPostDash() },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Send,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (notificationsEnabled) "Notifications on"
                                        else "Notifications off"
                                    )
                                },
                                onClick = { showMoreMenu = false; onToggleNotifications() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (notificationsEnabled) Icons.Filled.Notifications
                                        else Icons.Filled.NotificationsOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (dashboardsHiddenForThisChat) "Show dashboards"
                                        else "Hide dashboards"
                                    )
                                },
                                onClick = { showMoreMenu = false; onToggleDashboards() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (dashboardsHiddenForThisChat) Icons.Filled.Visibility
                                        else Icons.Filled.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (appearOffline) "Appear online"
                                        else "Appear offline"
                                    )
                                },
                                onClick = { showMoreMenu = false; onToggleAppearOffline() },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (appearOffline) Icons.Filled.Visibility
                                        else Icons.Filled.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            Spacer(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .height(1.dp)
                                    .background(
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                    )
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("Block", color = MaterialTheme.colorScheme.error)
                                },
                                onClick = { showMoreMenu = false; onBlock() },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Block,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text("Report", color = MaterialTheme.colorScheme.error)
                                },
                                onClick = { showMoreMenu = false; onReport() },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.Report,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // ── Dashboard pills (integrated into header) ──
            if (showDashboards) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp)
                ) {
                    val half = (dashLabels.size + 1) / 2
                    val topRow = dashLabels.take(half)
                    val bottomRow = dashLabels.drop(half)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashRow_HomePillExact(
                            topRow, 0, selectedDashIndex, hasDashNewDot, onDashSelect
                        )
                        if (bottomRow.isNotEmpty()) {
                            DashRow_HomePillExact(
                                bottomRow, topRow.size, selectedDashIndex,
                                hasDashNewDot, onDashSelect
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashRow_HomePillExact(
    rowLabels: List<String>,
    offsetIndex: Int,
    selectedIndex: Int,
    hasNewDashAtIndex: (Int) -> Boolean,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rowLabels.forEachIndexed { i, label ->
            val idx = offsetIndex + i
            DashPillExactFromHome(
                label = label,
                selected = idx == selectedIndex,
                hasNewDash = hasNewDashAtIndex(idx),
                onClick = { onSelect(idx) }
            )
        }
    }
}

@Composable
private fun DashPillExactFromHome(
    label: String,
    hasNewDash: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor =
        if (selected) PixQTeal
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)

    val contentColor =
        if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .height(36.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )

            if (hasNewDash) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.onPrimary else PixQTeal)
                )
            }

            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = "Open dash",
                modifier = Modifier.size(18.dp),
                tint = contentColor
            )
        }
    }
}

/* =============================================================================
   DASH VIEWER SHEET — loads real dashes from Firebase
   ============================================================================= */

@Composable
private fun DashboardViewerSheet(
    title: String,
    convoId: String,
    currentUid: String,
    onClose: () -> Unit,
    onEditDash: (DashPost) -> Unit = {}
) {
    var dashes by remember { mutableStateOf<List<DashPost>>(emptyList()) }
    var currentIndex by remember { mutableStateOf(0) }

    DisposableEffect(convoId) {
        val listener = PixQApi.listenDashes(convoId) { posts ->
            dashes = posts
            if (currentIndex >= posts.size) currentIndex = (posts.size - 1).coerceAtLeast(0)
        }
        onDispose { PixQApi.stopListeningDashes(convoId, listener) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfileInitialCircle(text = title)
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleLarge)
            }

            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close")
            }
        }

        if (dashes.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No dashes yet",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val dash = dashes[currentIndex]
            val isMyDash = dash.authorUid == currentUid

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = dash.authorName.ifBlank { "Unknown" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = dash.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 6,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (!dash.imageUrl.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                            ) {
                                AsyncImage(
                                    model = dash.imageUrl,
                                    contentDescription = "Dash image",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Text(
                            text = formatDashTimestamp(dash.timestamp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Bottom row: nav arrows + edit button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (currentIndex > 0) currentIndex-- },
                                enabled = currentIndex > 0
                            ) {
                                Icon(
                                    Icons.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous dash"
                                )
                            }
                            Text(
                                text = "${currentIndex + 1} / ${dashes.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { if (currentIndex < dashes.size - 1) currentIndex++ },
                                enabled = currentIndex < dashes.size - 1
                            ) {
                                Icon(
                                    Icons.Filled.KeyboardArrowRight,
                                    contentDescription = "Next dash"
                                )
                            }
                        }

                        if (isMyDash) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = PixQTeal,
                                shadowElevation = 4.dp,
                                onClick = { onEditDash(dash) }
                            ) {
                                Text(
                                    text = "Edit",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDashTimestamp(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

/* =============================================================================
   MESSAGE BUBBLE (your existing)
   ============================================================================= */

@Composable
private fun MessageBubblePremium(
    message: ChatMessage,
    isPlaying: Boolean,
    playbackPositionSec: Int?,
    onPlayVoice: () -> Unit,
    onStopVoice: () -> Unit,
    onOpenMedia: (Uri) -> Unit,
    onConsumeViewOnce: ((Int) -> Unit)? = null,
    onLongPress: (ChatMessage) -> Unit = {},
    onReactionTapped: (ChatMessage, String) -> Unit = { _, _ -> },
    isFriendOnline: Boolean = false
) {
    if (message.isSystem) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    message.text,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    // ── Deleted message rendering ──
    if (message.isDeleted) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.Block,
                        contentDescription = "Deleted message",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Text(
                        "This message was deleted",
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
        return
    }

    val isPlainText = (message.audioPath == null && message.mediaUri == null)
    if (message.viewOnce && isPlainText) {
        var revealed by remember(message.id) { mutableStateOf(false) }

        if (revealed) {
            LaunchedEffect(message.id) {
                delay(2500)
                onConsumeViewOnce?.invoke(message.id)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            val (bubbleColor, outline) = premiumBubbleColors(fromMe = message.fromMe)

            Surface(
                color = bubbleColor,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, outline),
                modifier = Modifier.clickable { if (!revealed) revealed = true }
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (!revealed) "Tap to view" else message.text,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (!revealed) "👁️ View once" else "Disappearing…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val showAvatar = !message.fromMe
    val avatarText = (message.senderName ?: " ").trim().ifBlank { "?" }.take(1).uppercase()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (showAvatar) {
            Box(modifier = Modifier.size(34.dp)) {
                ProfileInitialCircle(text = avatarText, size = 34.dp)
                if (isFriendOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(12.dp)
                            .background(
                                MaterialTheme.colorScheme.background,
                                CircleShape
                            )
                            .padding(2.dp)
                            .background(
                                Color(0xFF4CAF50),
                                CircleShape
                            )
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
        }

        val (bubbleColor, outline) = premiumBubbleColors(fromMe = message.fromMe)

        if (message.mediaUri != null && message.mediaType != null) {
            val label = when (message.mediaType) {
                ChatMediaType.IMAGE -> "Photo attached"
                ChatMediaType.VIDEO -> "Video attached"
                ChatMediaType.FILE -> "File attached"
            }
            val subtitle = if (message.mediaType == ChatMediaType.FILE)
                (message.mediaName ?: "Tap to open")
            else "Tap to open"

            Surface(
                color = bubbleColor,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, outline),
                modifier = Modifier.clickable { onOpenMedia(message.mediaUri) }
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 270.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(label, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        message.time,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return
        }

        if (message.audioPath != null) {
            val total = message.audioDurationSec ?: 0
            val elapsed = (if (isPlaying && playbackPositionSec != null) playbackPositionSec else 0).coerceAtLeast(0)
            val remaining = (total - elapsed).coerceAtLeast(0)

            val timeChip = when {
                total > 0 && isPlaying -> "${formatDuration(elapsed)} / ${formatDuration(total)}"
                total > 0 -> formatDuration(total)
                else -> "--:--"
            }

            Surface(
                color = bubbleColor,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, outline)
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (isPlaying) onStopVoice() else onPlayVoice() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    Column(Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Voice Pix",
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = timeChip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (message.viewOnce) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "👁️ View once • disappears after playback",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        VoiceWaveformStatic(
                            barColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = message.time,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isPlaying && total > 0) {
                                Text(
                                    text = "-${formatDuration(remaining)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            return
        }

        Column {
            Surface(
                color = bubbleColor,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, outline),
                modifier = Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = { onLongPress(message) }
                )
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    // ── Quoted reply block ──
                    if (message.replyToId != null && message.replyToText != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(32.dp)
                                        .background(PixQTeal, RoundedCornerShape(2.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = message.replyToSenderName ?: "Message",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PixQTeal
                                    )
                                    Text(
                                        text = message.replyToText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    Text(message.text, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(6.dp))

                    // ── Time + delivery ticks ──
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            message.time,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (message.fromMe) {
                            DeliveryTicks(sync = message.sync)
                        }
                    }
                }
            }

            // ── Reaction chips below bubble ──
            if (message.reactions.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                ReactionChips(
                    reactions = message.reactions,
                    onTap = { emoji -> onReactionTapped(message, emoji) }
                )
            }
        }
    }
}

@Composable
private fun premiumBubbleColors(fromMe: Boolean): Pair<Color, Color> {
    val base = MaterialTheme.colorScheme.surface.copy(alpha = PremiumCardAlpha)
    val tint = if (fromMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent
    val bubble = if (fromMe) blend(base, tint) else base
    val outlineAlpha = if (fromMe) 0.22f else 0.14f
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = outlineAlpha)
    return bubble to outline
}

@Composable
private fun ProfileInitialCircle(
    text: String,
    size: Dp = 36.dp
) {
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text.take(1).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AttachDialog(
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onTakeVideo: () -> Unit,
    onPickPhoto: () -> Unit,
    onPickVideo: () -> Unit,
    onPickFile: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Attach") },
        text = { Text("Take something now, or pick from your phone.") },
        confirmButton = {
            Column {
                TextButton(onClick = onTakePhoto) { Text("Take photo") }
                TextButton(onClick = onTakeVideo) { Text("Take video") }
                TextButton(onClick = onPickPhoto) { Text("Choose photo") }
                TextButton(onClick = onPickVideo) { Text("Choose video") }
                TextButton(onClick = onPickFile) { Text("Choose file") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun VoiceWaveformStatic(barColor: Color) {
    val bars = listOf(6, 10, 14, 18, 14, 10, 6)
    Row(verticalAlignment = Alignment.CenterVertically) {
        bars.forEachIndexed { i, h ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((h * 2).dp)
                    .background(barColor)
            )
            if (i != bars.lastIndex) Spacer(Modifier.width(3.dp))
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val m = s / 60
    val sec = s % 60
    return String.format("%d:%02d", m, sec)
}

private fun getDisplayNameForUri(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            c.moveToFirst()
            if (idx >= 0) c.getString(idx) else null
        }
    }.getOrNull()
}

private fun openAttachment(context: Context, uri: Uri) {
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime ?: "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No app found to open this", Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
        Toast.makeText(context, "Could not open attachment", Toast.LENGTH_SHORT).show()
    }
}

private fun handleTakePhotoResult(context: Context, res: ActivityResult): Uri? {
    if (res.resultCode != Activity.RESULT_OK) return null
    val data = res.data ?: return null
    val bmp = data.extras?.get("data") as? android.graphics.Bitmap ?: return null

    return try {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "pixq_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null

        context.contentResolver.openOutputStream(uri)?.use { out ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out)
        }
        uri
    } catch (_: Exception) {
        null
    }
}

private fun triggerNudge(context: Context) {
    try {
        val vibrator = if (android.os.Build.VERSION.SDK_INT >= 31) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (android.os.Build.VERSION.SDK_INT >= 26) {
            vibrator.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(250)
        }
    } catch (_: Exception) {
    }

    try {
        val mp = MediaPlayer.create(context, R.raw.pixq_nudge)
        mp.setOnCompletionListener { player -> player.release() }
        mp.start()
    } catch (_: Exception) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
            tg.release()
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun ReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Report") },
        text = {
            Column {
                Text("What happened? (Optional)")
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(12.dp)) {
                        BasicTextField(
                            value = details,
                            onValueChange = { details = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSubmit(details.trim()) }) { Text("Submit") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun BlockDialog(
    isGroup: Boolean,
    participants: List<String>,
    onDismiss: () -> Unit,
    onBlock: (List<String>) -> Unit
) {
    if (!isGroup) {
        // 1-on-1: simple confirm dialog
        val name = participants.firstOrNull() ?: "this user"
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Block $name?") },
            text = {
                Text(
                    "They won\u2019t be able to send you messages or see when you\u2019re online.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { onBlock(listOf(name)) }) {
                    Text("Block", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
        )
    } else {
        // Group: mini chat-bar cards with circle selector (matches HomeScreen delete mode)
        val selected = remember { mutableStateMapOf<Int, Boolean>() }
        val anySelected = selected.values.any { it }

        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(max = 220.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Block members",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        "Select who to block:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    participants.forEachIndexed { idx, name ->
                        val isSelected = selected[idx] == true

                        Surface(
                            modifier = Modifier
                                .widthIn(max = 150.dp)
                                .clickable { selected[idx] = !isSelected },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BlockCircleSelector(
                                    selected = isSelected,
                                    onToggle = { selected[idx] = !isSelected }
                                )

                                Spacer(Modifier.width(8.dp))

                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(Modifier.width(4.dp))
                        TextButton(
                            onClick = {
                                val blocked = participants.filterIndexed { idx, _ ->
                                    selected[idx] == true
                                }
                                onBlock(blocked)
                            },
                            enabled = anySelected
                        ) {
                            Text(
                                "Block",
                                color = if (anySelected) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockCircleSelector(
    selected: Boolean,
    onToggle: () -> Unit
) {
    val outerSize = 22.dp
    val dotSize = 12.dp
    val cleanGrey = Color(0xFFE1E5EA)

    Surface(
        modifier = Modifier
            .size(outerSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onToggle() },
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 5.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIntoCanvas { drawCircle(color = cleanGrey) }
            }

            if (selected) {
                Surface(
                    modifier = Modifier.size(dotSize),
                    shape = CircleShape,
                    color = PixQTeal,
                    shadowElevation = 3.dp
                ) {}
            }
        }
    }
}

@Composable
private fun SearchChatDialog(
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Search chat") },
        text = {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(12.dp)) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        cursorBrush = SolidColor(PixQTeal),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        decorationBox = { inner ->
                            if (query.isBlank()) {
                                Text(
                                    "Enter keyword\u2026",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                )
                            }
                            inner()
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (query.isNotBlank()) onSearch(query.trim()) },
                enabled = query.isNotBlank()
            ) {
                Text("Search", color = if (query.isNotBlank()) PixQTeal else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/* =============================================================================
   DELIVERY TICKS
   ============================================================================= */

@Composable
private fun DeliveryTicks(sync: MessageSync) {
    val (icon, tint) = when (sync) {
        MessageSync.PENDING -> Icons.Filled.Schedule to MaterialTheme.colorScheme.onSurfaceVariant
        MessageSync.SENT -> Icons.Filled.Check to MaterialTheme.colorScheme.onSurfaceVariant
        MessageSync.DELIVERED -> Icons.Filled.DoneAll to MaterialTheme.colorScheme.onSurfaceVariant
        MessageSync.READ -> Icons.Filled.DoneAll to PixQTeal
        MessageSync.FAILED -> Icons.Filled.ErrorOutline to Color(0xFFE53935)
    }
    Icon(
        imageVector = icon,
        contentDescription = sync.name,
        modifier = Modifier.size(16.dp),
        tint = tint
    )
}

/* =============================================================================
   REACTION CHIPS
   ============================================================================= */

@Composable
private fun ReactionChips(
    reactions: List<MessageReaction>,
    onTap: (String) -> Unit
) {
    val grouped = reactions.groupBy { it.emoji }
        .map { (emoji, list) -> emoji to list.size }

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        grouped.forEach { (emoji, count) ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onTap(emoji) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(emoji, fontSize = 14.sp)
                    if (count > 1) {
                        Text(
                            count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/* =============================================================================
   MESSAGE ACTION OVERLAY (long-press menu)
   ============================================================================= */

@Composable
private fun MessageActionOverlay(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onReaction: (String) -> Unit,
    onReply: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: (() -> Unit)?
) {
    var confirmAction by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (confirmAction != null) {
                    // Confirmation view
                    Text(
                        text = if (confirmAction == "everyone") "Delete for everyone?"
                               else "Delete this message?",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { confirmAction = null }) { Text("Cancel") }
                        TextButton(onClick = {
                            if (confirmAction == "everyone") onDeleteForEveryone?.invoke()
                            else onDeleteForMe()
                            onDismiss()
                        }) { Text("Delete", color = Color(0xFFE53935)) }
                    }
                } else {
                    // ── Reaction row ──
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val emojis = listOf("\uD83D\uDC4D", "❤\uFE0F", "\uD83D\uDE02", "\uD83D\uDE2E", "\uD83D\uDE22", "\uD83D\uDD25")
                        emojis.forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onReaction(emoji)
                                        onDismiss()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text(emoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Spacer(
                        Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                    )
                    Spacer(Modifier.height(4.dp))

                    // ── Reply ──
                    DropdownMenuItem(
                        text = { Text("Reply") },
                        onClick = { onReply(); onDismiss() },
                        leadingIcon = { Icon(Icons.Filled.Reply, contentDescription = "Reply", tint = PixQTeal) }
                    )

                    // ── Delete for me ──
                    DropdownMenuItem(
                        text = { Text("Delete for me") },
                        onClick = { confirmAction = "me" },
                        leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = "Delete for me", tint = Color(0xFFE53935)) }
                    )

                    // ── Delete for everyone (own messages only) ──
                    if (onDeleteForEveryone != null) {
                        DropdownMenuItem(
                            text = { Text("Delete for everyone", color = Color(0xFFE53935)) },
                            onClick = { confirmAction = "everyone" },
                            leadingIcon = { Icon(Icons.Filled.DeleteForever, contentDescription = "Delete for everyone", tint = Color(0xFFE53935)) }
                        )
                    }
                }
            }
        }
    }
}

/* =============================================================================
   EMOJI PICKER PANEL
   ============================================================================= */

private val EMOJI_CATEGORIES = mapOf(
    "Smileys" to listOf("😀","😃","😄","😁","😆","😅","🤣","😂","🙂","🙃","😉","😊","😇","🥰","😍","🤩","😘","😗","😚","😙","😋","😛","😜","🤪","😝","🤑","🤗","🤭","🤫","🤔","🤐","🤨","😐","😑","😶","😏","😒","🙄","😬","😌","😔","😪","😴","😷","🤒","🤕","🤢","🤮","🥵","🥶","🥴","😵","🤯","🤠","🥳","😎","🤓","🧐"),
    "People" to listOf("👋","🤚","✋","🖖","👌","🤌","🤏","✌\uFE0F","🤞","🤟","🤘","🤙","👈","👉","👆","👇","👍","👎","✊","👊","🤛","🤜","👏","🙌","👐","🤲","🤝","🙏"),
    "Hearts" to listOf("❤\uFE0F","🧡","💛","💚","💙","💜","🖤","🤍","🤎","💔","💕","💞","💓","💗","💖","💝","💘","💟"),
    "Animals" to listOf("🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐮","🐷","🐸","🐵","🐔","🐧","🐦","🦆","🦅","🦉","🐺","🐴","🦄","🐝","🦋","🐌","🐞","🐜","🐢","🐍","🐙"),
    "Food" to listOf("🍎","🍐","🍊","🍋","🍌","🍉","🍇","🍓","🍈","🍒","🍑","🥭","🍍","🥥","🥝","🍅","🍆","🥑","🥦","🥒","🌶\uFE0F","🌽","🥕","🥔","🍞","🧀","🍳","🥞","🥓","🍔","🍟","🍕","🌭","🌮","🌯"),
    "Activities" to listOf("⚽","🏀","🏈","⚾","🎾","🏐","🏉","🎱","🏓","🏸","🥊","🥋","🎽","⛷\uFE0F","🏂","🏋\uFE0F","🤸","🤼","🤽","🤾","🤺","🏄","🚴","🚣","🧘")
)

@Composable
private fun EmojiPickerPanel(
    onEmojiSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(EMOJI_CATEGORIES.keys.first()) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                EMOJI_CATEGORIES.keys.forEach { category ->
                    val isSelected = category == selectedCategory
                    TextButton(onClick = { selectedCategory = category }) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) PixQTeal else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            val emojis = EMOJI_CATEGORIES[selectedCategory] ?: emptyList()
            LazyVerticalGrid(
                columns = GridCells.Fixed(8),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentPadding = PaddingValues(4.dp)
            ) {
                items(emojis.size) { index ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onEmojiSelected(emojis[index]) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emojis[index], fontSize = 24.sp)
                    }
                }
            }
        }
    }
}

/* =============================================================================
   HELPERS
   ============================================================================= */

private fun blend(base: Color, overlay: Color): Color {
    val a = overlay.alpha
    val r = (overlay.red * a) + (base.red * (1f - a))
    val g = (overlay.green * a) + (base.green * (1f - a))
    val b = (overlay.blue * a) + (base.blue * (1f - a))
    return Color(r, g, b, 1f)
}

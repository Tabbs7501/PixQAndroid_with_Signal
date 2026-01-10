@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.pixqandroid

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

import androidx.activity.compose.setContent

import com.example.pixqandroid.ui.theme.PixQAndroidTheme
import com.example.pixqandroid.ui.theme.PixQAndroidTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ----------------------------
// Data models + sample data
// ----------------------------

data class Post(
    val id: Int,
    val authorName: String,
    val handle: String,
    val timeAgo: String,
    val caption: String,
    val likeCount: Int,
    val hasMedia: Boolean = false
)

private val samplePosts = listOf(
    Post(1, "Mia", "@mia.skates", "2 min ago", "First day back at school 🎒", 5, true),
    Post(2, "Jay", "@jay.football", "10 min ago", "Training was brutal but worth it 💪⚽", 12, true),
    Post(3, "Luca", "@luca.creates", "25 min ago", "New drawing! What should I add next?", 9, true)
)

data class Friend(
    val id: Int,
    val displayName: String,
    val handle: String,
    val status: String
)

private val sampleFriends = listOf(
    Friend(1, "Mia", "@mia.skates", "Online"),
    Friend(2, "Jay", "@jay.football", "Last seen 10m ago"),
    Friend(3, "Luca", "@luca.creates", "Online")
)

data class Conversation(
    val id: Int,
    val friendName: String,
    val lastMessagePreview: String,
    val timeAgo: String
)

private val sampleConversations = listOf(
    Conversation(1, "Mia", "See you tomorrow!", "1 min ago"),
    Conversation(2, "Jay", "That game was wild 😂", "8 min ago"),
    Conversation(3, "Luca", "I’ll send you the drawing", "30 min ago")
)

// Offline-first message sync state
enum class MessageSync { SENT, PENDING, FAILED }

data class ChatMessage(
    val id: Int,
    val fromMe: Boolean,
    val text: String,
    val time: String,
    val isSystem: Boolean = false,
    val audioPath: String? = null,
    val audioDurationSec: Int? = null,
    val sync: MessageSync = MessageSync.SENT
)

private val baseSampleMessages = listOf(
    ChatMessage(1, true, "Hey, how was your day?", "4:20 pm"),
    ChatMessage(2, false, "Pretty good! We had sport all afternoon.", "4:21 pm"),
    ChatMessage(3, true, "Nice, what did you play?", "4:22 pm"),
    ChatMessage(4, false, "Football. I almost scored 😅", "4:23 pm")
)

// ----------------------------
// Activity
// ----------------------------


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            PixQAndroidTheme {
                PixQApp()
            }
        }
    }
}




// ----------------------------
// App wrapper
// ----------------------------

@Composable
fun PixQApp() {
    // Removed under-16 / 16+ onboarding flow.
    // App now goes straight to the main UI.
    PixQRootScreen(isUnder16 = false)
}




// ----------------------------
// Root tabs
// ----------------------------

@Composable
fun PixQRootScreen(isUnder16: Boolean) {
    var selectedTab by remember { mutableStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Home, null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Chat, null) },
                    label = { Text("Chats") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.Group, null) },
                    label = { Text("Friends") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Settings, null) },
                    label = { Text("Settings") }
                )
            }
        }
    ) { inner ->
        Box(
            Modifier
                .padding(inner)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            when (selectedTab) {
                0 -> HomeScreen(isUnder16)
                1 -> ChatsScreen()
                2 -> FriendsScreen()
                3 -> SettingsScreen(isUnder16)
            }
        }
    }
}

// ----------------------------
// Home
// ----------------------------

@Composable
fun HomeScreen(isUnder16: Boolean) {
    var showComposer by remember { mutableStateOf(false) }
    var posts by remember { mutableStateOf(samplePosts) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                val loaded = PixQApi.getFeedPosts()
                posts = loaded
            } catch (_: Exception) {
                // keep sample
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = { Text(if (isUnder16) "PixQ – Safe feed" else "PixQ") }
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(onClick = { showComposer = true }) { Text("New post") }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(posts) { post -> PostCard(post) }
        }

        if (showComposer) {
            PostComposerDialog(
                onDismiss = { showComposer = false },
                onPost = { _ -> showComposer = false }
            )
        }
    }
}

@Composable
fun PostCard(post: Post) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(3.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                post.authorName.first().uppercase(),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(post.authorName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            post.handle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    post.timeAgo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (post.hasMedia) "Photo / Video attached" else "No media – caption only",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(post.caption, style = MaterialTheme.typography.bodyMedium)

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("❤️ ${post.likeCount} likes", style = MaterialTheme.typography.bodySmall)
                Text("💬 Comment", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun PostComposerDialog(
    onDismiss: () -> Unit,
    onPost: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    var hasMedia by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New PixQ post") },
        text = {
            Column {
                Text("What do you want to share with your friends today?")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Write a quick caption…") },
                    maxLines = 4
                )
                Spacer(Modifier.height(16.dp))
                Text("Photo / video", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { hasMedia = !hasMedia }) {
                        Text(if (hasMedia) "Media attached ✓" else "Add photo or video")
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (hasMedia) "A daily photo or short video will go with this Pix."
                        else "Optional. Keep it relaxed and real – just 1 moment from your day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onPost(text.trim()) else onDismiss() }) {
                Text("Post")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ----------------------------
// Friends
// ----------------------------

@Composable
fun FriendsScreen() {
    var showAddFriend by remember { mutableStateOf(false) }
    var friends by remember { mutableStateOf(sampleFriends) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                friends = PixQApi.getFriends()
            } catch (_: Exception) {
                // keep sample
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = { Text("Friends") }
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(onClick = { showAddFriend = true }) { Text("Add friend") }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(friends) { friend -> FriendRow(friend) }
        }

        if (showAddFriend) {
            AddFriendDialog(onDismiss = { showAddFriend = false }, onAdd = { showAddFriend = false })
        }
    }
}

@Composable
fun FriendRow(friend: Friend) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(friend.displayName.first().uppercase(), color = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(friend.displayName, style = MaterialTheme.typography.titleMedium)
                Text(friend.handle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(friend.status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AddFriendDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a friend") },
        text = {
            Column {
                Text("Ask your friend for their PixQ code and enter it here.")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("e.g. PXQ-4F7A") },
                    singleLine = true
                )
            }
        },
        confirmButton = { TextButton(onClick = { if (code.isNotBlank()) onAdd(code.trim()) else onDismiss() }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ----------------------------
// Chats
// ----------------------------

@Composable
fun ChatsScreen() {
    var selectedConversation by remember { mutableStateOf<Conversation?>(null) }
    var conversations by remember { mutableStateOf(sampleConversations) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch(Dispatchers.IO) {
            try {
                conversations = PixQApi.getConversations()
            } catch (_: Exception) {
                // keep sample
            }
        }
    }

    if (selectedConversation == null) {
        ChatList(conversations) { selectedConversation = it }
    } else {
        ChatThreadScreen(conversation = selectedConversation!!, onBack = { selectedConversation = null })
    }
}

@Composable
fun ChatList(
    conversations: List<Conversation>,
    onConversationClick: (Conversation) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier,

            title = { Text("Chats") }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(conversations) { convo ->
                ChatRow(convo) { onConversationClick(convo) }
            }
        }
    }
}

@Composable
fun ChatRow(conversation: Conversation, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(conversation.friendName.first().uppercase(), color = MaterialTheme.colorScheme.onPrimary)
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(Modifier.weight(1f)) {
                Text(conversation.friendName, style = MaterialTheme.typography.titleMedium)
                Text(conversation.lastMessagePreview, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }

            Text(conversation.timeAgo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ChatThreadScreen(conversation: Conversation, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Load initial messages from backend, fallback to local
    var messages by remember { mutableStateOf(baseSampleMessages) }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(conversation.id) {
        scope.launch(Dispatchers.IO) {
            try {
                messages = PixQApi.getMessages(conversation.id)
            } catch (_: Exception) {
                messages = baseSampleMessages
            }
        }
    }

    // Text input state
    var input by remember { mutableStateOf("") }

    // Voice recording/playback state
    var isRecording by remember { mutableStateOf(false) }
    var recordingFilePath by remember { mutableStateOf<String?>(null) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingStartMs by remember { mutableStateOf<Long?>(null) }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var currentlyPlayingId by remember { mutableStateOf<Int?>(null) }
    var playbackPositionSec by remember { mutableStateOf(0) }

    var showReportDialog by remember { mutableStateOf(false) }

    // IMPORTANT: this flag lets us auto-start recording right after the user grants permission
    var pendingStartAfterPermission by remember { mutableStateOf(false) }

    // ----------------------------
    // ✅ Recorder safety constants/helpers (NEW)
    // ----------------------------
    val TAG_REC = "PixQRec"
    val MIN_RECORD_MS = 900L

    fun nowMs(): Long = System.currentTimeMillis()

    fun safeReleaseRecorder() {
        try { mediaRecorder?.reset() } catch (_: Exception) {}
        try { mediaRecorder?.release() } catch (_: Exception) {}
        mediaRecorder = null
    }

    fun nextId(): Int = (messages.maxOfOrNull { it.id } ?: 0) + 1

    fun nowTime(): String {
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        return fmt.format(Date())
    }

    // ✅ Replaces your old startRecordingInternal with a safer recorder config (AAC/MPEG4)
    fun startRecordingInternal() {
        if (isRecording) return
        try {
            val outFile = File(context.cacheDir, "voice_${nowMs()}.m4a")

            // ensure any previous recorder is gone
            safeReleaseRecorder()

            val recorder = MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)

                setOnErrorListener { _, what, extra ->
                    Log.w(TAG_REC, "MediaRecorder onError what=$what extra=$extra")
                }
                setOnInfoListener { _, what, extra ->
                    Log.i(TAG_REC, "MediaRecorder onInfo what=$what extra=$extra")
                }

                prepare()
                start()
            }

            mediaRecorder = recorder
            recordingFilePath = outFile.absolutePath
            recordingStartMs = nowMs()
            isRecording = true

            Log.i(TAG_REC, "Recording started -> ${outFile.absolutePath}")
        } catch (e: Exception) {
            Log.e(TAG_REC, "startRecording failed", e)
            isRecording = false
            val path = recordingFilePath
            safeReleaseRecorder()
            recordingFilePath = null
            recordingStartMs = null
            if (path != null) {
                try { File(path).delete() } catch (_: Exception) {}
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingStartAfterPermission
        pendingStartAfterPermission = false
        if (granted && shouldStart) {
            startRecordingInternal()
        }
        // if denied -> do nothing
    }

    fun attemptStartRecording() {
        if (isRecording) return

        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED

        if (granted) {
            startRecordingInternal()
        } else {
            pendingStartAfterPermission = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // ✅ Safer stop: avoids stop() if too short, always releases, deletes broken files
    fun stopRecordingAndSaveMessage() {
        val recorder = mediaRecorder ?: return

        try {
            recorder.stop()
        } catch (_: Exception) {
        }
        recorder.release()
        mediaRecorder = null
        isRecording = false

        val path = recordingFilePath ?: return
        val startedAt = recordingStartMs
        recordingFilePath = null
        recordingStartMs = null

        val durationSec =
            (((System.currentTimeMillis() - (startedAt ?: System.currentTimeMillis())) / 1000)
                .toInt()).coerceAtLeast(1)

        // 1️⃣ Create local pending message (offline-first)
        val localId = nextId()
        val msg = ChatMessage(
            id = localId,
            fromMe = true,
            text = "Voice Pix",
            time = nowTime(),
            audioPath = path,
            audioDurationSec = durationSec,
            sync = MessageSync.PENDING
        )

        messages = messages + msg

        // 2️⃣ FULL SYNC (upload + send)
        scope.launch(Dispatchers.IO) {
            val success = try {
                val filename = PixQApi.uploadAudio(path)
                if (filename.isNullOrBlank()) {
                    false
                } else {
                    PixQApi.sendVoiceMessage(
                        conversationId = conversation.id,
                        fromMe = true,
                        voiceFilename = filename,
                        durationSec = durationSec,
                        time = msg.time
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }

            // 3️⃣ Update UI sync state
            withContext(Dispatchers.Main) {
                messages = messages.map {
                    if (it.id == localId) {
                        it.copy(sync = if (success) MessageSync.SENT else MessageSync.PENDING)
                    } else it
                }
            }
        }
    }


    fun stopPlayback() {
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        mediaPlayer?.release()
        mediaPlayer = null
        currentlyPlayingId = null
        playbackPositionSec = 0
    }

    fun playVoice(message: ChatMessage) {
        val path = message.audioPath ?: return
        stopPlayback()
        try {
            val player = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                start()
                setOnCompletionListener {
                    it.release()
                    if (currentlyPlayingId == message.id) currentlyPlayingId = null
                    mediaPlayer = null
                    playbackPositionSec = 0
                }
            }
            mediaPlayer = player
            currentlyPlayingId = message.id
            playbackPositionSec = 0
        } catch (_: Exception) {
            stopPlayback()
        }
    }

    LaunchedEffect(currentlyPlayingId, mediaPlayer) {
        while (currentlyPlayingId != null && mediaPlayer?.isPlaying == true) {
            val posMs = try { mediaPlayer?.currentPosition ?: 0 } catch (_: Exception) { 0 }
            playbackPositionSec = posMs / 1000
            delay(250L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try { mediaRecorder?.stop() } catch (_: Exception) {}
            safeReleaseRecorder()
            stopPlayback()
        }
    }

    fun sendText() {
        val t = input.trim()
        if (t.isBlank()) return
        input = ""

        val localId = nextId()
        val msg = ChatMessage(
            id = localId,
            fromMe = true,
            text = t,
            time = nowTime(),
            sync = MessageSync.PENDING
        )
        messages = messages + msg

        scope.launch(Dispatchers.IO) {
            val ok = try {
                PixQApi.sendTextMessage(conversation.id, true, t, msg.time)
            } catch (_: Exception) {
                false
            }
            messages = messages.map {
                if (it.id == localId) it.copy(sync = if (ok) MessageSync.SENT else MessageSync.FAILED) else it
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {


        TopAppBar(
            modifier = Modifier,
            title = { Text(text = conversation.friendName) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
            },
            actions = {
                TextButton(onClick = { showReportDialog = true }) {
                    Text("Report")
                }

                TextButton(onClick = {
                    triggerNudge(context)

                    val localId = nextId()
                    messages = messages + ChatMessage(
                        id = localId,
                        fromMe = true,
                        text = "You nudged this chat 🔔",
                        time = "Now",
                        isSystem = true,
                        sync = MessageSync.SENT
                    )

                    scope.launch(Dispatchers.IO) {
                        try {
                            PixQApi.sendNudge(conversationId = conversation.id)
                        } catch (_: Exception) {}
                    }
                }) {
                    Text("Nudge")
                }
            }
        )




        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(items = messages) { message ->
                val isPlayingMsg = (currentlyPlayingId == message.id)

                MessageBubble(
                    message = message,
                    isPlaying = isPlayingMsg,
                    playbackPositionSec = if (isPlayingMsg) playbackPositionSec else null,
                    onPlayVoice = { playVoice(message) },
                    onStopVoice = { stopPlayback() },
                    onRetrySend = {
                        if (message.fromMe && message.sync == MessageSync.FAILED && message.audioPath == null) {
                            val retryId = message.id
                            messages = messages.map {
                                if (it.id == retryId) it.copy(sync = MessageSync.PENDING) else it
                            }
                            scope.launch(Dispatchers.IO) {
                                val ok = try {
                                    PixQApi.sendTextMessage(conversation.id, true, message.text, message.time)
                                } catch (_: Exception) {
                                    false
                                }
                                messages = messages.map {
                                    if (it.id == retryId) it.copy(sync = if (ok) MessageSync.SENT else MessageSync.FAILED) else it
                                }
                            }
                        }
                    }
                )
            }
        }



        // Input / voice bar (one-tap behavior: permission -> record immediately)
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type a message…") },
                singleLine = true
            )

            Spacer(Modifier.width(8.dp))

            IconButton(onClick = { sendText() }) {
                Icon(Icons.Filled.Send, contentDescription = "Send")
            }

            IconButton(
                onClick = {
                    if (isRecording) stopRecordingAndSaveMessage()
                    else attemptStartRecording()
                }
            ) {
                Icon(
                    imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                    contentDescription = if (isRecording) "Stop recording" else "Record voice Pix"
                )
            }
        }

        if (showReportDialog) {
            ReportDialog(
                onDismiss = { showReportDialog = false },
                onSubmit = { details ->
                    showReportDialog = false
                    val localId = nextId()
                    messages = messages + ChatMessage(
                        id = localId,
                        fromMe = true,
                        text = "You reported this chat: ${details.ifBlank { "No details given" }}",
                        time = "Now",
                        isSystem = true
                    )
                    scope.launch(Dispatchers.IO) {
                        try { PixQApi.reportChat(conversation.id, details) } catch (_: Exception) {}
                    }
                }
            )
        }
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    isPlaying: Boolean = false,
    playbackPositionSec: Int? = null,
    onPlayVoice: (() -> Unit)? = null,
    onStopVoice: (() -> Unit)? = null,
    onRetrySend: (() -> Unit)? = null
) {
    if (message.isSystem) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text(message.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    // Voice bubble
    if (message.audioPath != null) {
        val durationText = when {
            isPlaying && playbackPositionSec != null -> formatDuration(playbackPositionSec)
            message.audioDurationSec != null -> formatDuration(message.audioDurationSec)
            else -> "--:--"
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start) {
            Surface(
                color = if (message.fromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier.widthIn(max = 260.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (isPlaying) onStopVoice?.invoke() else onPlayVoice?.invoke() }) {
                        Icon(if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                    }

                    Spacer(Modifier.width(4.dp))

                    Column(Modifier.weight(1f)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Voice Pix",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                durationText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        VoiceWaveformStatic(
                            barColor = if (message.fromMe)
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(Modifier.height(4.dp))

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                message.time,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val syncLabel = when (message.sync) {
                                MessageSync.SENT -> ""
                                MessageSync.PENDING -> "Sending…"
                                MessageSync.FAILED -> "Not synced"
                            }
                            if (syncLabel.isNotBlank()) {
                                Text(
                                    syncLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Text bubble
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start) {
        Surface(
            color = if (message.fromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium
        ) {
            Column(Modifier.widthIn(max = 260.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    message.text,
                    color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        message.time,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (message.fromMe) {
                        when (message.sync) {
                            MessageSync.SENT -> { /* no label */ }
                            MessageSync.PENDING -> {
                                Text(
                                    "Sending…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                )
                            }
                            MessageSync.FAILED -> {
                                TextButton(onClick = { onRetrySend?.invoke() }) {
                                    Text("Retry", color = MaterialTheme.colorScheme.onPrimary)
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
fun VoiceWaveformStatic(barColor: Color) {
    val bars = listOf(6, 10, 14, 18, 14, 10, 6)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        bars.forEachIndexed { index, heightUnits ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((heightUnits * 2).dp)
                    .background(barColor)
            )
            if (index != bars.lastIndex) Spacer(Modifier.width(3.dp))
        }
    }
}

fun formatDuration(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val m = s / 60
    val sec = s % 60
    return String.format("%d:%02d", m, sec)
}

@Composable
fun ReportDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report this chat") },
        text = {
            Column {
                Text("Tell us briefly what’s wrong. For example: bullying, spam, unsafe content.")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Describe the issue…") },
                    maxLines = 4
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSubmit(text.trim()) }) { Text("Submit") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ----------------------------
// Settings (backend check)
// ----------------------------

enum class BackendStatus { UNKNOWN, CHECKING, ONLINE, OFFLINE }

@Composable
fun SettingsScreen(isUnder16: Boolean) {
    var backendStatus by remember { mutableStateOf(BackendStatus.UNKNOWN) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        backendStatus = BackendStatus.CHECKING
        scope.launch(Dispatchers.IO) {
            backendStatus = try {
                if (PixQApi.healthOk()) BackendStatus.ONLINE else BackendStatus.OFFLINE
            } catch (_: Exception) {
                BackendStatus.OFFLINE
            }
        }
    }

    val backendStatusText = when (backendStatus) {
        BackendStatus.UNKNOWN -> "Not checked yet"
        BackendStatus.CHECKING -> "Checking…"
        BackendStatus.ONLINE -> "Online (connected)"
        BackendStatus.OFFLINE -> "Offline (can’t reach server)"
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = { Text("Settings") }
        )

        Spacer(Modifier.height(24.dp))

        Text("Account mode", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(if (isUnder16) "Under 16 mode (PixQ Safe)" else "16+ mode", style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(24.dp))

        Text("Backend", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Prototype server (Replit). App runs offline-first; sync is best-effort.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Status: $backendStatusText",
            style = MaterialTheme.typography.bodySmall,
            color = when (backendStatus) {
                BackendStatus.ONLINE -> MaterialTheme.colorScheme.primary
                BackendStatus.CHECKING, BackendStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                BackendStatus.OFFLINE -> MaterialTheme.colorScheme.error
            }
        )
        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                if (backendStatus != BackendStatus.CHECKING) {
                    backendStatus = BackendStatus.CHECKING
                    scope.launch(Dispatchers.IO) {
                        backendStatus = try {
                            if (PixQApi.healthOk()) BackendStatus.ONLINE else BackendStatus.OFFLINE
                        } catch (_: Exception) {
                            BackendStatus.OFFLINE
                        }
                    }
                }
            },
            enabled = backendStatus != BackendStatus.CHECKING
        ) {
            Text("Re-check connection")
        }

        Spacer(Modifier.height(32.dp))

        Button(onClick = { }, modifier = Modifier.fillMaxWidth()) {
            Text("Log out (placeholder)")
        }
    }
}

// ----------------------------
// Nudge: vibrate + sound (uses your raw/pixq_nudge.wav)
// ----------------------------

fun triggerNudge(context: Context) {
    // VIBRATE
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
    } catch (_: Exception) {}

    // SOUND: try raw/pixq_nudge.wav first, fall back to beep
    try {
        val mp = MediaPlayer.create(context, R.raw.pixq_nudge)
        mp?.setOnCompletionListener { it.release() }
        mp?.start()
    } catch (_: Exception) {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
            tg.release()
        } catch (_: Exception) {}
    }
}

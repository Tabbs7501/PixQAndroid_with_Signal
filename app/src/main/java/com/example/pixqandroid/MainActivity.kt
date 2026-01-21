@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.pixqandroid

import com.example.pixqandroid.data.chat.PlaceholderChatRepository

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.net.Uri
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.pixqandroid.ui.theme.PixQAndroidTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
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

data class Participant(
    val id: Int,
    val displayName: String
)

data class Conversation(
    val id: Int,
    val friendName: String,
    val lastMessagePreview: String,
    val timeAgo: String,
    val isGroup: Boolean = false,
    val title: String? = null,
    val participants: List<Participant> = emptyList()
) {
    fun displayTitle(): String = if (isGroup) title ?: "Group chat" else friendName
}

private val sampleConversations = listOf(
    Conversation(id = 1, friendName = "Mia", lastMessagePreview = "See you tomorrow!", timeAgo = "1 min ago"),
    Conversation(id = 2, friendName = "Jay", lastMessagePreview = "That game was wild 😅", timeAgo = "8 min ago"),
    Conversation(id = 3, friendName = "Luca", lastMessagePreview = "I’ll send you the drawing", timeAgo = "30 min ago"),
    Conversation(
        id = 4,
        friendName = "Group",
        lastMessagePreview = "Priya: what time are we meeting?",
        timeAgo = "2 min ago",
        isGroup = true,
        title = "Weekend Plans",
        participants = listOf(
            Participant(id = 1, displayName = "Mia"),
            Participant(id = 2, displayName = "Jay"),
            Participant(id = 3, displayName = "Luca"),
            Participant(id = 4, displayName = "Priya")
        )
    )
)

// Offline-first message sync state
enum class MessageSync { SENT, PENDING, FAILED }

// Chat media type (for 1:1 + group attachments)
enum class ChatMediaType { IMAGE, VIDEO, FILE }

// ✅ Local-only app settings (minimal, no DataStore yet)
object PixQSettings {
    // When enabled, newly sent messages are view-once
    var disappearingMessagesEnabled by mutableStateOf(false)
}

data class ChatMessage(
    val id: Int,
    val fromMe: Boolean,
    val text: String,
    val time: String,
    val isSystem: Boolean = false,
    val audioPath: String? = null,          // local file path for playback
    val audioDurationSec: Int? = null,
    val sync: MessageSync = MessageSync.SENT,
    val senderId: Int? = null,
    val senderName: String? = null,

    // ✅ photo/video/file attachments (local-only for now)
    val mediaUri: Uri? = null,
    val mediaType: ChatMediaType? = null,
    val mediaName: String? = null,

    // ✅ view-once flag (local-only for now)
    val viewOnce: Boolean = false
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
            PixQAndroidTheme { PixQApp() }
        }
    }
}

// ----------------------------
// App wrapper
// ----------------------------
private fun ensureUserProfile() {
    val user = FirebaseAuth.getInstance().currentUser ?: return
    val uid = user.uid

    val displayName =
        user.email?.substringBefore("@")
            ?: "User-" + uid.take(4)

    val usersRef = FirebaseDatabase.getInstance().getReference("users").child(uid)
    usersRef.child("displayName").setValue(displayName)
}

@Composable
fun PixQApp() {
    PixQRootScreen()
}

// ----------------------------
// Root tabs
// ----------------------------

@Composable
fun PixQRootScreen() {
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
        ) {
            when (selectedTab) {
                0 -> HomeScreen()
                1 -> ChatsScreen()
                2 -> FriendsScreen()
                3 -> SettingsScreen()
            }
        }
    }
}

// ----------------------------
// Home
// ----------------------------

@Composable
fun HomeScreen() {
    var showComposer by remember { mutableStateOf(false) }
    var posts by remember { mutableStateOf(samplePosts) }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = { Text("PixQ") }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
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
                onPost = { _ ->
                    showComposer = false
                }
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
                            Text(post.authorName.first().uppercase(), color = MaterialTheme.colorScheme.onPrimary)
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
                    text = "Add a photo, video, or file to your daily board",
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
    val context = LocalContext.current

    var text by remember { mutableStateOf("") }

    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMediaLabel by remember { mutableStateOf<String?>(null) }

    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }

    var showMediaChoice by remember { mutableStateOf(false) }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            selectedMediaLabel = if (mime.startsWith("video")) "Video attached ✓" else "Photo attached ✓"
        }
    }

    val pickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            selectedFileUri = uri

            val displayName = runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    c.moveToFirst()
                    if (idx >= 0) c.getString(idx) else null
                }
            }.getOrNull()

            selectedFileName = displayName ?: uri.lastPathSegment ?: "File"
        }
    }

    if (showMediaChoice) {
        AlertDialog(
            onDismissRequest = { showMediaChoice = false },
            title = { Text("Add photo or video") },
            text = { Text("Choose what you want to attach.") },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            showMediaChoice = false
                            pickMediaLauncher.launch("image/*")
                        }
                    ) { Text("Photo") }

                    Spacer(Modifier.width(6.dp))

                    TextButton(
                        onClick = {
                            showMediaChoice = false
                            pickMediaLauncher.launch("video/*")
                        }
                    ) { Text("Video") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showMediaChoice = false }) { Text("Cancel") }
            }
        )
    }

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
                    placeholder = { Text("Write something…") },
                    maxLines = 6
                )

                Spacer(Modifier.height(16.dp))
                Text("Attachments", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showMediaChoice = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(selectedMediaLabel ?: "Add photo/video")
                    }

                    OutlinedButton(
                        onClick = { pickFileLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (selectedFileUri == null) "Add file" else "File ✓")
                    }
                }

                if (selectedMediaUri != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Attached: ${selectedMediaLabel ?: "Media"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = {
                        selectedMediaUri = null
                        selectedMediaLabel = null
                    }) { Text("Remove media") }
                }

                if (selectedFileUri != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Attached file: ${selectedFileName ?: "File"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = {
                        selectedFileUri = null
                        selectedFileName = null
                    }) { Text("Remove file") }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val t = text.trim()
                    if (t.isBlank()) {
                        onDismiss()
                        return@TextButton
                    }

                    val mediaTag = selectedMediaLabel?.let { "\n📷 $it" } ?: ""
                    val fileTag = selectedFileName?.let { "\n📎 $it" } ?: ""
                    onPost(t + mediaTag + fileTag)
                }
            ) { Text("Post") }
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
    val conversations = sampleConversations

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
            modifier = Modifier.statusBarsPadding(),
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
                    Text(conversation.displayTitle().first().uppercase(), color = MaterialTheme.colorScheme.onPrimary)
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(Modifier.weight(1f)) {
                Text(conversation.displayTitle(), style = MaterialTheme.typography.titleMedium)
                Text(conversation.lastMessagePreview, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }

            Text(conversation.timeAgo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ----------------------------
// Chat Thread
// ----------------------------

fun getDisplayNameForUri(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            c.moveToFirst()
            if (idx >= 0) c.getString(idx) else null
        }
    }.getOrNull()
}

@Composable
fun ChatThreadScreen(conversation: Conversation, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val typingRepo = remember { TypingSignalRepository() }
    val firebaseUid = remember { FirebaseAuth.getInstance().currentUser?.uid }

    val conversationKey = remember(conversation.id) { conversation.id.toString() }

    var typingUsers by remember { mutableStateOf<Set<String>>(emptySet()) }
    val uidToName = remember { mutableStateMapOf<String, String>() }

    val typingNames by remember(typingUsers, uidToName) {
        derivedStateOf {
            typingUsers
                .toList()
                .map { uid -> uidToName[uid] ?: "Unknown" }
                .sorted()
        }
    }

    val typingText by remember(typingNames) {
        derivedStateOf { buildTypingText(typingNames) }
    }

    DisposableEffect(conversationKey) {
        val listener = typingRepo.listenForTyping(
            conversationId = conversationKey,
            onUpdate = { users ->
                typingUsers = users.filter { it != firebaseUid }.toSet()
            }
        )

        onDispose {
            typingRepo.stopListeningForTyping(conversationKey, listener)
        }
    }

    val usersRef = remember { FirebaseDatabase.getInstance().getReference("users") }

    DisposableEffect(typingUsers) {
        val listeners = mutableMapOf<String, ValueEventListener>()

        typingUsers.forEach { uid ->
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val name = snapshot.child("displayName").getValue(String::class.java)
                        ?: "Unknown"
                    uidToName[uid] = name
                }
                override fun onCancelled(error: DatabaseError) {}
            }

            usersRef.child(uid).addValueEventListener(listener)
            listeners[uid] = listener
        }

        onDispose {
            listeners.forEach { (uid, listener) ->
                usersRef.child(uid).removeEventListener(listener)
            }
        }
    }

    val sampleGroupMessages = remember {
        listOf(
            ChatMessage(id = 1, fromMe = false, text = "What time are we meeting?", time = "9:01", senderId = 4, senderName = "Priya"),
            ChatMessage(id = 2, fromMe = false, text = "I can do 6pm", time = "9:02", senderId = 2, senderName = "Jay"),
            ChatMessage(id = 3, fromMe = true, text = "Works for me", time = "9:03"),
            ChatMessage(id = 4, fromMe = false, text = "I’ll bring snacks", time = "9:04", senderId = 1, senderName = "Mia")
        )
    }

    var messages by remember {
        mutableStateOf(if (conversation.isGroup) sampleGroupMessages else baseSampleMessages)
    }

    val sendViewOnce = PixQSettings.disappearingMessagesEnabled

    fun consumeViewOnceMessage(messageId: Int) {
        messages = messages.filterNot { it.id == messageId }
    }

    fun setMyTyping(isTyping: Boolean) {
        val uid = firebaseUid ?: return
        typingRepo.setTyping(
            conversationId = conversationKey,
            userId = uid,
            isTyping = isTyping
        )
    }

    fun resolveGroupNames(list: List<ChatMessage>): List<ChatMessage> {
        if (!conversation.isGroup) return list
        if (conversation.participants.isEmpty()) return list
        val map = conversation.participants.associate { it.id to it.displayName }
        return list.map { m ->
            if (!m.fromMe && m.senderName.isNullOrBlank() && m.senderId != null) {
                m.copy(senderName = map[m.senderId] ?: m.senderName)
            } else m
        }
    }

    fun nextId(): Int = (messages.maxOfOrNull { it.id } ?: 0) + 1

    fun nowTime(): String {
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        return fmt.format(Date())
    }

    LaunchedEffect(conversation.id) {
        scope.launch(Dispatchers.IO) {
            try {
                val loaded = PixQApi.getMessages(conversation.id)
                if (loaded.isEmpty()) {
                    Log.w("ChatThreadScreen", "getMessages empty for convo=${conversation.id}; keeping existing")
                    return@launch
                }

                val fixed = resolveGroupNames(loaded)
                if (fixed.isEmpty()) {
                    Log.w("ChatThreadScreen", "fixed empty for convo=${conversation.id}; keeping existing")
                    return@launch
                }

                withContext(Dispatchers.Main) {
                    val merged = fixed.toMutableList()

                    fun sig(m: ChatMessage): String =
                        listOf(
                            m.fromMe.toString(),
                            m.text,
                            m.time,
                            m.audioPath ?: "",
                            m.mediaUri?.toString() ?: "",
                            m.mediaType?.name ?: "",
                            m.mediaName ?: "",
                            m.viewOnce.toString()
                        ).joinToString("|")

                    val backendSigs = fixed.map { sig(it) }.toHashSet()

                    messages.forEach { local ->
                        if (!backendSigs.contains(sig(local))) {
                            merged.add(local)
                        }
                    }

                    messages = merged
                }
            } catch (e: Exception) {
                Log.e("ChatThreadScreen", "getMessages failed; keeping existing", e)
            }
        }
    }

    var input by remember { mutableStateOf("") }

    var showChatMediaChoice by remember { mutableStateOf(false) }

    val chatPickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
            val type = if (mime.startsWith("video")) ChatMediaType.VIDEO else ChatMediaType.IMAGE

            val localId = nextId()
            messages = messages + ChatMessage(
                id = localId,
                fromMe = true,
                text = "",
                time = nowTime(),
                mediaUri = uri,
                mediaType = type,
                sync = MessageSync.SENT,
                viewOnce = sendViewOnce
            )
        }
    }

    val chatPickFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val name = getDisplayNameForUri(context, uri) ?: uri.lastPathSegment ?: "File"

            val localId = nextId()
            messages = messages + ChatMessage(
                id = localId,
                fromMe = true,
                text = "",
                time = nowTime(),
                mediaUri = uri,
                mediaType = ChatMediaType.FILE,
                mediaName = name,
                sync = MessageSync.SENT,
                viewOnce = sendViewOnce
            )
        }
    }

    var isRecording by remember { mutableStateOf(false) }
    var recordingFilePath by remember { mutableStateOf<String?>(null) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingStartMs by remember { mutableStateOf<Long?>(null) }

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playNonce by remember { mutableStateOf(0L) }

    var currentlyPlayingId by remember { mutableStateOf<Int?>(null) }
    var playbackPositionSec by remember { mutableStateOf(0) }

    var showReportDialog by remember { mutableStateOf(false) }
    var pendingStartAfterPermission by remember { mutableStateOf(false) }

    val TAG_REC = "PixQRec"
    val MIN_RECORD_MS = 900L

    fun nowMs(): Long = System.currentTimeMillis()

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
        if (granted && shouldStart) startRecordingInternal()
    }

    fun attemptStartRecording() {
        if (isRecording) return
        val granted =
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        if (granted) startRecordingInternal()
        else {
            pendingStartAfterPermission = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun markMessageSync(localId: Int, newSync: MessageSync) {
        messages = messages.map { if (it.id == localId) it.copy(sync = newSync) else it }
    }

    suspend fun sendVoice(localId: Int, path: String, durationSec: Int, time: String): Boolean {
        return try {
            val chatRepo = PlaceholderChatRepository()

            val filename = chatRepo.uploadAudio(File(path))

            if (filename.isNullOrBlank()) false
            else chatRepo.sendVoiceMessage(
                conversationId = conversation.id,
                fromMe = true,
                voiceFilename = filename,
                durationSec = durationSec,
                time = time
            )

        } catch (e: Exception) {
            Log.e(TAG_REC, "voice upload/send failed", e)
            false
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
            if (path != null) try { File(path).delete() } catch (_: Exception) {}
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
            viewOnce = sendViewOnce
        )
        messages = messages + msg

        scope.launch(Dispatchers.IO) {
            val success = sendVoice(localId, path, durationSec, msg.time)
            withContext(Dispatchers.Main) {
                markMessageSync(localId, if (success) MessageSync.SENT else MessageSync.FAILED)
            }
        }
    }

    fun stopPlayback() {
        playNonce += 1
        try { mediaPlayer?.setOnPreparedListener(null) } catch (_: Exception) {}
        try { mediaPlayer?.setOnCompletionListener(null) } catch (_: Exception) {}
        try { mediaPlayer?.setOnErrorListener(null) } catch (_: Exception) {}

        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}

        mediaPlayer = null
        currentlyPlayingId = null
        playbackPositionSec = 0
    }

    fun playVoice(message: ChatMessage) {
        val raw = message.audioPath ?: return
        stopPlayback()

        val myNonce = playNonce + 1
        playNonce = myNonce

        val localFile = File(raw)

        val dataSource: String? = when {
            raw.startsWith("http://") || raw.startsWith("https://") -> raw
            localFile.exists() -> localFile.absolutePath
            raw.startsWith("/") -> null
            else -> {
                val base = PixQApi.BASE_URL.trimEnd('/')
                "$base/uploads/audio/$raw"
            }
        }

        if (dataSource.isNullOrBlank()) {
            Toast.makeText(context, "Voice file not found", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )

                setDataSource(dataSource)

                setOnPreparedListener { mp ->
                    if (playNonce != myNonce) {
                        try { mp.release() } catch (_: Exception) {}
                        return@setOnPreparedListener
                    }

                    mp.start()
                    mediaPlayer = mp
                    currentlyPlayingId = message.id
                    playbackPositionSec = 0
                }

                setOnCompletionListener { mp ->
                    if (playNonce != myNonce) {
                        try { mp.release() } catch (_: Exception) {}
                        return@setOnCompletionListener
                    }

                    try { mp.release() } catch (_: Exception) {}
                    if (currentlyPlayingId == message.id) currentlyPlayingId = null
                    mediaPlayer = null
                    playbackPositionSec = 0

                    if (message.viewOnce) {
                        consumeViewOnceMessage(message.id)
                    }
                }

                setOnErrorListener { mp, what, extra ->
                    if (playNonce != myNonce) {
                        try { mp.release() } catch (_: Exception) {}
                        return@setOnErrorListener true
                    }

                    Log.e("PixQVoice", "MediaPlayer error what=$what extra=$extra source=$dataSource")
                    try { mp.release() } catch (_: Exception) {}
                    if (currentlyPlayingId == message.id) currentlyPlayingId = null
                    mediaPlayer = null
                    playbackPositionSec = 0
                    true
                }

                prepareAsync()
            }

            mediaPlayer = player

        } catch (e: Exception) {
            Log.e("PixQVoice", "playVoice failed source=$dataSource", e)
            stopPlayback()
            Toast.makeText(context, "Could not play voice message", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(currentlyPlayingId, mediaPlayer) {
        while (currentlyPlayingId != null) {
            val mp = mediaPlayer ?: break
            if (mp.isPlaying) {
                playbackPositionSec = mp.currentPosition / 1000
            }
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

    fun sendText() {
        val t = input.trim()
        if (t.isBlank()) return
        input = ""
        val chatRepo = PlaceholderChatRepository()

        val localId = nextId()
        val msg = ChatMessage(
            id = localId,
            fromMe = true,
            text = t,
            time = nowTime(),
            sync = MessageSync.PENDING,
            viewOnce = sendViewOnce
        )
        messages = messages + msg

        scope.launch(Dispatchers.IO) {
            val ok = try {
                chatRepo.sendTextMessage(
                    conversationId = conversation.id,
                    fromMe = true,
                    text = t,
                    time = msg.time
                )
            } catch (_: Exception) {
                false
            }
            withContext(Dispatchers.Main) {
                markMessageSync(localId, if (ok) MessageSync.SENT else MessageSync.FAILED)
            }
        }
    }

    if (showChatMediaChoice) {
        AlertDialog(
            onDismissRequest = { showChatMediaChoice = false },
            title = { Text("Attach") },
            text = { Text("Attach a photo, video, or file to this chat.") },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            showChatMediaChoice = false
                            chatPickMediaLauncher.launch("image/*")
                        }
                    ) { Text("Photo") }

                    Spacer(Modifier.width(6.dp))

                    TextButton(
                        onClick = {
                            showChatMediaChoice = false
                            chatPickMediaLauncher.launch("video/*")
                        }
                    ) { Text("Video") }

                    Spacer(Modifier.width(6.dp))

                    TextButton(
                        onClick = {
                            showChatMediaChoice = false
                            chatPickFileLauncher.launch(arrayOf("*/*"))
                        }
                    ) { Text("File") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showChatMediaChoice = false }) { Text("Cancel") }
            }
        )
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = { Text(text = conversation.displayTitle()) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(imageVector = Icons.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                TextButton(onClick = { showReportDialog = true }) { Text("Report") }
                TextButton(
                    onClick = {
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
                            try { PixQApi.sendNudge(conversationId = conversation.id) } catch (_: Exception) {}
                        }
                    }
                ) { Text("Nudge") }
            }
        )

        val fallback = if (conversation.isGroup) sampleGroupMessages else baseSampleMessages
        val renderMessages = if (messages.isEmpty()) fallback else messages

        LaunchedEffect(renderMessages.size, conversation.id) {
            if (renderMessages.isNotEmpty()) {
                listState.animateScrollToItem(renderMessages.lastIndex)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            itemsIndexed(
                items = renderMessages,
                key = { index, m ->
                    "${conversation.id}_${m.id}_${m.time}_${m.senderId ?: 0}_${m.mediaUri ?: ""}_${m.audioPath ?: ""}_$index"
                }
            ) { index, message ->
                val prev = renderMessages.getOrNull(index - 1)
                val isPlayingMsg = (currentlyPlayingId == message.id)

                MessageBubble(
                    message = message,
                    isGroup = conversation.isGroup,
                    prevMessage = prev,
                    isPlaying = isPlayingMsg,
                    playbackPositionSec = if (isPlayingMsg) playbackPositionSec else null,
                    onPlayVoice = { playVoice(message) },
                    onStopVoice = { stopPlayback() },
                    onOpenMedia = { uri ->
                        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, mime ?: "*/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        try {
                            context.startActivity(intent)
                            if (message.viewOnce) {
                                consumeViewOnceMessage(message.id)
                            }
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "No app found to open this", Toast.LENGTH_SHORT).show()
                        } catch (_: Exception) {
                            Toast.makeText(context, "Could not open attachment", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRetrySend = {
                        if (message.fromMe && message.sync == MessageSync.FAILED && message.audioPath == null && message.mediaUri == null) {
                            val retryId = message.id
                            markMessageSync(retryId, MessageSync.PENDING)

                            scope.launch(Dispatchers.IO) {
                                val ok = try {
                                    PixQApi.sendTextMessage(conversation.id, true, message.text, message.time)
                                } catch (_: Exception) {
                                    false
                                }
                                withContext(Dispatchers.Main) {
                                    markMessageSync(retryId, if (ok) MessageSync.SENT else MessageSync.FAILED)
                                }
                            }
                        }

                        if (message.fromMe && message.sync == MessageSync.FAILED && message.audioPath != null) {
                            val retryId = message.id
                            val path = message.audioPath
                            val dur = message.audioDurationSec ?: 1
                            markMessageSync(retryId, MessageSync.PENDING)

                            scope.launch(Dispatchers.IO) {
                                val ok = sendVoice(retryId, path, dur, message.time)
                                withContext(Dispatchers.Main) {
                                    markMessageSync(retryId, if (ok) MessageSync.SENT else MessageSync.FAILED)
                                }
                            }
                        }
                    },
                    onConsumeViewOnce = { consumeViewOnceMessage(message.id) }
                )
            }
        }

        if (typingText.isNotBlank()) {
            Text(
                text = typingText,
                modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // ✅ Messenger-style input row that stays ABOVE keyboard
        var composerFocused by remember { mutableStateOf(false) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding() // ✅ prevents keyboard overlap
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // ✅ Smaller attach button (matches bar height)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 0.dp,
                modifier = Modifier.size(40.dp)
            ) {
                IconButton(onClick = { showChatMediaChoice = true }) {
                    Icon(
                        imageVector = Icons.Filled.AttachFile,
                        contentDescription = "Attach",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // ✅ Message pill (Messenger-ish)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 0.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = { newValue ->
                            // allow enter-to-send if keyboard inserts newline
                            if (newValue.contains("\n")) {
                                val cleaned = newValue.replace("\n", "").trim()
                                if (cleaned.isNotBlank()) {
                                    input = cleaned
                                    sendText()
                                }
                                input = ""
                                setMyTyping(false)
                            } else {
                                input = newValue
                                setMyTyping(newValue.isNotBlank())
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { composerFocused = it.isFocused },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        decorationBox = { inner ->
                            if (input.isBlank()) {
                                Text(
                                    text = if (composerFocused) "Type a message..." else "Message",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            // Mic button (only when input empty)
            AnimatedVisibility(
                visible = input.isBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                IconButton(
                    onClick = {
                        if (isRecording) stopRecordingAndSaveMessage()
                        else attemptStartRecording()
                    }
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Voice"
                    )
                }
            }

            // Send button (only when text exists)
            AnimatedVisibility(
                visible = input.isNotBlank(),
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    tonalElevation = 2.dp
                ) {
                    IconButton(
                        onClick = { sendText() },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = "Send",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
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

// ----------------------------
// Message bubble + helpers
// ----------------------------

@Composable
fun MessageBubble(
    message: ChatMessage,
    isGroup: Boolean = false,
    prevMessage: ChatMessage? = null,
    isPlaying: Boolean = false,
    playbackPositionSec: Int? = null,
    onPlayVoice: (() -> Unit)? = null,
    onStopVoice: (() -> Unit)? = null,
    onOpenMedia: ((Uri) -> Unit)? = null,
    onRetrySend: (() -> Unit)? = null,
    onConsumeViewOnce: (() -> Unit)? = null
) {
    if (message.isSystem) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text(
                message.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val showSenderName =
        isGroup &&
                !message.fromMe &&
                !message.senderName.isNullOrBlank() &&
                (prevMessage == null || prevMessage.fromMe || prevMessage.senderName != message.senderName)

    if (showSenderName) {
        Text(
            text = message.senderName!!,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp, bottom = 2.dp)
        )
    }

    if (message.mediaUri != null && message.mediaType != null) {
        val label = when (message.mediaType) {
            ChatMediaType.VIDEO -> "Video attached"
            ChatMediaType.IMAGE -> "Photo attached"
            ChatMediaType.FILE -> "File attached"
        }

        val subtitle = if (message.mediaType == ChatMediaType.FILE) {
            message.mediaName ?: "Tap to open"
        } else {
            "Tap to open"
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start
        ) {
            Surface(
                color = if (message.fromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.clickable { onOpenMedia?.invoke(message.mediaUri) }
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (message.viewOnce) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "👁️ View once",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = message.time,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    if (message.audioPath != null) {
        val durationText = when {
            isPlaying && playbackPositionSec != null -> formatDuration(playbackPositionSec)
            message.audioDurationSec != null -> formatDuration(message.audioDurationSec)
            else -> "--:--"
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start
        ) {
            Surface(
                color = if (message.fromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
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

                        if (message.viewOnce) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "👁️ View once",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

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

                        if (message.fromMe && message.sync == MessageSync.FAILED) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = { onRetrySend?.invoke() }) {
                                Text("Retry", color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    if (message.viewOnce) {
        var revealed by remember(message.id) { mutableStateOf(false) }
        var consumed by remember(message.id) { mutableStateOf(false) }

        if (revealed && !consumed) {
            LaunchedEffect(message.id) {
                delay(3500)
                consumed = true
                onConsumeViewOnce?.invoke()
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start
        ) {
            Surface(
                color = if (message.fromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.clickable {
                    if (!revealed) revealed = true
                }
            ) {
                Column(
                    Modifier
                        .widthIn(max = 260.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (!revealed) {
                        Text(
                            text = "Tap to view",
                            color = if (message.fromMe)
                                MaterialTheme.colorScheme.onPrimary
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "👁️ View once",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = message.text,
                            color = if (message.fromMe)
                                MaterialTheme.colorScheme.onPrimary
                            else
                                MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Disappearing…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        return
    }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (message.fromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                Modifier
                    .widthIn(max = 260.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    message.text,
                    color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        message.time,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (message.fromMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (message.fromMe) {
                        when (message.sync) {
                            MessageSync.SENT -> {}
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

// ----------------------------
// Report Dialog
// ----------------------------

@Composable
fun ReportDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report") },
        text = {
            Column {
                Text("What happened? (Optional)")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Add details…") },
                    maxLines = 5
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(details.trim()) }) { Text("Submit") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// --- Nudge: vibrate + sound (top-level) ---
fun triggerNudge(context: Context) {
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

// ----------------------------
// Settings
// ----------------------------

@Composable
fun SettingsScreen() {
    val scope = rememberCoroutineScope()

    var backendStatusText by remember { mutableStateOf("UNKNOWN") }
    var checking by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!checking && backendStatusText == "UNKNOWN") {
            checking = true
            backendStatusText = "CHECKING"

            scope.launch(Dispatchers.IO) {
                val ok = try {
                    PixQApi.getMessages(0)
                    true
                } catch (_: Exception) {
                    false
                }

                withContext(Dispatchers.Main) {
                    backendStatusText = if (ok) "ONLINE" else "OFFLINE"
                    checking = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(text = "Settings", style = MaterialTheme.typography.titleLarge)

        Spacer(Modifier.height(16.dp))

        Text(text = "Backend status: $backendStatusText", style = MaterialTheme.typography.bodyMedium)

        Spacer(Modifier.height(12.dp))

        Button(
            enabled = !checking,
            onClick = {
                checking = true
                backendStatusText = "CHECKING"

                scope.launch(Dispatchers.IO) {
                    val ok = try {
                        PixQApi.getMessages(0)
                        true
                    } catch (_: Exception) {
                        false
                    }

                    withContext(Dispatchers.Main) {
                        backendStatusText = if (ok) "ONLINE" else "OFFLINE"
                        checking = false
                    }
                }
            }
        ) {
            Text("Re-check connection")
        }

        Spacer(Modifier.height(24.dp))

        Text(text = "Chat", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Disappearing messages", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "When enabled, new messages you send are view-once.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = PixQSettings.disappearingMessagesEnabled,
                onCheckedChange = { PixQSettings.disappearingMessagesEnabled = it }
            )
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = { /* placeholder */ },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Log out (placeholder)")
        }
    }
}

@Composable
fun TypingIndicatorText(
    textPrefix: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "typingDots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "typingDotsPhase"
    )

    val dots = when (phase.toInt() % 4) {
        0 -> ""
        1 -> "."
        2 -> ".."
        else -> "..."
    }

    Text(
        text = textPrefix + dots,
        modifier = modifier
    )
}

private fun buildTypingText(names: List<String>): String {
    val clean = names
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()

    return when (clean.size) {
        0 -> ""
        1 -> "${clean[0]} is typing…"
        2 -> "${clean[0]} and ${clean[1]} are typing…"
        3 -> "${clean[0]}, ${clean[1]}, and ${clean[2]} are typing…"
        else -> "${clean[0]}, ${clean[1]}, and ${clean.size - 2} others are typing…"
    }
}

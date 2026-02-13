// app/src/main/java/com/example/pixqandroid/ui/home/HomeScreen.kt
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.pixqandroid.ui.home

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.pixqandroid.data.AppPrefs
import com.example.pixqandroid.data.chat.PixQApi
import com.example.pixqandroid.data.firebase.FirebaseRepo
import com.example.pixqandroid.model.Conversation
import com.example.pixqandroid.model.DashPost
import com.example.pixqandroid.model.PixQSettings
import com.example.pixqandroid.ui.theme.PixQGold
import com.example.pixqandroid.ui.theme.PixQTeal
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PreviewType { MSG, DASH }

// Matches your Home premium cards
private val PremiumShadowElevation = 8.dp
private val PremiumCardAlpha = 0.96f

private val ActionButtonElevation = 10.dp

@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit = {},
    onAddFriend: () -> Unit = {},
    onCreateGroup: () -> Unit = {},
    onOpenChat: (Conversation) -> Unit = {},
    onCreatePost: () -> Unit = {},
    onOpenFriendRequests: () -> Unit = {},
    onNewDash: () -> Unit = {}
) {
    val context = LocalContext.current
    var chats by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Live friend request count
    var friendRequestCount by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        val listener = PixQApi.listenFriendRequests { rawList ->
            friendRequestCount = rawList.size
        }
        onDispose {
            PixQApi.stopListeningFriendRequests(listener)
        }
    }

    // Listen for real conversations from Firebase
    DisposableEffect(Unit) {
        val listener = PixQApi.listenConversations { convos ->
            chats = convos
            isLoading = false
        }
        onDispose {
            PixQApi.stopListeningConversations(listener)
        }
    }

    // If no conversations after brief wait, stop loading indicator
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2000)
        if (isLoading) {
            isLoading = false
        }
    }

    // Stable key: sorted firebase IDs so listeners only restart when the
    // set of conversations actually changes, not on every recomposition.
    val firebaseIds = remember(chats) {
        chats.mapNotNull { convo ->
            val fbId = convo.firebaseId.ifBlank { FirebaseRepo.getFirebaseConvoId(convo.id) }
            if (fbId.isNullOrBlank()) null else fbId
        }
    }
    val firebaseIdKey = remember(firebaseIds) { firebaseIds.sorted().joinToString(",") }

    // Listen for real unread message counts from Firebase
    var unreadHandle by remember { mutableStateOf<FirebaseRepo.UnreadListenerHandle?>(null) }
    DisposableEffect(firebaseIdKey) {
        if (firebaseIds.isNotEmpty()) {
            unreadHandle = PixQApi.listenUnreadCounts(firebaseIds) { countsMap ->
                countsMap.forEach { (fbConvoId, count) ->
                    val convo = chats.find { it.firebaseId == fbConvoId || FirebaseRepo.getFirebaseConvoId(it.id) == fbConvoId }
                    if (convo != null) {
                        // Use optimistic-clear-aware setter so stale counts
                        // don't flash on the home screen after returning from a chat.
                        PixQSettings.applyFirebaseUnreadCount(convo.id, count)
                    }
                }
            }
        }
        onDispose {
            PixQApi.stopListeningUnreadCounts(unreadHandle)
            unreadHandle = null
        }
    }

    // Listen for real unseen Dash counts from Firebase
    var dashListeners by remember { mutableStateOf<List<Pair<String, ValueEventListener>>?>(null) }
    DisposableEffect(firebaseIdKey) {
        if (firebaseIds.isNotEmpty()) {
            dashListeners = PixQApi.listenUnseenDashCounts(firebaseIds) { countsMap ->
                countsMap.forEach { (fbConvoId, count) ->
                    val convo = chats.find { it.firebaseId == fbConvoId || FirebaseRepo.getFirebaseConvoId(it.id) == fbConvoId }
                    if (convo != null) {
                        PixQSettings.newDashCount[convo.id] = count
                    }
                }
            }
        }
        onDispose {
            PixQApi.stopListeningUnseenDashCounts(dashListeners)
            dashListeners = null
        }
    }

    val dashboardsOffEverywhere = PixQSettings.hideDashboardsEverywhere

    val myDisplayName = remember { AppPrefs.getName(context).ifBlank { "Name / Nickname" } }
    val myPixqNumber = remember { AppPrefs.getPixQNumber(context) }

    var showAddFriend by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }

    // Profile photo
    var profilePhotoUri by remember { mutableStateOf(AppPrefs.getProfilePhotoUri(context)) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            // Take persistable read permission so the URI survives reboots
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            profilePhotoUri = uri
            AppPrefs.setProfilePhotoUri(context, uri)
        }
    }

    // Search
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Delete mode
    var deleteMode by remember { mutableStateOf(false) }
    val selectedForDelete = remember { mutableStateMapOf<Int, Boolean>() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Badge state lives in PixQSettings so it survives navigation
    val unreadMsgCount = PixQSettings.unreadMsgCount
    val newDashCount = PixQSettings.newDashCount

    LaunchedEffect(chats) {
        chats.forEach { c ->
            if (!selectedForDelete.containsKey(c.id)) selectedForDelete[c.id] = false
        }
        PixQSettings.initBadgesIfNeeded(chats.map { it.id })
    }

    fun openChatAndClear(conversation: Conversation) {
        PixQSettings.clearBadgesForChat(conversation.id)
        onOpenChat(conversation)
    }

    fun exitDeleteMode() {
        deleteMode = false
        selectedForDelete.keys.forEach { id -> selectedForDelete[id] = false }
        showDeleteConfirm = false
    }

    fun toggleSelect(conversationId: Int) {
        val cur = selectedForDelete[conversationId] ?: false
        selectedForDelete[conversationId] = !cur
    }

    fun selectedCount(): Int = selectedForDelete.values.count { it }

    fun applyDeleteSelected() {
        val ids = selectedForDelete.filterValues { it }.keys.toSet()
        if (ids.isEmpty()) return
        chats = chats.filterNot { ids.contains(it.id) }
        ids.forEach { id ->
            selectedForDelete[id] = false
            unreadMsgCount.remove(id)
            newDashCount.remove(id)
        }
        exitDeleteMode()
    }

    var previewConversation by remember { mutableStateOf<Conversation?>(null) }
    var previewType by remember { mutableStateOf<PreviewType?>(null) }
    val previewSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun openPreview(convo: Conversation, type: PreviewType) {
        if (dashboardsOffEverywhere && type == PreviewType.DASH) return
        previewConversation = convo
        previewType = type
    }

    fun closePreview() {
        // Clear badges on dismiss so preview content renders fully first
        if (previewConversation != null) {
            when (previewType) {
                PreviewType.MSG -> PixQSettings.clearBadgesForChat(previewConversation!!.id)
                PreviewType.DASH -> {
                    PixQSettings.newDashCount[previewConversation!!.id] = 0
                    val fbId = previewConversation!!.firebaseId.ifBlank {
                        FirebaseRepo.getFirebaseConvoId(previewConversation!!.id)
                    }
                    if (!fbId.isNullOrBlank()) {
                        PixQApi.updateDashSeen(fbId)
                    }
                }
                null -> {}
            }
        }
        previewConversation = null
        previewType = null
    }

    // ✅ DO NOT CHANGE: keeps chats with updates on top
    val chatsSorted = remember(chats, dashboardsOffEverywhere, unreadMsgCount, newDashCount) {
        chats
    }.sortedWith(
        compareByDescending<Conversation> { convo ->
            val msg = unreadMsgCount[convo.id] ?: 0
            val dashRaw = newDashCount[convo.id] ?: 0
            val dash = if (dashboardsOffEverywhere) 0 else dashRaw
            (msg > 0) || (dash > 0)
        }.thenByDescending { convo ->
            val msg = unreadMsgCount[convo.id] ?: 0
            val dashRaw = newDashCount[convo.id] ?: 0
            val dash = if (dashboardsOffEverywhere) 0 else dashRaw
            (msg + dash)
        }.thenBy { it.id }
    )

    val q = searchQuery.trim()
    val chatsFiltered = remember(chatsSorted, q) {
        if (q.isBlank()) chatsSorted
        else chatsSorted.filter { it.displayTitle().contains(q, ignoreCase = true) }
    }

    // ✅ KEY FIX: make the Scaffold + TopAppBar share the same background and draw under status bar
    val bg = MaterialTheme.colorScheme.background

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("PixQ") },
                windowInsets = WindowInsets.statusBars,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bg,
                    scrolledContainerColor = bg
                ),
                actions = {
                    // Friend requests with live badge
                    Box {
                        IconButton(onClick = onOpenFriendRequests) {
                            Icon(
                                Icons.Filled.PersonAdd,
                                contentDescription = "Friend requests"
                            )
                        }
                        if (friendRequestCount > 0) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(18.dp),
                                shape = CircleShape,
                                color = PixQTeal,
                                shadowElevation = 4.dp
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (friendRequestCount > 9) "9+" else friendRequestCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }

                    IconButton(onClick = {
                        if (deleteMode) exitDeleteMode()
                        showSearch = true
                    }) {
                        Icon(Icons.Filled.Search, contentDescription = "Search chats")
                    }

                    IconButton(
                        onClick = {
                            if (deleteMode) exitDeleteMode()
                            else {
                                deleteMode = true
                                showSearch = false
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (deleteMode) Icons.Filled.Close else Icons.Filled.Delete,
                            contentDescription = if (deleteMode) "Exit delete mode" else "Delete chats"
                        )
                    }

                    if (deleteMode) {
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = selectedCount() > 0
                        ) { Text("Delete (${selectedCount()})") }
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(bg)
                .padding(horizontal = 14.dp)
                .imePadding()
        ) {
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    PremiumProfileCircle(
                        photoUri = profilePhotoUri,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = myDisplayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = myPixqNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PremiumActionButton(
                    text = "Add Friend",
                    onClick = { showAddFriend = true },
                    modifier = Modifier.weight(1f)
                )
                PremiumActionButton(
                    text = "Add Group",
                    onClick = { showCreateGroup = true },
                    modifier = Modifier.weight(1f)
                )
                PremiumActionButton(
                    text = "New Dash",
                    onClick = onNewDash,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(
                    items = chatsFiltered,
                    key = { it.id }
                ) { convo ->
                    val msgCount = unreadMsgCount[convo.id] ?: 0
                    val dashCountRaw = newDashCount[convo.id] ?: 0
                    val dashCountEffective = if (dashboardsOffEverywhere) 0 else dashCountRaw
                    val selected = selectedForDelete[convo.id] ?: false

                    HomeChatRow_MsgPlain_DashPill(
                        conversation = convo,
                        unreadMessageCount = msgCount,
                        newDashCount = dashCountEffective,
                        deleteMode = deleteMode,
                        deleteSelected = selected,
                        onToggleDeleteSelected = { toggleSelect(convo.id) },
                        onOpenChat = {
                            if (deleteMode) toggleSelect(convo.id)
                            else openChatAndClear(convo)
                        },
                        onOpenMsgPreview = { if (!deleteMode) openPreview(convo, PreviewType.MSG) },
                        onOpenDashPreview = { if (!deleteMode) openPreview(convo, PreviewType.DASH) }
                    )
                }
            }
        }

        if (showSearch) {
            SearchChatDialog(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onDismiss = { showSearch = false; searchQuery = "" }
            )
        }

        if (showDeleteConfirm) {
            val count = selectedCount()
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Delete chats") },
                text = { Text(if (count <= 0) "Select chats to delete." else "Delete $count chat${if (count == 1) "" else "s"}?") },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirm = false
                            applyDeleteSelected()
                        },
                        enabled = count > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PixQTeal,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
            )
        }

        if (showAddFriend) {
            AddFriendDialog(
                onDismiss = { showAddFriend = false },
                onAdd = { pixqNumber ->
                    showAddFriend = false
                    PixQApi.sendFriendRequest(
                        toPixQNumber = pixqNumber,
                        myName = myDisplayName
                    ) { success ->
                        val msg = if (success) "Friend request sent to $pixqNumber"
                        else "User not found or request failed"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        if (showCreateGroup) {
            CreateGroupDialog(
                onDismiss = { showCreateGroup = false },
                onCreate = { (groupName, _) ->
                    showCreateGroup = false
                    PixQApi.createGroup(
                        groupTitle = groupName,
                        creatorName = myDisplayName
                    ) { convoId ->
                        val msg = if (convoId != null) "Group \"$groupName\" created"
                        else "Failed to create group"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        if (previewConversation != null && previewType != null) {
            val convo = previewConversation!!
            val type = previewType!!
            val msgCount = unreadMsgCount[convo.id] ?: 0
            val dashCountRaw = newDashCount[convo.id] ?: 0
            val dashCountEffective = if (dashboardsOffEverywhere) 0 else dashCountRaw
            val safeType = if (dashboardsOffEverywhere && type == PreviewType.DASH) PreviewType.MSG else type

            ModalBottomSheet(
                onDismissRequest = { closePreview() },
                sheetState = previewSheetState,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                PreviewSheetClassic(
                    conversation = convo,
                    type = safeType,
                    unreadMessageCount = msgCount,
                    newDashCount = dashCountEffective,
                    onOpenChat = { openChatAndClear(convo) }
                )
            }
        }
    }
}

@Composable
private fun HomeChatRow_MsgPlain_DashPill(
    conversation: Conversation,
    unreadMessageCount: Int,
    newDashCount: Int,
    deleteMode: Boolean,
    deleteSelected: Boolean,
    onToggleDeleteSelected: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenMsgPreview: () -> Unit,
    onOpenDashPreview: () -> Unit
) {
    val hasAny = (unreadMessageCount > 0) || (newDashCount > 0)

    val base = MaterialTheme.colorScheme.surface.copy(alpha = PremiumCardAlpha)
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = if (hasAny) 0.10f else 0.0f)
    val rowColor = if (hasAny) blend(base, tint) else base

    val outlineAlpha = if (hasAny) 0.38f else 0.14f
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = outlineAlpha)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .clickable(onClick = onOpenChat),
        shape = RoundedCornerShape(18.dp),
        color = rowColor,
        shadowElevation = PremiumShadowElevation,
        border = BorderStroke(1.dp, outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (deleteMode) {
                DeleteSelectorPremium_HIGH_CONTRAST(
                    selected = deleteSelected,
                    onToggle = onToggleDeleteSelected
                )
                Spacer(Modifier.width(10.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.displayTitle(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(10.dp))

                    Text(
                        text = conversation.timeAgo,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = conversation.lastMessagePreview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(Modifier.width(8.dp))

                    if (unreadMessageCount > 0) {
                        Surface(shape = CircleShape, color = PixQTeal) {
                            Text(
                                text = unreadMessageCount.toString(),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }

                    IconButton(
                        onClick = onOpenMsgPreview,
                        modifier = Modifier.size(30.dp),
                        enabled = !deleteMode
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ExpandMore,
                            contentDescription = "Preview messages",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (newDashCount > 0) {
                Spacer(Modifier.width(10.dp))
                DashPillWithArrow(
                    count = newDashCount,
                    onArrowClick = onOpenDashPreview,
                    enabled = !deleteMode
                )
            }
        }
    }
}

/**
 * ✅ KEEP AS-IS (your current selector)
 */
@Composable
private fun DeleteSelectorPremium_HIGH_CONTRAST(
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
private fun DashPillWithArrow(
    count: Int,
    onArrowClick: () -> Unit,
    enabled: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dash",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.width(6.dp))

            Surface(shape = CircleShape, color = PixQTeal) {
                Text(
                    text = count.toString(),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(Modifier.width(6.dp))

            IconButton(
                onClick = onArrowClick,
                modifier = Modifier.size(28.dp),
                enabled = enabled
            ) {
                Icon(
                    imageVector = Icons.Filled.ExpandMore,
                    contentDescription = "Preview dashboards",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SearchChatDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Find a chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InputBar(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = "Type a name…"
                )
                Text(
                    text = "Start typing to search your chats",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        dismissButton = {
            TextButton(
                onClick = {
                    onQueryChange("")
                    onDismiss()
                }
            ) { Text("Clear") }
        }
    )
}

@Composable
private fun PremiumProfileCircle(photoUri: Uri?, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(64.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shadowElevation = PremiumShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        if (photoUri != null) {
            AsyncImage(
                model = photoUri,
                contentDescription = "Profile photo",
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AccountCircle,
                    contentDescription = "Add profile photo",
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PremiumActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = PixQTeal,
        shadowElevation = ActionButtonElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = PixQGold,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AddFriendDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add Friend") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Enter their PixQ number:")
                InputBar(value = input, onValueChange = { input = it }, placeholder = "PixQ number")
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(input.trim()) }, enabled = input.trim().isNotBlank()) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateGroupDialog(
    onDismiss: () -> Unit,
    onCreate: (Pair<String, String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }

    fun generateLink(): String {
        val code = (100000..999999).random().toString()
        return "pixq://group/$code"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Create Group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Group name:")
                InputBar(value = name, onValueChange = { name = it }, placeholder = "Weekend Plans")

                Button(
                    onClick = { link = generateLink() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    enabled = name.trim().isNotBlank()
                ) { Text("Generate PixQ group link") }

                if (link.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = link,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim() to link.trim()) },
                enabled = name.trim().isNotBlank() && link.trim().isNotBlank()
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (value.isBlank()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/* =============================================================================
   PREVIEW SHEET (kept as-is from your build)
   ============================================================================= */

@Composable
private fun PreviewSheetClassic(
    conversation: Conversation,
    type: PreviewType,
    unreadMessageCount: Int,
    newDashCount: Int,
    onOpenChat: () -> Unit
) {
    var dashIndex by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = conversation.displayTitle(), style = MaterialTheme.typography.titleLarge)

        when (type) {
            PreviewType.MSG -> {
                Text(text = "Messages", style = MaterialTheme.typography.titleMedium)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (conversation.lastMessagePreview.isNotBlank()) {
                            Text(
                                text = conversation.lastMessagePreview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "No messages yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onOpenChat) { Text("Open chat") }
                    }
                }
            }

            PreviewType.DASH -> {
                val firebaseConvoId = conversation.firebaseId
                val currentUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                var dashes by remember { mutableStateOf<List<DashPost>>(emptyList()) }

                if (firebaseConvoId.isNotBlank()) {
                    DisposableEffect(firebaseConvoId) {
                        val listener = PixQApi.listenDashes(firebaseConvoId) { posts ->
                            dashes = posts
                            if (dashIndex >= posts.size) dashIndex = (posts.size - 1).coerceAtLeast(0)
                        }
                        onDispose { PixQApi.stopListeningDashes(firebaseConvoId, listener) }
                    }
                }

                Text(text = "Dashboards", style = MaterialTheme.typography.titleMedium)

                if (dashes.isEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Loading dashes\u2026",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = onOpenChat) { Text("Open chat") }
                } else {
                    val dash = dashes[dashIndex.coerceIn(0, dashes.size - 1)]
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
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = dash.authorName.ifBlank { "Unknown" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = dash.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!dash.imageUrl.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(120.dp)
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
                                if (dash.timestamp > 0L) {
                                    val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                                    Text(
                                        text = sdf.format(Date(dash.timestamp)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { if (dashIndex > 0) dashIndex -= 1 },
                                            enabled = dashIndex > 0
                                        ) {
                                            Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Previous dash")
                                        }

                                        Text(
                                            text = "${dashIndex + 1} / ${dashes.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        IconButton(
                                            onClick = { if (dashIndex < dashes.size - 1) dashIndex += 1 },
                                            enabled = dashIndex < dashes.size - 1
                                        ) {
                                            Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Next dash")
                                        }
                                    }

                                    if (isMyDash) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = PixQTeal,
                                            shadowElevation = 4.dp,
                                            onClick = { /* TODO: navigate to edit dash */ }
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

                                DotsRow(total = dashes.size, current = dashIndex)
                            }
                        }
                    }

                    TextButton(onClick = onOpenChat) { Text("Open chat") }
                }
            }
        }
    }
}

@Composable
private fun DotsRow(total: Int, current: Int) {
    val shown = total.coerceAtMost(8)
    val start = if (total <= shown) 0 else (current - shown / 2).coerceIn(0, total - shown)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(shown) { i ->
            val idx = start + i
            val selected = idx == current

            Surface(
                modifier = Modifier.size(if (selected) 8.dp else 6.dp),
                shape = CircleShape,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            ) {}
            if (i != shown - 1) Spacer(Modifier.width(8.dp))
        }
    }
}


private fun blend(base: Color, overlay: Color): Color {
    val a = overlay.alpha
    val r = (overlay.red * a) + (base.red * (1f - a))
    val g = (overlay.green * a) + (base.green * (1f - a))
    val b = (overlay.blue * a) + (base.blue * (1f - a))
    return Color(r, g, b, 1f)
}

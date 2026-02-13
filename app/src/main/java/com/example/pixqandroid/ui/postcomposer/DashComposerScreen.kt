@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.pixqandroid.ui.postcomposer

import android.content.ContentValues
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.pixqandroid.data.AppPrefs
import com.example.pixqandroid.data.chat.PixQApi
import com.example.pixqandroid.model.Conversation
import com.example.pixqandroid.ui.theme.PixQGold
import com.example.pixqandroid.ui.theme.PixQTeal

/**
 * Dash composer that works in two modes:
 * - **Single-chat mode**: convoId is provided (from ChatScreen "Post Dash" menu).
 *   Skips chat selector, posts directly.
 * - **Multi-chat mode**: convoId is empty (from HomeScreen "New Dash" button).
 *   Shows a chat selector so the user can pick target chats.
 */
@Composable
fun DashComposerScreen(
    convoId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val statusTopDp = (statusTopPx.toFloat() / density.density).dp

    val singleChatMode = convoId.isNotBlank()

    // Step: CONTENT (pick media + text) → SELECT_CHATS → posting
    var step by remember { mutableStateOf(DashStep.CONTENT) }

    // Content state
    var text by remember { mutableStateOf("") }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }
    var selectedMediaMime by remember { mutableStateOf<String?>(null) }
    var isPosting by remember { mutableStateOf(false) }

    // Chat selector state (only used in multi-chat mode)
    var chats by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    val selectedChats = remember { mutableStateMapOf<String, Boolean>() }

    // Load conversations for the chat selector
    if (!singleChatMode) {
        DisposableEffect(Unit) {
            val listener = PixQApi.listenConversations { convos ->
                chats = convos
                convos.forEach { c ->
                    val fbId = c.firebaseId
                    if (fbId.isNotBlank() && !selectedChats.containsKey(fbId)) {
                        selectedChats[fbId] = false
                    }
                }
            }
            onDispose { PixQApi.stopListeningConversations(listener) }
        }
    }

    // Camera capture URI
    var cameraPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var cameraVideoUri by remember { mutableStateOf<Uri?>(null) }

    // Launchers
    val galleryPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
            selectedMediaMime = "image/*"
        }
    }

    val galleryVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
            selectedMediaMime = "video/*"
        }
    }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedMediaUri = uri
            selectedMediaMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        }
    }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraPhotoUri != null) {
            selectedMediaUri = cameraPhotoUri
            selectedMediaMime = "image/jpeg"
        }
    }

    val cameraVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        if (success && cameraVideoUri != null) {
            selectedMediaUri = cameraVideoUri
            selectedMediaMime = "video/mp4"
        }
    }

    fun createCameraImageUri(): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "dash_photo_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        }
        return context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    }

    fun createCameraVideoUri(): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "dash_video_${System.currentTimeMillis()}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        }
        return context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
    }

    val canPost = text.isNotBlank() && !isPosting
    val selectedChatCount = selectedChats.values.count { it }

    fun doPost(targetConvoIds: List<String>) {
        isPosting = true
        val userName = AppPrefs.getName(context).ifBlank { "Anonymous" }
        var remaining = targetConvoIds.size
        var anyFailed = false

        fun onOneComplete(success: Boolean) {
            if (!success) anyFailed = true
            remaining--
            if (remaining <= 0) {
                isPosting = false
                val msg = if (!anyFailed) "Dash posted to ${targetConvoIds.size} chat${if (targetConvoIds.size > 1) "s" else ""}"
                else "Some Dash posts failed"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                if (!anyFailed) onBack()
            }
        }

        targetConvoIds.forEach { targetId ->
            if (selectedMediaUri != null) {
                PixQApi.uploadDashImage(targetId, selectedMediaUri!!) { imageUrl ->
                    PixQApi.publishDash(
                        convoId = targetId,
                        text = text.trim(),
                        userName = userName,
                        imageUrl = imageUrl,
                        audience = "everyone"
                    ) { success -> onOneComplete(success) }
                }
            } else {
                PixQApi.publishDash(
                    convoId = targetId,
                    text = text.trim(),
                    userName = userName,
                    imageUrl = null,
                    audience = "everyone"
                ) { success -> onOneComplete(success) }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTopDp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    when (step) {
                        DashStep.CONTENT -> onBack()
                        DashStep.SELECT_CHATS -> step = DashStep.CONTENT
                    }
                }) {
                    Icon(
                        Icons.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when (step) {
                        DashStep.CONTENT -> "New Dash"
                        DashStep.SELECT_CHATS -> "Select Chats"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            when (step) {
                DashStep.CONTENT -> ContentStep(
                    text = text,
                    onTextChange = { text = it },
                    selectedMediaUri = selectedMediaUri,
                    selectedMediaMime = selectedMediaMime,
                    canPost = canPost,
                    isPosting = isPosting,
                    singleChatMode = singleChatMode,
                    onPickGalleryPhoto = {
                        galleryPhotoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onPickGalleryVideo = {
                        galleryVideoLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onPickFile = {
                        fileLauncher.launch(arrayOf("*/*"))
                    },
                    onTakeCameraPhoto = {
                        val uri = createCameraImageUri()
                        if (uri != null) {
                            cameraPhotoUri = uri
                            cameraPhotoLauncher.launch(uri)
                        }
                    },
                    onTakeCameraVideo = {
                        val uri = createCameraVideoUri()
                        if (uri != null) {
                            cameraVideoUri = uri
                            cameraVideoLauncher.launch(uri)
                        }
                    },
                    onClearMedia = { selectedMediaUri = null; selectedMediaMime = null },
                    onNext = {
                        if (singleChatMode) {
                            doPost(listOf(convoId))
                        } else {
                            step = DashStep.SELECT_CHATS
                        }
                    }
                )

                DashStep.SELECT_CHATS -> ChatSelectorStep(
                    chats = chats,
                    selectedChats = selectedChats,
                    selectedCount = selectedChatCount,
                    isPosting = isPosting,
                    onToggle = { fbId ->
                        selectedChats[fbId] = !(selectedChats[fbId] ?: false)
                    },
                    onPost = {
                        val targetIds = selectedChats.filterValues { it }.keys.toList()
                        if (targetIds.isNotEmpty()) doPost(targetIds)
                    }
                )
            }
        }
    }
}

private enum class DashStep { CONTENT, SELECT_CHATS }

@Composable
private fun ContentStep(
    text: String,
    onTextChange: (String) -> Unit,
    selectedMediaUri: Uri?,
    selectedMediaMime: String?,
    canPost: Boolean,
    isPosting: Boolean,
    singleChatMode: Boolean,
    onPickGalleryPhoto: () -> Unit,
    onPickGalleryVideo: () -> Unit,
    onPickFile: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onTakeCameraVideo: () -> Unit,
    onClearMedia: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Text input card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .padding(16.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    modifier = Modifier.fillMaxSize(),
                    cursorBrush = SolidColor(PixQTeal),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    decorationBox = { inner ->
                        if (text.isBlank()) {
                            Text(
                                text = "What\u2019s happening?",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                        }
                        inner()
                    }
                )
            }
        }

        // Media preview
        if (selectedMediaUri != null) {
            val isImage = selectedMediaMime?.startsWith("image") == true
            Surface(
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (isImage) {
                        AsyncImage(
                            model = selectedMediaUri,
                            contentDescription = "Selected media",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    if (selectedMediaMime?.startsWith("video") == true) Icons.Filled.Videocam
                                    else Icons.Filled.Description,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (selectedMediaMime?.startsWith("video") == true) "Video selected"
                                    else "File selected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Remove media button
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(28.dp)
                            .clickable(onClick = onClearMedia),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shadowElevation = 4.dp
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "\u2715",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Media picker buttons row
        Text(
            text = "Add content",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaPickerChip(
                icon = Icons.Filled.Image,
                label = "Photo",
                onClick = onPickGalleryPhoto,
                modifier = Modifier.weight(1f)
            )
            MediaPickerChip(
                icon = Icons.Filled.VideoLibrary,
                label = "Video",
                onClick = onPickGalleryVideo,
                modifier = Modifier.weight(1f)
            )
            MediaPickerChip(
                icon = Icons.Filled.Description,
                label = "File",
                onClick = onPickFile,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaPickerChip(
                icon = Icons.Filled.CameraAlt,
                label = "Camera",
                onClick = onTakeCameraPhoto,
                modifier = Modifier.weight(1f)
            )
            MediaPickerChip(
                icon = Icons.Filled.Videocam,
                label = "Record",
                onClick = onTakeCameraVideo,
                modifier = Modifier.weight(1f)
            )
            // Spacer so the row stays balanced with 3 items above
            Spacer(Modifier.weight(1f))
        }

        Spacer(Modifier.weight(1f))

        // Next / Post button
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(bottom = 0.dp),
            shape = RoundedCornerShape(999.dp),
            color = if (canPost) PixQTeal else MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = if (canPost) 10.dp else 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)),
            onClick = { if (canPost) onNext() }
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        isPosting -> "Posting..."
                        singleChatMode -> "Post Dash"
                        else -> "Next: Select Chats"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (canPost) PixQGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MediaPickerChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChatSelectorStep(
    chats: List<Conversation>,
    selectedChats: Map<String, Boolean>,
    selectedCount: Int,
    isPosting: Boolean,
    onToggle: (String) -> Unit,
    onPost: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Choose which chats to post your Dash to:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(
                items = chats.filter { it.firebaseId.isNotBlank() },
                key = { it.id }
            ) { convo ->
                val fbId = convo.firebaseId
                val checked = selectedChats[fbId] ?: false

                ChatSelectorRow(
                    conversation = convo,
                    selected = checked,
                    onToggle = { onToggle(fbId) }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Post button
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(999.dp),
            color = if (selectedCount > 0 && !isPosting) PixQTeal
            else MaterialTheme.colorScheme.surfaceVariant,
            shadowElevation = if (selectedCount > 0 && !isPosting) 10.dp else 0.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.10f)),
            onClick = { if (selectedCount > 0 && !isPosting) onPost() }
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        isPosting -> "Posting..."
                        selectedCount == 0 -> "Select at least 1 chat"
                        else -> "Post Dash to $selectedCount chat${if (selectedCount > 1) "s" else ""}"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (selectedCount > 0 && !isPosting) PixQGold
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ChatSelectorRow(
    conversation: Conversation,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val cleanGrey = Color(0xFFE1E5EA)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        shadowElevation = 4.dp,
        border = BorderStroke(
            1.dp,
            if (selected) PixQTeal.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox circle
            Surface(
                modifier = Modifier
                    .size(22.dp)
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
                            modifier = Modifier.size(12.dp),
                            shape = CircleShape,
                            color = PixQTeal,
                            shadowElevation = 3.dp
                        ) {}
                    }
                }
            }

            Spacer(Modifier.width(14.dp))

            Text(
                text = conversation.displayTitle(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

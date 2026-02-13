package com.example.pixqandroid.data.firebase

import android.net.Uri
import android.util.Log
import com.example.pixqandroid.model.ChatMediaType
import com.example.pixqandroid.model.ChatMessage
import com.example.pixqandroid.model.Conversation
import com.example.pixqandroid.model.DashPost
import com.example.pixqandroid.model.MessageReaction
import com.example.pixqandroid.model.MessageSync
import com.example.pixqandroid.model.Participant
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Central Firebase repository handling all RTDB + Storage operations.
 */
object FirebaseRepo {

    private const val TAG = "FirebaseRepo"

    private val db by lazy { FirebaseDatabase.getInstance() }
    private val storage by lazy { FirebaseStorage.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    val currentUid: String? get() = auth.currentUser?.uid

    /** Maps Int hashCode IDs → Firebase string convo keys */
    private val convoIdMap = mutableMapOf<Int, String>()
    private val conversationCache = mutableMapOf<Int, Conversation>()

    /** Tracks active message queries so listeners can be properly removed */
    private val messageQueries = mutableMapOf<String, com.google.firebase.database.Query>()

    fun getFirebaseConvoId(hashId: Int): String? = convoIdMap[hashId]

    fun getCachedConversation(hashId: Int): Conversation? = conversationCache[hashId]

    // ── Init: enable disk persistence ──
    private var persistenceEnabled = false
    fun enableOfflinePersistence() {
        if (!persistenceEnabled) {
            try {
                db.setPersistenceEnabled(true)
                persistenceEnabled = true
            } catch (_: Exception) { /* already called */ }
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  USER PROFILES  (/users/{uid}/)
    // ═══════════════════════════════════════════════════════════════════

    data class UserProfile(
        val uid: String = "",
        val name: String = "",
        val email: String = "",
        val phone: String = "",
        val pixqNumber: String = "",
        val profilePhotoUrl: String = "",
        val createdAt: Any? = null
    )

    fun writeUserProfile(profile: UserProfile, onComplete: (Boolean) -> Unit = {}) {
        val uid = profile.uid.ifBlank { currentUid ?: return onComplete(false) }
        val data = mapOf(
            "uid" to uid,
            "name" to profile.name,
            "email" to profile.email,
            "phone" to profile.phone,
            "pixqNumber" to profile.pixqNumber,
            "profilePhotoUrl" to profile.profilePhotoUrl,
            "createdAt" to ServerValue.TIMESTAMP
        )
        db.getReference("users").child(uid).setValue(data)
            .addOnSuccessListener {
                // Write lookup index so other users can find this user by PixQ number
                if (profile.pixqNumber.isNotBlank()) {
                    db.getReference("pixq_lookup/${profile.pixqNumber}").setValue(uid)
                }
                onComplete(true)
            }
            .addOnFailureListener { Log.e(TAG, "writeUserProfile failed", it); onComplete(false) }
    }

    fun readUserProfile(uid: String, onResult: (UserProfile?) -> Unit) {
        db.getReference("users").child(uid).get()
            .addOnSuccessListener { snap ->
                if (!snap.exists()) { onResult(null); return@addOnSuccessListener }
                onResult(snapToUserProfile(snap))
            }
            .addOnFailureListener { Log.e(TAG, "readUserProfile failed", it); onResult(null) }
    }

    fun lookupUserByPixQNumber(pixqNumber: String, onResult: (UserProfile?) -> Unit) {
        // Read from the direct lookup index (avoids orderByChild query that
        // fails without parent-level read access on /users)
        db.getReference("pixq_lookup/$pixqNumber").get()
            .addOnSuccessListener { snap ->
                val uid = snap.getValue(String::class.java)
                if (uid == null) { onResult(null); return@addOnSuccessListener }
                readUserProfile(uid, onResult)
            }
            .addOnFailureListener { onResult(null) }
    }

    /**
     * Generate a PixQ number that is guaranteed unique in Firebase.
     * Uses nanoTime + uid hashCode + random to avoid emulator seed collisions.
     * Verifies against Firebase /users before returning.
     */
    fun generateUniquePixQNumber(uid: String, onResult: (String) -> Unit, attempt: Int = 0) {
        if (attempt > 10) {
            // Fallback: combine millis + uid hash — virtually impossible to collide
            val combined = (System.currentTimeMillis() xor uid.hashCode().toLong()).let {
                kotlin.math.abs(it) % 10_000_000L
            }
            val fallback = "PXQ-${combined.toString().padStart(7, '0')}"
            Log.w(TAG, "PixQ generation exhausted retries, using fallback: $fallback")
            onResult(fallback)
            return
        }

        // Mix three entropy sources: nanoTime, uid hashCode, SecureRandom
        val nano = System.nanoTime()
        val uidHash = uid.hashCode().toLong()
        val rand = java.security.SecureRandom().nextLong()
        val mixed = kotlin.math.abs(nano xor uidHash xor rand) % 9_000_000L + 1_000_000L
        val candidate = "PXQ-$mixed"

        // Verify it doesn't already exist via the direct lookup index
        db.getReference("pixq_lookup/$candidate").get()
            .addOnSuccessListener { snap ->
                if (!snap.exists()) {
                    Log.d(TAG, "PixQ number $candidate is unique (attempt $attempt)")
                    onResult(candidate)
                } else {
                    Log.d(TAG, "PixQ number collision on $candidate, retrying (attempt ${attempt + 1})")
                    generateUniquePixQNumber(uid, onResult, attempt + 1)
                }
            }
            .addOnFailureListener { err ->
                Log.e(TAG, "Failed to check PixQ uniqueness, using candidate anyway", err)
                onResult(candidate)
            }
    }

    fun uploadProfilePhoto(uid: String, fileUri: Uri, onComplete: (String?) -> Unit) {
        val ref = storage.getReference("profile_photos/$uid.jpg")
        ref.putFile(fileUri)
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception!!
                ref.downloadUrl
            }
            .addOnSuccessListener { downloadUrl ->
                val url = downloadUrl.toString()
                db.getReference("users").child(uid).child("profilePhotoUrl").setValue(url)
                onComplete(url)
            }
            .addOnFailureListener { Log.e(TAG, "uploadProfilePhoto failed", it); onComplete(null) }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  CONVERSATIONS  (/conversations/{convoId}/)
    // ═══════════════════════════════════════════════════════════════════

    fun createConversation(
        participantUids: List<String>,
        participantNames: Map<String, String>,
        isGroup: Boolean = false,
        groupTitle: String = "",
        onComplete: (String?) -> Unit
    ) {
        val convoRef = db.getReference("conversations").push()
        val convoId = convoRef.key ?: return onComplete(null)

        val participants = mutableMapOf<String, Any>()
        participantUids.forEach { uid ->
            participants[uid] = mapOf(
                "name" to (participantNames[uid] ?: ""),
                "joinedAt" to ServerValue.TIMESTAMP
            )
        }

        val data = mapOf(
            "id" to convoId,
            "isGroup" to isGroup,
            "title" to groupTitle,
            "participants" to participants,
            "lastMessage" to "",
            "lastMessageTime" to ServerValue.TIMESTAMP,
            "createdAt" to ServerValue.TIMESTAMP
        )

        convoRef.setValue(data)
            .addOnSuccessListener {
                // Also write convo ID to each participant's convo list
                participantUids.forEach { uid ->
                    db.getReference("user_conversations/$uid/$convoId").setValue(true)
                }
                onComplete(convoId)
            }
            .addOnFailureListener { Log.e(TAG, "createConversation failed", it); onComplete(null) }
    }

    fun listenConversations(uid: String, onUpdate: (List<Conversation>) -> Unit): ValueEventListener {
        val ref = db.getReference("user_conversations/$uid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val convoIds = snapshot.children.mapNotNull { it.key }
                if (convoIds.isEmpty()) { onUpdate(emptyList()); return }
                fetchConversationDetails(convoIds, uid, onUpdate)
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "listenConversations cancelled", error.toException())
            }
        }
        ref.addValueEventListener(listener)
        return listener
    }

    fun stopListeningConversations(uid: String, listener: ValueEventListener) {
        db.getReference("user_conversations/$uid").removeEventListener(listener)
    }

    fun fetchSingleConversation(convoId: String, onResult: (Conversation?) -> Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return onResult(null)
        db.getReference("conversations/$convoId").get()
            .addOnSuccessListener { snap ->
                if (snap.exists()) onResult(snapToConversation(snap, uid))
                else onResult(null)
            }
            .addOnFailureListener { onResult(null) }
    }

    private fun fetchConversationDetails(
        convoIds: List<String>,
        currentUid: String,
        onUpdate: (List<Conversation>) -> Unit
    ) {
        val convosRef = db.getReference("conversations")
        val results = mutableListOf<Conversation>()
        var remaining = convoIds.size

        convoIds.forEach { convoId ->
            convosRef.child(convoId).get().addOnSuccessListener { snap ->
                if (snap.exists()) {
                    results.add(snapToConversation(snap, currentUid))
                }
                remaining--
                if (remaining <= 0) {
                    val sorted = results.sortedByDescending { it.lastMessageTimeMs }
                    onUpdate(sorted)
                    // For any conversation with empty friendName, try to look up the friend's profile
                    sorted.filter { it.friendName.isBlank() && it.friendUid.isNotBlank() && !it.isGroup }
                        .forEach { convo ->
                            readUserProfile(convo.friendUid) { profile ->
                                if (profile != null && profile.name.isNotBlank()) {
                                    val updated = convo.copy(friendName = profile.name)
                                    conversationCache[convo.id] = updated
                                    // Re-emit with the updated list
                                    val refreshed = sorted.map { c ->
                                        if (c.id == convo.id) updated else c
                                    }
                                    onUpdate(refreshed)
                                }
                            }
                        }
                }
            }.addOnFailureListener {
                remaining--
                if (remaining <= 0) onUpdate(results)
            }
        }
    }

    private fun snapToConversation(snap: DataSnapshot, currentUid: String): Conversation {
        val convoId = snap.child("id").getValue(String::class.java) ?: snap.key ?: ""
        val isGroup = snap.child("isGroup").getValue(Boolean::class.java) ?: false
        val title = snap.child("title").getValue(String::class.java) ?: ""
        val lastMessage = snap.child("lastMessage").getValue(String::class.java) ?: ""
        val lastMessageTime = snap.child("lastMessageTime").getValue(Long::class.java) ?: 0L

        val participantsSnap = snap.child("participants")
        val participants = mutableListOf<Participant>()
        var friendName = ""
        var friendUid = ""
        var idx = 0

        participantsSnap.children.forEach { child ->
            val pUid = child.key ?: return@forEach
            val pName = child.child("name").getValue(String::class.java) ?: ""
            participants.add(Participant(id = idx++, displayName = pName))
            if (!isGroup && pUid != currentUid) {
                friendName = pName
                friendUid = pUid
            }
        }

        // Fallback: if friendName is empty, try to extract from lastMessage ("name: text")
        if (friendName.isBlank() && !isGroup && lastMessage.contains(": ")) {
            val extracted = lastMessage.substringBefore(": ").trim()
            if (extracted.isNotBlank()) friendName = extracted
        }

        // For 1-on-1 chats, strip the "name: " prefix from preview since name is already shown
        val preview = if (!isGroup && lastMessage.contains(": ")) {
            lastMessage.substringAfter(": ")
        } else {
            lastMessage
        }

        val hashId = convoId.hashCode()
        convoIdMap[hashId] = convoId

        val convo = Conversation(
            id = hashId,
            friendName = friendName,
            friendUid = friendUid,
            lastMessagePreview = preview,
            timeAgo = formatTimestamp(lastMessageTime),
            lastMessageTimeMs = lastMessageTime,
            isGroup = isGroup,
            title = title,
            participants = participants,
            firebaseId = convoId
        )
        conversationCache[hashId] = convo
        return convo
    }

    private fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return ""
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = millis }
        val date = Date(millis)

        val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)

        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val isYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
                yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)

        return when {
            sameDay -> SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
            isYesterday -> "Yesterday"
            now.get(Calendar.YEAR) == then.get(Calendar.YEAR) ->
                SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
            else -> SimpleDateFormat("MM/dd/yy", Locale.getDefault()).format(date)
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  MESSAGES  (/messages/{convoId}/{msgId}/)
    // ═══════════════════════════════════════════════════════════════════

    fun sendMessage(
        convoId: String,
        text: String,
        senderUid: String,
        senderName: String,
        replyToId: String? = null,
        replyToText: String? = null,
        replyToSenderName: String? = null,
        mediaUrl: String? = null,
        mediaType: String? = null,
        mediaName: String? = null,
        audioUrl: String? = null,
        audioDurationSec: Int? = null,
        viewOnce: Boolean = false,
        isSystem: Boolean = false,
        onComplete: (String?) -> Unit = {}
    ) {
        val msgRef = db.getReference("messages/$convoId").push()
        val msgId = msgRef.key ?: return onComplete(null)

        val data = mutableMapOf<String, Any?>(
            "id" to msgId,
            "senderUid" to senderUid,
            "senderName" to senderName,
            "text" to text,
            "timestamp" to ServerValue.TIMESTAMP,
            "sync" to MessageSync.SENT.name,
            "viewOnce" to viewOnce,
            "isSystem" to isSystem,
            "isDeleted" to false
        )
        if (replyToId != null) data["replyToId"] = replyToId
        if (replyToText != null) data["replyToText"] = replyToText
        if (replyToSenderName != null) data["replyToSenderName"] = replyToSenderName
        if (mediaUrl != null) data["mediaUrl"] = mediaUrl
        if (mediaType != null) data["mediaType"] = mediaType
        if (mediaName != null) data["mediaName"] = mediaName
        if (audioUrl != null) data["audioUrl"] = audioUrl
        if (audioDurationSec != null) data["audioDurationSec"] = audioDurationSec

        msgRef.setValue(data)
            .addOnSuccessListener {
                // Update conversation last message
                val preview = when {
                    audioUrl != null -> "Voice Pix"
                    mediaType != null -> when (mediaType) {
                        "IMAGE" -> "Photo attached"
                        "VIDEO" -> "Video attached"
                        else -> "File attached"
                    }
                    isSystem -> text
                    else -> text.take(80)
                }
                val convoUpdate = mapOf<String, Any>(
                    "lastMessage" to "$senderName: $preview",
                    "lastMessageTime" to ServerValue.TIMESTAMP
                )
                db.getReference("conversations/$convoId").updateChildren(convoUpdate)
                onComplete(msgId)
            }
            .addOnFailureListener { Log.e(TAG, "sendMessage failed", it); onComplete(null) }
    }

    fun listenMessages(convoId: String, currentUid: String, onUpdate: (List<ChatMessage>) -> Unit): ValueEventListener {
        val query = db.getReference("messages/$convoId").orderByChild("timestamp").limitToLast(200)
        messageQueries[convoId] = query
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val messages = snapshot.children.mapNotNull { snapToMessage(it, currentUid) }
                onUpdate(messages)
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "listenMessages cancelled", error.toException())
            }
        }
        query.addValueEventListener(listener)
        return listener
    }

    fun stopListeningMessages(convoId: String, listener: ValueEventListener) {
        val query = messageQueries.remove(convoId)
        if (query != null) {
            query.removeEventListener(listener)
        } else {
            db.getReference("messages/$convoId").removeEventListener(listener)
        }
    }

    fun deleteMessageForEveryone(convoId: String, msgId: String) {
        val updates = mapOf<String, Any?>(
            "isDeleted" to true,
            "text" to "",
            "mediaUrl" to null,
            "audioUrl" to null,
            "reactions" to null
        )
        db.getReference("messages/$convoId/$msgId").updateChildren(updates)
    }

    fun markMessageRead(convoId: String, msgId: String) {
        db.getReference("messages/$convoId/$msgId/sync").setValue(MessageSync.READ.name)
    }

    fun addReaction(convoId: String, msgId: String, emoji: String, senderUid: String) {
        db.getReference("messages/$convoId/$msgId/reactions/$senderUid").setValue(emoji)
    }

    fun removeReaction(convoId: String, msgId: String, senderUid: String) {
        db.getReference("messages/$convoId/$msgId/reactions/$senderUid").removeValue()
    }

    private fun snapToMessage(snap: DataSnapshot, currentUid: String): ChatMessage? {
        val msgId = snap.child("id").getValue(String::class.java) ?: return null
        val senderUid = snap.child("senderUid").getValue(String::class.java) ?: ""
        val senderName = snap.child("senderName").getValue(String::class.java) ?: ""
        val text = snap.child("text").getValue(String::class.java) ?: ""
        val timestamp = snap.child("timestamp").getValue(Long::class.java) ?: 0L
        val syncStr = snap.child("sync").getValue(String::class.java) ?: "SENT"
        val viewOnce = snap.child("viewOnce").getValue(Boolean::class.java) ?: false
        val isSystem = snap.child("isSystem").getValue(Boolean::class.java) ?: false
        val isDeleted = snap.child("isDeleted").getValue(Boolean::class.java) ?: false

        val replyToId = snap.child("replyToId").getValue(String::class.java)
        val replyToText = snap.child("replyToText").getValue(String::class.java)
        val replyToSenderName = snap.child("replyToSenderName").getValue(String::class.java)

        val mediaUrl = snap.child("mediaUrl").getValue(String::class.java)
        val mediaTypeStr = snap.child("mediaType").getValue(String::class.java)
        val mediaName = snap.child("mediaName").getValue(String::class.java)
        val audioUrl = snap.child("audioUrl").getValue(String::class.java)
        val audioDurationSec = snap.child("audioDurationSec").getValue(Int::class.java)

        // Parse reactions
        val reactions = mutableListOf<MessageReaction>()
        snap.child("reactions").children.forEach { rSnap ->
            val rUid = rSnap.key ?: return@forEach
            val emoji = rSnap.getValue(String::class.java) ?: return@forEach
            reactions.add(MessageReaction(emoji = emoji, fromMe = rUid == currentUid, senderId = rUid.hashCode()))
        }

        val fromMe = senderUid == currentUid
        val timeStr = formatTimestamp(timestamp)
        val sync = runCatching { MessageSync.valueOf(syncStr) }.getOrDefault(MessageSync.SENT)
        val mediaType = mediaTypeStr?.let { runCatching { ChatMediaType.valueOf(it) }.getOrNull() }

        return ChatMessage(
            id = msgId.hashCode(),
            fromMe = fromMe,
            text = text,
            time = timeStr,
            isSystem = isSystem,
            audioPath = audioUrl,
            audioDurationSec = audioDurationSec,
            sync = sync,
            senderName = if (!fromMe) senderName else null,
            mediaUri = mediaUrl?.let { Uri.parse(it) },
            mediaType = mediaType,
            mediaName = mediaName,
            viewOnce = viewOnce,
            reactions = reactions,
            replyToId = replyToId?.hashCode(),
            replyToText = replyToText,
            replyToSenderName = replyToSenderName,
            isDeleted = isDeleted
        )
    }

    // ═══════════════════════════════════════════════════════════════════
    //  MEDIA / VOICE UPLOAD
    // ═══════════════════════════════════════════════════════════════════

    fun uploadMedia(
        convoId: String,
        fileUri: Uri,
        mimeType: String,
        onComplete: (String?) -> Unit
    ) {
        val ext = when {
            mimeType.startsWith("image") -> "jpg"
            mimeType.startsWith("video") -> "mp4"
            mimeType.startsWith("audio") -> "m4a"
            else -> "bin"
        }
        val ref = storage.getReference("chat_media/$convoId/${UUID.randomUUID()}.$ext")
        ref.putFile(fileUri)
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception!!
                ref.downloadUrl
            }
            .addOnSuccessListener { onComplete(it.toString()) }
            .addOnFailureListener { Log.e(TAG, "uploadMedia failed", it); onComplete(null) }
    }

    fun uploadVoice(convoId: String, file: File, onComplete: (String?) -> Unit) {
        val ref = storage.getReference("chat_media/$convoId/voice_${UUID.randomUUID()}.m4a")
        ref.putFile(Uri.fromFile(file))
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception!!
                ref.downloadUrl
            }
            .addOnSuccessListener { onComplete(it.toString()) }
            .addOnFailureListener { Log.e(TAG, "uploadVoice failed", it); onComplete(null) }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  FRIEND REQUESTS  (/friend_requests/{uid}/{fromUid})
    // ═══════════════════════════════════════════════════════════════════

    fun sendFriendRequest(toUid: String, fromUid: String, fromName: String, onComplete: (Boolean) -> Unit) {
        val data = mapOf(
            "fromUid" to fromUid,
            "fromName" to fromName,
            "timestamp" to ServerValue.TIMESTAMP,
            "status" to "pending"
        )
        db.getReference("friend_requests/$toUid/$fromUid").setValue(data)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun listenFriendRequests(uid: String, onUpdate: (List<Map<String, String>>) -> Unit): ValueEventListener {
        val ref = db.getReference("friend_requests/$uid")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val requests = snapshot.children.mapNotNull { child ->
                    val fromUid = child.child("fromUid").getValue(String::class.java) ?: return@mapNotNull null
                    val fromName = child.child("fromName").getValue(String::class.java) ?: ""
                    val status = child.child("status").getValue(String::class.java) ?: "pending"
                    if (status == "pending") mapOf("fromUid" to fromUid, "fromName" to fromName)
                    else null
                }
                onUpdate(requests)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        return listener
    }

    fun acceptFriendRequest(
        myUid: String,
        myName: String,
        friendUid: String,
        friendName: String,
        onComplete: (String?) -> Unit
    ) {
        // Remove the request
        db.getReference("friend_requests/$myUid/$friendUid").removeValue()
        // Create a conversation
        createConversation(
            participantUids = listOf(myUid, friendUid),
            participantNames = mapOf(myUid to myName, friendUid to friendName),
            isGroup = false,
            onComplete = { convoId ->
                if (convoId != null) {
                    // Send a system message so both users see the conversation with a preview
                    sendMessage(
                        convoId = convoId,
                        text = "You are now connected! Say hello \uD83D\uDC4B",
                        senderUid = myUid,
                        senderName = myName,
                        isSystem = true
                    )
                }
                onComplete(convoId)
            }
        )
    }

    fun rejectFriendRequest(myUid: String, friendUid: String) {
        db.getReference("friend_requests/$myUid/$friendUid").removeValue()
    }

    fun stopListeningFriendRequests(uid: String, listener: ValueEventListener) {
        db.getReference("friend_requests/$uid").removeEventListener(listener)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  GROUP MANAGEMENT
    // ═══════════════════════════════════════════════════════════════════

    fun createGroupConversation(
        creatorUid: String,
        creatorName: String,
        groupTitle: String,
        onComplete: (String?) -> Unit
    ) {
        createConversation(
            participantUids = listOf(creatorUid),
            participantNames = mapOf(creatorUid to creatorName),
            isGroup = true,
            groupTitle = groupTitle,
            onComplete = { convoId ->
                if (convoId != null) {
                    // Store invite link mapping
                    val code = (100000..999999).random().toString()
                    db.getReference("group_links/$code").setValue(convoId)
                }
                onComplete(convoId)
            }
        )
    }

    fun joinGroupByCode(code: String, uid: String, name: String, onComplete: (Boolean) -> Unit) {
        db.getReference("group_links/$code").get().addOnSuccessListener { snap ->
            val convoId = snap.getValue(String::class.java)
            if (convoId == null) { onComplete(false); return@addOnSuccessListener }
            // Add participant
            val participantData = mapOf(
                "name" to name,
                "joinedAt" to ServerValue.TIMESTAMP
            )
            db.getReference("conversations/$convoId/participants/$uid").setValue(participantData)
            db.getReference("user_conversations/$uid/$convoId").setValue(true)
            onComplete(true)
        }.addOnFailureListener { onComplete(false) }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  PRESENCE  (/presence/{uid}/)
    // ═══════════════════════════════════════════════════════════════════

    fun setOnlinePresence(uid: String, online: Boolean) {
        val ref = db.getReference("presence/$uid")
        if (online) {
            ref.setValue(mapOf("online" to true, "lastSeen" to ServerValue.TIMESTAMP))
            ref.onDisconnect().setValue(mapOf("online" to false, "lastSeen" to ServerValue.TIMESTAMP))
        } else {
            ref.setValue(mapOf("online" to false, "lastSeen" to ServerValue.TIMESTAMP))
        }
    }

    fun listenPresence(uid: String, onUpdate: (Boolean) -> Unit): ValueEventListener {
        val ref = db.getReference("presence/$uid/online")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onUpdate(snapshot.getValue(Boolean::class.java) ?: false)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        return listener
    }

    fun stopListeningPresence(uid: String, listener: ValueEventListener) {
        db.getReference("presence/$uid/online").removeEventListener(listener)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  READ RECEIPTS
    // ═══════════════════════════════════════════════════════════════════

    fun markDelivered(convoId: String, msgId: String) {
        db.getReference("messages/$convoId/$msgId/sync").setValue(MessageSync.DELIVERED.name)
    }

    fun markRead(convoId: String, msgId: String) {
        db.getReference("messages/$convoId/$msgId/sync").setValue(MessageSync.READ.name)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  BLOCK / REPORT
    // ═══════════════════════════════════════════════════════════════════

    fun blockUser(myUid: String, blockedUid: String, onComplete: (Boolean) -> Unit = {}) {
        db.getReference("blocks/$myUid/$blockedUid").setValue(ServerValue.TIMESTAMP)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun unblockUser(myUid: String, blockedUid: String) {
        db.getReference("blocks/$myUid/$blockedUid").removeValue()
    }

    fun isBlocked(myUid: String, otherUid: String, onResult: (Boolean) -> Unit) {
        db.getReference("blocks/$myUid/$otherUid").get()
            .addOnSuccessListener { onResult(it.exists()) }
            .addOnFailureListener { onResult(false) }
    }

    fun reportChat(reporterUid: String, convoId: String, reason: String, onComplete: (Boolean) -> Unit = {}) {
        val reportRef = db.getReference("reports").push()
        val data = mapOf(
            "reporterUid" to reporterUid,
            "conversationId" to convoId,
            "reason" to reason,
            "timestamp" to ServerValue.TIMESTAMP
        )
        reportRef.setValue(data)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  NUDGE (special system message)
    // ═══════════════════════════════════════════════════════════════════

    fun sendNudge(convoId: String, senderUid: String, senderName: String, onComplete: (Boolean) -> Unit = {}) {
        sendMessage(
            convoId = convoId,
            text = "$senderName sent a nudge",
            senderUid = senderUid,
            senderName = senderName,
            isSystem = true,
            onComplete = { onComplete(it != null) }
        )
    }

    // ═══════════════════════════════════════════════════════════════════
    //  POSTS  (/posts/{postId}/)
    // ═══════════════════════════════════════════════════════════════════

    fun publishPost(uid: String, userName: String, text: String, onComplete: (Boolean) -> Unit) {
        val postRef = db.getReference("posts").push()
        val data = mapOf(
            "authorUid" to uid,
            "authorName" to userName,
            "text" to text,
            "timestamp" to ServerValue.TIMESTAMP
        )
        postRef.setValue(data)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  DISAPPEARING MESSAGES (TTL cleanup)
    // ═══════════════════════════════════════════════════════════════════

    fun cleanupExpiredMessages(convoId: String, ttlMs: Long = 24 * 60 * 60 * 1000L) {
        val cutoff = System.currentTimeMillis() - ttlMs
        db.getReference("messages/$convoId")
            .orderByChild("timestamp")
            .endAt(cutoff.toDouble())
            .get()
            .addOnSuccessListener { snap ->
                snap.children.forEach { child ->
                    val isViewOnce = child.child("viewOnce").getValue(Boolean::class.java) ?: false
                    if (isViewOnce) {
                        child.ref.removeValue()
                    }
                }
            }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  DELETE ACCOUNT
    // ═══════════════════════════════════════════════════════════════════

    fun deleteAccount(uid: String, onComplete: (Boolean) -> Unit) {
        // First read the user's PixQ number so we can remove the lookup entry
        readUserProfile(uid) { profile ->
            val updates = mutableMapOf<String, Any?>(
                "users/$uid" to null,
                "presence/$uid" to null,
                "user_conversations/$uid" to null,
                "friend_requests/$uid" to null,
                "blocks/$uid" to null,
                "prekeys/$uid" to null
            )
            // Clean up the PixQ lookup index
            if (profile != null && profile.pixqNumber.isNotBlank()) {
                updates["pixq_lookup/${profile.pixqNumber}"] = null
            }
            db.getReference().updateChildren(updates).addOnSuccessListener {
                // Delete Firebase Auth account
                auth.currentUser?.delete()
                    ?.addOnSuccessListener { onComplete(true) }
                    ?.addOnFailureListener { onComplete(false) }
                    ?: onComplete(false)
            }.addOnFailureListener { onComplete(false) }
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  SIGNAL PREKEY BUNDLES  (/prekeys/{uid}/)
    // ═══════════════════════════════════════════════════════════════════

    fun uploadPreKeyBundle(uid: String, bundleData: Map<String, Any>, onComplete: (Boolean) -> Unit = {}) {
        db.getReference("prekeys/$uid").setValue(bundleData)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun fetchPreKeyBundle(uid: String, onResult: (DataSnapshot?) -> Unit) {
        db.getReference("prekeys/$uid").get()
            .addOnSuccessListener { onResult(if (it.exists()) it else null) }
            .addOnFailureListener { onResult(null) }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  FCM TOKEN
    // ═══════════════════════════════════════════════════════════════════

    fun saveFcmToken(uid: String, token: String) {
        db.getReference("fcm_tokens/$uid").setValue(token)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  READ CURSORS  (/readCursors/{uid}/{convoId})
    // ═══════════════════════════════════════════════════════════════════

    fun updateReadCursor(convoId: String, uid: String) {
        val ref = db.getReference("readCursors/$uid/$convoId")
        ref.setValue(ServerValue.TIMESTAMP)
            .addOnFailureListener { e ->
                Log.e(TAG, "updateReadCursor failed for $convoId, retrying...", e)
                // One retry
                ref.setValue(ServerValue.TIMESTAMP)
            }
    }

    /**
     * Listens to unread message counts for the given conversations using two
     * real-time listeners per conversation: one on the read cursor, one on
     * messages. Whenever either changes the unread count is recomputed and
     * the full map is emitted.
     *
     * Returns an opaque handle that must be passed to [stopListeningUnreadCounts].
     */
    fun listenUnreadCounts(
        uid: String,
        convoIds: List<String>,
        onUpdate: (Map<String, Int>) -> Unit
    ): UnreadListenerHandle {
        val counts = mutableMapOf<String, Int>()
        val handle = UnreadListenerHandle()

        convoIds.forEach { convoId ->
            counts[convoId] = 0

            var cursorTs = 0L
            var cursorReady = false
            var latestMsgSnap: DataSnapshot? = null

            val cursorRef = db.getReference("readCursors/$uid/$convoId")
            val messagesRef = db.getReference("messages/$convoId")

            fun recount(snapshot: DataSnapshot) {
                if (!cursorReady) {
                    latestMsgSnap = snapshot
                    return
                }
                val unread = snapshot.children.count { child ->
                    val ts = child.child("timestamp").getValue(Long::class.java) ?: 0L
                    val senderUid = child.child("senderUid").getValue(String::class.java) ?: ""
                    ts > cursorTs && senderUid != uid
                }
                counts[convoId] = unread
                onUpdate(counts.toMap())
            }

            val msgListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    latestMsgSnap = snapshot
                    recount(snapshot)
                }
                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "listenUnreadCounts/msg cancelled for $convoId", error.toException())
                }
            }
            messagesRef.addValueEventListener(msgListener)
            handle.entries.add(UnreadListenerEntry(messagesRef, msgListener))

            val cursorListener = object : ValueEventListener {
                override fun onDataChange(cursorSnap: DataSnapshot) {
                    cursorTs = cursorSnap.getValue(Long::class.java) ?: 0L
                    cursorReady = true
                    val snap = latestMsgSnap
                    if (snap != null) {
                        recount(snap)
                    } else {
                        messagesRef.get().addOnSuccessListener { msgSnap ->
                            latestMsgSnap = msgSnap
                            recount(msgSnap)
                        }
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "listenUnreadCounts/cursor cancelled for $convoId", error.toException())
                }
            }
            cursorRef.addValueEventListener(cursorListener)
            handle.entries.add(UnreadListenerEntry(cursorRef, cursorListener))
        }
        return handle
    }

    /** Opaque handle returned by [listenUnreadCounts]. */
    class UnreadListenerHandle {
        internal val entries = mutableListOf<UnreadListenerEntry>()
    }

    internal data class UnreadListenerEntry(
        val ref: com.google.firebase.database.DatabaseReference,
        val listener: ValueEventListener
    )

    fun stopListeningUnreadCounts(handle: UnreadListenerHandle?) {
        handle?.entries?.forEach { (ref, listener) ->
            ref.removeEventListener(listener)
        }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  DASHBOARDS  (/dashboards/{convoId}/{dashId})
    // ═══════════════════════════════════════════════════════════════════

    fun publishDash(
        convoId: String,
        uid: String,
        userName: String,
        text: String,
        imageUrl: String? = null,
        audience: String = "everyone",
        onComplete: (Boolean) -> Unit
    ) {
        val dashRef = db.getReference("dashboards/$convoId").push()
        val data = mutableMapOf<String, Any>(
            "authorUid" to uid,
            "authorName" to userName,
            "text" to text,
            "audience" to audience,
            "timestamp" to ServerValue.TIMESTAMP
        )
        if (imageUrl != null) data["imageUrl"] = imageUrl

        dashRef.setValue(data)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { Log.e(TAG, "publishDash failed", it); onComplete(false) }
    }

    fun updateDash(
        convoId: String,
        dashId: String,
        text: String,
        imageUrl: String? = null,
        audience: String = "everyone",
        onComplete: (Boolean) -> Unit
    ) {
        val ref = db.getReference("dashboards/$convoId/$dashId")
        val updates = mutableMapOf<String, Any>(
            "text" to text,
            "audience" to audience,
            "timestamp" to ServerValue.TIMESTAMP
        )
        if (imageUrl != null) updates["imageUrl"] = imageUrl

        ref.updateChildren(updates)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { Log.e(TAG, "updateDash failed", it); onComplete(false) }
    }

    fun listenDashes(convoId: String, onUpdate: (List<DashPost>) -> Unit): ValueEventListener {
        val ref = db.getReference("dashboards/$convoId")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dashes = snapshot.children.mapNotNull { child ->
                    val id = child.key ?: return@mapNotNull null
                    DashPost(
                        id = id,
                        authorUid = child.child("authorUid").getValue(String::class.java) ?: "",
                        authorName = child.child("authorName").getValue(String::class.java) ?: "",
                        text = child.child("text").getValue(String::class.java) ?: "",
                        imageUrl = child.child("imageUrl").getValue(String::class.java),
                        audience = child.child("audience").getValue(String::class.java) ?: "everyone",
                        timestamp = child.child("timestamp").getValue(Long::class.java) ?: 0L
                    )
                }.sortedByDescending { it.timestamp }
                onUpdate(dashes)
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e(TAG, "listenDashes cancelled for $convoId", error.toException())
            }
        }
        ref.addValueEventListener(listener)
        return listener
    }

    fun stopListeningDashes(convoId: String, listener: ValueEventListener) {
        db.getReference("dashboards/$convoId").removeEventListener(listener)
    }

    fun updateDashSeen(uid: String, convoId: String) {
        db.getReference("dashSeen/$uid/$convoId").setValue(ServerValue.TIMESTAMP)
    }

    fun listenUnseenDashCounts(
        uid: String,
        convoIds: List<String>,
        onUpdate: (Map<String, Int>) -> Unit
    ): List<Pair<String, ValueEventListener>> {
        val counts = mutableMapOf<String, Int>()
        val listeners = mutableListOf<Pair<String, ValueEventListener>>()

        convoIds.forEach { convoId ->
            counts[convoId] = 0
            val seenRef = db.getReference("dashSeen/$uid/$convoId")

            val listener = object : ValueEventListener {
                override fun onDataChange(seenSnap: DataSnapshot) {
                    val seenTs = seenSnap.getValue(Long::class.java) ?: 0L
                    db.getReference("dashboards/$convoId")
                        .orderByChild("timestamp").startAfter(seenTs.toDouble()).get()
                        .addOnSuccessListener { dashSnap ->
                            counts[convoId] = dashSnap.childrenCount.toInt()
                            onUpdate(counts.toMap())
                        }
                }
                override fun onCancelled(error: DatabaseError) {
                    Log.e(TAG, "listenUnseenDashCounts cancelled for $convoId", error.toException())
                }
            }
            seenRef.addValueEventListener(listener)
            listeners.add("dashSeen/$uid/$convoId" to listener)
        }
        return listeners
    }

    fun stopListeningUnseenDashCounts(listeners: List<Pair<String, ValueEventListener>>) {
        listeners.forEach { (path, listener) ->
            db.getReference(path).removeEventListener(listener)
        }
    }

    fun uploadDashImage(convoId: String, fileUri: Uri, onComplete: (String?) -> Unit) {
        val ref = storage.getReference("dash_media/$convoId/${UUID.randomUUID()}.jpg")
        ref.putFile(fileUri)
            .continueWithTask { task ->
                if (!task.isSuccessful) throw task.exception!!
                ref.downloadUrl
            }
            .addOnSuccessListener { onComplete(it.toString()) }
            .addOnFailureListener { Log.e(TAG, "uploadDashImage failed", it); onComplete(null) }
    }

    // ═══════════════════════════════════════════════════════════════════
    //  HELPERS
    // ═══════════════════════════════════════════════════════════════════

    private fun snapToUserProfile(snap: DataSnapshot): UserProfile {
        return UserProfile(
            uid = snap.child("uid").getValue(String::class.java) ?: snap.key ?: "",
            name = snap.child("name").getValue(String::class.java) ?: "",
            email = snap.child("email").getValue(String::class.java) ?: "",
            phone = snap.child("phone").getValue(String::class.java) ?: "",
            pixqNumber = snap.child("pixqNumber").getValue(String::class.java) ?: "",
            profilePhotoUrl = snap.child("profilePhotoUrl").getValue(String::class.java) ?: ""
        )
    }
}

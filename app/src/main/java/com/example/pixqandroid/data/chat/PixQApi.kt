package com.example.pixqandroid.data.chat

import android.net.Uri
import com.example.pixqandroid.data.firebase.FirebaseRepo
import com.example.pixqandroid.model.ChatMessage
import com.example.pixqandroid.model.Conversation
import com.example.pixqandroid.model.DashPost
import com.example.pixqandroid.model.SampleData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ValueEventListener
import java.io.File

/**
 * PixQApi = single door the UI can call.
 *
 * Now backed by FirebaseRepo for real operations.
 * Falls back to SampleData if user is not signed in (offline/demo mode).
 */
object PixQApi {

    private val currentUid: String? get() = FirebaseAuth.getInstance().currentUser?.uid

    // ═══════════════════════════════════════════════════════════════════
    //  CONVERSATIONS
    // ═══════════════════════════════════════════════════════════════════

    fun getConversations(): List<Conversation> {
        // Fallback for when Firebase hasn't loaded yet
        return SampleData.conversations()
    }

    fun listenConversations(onUpdate: (List<Conversation>) -> Unit): ValueEventListener? {
        val uid = currentUid ?: return null
        return FirebaseRepo.listenConversations(uid, onUpdate)
    }

    fun stopListeningConversations(listener: ValueEventListener?) {
        val uid = currentUid ?: return
        if (listener != null) FirebaseRepo.stopListeningConversations(uid, listener)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  MESSAGES
    // ═══════════════════════════════════════════════════════════════════

    fun getMessages(conversationId: Int): List<ChatMessage> {
        return SampleData.messagesFor(conversationId)
    }

    fun listenMessages(convoId: String, onUpdate: (List<ChatMessage>) -> Unit): ValueEventListener? {
        val uid = currentUid ?: return null
        return FirebaseRepo.listenMessages(convoId, uid, onUpdate)
    }

    fun stopListeningMessages(convoId: String, listener: ValueEventListener?) {
        if (listener != null) FirebaseRepo.stopListeningMessages(convoId, listener)
    }

    fun sendTextMessage(
        convoId: String,
        text: String,
        senderName: String,
        replyToId: String? = null,
        replyToText: String? = null,
        replyToSenderName: String? = null,
        viewOnce: Boolean = false,
        onComplete: (String?) -> Unit = {}
    ) {
        val uid = currentUid ?: return onComplete(null)
        FirebaseRepo.sendMessage(
            convoId = convoId,
            text = text,
            senderUid = uid,
            senderName = senderName,
            replyToId = replyToId,
            replyToText = replyToText,
            replyToSenderName = replyToSenderName,
            viewOnce = viewOnce,
            onComplete = onComplete
        )
    }

    // Legacy overload for compatibility with existing ChatScreen calls
    fun sendTextMessage(conversationId: Int, fromMe: Boolean, text: String, time: String): Boolean {
        val uid = currentUid ?: return false
        FirebaseRepo.sendMessage(
            convoId = conversationId.toString(),
            text = text,
            senderUid = uid,
            senderName = "Me"
        )
        return true
    }

    fun sendNudge(conversationId: Int): Boolean {
        val uid = currentUid ?: return false
        FirebaseRepo.sendNudge(
            convoId = conversationId.toString(),
            senderUid = uid,
            senderName = "Me"
        )
        return true
    }

    fun reportChat(conversationId: Int, reason: String): Boolean {
        val uid = currentUid ?: return false
        FirebaseRepo.reportChat(
            reporterUid = uid,
            convoId = conversationId.toString(),
            reason = reason
        )
        return true
    }

    fun uploadAudio(file: File): String? {
        // Now handled via FirebaseRepo.uploadVoice in the ChatScreen
        return file.name
    }

    fun sendVoiceMessage(
        conversationId: Int,
        fromMe: Boolean,
        voiceFilename: String,
        durationSec: Int,
        time: String
    ): Boolean {
        val uid = currentUid ?: return false
        FirebaseRepo.sendMessage(
            convoId = conversationId.toString(),
            text = "Voice Pix",
            senderUid = uid,
            senderName = "Me",
            audioUrl = voiceFilename,
            audioDurationSec = durationSec
        )
        return true
    }

    fun deleteMessage(conversationId: Int, messageId: Int, forEveryone: Boolean): Boolean {
        if (forEveryone) {
            FirebaseRepo.deleteMessageForEveryone(
                convoId = conversationId.toString(),
                msgId = messageId.toString()
            )
        }
        return true
    }

    // ═══════════════════════════════════════════════════════════════════
    //  MEDIA UPLOAD
    // ═══════════════════════════════════════════════════════════════════

    fun uploadMedia(convoId: String, fileUri: Uri, mimeType: String, onComplete: (String?) -> Unit) {
        FirebaseRepo.uploadMedia(convoId, fileUri, mimeType, onComplete)
    }

    fun uploadVoice(convoId: String, file: File, onComplete: (String?) -> Unit) {
        FirebaseRepo.uploadVoice(convoId, file, onComplete)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  FRIEND REQUESTS
    // ═══════════════════════════════════════════════════════════════════

    fun sendFriendRequest(toPixQNumber: String, myName: String, onComplete: (Boolean) -> Unit) {
        val uid = currentUid ?: return onComplete(false)
        // Normalize: strip any existing "PXQ-" prefix (case-insensitive), then prepend "PXQ-"
        val trimmed = toPixQNumber.trim()
        val raw = if (trimmed.uppercase().startsWith("PXQ-")) trimmed.substring(4) else trimmed
        val normalized = if (raw.isBlank()) return onComplete(false) else "PXQ-$raw"
        FirebaseRepo.lookupUserByPixQNumber(normalized) { profile ->
            if (profile == null) {
                onComplete(false)
                return@lookupUserByPixQNumber
            }
            FirebaseRepo.sendFriendRequest(
                toUid = profile.uid,
                fromUid = uid,
                fromName = myName,
                onComplete = onComplete
            )
        }
    }

    fun listenFriendRequests(onUpdate: (List<Map<String, String>>) -> Unit): ValueEventListener? {
        val uid = currentUid ?: return null
        return FirebaseRepo.listenFriendRequests(uid, onUpdate)
    }

    fun acceptFriendRequest(friendUid: String, friendName: String, myName: String, onComplete: (String?) -> Unit) {
        val uid = currentUid ?: return onComplete(null)
        FirebaseRepo.acceptFriendRequest(uid, myName, friendUid, friendName, onComplete)
    }

    fun rejectFriendRequest(friendUid: String) {
        val uid = currentUid ?: return
        FirebaseRepo.rejectFriendRequest(uid, friendUid)
    }

    fun stopListeningFriendRequests(listener: ValueEventListener?) {
        val uid = currentUid ?: return
        if (listener != null) FirebaseRepo.stopListeningFriendRequests(uid, listener)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  GROUP
    // ═══════════════════════════════════════════════════════════════════

    fun createGroup(groupTitle: String, creatorName: String, onComplete: (String?) -> Unit) {
        val uid = currentUid ?: return onComplete(null)
        FirebaseRepo.createGroupConversation(uid, creatorName, groupTitle, onComplete)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  PRESENCE
    // ═══════════════════════════════════════════════════════════════════

    fun setOnlinePresence(online: Boolean) {
        val uid = currentUid ?: return
        FirebaseRepo.setOnlinePresence(uid, online)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  BLOCK
    // ═══════════════════════════════════════════════════════════════════

    fun blockUser(blockedUid: String, onComplete: (Boolean) -> Unit = {}) {
        val uid = currentUid ?: return onComplete(false)
        FirebaseRepo.blockUser(uid, blockedUid, onComplete)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  DELETE ACCOUNT
    // ═══════════════════════════════════════════════════════════════════

    fun deleteAccount(onComplete: (Boolean) -> Unit) {
        val uid = currentUid ?: return onComplete(false)
        FirebaseRepo.deleteAccount(uid, onComplete)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  POSTS
    // ═══════════════════════════════════════════════════════════════════

    fun publishPost(text: String, userName: String, onComplete: (Boolean) -> Unit) {
        val uid = currentUid ?: return onComplete(false)
        FirebaseRepo.publishPost(uid, userName, text, onComplete)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  READ CURSORS (unread message tracking)
    // ═══════════════════════════════════════════════════════════════════

    fun updateReadCursor(convoId: String) {
        val uid = currentUid ?: return
        FirebaseRepo.updateReadCursor(convoId, uid)
    }

    fun listenUnreadCounts(
        convoIds: List<String>,
        onUpdate: (Map<String, Int>) -> Unit
    ): FirebaseRepo.UnreadListenerHandle? {
        val uid = currentUid ?: return null
        return FirebaseRepo.listenUnreadCounts(uid, convoIds, onUpdate)
    }

    fun stopListeningUnreadCounts(handle: FirebaseRepo.UnreadListenerHandle?) {
        FirebaseRepo.stopListeningUnreadCounts(handle)
    }

    // ═══════════════════════════════════════════════════════════════════
    //  DASHBOARDS (per-conversation dash posts)
    // ═══════════════════════════════════════════════════════════════════

    fun publishDash(
        convoId: String,
        text: String,
        imageUrl: String? = null,
        audience: String = "everyone",
        onComplete: (Boolean) -> Unit
    ) {
        val uid = currentUid ?: return onComplete(false)
        val userName = "" // Will be set by caller
        FirebaseRepo.publishDash(convoId, uid, userName, text, imageUrl, audience, onComplete)
    }

    fun publishDash(
        convoId: String,
        text: String,
        userName: String,
        imageUrl: String? = null,
        audience: String = "everyone",
        onComplete: (Boolean) -> Unit
    ) {
        val uid = currentUid ?: return onComplete(false)
        FirebaseRepo.publishDash(convoId, uid, userName, text, imageUrl, audience, onComplete)
    }

    fun updateDash(
        convoId: String,
        dashId: String,
        text: String,
        imageUrl: String? = null,
        audience: String = "everyone",
        onComplete: (Boolean) -> Unit
    ) {
        FirebaseRepo.updateDash(convoId, dashId, text, imageUrl, audience, onComplete)
    }

    fun listenDashes(convoId: String, onUpdate: (List<DashPost>) -> Unit): ValueEventListener {
        return FirebaseRepo.listenDashes(convoId, onUpdate)
    }

    fun stopListeningDashes(convoId: String, listener: ValueEventListener) {
        FirebaseRepo.stopListeningDashes(convoId, listener)
    }

    fun updateDashSeen(convoId: String) {
        val uid = currentUid ?: return
        FirebaseRepo.updateDashSeen(uid, convoId)
    }

    fun listenUnseenDashCounts(
        convoIds: List<String>,
        onUpdate: (Map<String, Int>) -> Unit
    ): List<Pair<String, ValueEventListener>>? {
        val uid = currentUid ?: return null
        return FirebaseRepo.listenUnseenDashCounts(uid, convoIds, onUpdate)
    }

    fun stopListeningUnseenDashCounts(listeners: List<Pair<String, ValueEventListener>>?) {
        if (listeners != null) FirebaseRepo.stopListeningUnseenDashCounts(listeners)
    }

    fun uploadDashImage(convoId: String, fileUri: Uri, onComplete: (String?) -> Unit) {
        FirebaseRepo.uploadDashImage(convoId, fileUri, onComplete)
    }
}

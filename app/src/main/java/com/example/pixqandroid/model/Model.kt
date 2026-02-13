package com.example.pixqandroid.model

import android.net.Uri

data class Participant(
    val id: Int,
    val displayName: String
)

data class Conversation(
    val id: Int,
    val friendName: String = "",
    val friendUid: String = "",
    val lastMessagePreview: String = "",
    val timeAgo: String = "",
    val lastMessageTimeMs: Long = 0L,
    val isGroup: Boolean = false,
    val title: String = "",
    val participants: List<Participant> = emptyList(),
    val firebaseId: String = ""
) {
    fun displayTitle(): String =
        if (isGroup) title.ifBlank { "Group chat" } else friendName
}

enum class MessageSync { PENDING, SENT, DELIVERED, READ, FAILED }

enum class ChatMediaType { IMAGE, VIDEO, FILE }

data class ChatMessage(
    val id: Int,
    val fromMe: Boolean,
    val text: String,
    val time: String,
    val isSystem: Boolean = false,

    // voice
    val audioPath: String? = null,
    val audioDurationSec: Int? = null,

    // delivery state
    val sync: MessageSync = MessageSync.SENT,

    // group sender
    val senderId: Int? = null,
    val senderName: String? = null,

    // attachments
    val mediaUri: Uri? = null,
    val mediaType: ChatMediaType? = null,
    val mediaName: String? = null,

    // view once
    val viewOnce: Boolean = false,

    // reactions
    val reactions: List<MessageReaction> = emptyList(),

    // reply / quote
    val replyToId: Int? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,

    // delete / unsend
    val isDeleted: Boolean = false
)


data class MessageReaction(
    val emoji: String,
    val fromMe: Boolean,
    val senderId: Int? = null
)

/**
 * Used by DashboardComponents + Home UI preview cards.
 */
data class DashboardCard(
    val id: Int,
    val headline: String,
    val subtext: String,
    val ownerName: String
)

/**
 * A Dash post stored at /dashboards/{convoId}/{dashId}.
 */
data class DashPost(
    val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    val imageUrl: String? = null,
    val audience: String = "everyone",  // "everyone" or "friends"
    val timestamp: Long = 0L
)

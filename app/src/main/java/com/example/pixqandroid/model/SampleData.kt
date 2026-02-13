package com.example.pixqandroid.model

object SampleData {

    fun conversations(): List<Conversation> {
        return listOf(
            Conversation(
                id = 1,
                friendName = "Mia",
                lastMessagePreview = "See you tomorrow!",
                timeAgo = "1m",
                isGroup = false
            ),
            Conversation(
                id = 2,
                friendName = "Josh",
                lastMessagePreview = "Sent a photo",
                timeAgo = "1h",
                isGroup = false
            ),
            Conversation(
                id = 3,
                friendName = "Luca",
                lastMessagePreview = "I’ll send you the drawing",
                timeAgo = "30m",
                isGroup = false
            ),
            Conversation(
                id = 4,
                isGroup = true,
                title = "Weekend Plans",
                lastMessagePreview = "Priya: what time are we meeting?",
                timeAgo = "2m",
                participants = listOf(
                    Participant(1, "Mia"),
                    Participant(2, "Josh"),
                    Participant(3, "Luca"),
                    Participant(4, "Priya")
                )
            )
        )
    }

    fun messagesFor(conversationId: Int): List<ChatMessage> {
        // Simple sample fallback so UI always shows something even if backend is empty.
        return when (conversationId) {
            4 -> listOf(
                ChatMessage(1, false, "What time are we meeting?", "9:01", senderName = "Priya"),
                ChatMessage(2, false, "I can do 6pm", "9:02", senderName = "Josh"),
                ChatMessage(3, true, "Works for me", "9:03"),
                ChatMessage(4, false, "I’ll bring snacks", "9:04", senderName = "Mia")
            )
            else -> listOf(
                ChatMessage(1, true, "Hey, how was your day?", "4:20 pm"),
                ChatMessage(2, false, "Pretty good! We had sport all afternoon.", "4:21 pm"),
                ChatMessage(
                    3, true, "Nice, what did you play?", "4:22 pm",
                    replyToId = 2,
                    replyToText = "Pretty good! We had sport all afternoon.",
                    replyToSenderName = "Them"
                ),
                ChatMessage(
                    4, false, "Football. I almost scored 😅", "4:23 pm",
                    reactions = listOf(
                        MessageReaction("😂", fromMe = true),
                        MessageReaction("😂", fromMe = false),
                        MessageReaction("👍", fromMe = false)
                    )
                )
            )
        }
    }
}

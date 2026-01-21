package com.example.pixqandroid.data.chat

import com.example.pixqandroid.PixQApi
import java.io.File

class PlaceholderChatRepository {

    fun uploadAudio(file: File): String? {
        return PixQApi.uploadAudio(file)
    }

    fun sendVoiceMessage(
        conversationId: Int,
        fromMe: Boolean,
        voiceFilename: String,
        durationSec: Int,
        time: String
    ): Boolean {
        return PixQApi.sendVoiceMessage(
            conversationId = conversationId,
            fromMe = fromMe,
            voiceFilename = voiceFilename,
            durationSec = durationSec,
            time = time
        )
    }

    fun sendTextMessage(
        conversationId: Int,
        fromMe: Boolean,
        text: String,
        time: String
    ): Boolean {
        return PixQApi.sendTextMessage(
            conversationId = conversationId,
            fromMe = fromMe,
            text = text,
            time = time
        )
    }
}

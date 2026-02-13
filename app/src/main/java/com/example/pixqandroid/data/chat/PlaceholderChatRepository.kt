package com.example.pixqandroid.data.chat

import android.util.Log
import com.example.pixqandroid.BuildConfig
import java.io.File
import java.util.UUID

class PlaceholderChatRepository {

    private val tag = "PlaceholderChatRepository"

    /**
     * TEMP: Pretend upload succeeded and return a "server filename".
     * Later: replace this body with Firebase Storage upload or real backend.
     */
    fun uploadAudio(file: File): String? {
        return try {
            if (!file.exists() || file.length() <= 0L) {
                if (BuildConfig.DEBUG) Log.e(tag, "uploadAudio: file missing/empty: ${file.absolutePath}")
                null
            } else {
                val remoteName = "voice_${UUID.randomUUID()}.m4a"
                if (BuildConfig.DEBUG) Log.d(tag, "uploadAudio: fake uploaded ${file.name} -> $remoteName")
                remoteName
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(tag, "uploadAudio failed", e)
            null
        }
    }

    /**
     * TEMP: Pretend send succeeded.
     * Later: call your backend send-voice endpoint / Firebase write.
     */
    fun sendVoiceMessage(
        conversationId: Int,
        fromMe: Boolean,
        voiceFilename: String,
        durationSec: Int,
        time: String
    ): Boolean {
        Log.d(
            tag,
            "sendVoiceMessage: fake success convo=$conversationId fromMe=$fromMe file=$voiceFilename dur=$durationSec time=$time"
        )
        return true
    }

    /**
     * TEMP: Pretend send succeeded.
     * Later: call your backend send-text endpoint / Firebase write.
     */
    fun sendTextMessage(
        conversationId: Int,
        fromMe: Boolean,
        text: String,
        time: String
    ): Boolean {
        Log.d(
            tag,
            "sendTextMessage: fake success convo=$conversationId fromMe=$fromMe text=${text.take(50)} time=$time"
        )
        return true
    }

    fun deleteMessage(conversationId: Int, messageId: Int, forEveryone: Boolean): Boolean {
        if (BuildConfig.DEBUG) Log.d(tag, "deleteMessage: fake success convo=$conversationId msg=$messageId forEveryone=$forEveryone")
        return true
    }
}

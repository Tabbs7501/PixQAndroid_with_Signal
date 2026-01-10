package com.example.pixqandroid

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset

/**
 * PixQApi.kt
 *
 * ✅ Keeps your existing API calls working (feed/friends/conversations)
 * ✅ Adds "complete sync" building blocks for voice:
 *    - uploadAudio(filePath) -> POST /upload/audio (multipart)
 *    - sendVoiceMessage(...) -> POST /conversations/{id}/messages/voice
 *    - getMessages(...) now prefers GET /conversations/{id}/messages
 *
 * ✅ Adds LOGS so we can see why "Not synced" happens.
 *
 * IMPORTANT:
 * - PIXQ_BASE_URL must be your Replit backend base (NO trailing slash).
 */
object PixQApi {

    private const val TAG = "PixQApi"

    // ----------------------------
    // CONFIG
    // ----------------------------
    const val PIXQ_BASE_URL = "https://nodejs--jteliteleveltra.replit.app"

    // ----------------------------
    // Fallback sample data
    // ----------------------------

    private val fallbackPosts = listOf(
        Post(1, "Mia", "@mia.skates", "2 min ago", "First day back at school 🎒", 5, true),
        Post(2, "Jay", "@jay.football", "10 min ago", "Training was brutal but worth it 💪⚽", 12, true),
        Post(3, "Luca", "@luca.creates", "25 min ago", "New drawing! What should I add next?", 9, true)
    )

    private val fallbackFriends = listOf(
        Friend(1, "Mia", "@mia.skates", "Online"),
        Friend(2, "Jay", "@jay.football", "Last seen 10m ago"),
        Friend(3, "Luca", "@luca.creates", "Online")
    )

    private val fallbackConversations = listOf(
        Conversation(1, "Mia", "See you tomorrow!", "1 min ago"),
        Conversation(2, "Jay", "That game was wild 😂", "8 min ago"),
        Conversation(3, "Luca", "I’ll send you the drawing", "30 min ago")
    )

    private val fallbackMessages = listOf(
        ChatMessage(1, true, "Hey, how was your day?", "4:20 pm"),
        ChatMessage(2, false, "Pretty good! We had sport all afternoon.", "4:21 pm"),
        ChatMessage(3, true, "Nice, what did you play?", "4:22 pm"),
        ChatMessage(4, false, "Football. I almost scored 😅", "4:23 pm")
    )

    // ----------------------------
    // HEALTH
    // ----------------------------

    fun healthOk(): Boolean {
        return try {
            val obj = getJsonObject("/health")
            obj.optBoolean("ok", false)
        } catch (_: Exception) {
            false
        }
    }

    // ----------------------------
    // FEED
    // ----------------------------

    fun getFeedPosts(): List<Post> {
        return try {
            val arr = getJsonArray("/feed")
            val posts = mutableListOf<Post>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                posts += Post(
                    id = o.optInt("id", i + 1),
                    authorName = o.optString("authorName", "Friend"),
                    handle = o.optString("handle", "@friend"),
                    timeAgo = o.optString("timeAgo", "Just now"),
                    caption = o.optString("caption", ""),
                    likeCount = o.optInt("likeCount", 0),
                    hasMedia = o.optBoolean("hasMedia", false)
                )
            }
            if (posts.isEmpty()) fallbackPosts else posts
        } catch (_: Exception) {
            fallbackPosts
        }
    }

    // ----------------------------
    // FRIENDS
    // ----------------------------

    fun getFriends(): List<Friend> {
        return try {
            val arr = getJsonArray("/friends")
            val out = mutableListOf<Friend>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out += Friend(
                    id = o.optInt("id", i + 1),
                    displayName = o.optString("displayName", "Friend"),
                    handle = o.optString("handle", "@friend"),
                    status = o.optString("status", "Online")
                )
            }
            if (out.isEmpty()) fallbackFriends else out
        } catch (_: Exception) {
            fallbackFriends
        }
    }

    // ----------------------------
    // CONVERSATIONS
    // ----------------------------

    fun getConversations(): List<Conversation> {
        return try {
            val arr = getJsonArray("/conversations")
            val out = mutableListOf<Conversation>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out += Conversation(
                    id = o.optInt("id", i + 1),
                    friendName = o.optString("friendName", "Friend"),
                    lastMessagePreview = o.optString("lastMessagePreview", ""),
                    timeAgo = o.optString("timeAgo", "Just now")
                )
            }
            if (out.isEmpty()) fallbackConversations else out
        } catch (_: Exception) {
            fallbackConversations
        }
    }

    // ----------------------------
    // MESSAGES
    // ----------------------------

    fun getMessages(conversationId: Int): List<ChatMessage> {
        // 1) Try new route
        try {
            val arr = getJsonArray("/conversations/$conversationId/messages")
            val out = mutableListOf<ChatMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue

                val type = o.optString("type", "text").lowercase()
                val fromMe = o.optBoolean("fromMe", false)
                val time = o.optString("time", "Now")

                if (type == "voice") {
                    out += ChatMessage(
                        id = o.optLong("id", (i + 1).toLong()).toInt(),
                        fromMe = fromMe,
                        text = "Voice Pix",
                        time = time,
                        audioPath = null,
                        audioDurationSec = o.optInt("durationSec", 1).coerceAtLeast(1),
                        sync = MessageSync.SENT
                    )
                } else {
                    out += ChatMessage(
                        id = o.optLong("id", (i + 1).toLong()).toInt(),
                        fromMe = fromMe,
                        text = o.optString("text", ""),
                        time = time,
                        sync = MessageSync.SENT
                    )
                }
            }
            if (out.isNotEmpty()) return out
        } catch (_: Exception) {
            // ignore and fall back
        }

        // 2) Try legacy demo route
        return try {
            val arr = getJsonArray("/messages")
            val out = mutableListOf<ChatMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sender = o.optString("sender", "")
                val text = o.optString("text", "")

                out += ChatMessage(
                    id = o.optInt("id", i + 1),
                    fromMe = sender.equals("You", ignoreCase = true),
                    text = text,
                    time = "Now",
                    sync = MessageSync.SENT
                )
            }
            if (out.isEmpty()) fallbackMessages else out
        } catch (_: Exception) {
            fallbackMessages
        }
    }

    fun sendTextMessage(
        conversationId: Int,
        fromMe: Boolean,
        text: String,
        time: String
    ): Boolean {
        return try {
            val body = JSONObject().apply {
                put("fromMe", fromMe)
                put("text", text)
                put("time", time)
            }
            val obj = postJson("/messages/$conversationId/text", body)
            obj.optBoolean("ok", false)
        } catch (_: Exception) {
            false
        }
    }

    fun sendVoiceMessageMeta(
        conversationId: Int,
        fromMe: Boolean,
        durationSec: Int,
        time: String
    ): Boolean {
        return try {
            val body = JSONObject().apply {
                put("fromMe", fromMe)
                put("durationSec", durationSec)
                put("time", time)
            }
            val obj = postJson("/messages/$conversationId/voice", body)
            obj.optBoolean("ok", false)
        } catch (_: Exception) {
            false
        }
    }

    // ----------------------------
    // ✅ COMPLETE VOICE SYNC HELPERS
    // ----------------------------

    fun uploadAudio(filePath: String): String? {
        return try {
            val file = File(filePath)
            if (!file.exists() || file.length() <= 0L) {
                Log.w(TAG, "uploadAudio: file missing/empty -> $filePath")
                return null
            }

            val boundary = "----PixQBoundary${System.currentTimeMillis()}"
            val url = URL("$PIXQ_BASE_URL/upload/audio")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 20_000
                doInput = true
                doOutput = true
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }

            Log.i(TAG, "uploadAudio: POST $url file=${file.name} bytes=${file.length()}")

            DataOutputStream(conn.outputStream).use { out ->
                out.writeBytes("--$boundary\r\n")
                out.writeBytes(
                    "Content-Disposition: form-data; name=\"file\"; filename=\"${file.name}\"\r\n"
                )
                out.writeBytes("Content-Type: application/octet-stream\r\n")
                out.writeBytes("\r\n")

                FileInputStream(file).use { input ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                    }
                }

                out.writeBytes("\r\n")
                out.writeBytes("--$boundary--\r\n")
                out.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val txt = BufferedReader(InputStreamReader(stream)).use { it.readText() }

            Log.i(TAG, "uploadAudio: HTTP $code body=$txt")

            val obj = JSONObject(txt)
            if (!obj.optBoolean("ok", false)) return null
            obj.optString("filename", null)
        } catch (e: Exception) {
            Log.e(TAG, "uploadAudio: exception", e)
            null
        }
    }

    fun sendVoiceMessage(
        conversationId: Int,
        fromMe: Boolean,
        voiceFilename: String,
        durationSec: Int,
        time: String
    ): Boolean {
        return try {
            val body = JSONObject().apply {
                put("fromMe", fromMe)
                put("voiceFilename", voiceFilename)
                put("durationSec", durationSec)
                put("time", time)
            }

            Log.i(TAG, "sendVoiceMessage: POST /conversations/$conversationId/messages/voice filename=$voiceFilename")

            val obj = postJson("/conversations/$conversationId/messages/voice", body)

            Log.i(TAG, "sendVoiceMessage: response=$obj")

            obj.optBoolean("ok", false)
        } catch (e: Exception) {
            Log.e(TAG, "sendVoiceMessage: exception", e)
            false
        }
    }

    // ----------------------------
    // Nudges / Reports
    // ----------------------------

    fun sendNudge(conversationId: Int): Boolean {
        return try {
            val obj = postJson("/nudge/$conversationId", JSONObject())
            obj.optBoolean("ok", false)
        } catch (_: Exception) {
            false
        }
    }

    fun reportChat(conversationId: Int, details: String): Boolean {
        return try {
            val body = JSONObject().apply {
                put("details", details)
            }
            val obj = postJson("/report/$conversationId", body)
            obj.optBoolean("ok", false)
        } catch (_: Exception) {
            false
        }
    }

    // ----------------------------
    // HTTP helpers (JSON)
    // ----------------------------

    private fun getJsonObject(path: String): JSONObject {
        val txt = httpRequest("GET", path, null)
        return JSONObject(txt)
    }

    private fun getJsonArray(path: String): JSONArray {
        val txt = httpRequest("GET", path, null)
        return JSONArray(txt)
    }

    private fun postJson(path: String, body: JSONObject): JSONObject {
        val txt = httpRequest("POST", path, body.toString())
        return JSONObject(txt)
    }

    private fun httpRequest(method: String, path: String, body: String?): String {
        val url = URL(PIXQ_BASE_URL + path)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            doInput = true
            if (method == "POST") doOutput = true
        }

        if (method == "POST" && body != null) {
            val bytes = body.toByteArray(Charset.forName("UTF-8"))
            conn.outputStream.use { it.write(bytes) }
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream

        val result = StringBuilder()
        BufferedReader(InputStreamReader(stream)).use { br ->
            while (true) {
                val line = br.readLine() ?: break
                result.append(line)
            }
        }

        val text = result.toString()
        if (text.isBlank()) {
            throw RuntimeException("Empty response (HTTP $code) for $path")
        }
        return text
    }
}

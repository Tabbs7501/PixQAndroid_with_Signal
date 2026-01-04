package com.example.pixqandroid

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset

/**
 * PixQApi.kt
 *
 * IMPORTANT:
 * - Set PIXQ_BASE_URL to your Replit backend base (NO trailing slash).
 *   Example: "https://pixq-backend.yourname.repl.co"
 */
object PixQApi {

    // ----------------------------
    // CONFIG
    // ----------------------------

    // ✅ Put YOUR backend base URL here (no trailing slash)
    const val PIXQ_BASE_URL: String =
        "https://509a679c-d874-44b5-8df0-ee62289b76cf-00-2z8cbc1vywg1g.kirk.replit.dev"

    // ----------------------------
    // Fallback sample data (kept inside this file to avoid visibility errors)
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
        return try {
            val arr = getJsonArray("/messages/$conversationId")
            val out = mutableListOf<ChatMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue

                val isVoice = o.optString("type", "text").equals("voice", ignoreCase = true)
                val voiceId = o.optString("voiceId", "").takeIf { it.isNotBlank() }
                val durationMs = o.optLong("durationMs", 0L)

                out += if (isVoice) {
                    // We only store voice "meta" from backend; actual audio is local
                    ChatMessage(
                        id = o.optInt("id", i + 1),
                        fromMe = o.optBoolean("fromMe", false),
                        text = o.optString("text", "Voice Pix"),
                        time = o.optString("time", "Now"),
                        audioPath = voiceId?.let { localPathForVoice(it) },
                        audioDurationSec = (durationMs / 1000).toInt().coerceAtLeast(1),
                        sync = MessageSync.SENT
                    )
                } else {
                    ChatMessage(
                        id = o.optInt("id", i + 1),
                        fromMe = o.optBoolean("fromMe", false),
                        text = o.optString("text", ""),
                        time = o.optString("time", "Now"),
                        sync = MessageSync.SENT
                    )
                }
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
    // HTTP helpers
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
            if (method == "POST") {
                doOutput = true
            }
        }

        if (method == "POST" && body != null) {
            val bytes = body.toByteArray(Charset.forName("UTF-8"))
            conn.outputStream.use { it.write(bytes) }
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream

        val result = StringBuilder()
        BufferedReader(InputStreamReader(stream)).use { br ->
            var line: String?
            while (true) {
                line = br.readLine() ?: break
                result.append(line)
            }
        }

        // If server returned non-2xx, still return body so caller can parse, but throw if empty.
        val text = result.toString()
        if (text.isBlank()) {
            throw RuntimeException("Empty response (HTTP $code) for $path")
        }
        return text
    }

    // IMPORTANT: this must be outside httpRequest() (not nested inside it)
    private fun localPathForVoice(voiceId: String): String {
        return "/data/data/com.example.pixqandroid/files/voice_$voiceId.m4a"
    }
}

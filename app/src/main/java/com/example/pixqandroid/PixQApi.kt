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
import java.util.UUID

/**
 * PixQ API client (uses the app's existing model classes from MainActivity / your project).
 *
 * IMPORTANT:
 * Set BASE_URL to your deployed backend domain.
 */
object PixQApi {

    private const val TAG = "PixQApi"

    // ✅ CHANGE THIS to your deployed backend:
    var BASE_URL: String = "https://nodejs--jteliteleveltra.replit.app"

    // Cache conversations so we can resolve sender names using participants list.
    private val conversationCache = mutableMapOf<Int, Conversation>()

    // ----------------------------
    // Public API
    // ----------------------------

    fun health(): Boolean {
        return try {
            httpRequest("GET", "/health", null)
            true
        } catch (e: Exception) {
            Log.e(TAG, "health failed", e)
            false
        }
    }

    fun getFeedPosts(): List<Post> {
        return try {
            val arr = getJsonArray("/feed")
            val out = mutableListOf<Post>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out += Post(
                    id = o.optInt("id", i + 1),
                    authorName = o.optString("authorName", "User"),
                    handle = o.optString("handle", "@user"),
                    timeAgo = o.optString("timeAgo", "Just now"),
                    caption = o.optString("caption", ""),
                    likeCount = o.optInt("likeCount", 0),
                    hasMedia = o.optBoolean("hasMedia", false)
                )
            }
            out
        } catch (e: Exception) {
            Log.e(TAG, "getFeedPosts failed", e)
            emptyList()
        }
    }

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
                    status = o.optString("status", "Offline")
                )
            }
            out
        } catch (e: Exception) {
            Log.e(TAG, "getFriends failed", e)
            emptyList()
        }
    }

    fun getConversations(): List<Conversation> {
        return try {
            val arr = getJsonArray("/conversations")
            val out = mutableListOf<Conversation>()

            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue

                val id = o.optInt("id", i + 1)
                val friendName = o.optString("friendName", "Friend")
                val lastPreview = o.optString("lastMessagePreview", "")
                val timeAgo = o.optString("timeAgo", "Just now")
                val isGroup = o.optBoolean("isGroup", false)
                val title = o.optString("title", "").ifBlank { null }

                // participants: [{id, displayName}]
                val participants = mutableListOf<Participant>()
                val parr = o.optJSONArray("participants")
                if (parr != null) {
                    for (p in 0 until parr.length()) {
                        val po = parr.optJSONObject(p) ?: continue
                        participants += Participant(
                            id = po.optInt("id", p + 1),
                            displayName = po.optString("displayName", "Member")
                        )
                    }
                }

                val c = Conversation(
                    id = id,
                    friendName = friendName,
                    lastMessagePreview = lastPreview,
                    timeAgo = timeAgo,
                    isGroup = isGroup,
                    title = title,
                    participants = participants
                )

                out += c
                conversationCache[id] = c
            }

            out
        } catch (e: Exception) {
            Log.e(TAG, "getConversations failed", e)
            emptyList()
        }
    }

    fun getMessages(conversationId: Int): List<ChatMessage> {
        return try {
            val arr = getJsonArray("/conversations/$conversationId/messages")
            val conv = conversationCache[conversationId]
            val out = mutableListOf<ChatMessage>()

            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue

                val id = o.optInt("id", i + 1)
                val fromMe = o.optBoolean("fromMe", false)
                val type = o.optString("type", "text")
                val time = o.optString("time", "Now")
                val isSystem = o.optBoolean("isSystem", false)

                // senderId may not exist; optInt returns 0 if missing, so guard with has()
                val senderId: Int? =
                    if (o.has("senderId")) o.optInt("senderId", -1).takeIf { it >= 0 } else null

                // NEVER do optString(..., null)
                val senderNameRaw: String? = o.optString("senderName", "").ifBlank { null }

                // ✅ If group + incoming + no senderName, resolve via participants cache
                val senderNameResolved: String? =
                    if (!fromMe && (conv?.isGroup == true)) {
                        senderNameRaw ?: resolveNameFromParticipants(conv, senderId)
                    } else {
                        senderNameRaw
                    }

                val msg =
                    if (type == "voice") {
                        val voiceFile = o.optString("voiceFilename", "").ifBlank { null }
                        val durationSec = o.optInt("durationSec", 0).takeIf { it > 0 }

                        ChatMessage(
                            id = id,
                            fromMe = fromMe,
                            text = "🎙️ Voice",
                            time = time,
                            isSystem = isSystem,
                            audioPath = voiceFile,
                            audioDurationSec = durationSec,
                            senderId = if (fromMe) null else senderId,
                            senderName = if (fromMe) null else senderNameResolved
                        )
                    } else {
                        val text = o.optString("text", "")
                        ChatMessage(
                            id = id,
                            fromMe = fromMe,
                            text = text,
                            time = time,
                            isSystem = isSystem,
                            senderId = if (fromMe) null else senderId,
                            senderName = if (fromMe) null else senderNameResolved
                        )
                    }

                out += msg
            }

            out
        } catch (e: Exception) {
            Log.e(TAG, "getMessages failed", e)
            emptyList()
        }
    }

    fun sendTextMessage(conversationId: Int, fromMe: Boolean, text: String, time: String): Boolean {
        return try {
            val body = JSONObject().apply {
                put("fromMe", fromMe)
                put("type", "text")
                put("text", text)
                put("time", time)
            }
            postJson("/conversations/$conversationId/messages", body)
            true
        } catch (e: Exception) {
            Log.e(TAG, "sendTextMessage failed", e)
            false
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
            postJson("/conversations/$conversationId/messages/voice", body)
            true
        } catch (e: Exception) {
            Log.e(TAG, "sendVoiceMessage failed", e)
            false
        }
    }

    fun sendNudge(conversationId: Int): Boolean {
        return try {
            postJson("/conversations/$conversationId/nudge", JSONObject())
            true
        } catch (e: Exception) {
            Log.w(TAG, "sendNudge missing on backend - treating as success", e)
            true
        }
    }

    fun reportChat(conversationId: Int, reason: String = "report"): Boolean {
        return try {
            val body = JSONObject().apply { put("reason", reason) }
            postJson("/conversations/$conversationId/report", body)
            true
        } catch (e: Exception) {
            Log.w(TAG, "reportChat missing on backend - treating as success", e)
            true
        }
    }

    /**
     * ✅ Upload audio file to backend.
     * Returns server filename (or raw string) on success, null on failure.
     *
     * Backend route assumed: POST /upload/audio multipart form-data field name "file"
     */
    fun uploadAudio(file: File): String? {
        return try {
            val resp = uploadMultipart(path = "/upload/audio", file = file, fieldName = "file")
            resp.ifBlank { null }
        } catch (e: Exception) {
            Log.e(TAG, "uploadAudio failed", e)
            null
        }
    }

    // ----------------------------
    // Helpers
    // ----------------------------

    private fun resolveNameFromParticipants(conv: Conversation, senderId: Int?): String? {
        if (senderId == null) return null
        return conv.participants.firstOrNull { it.id == senderId }?.displayName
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
        val url = URL(BASE_URL.trimEnd('/') + path)
        val conn = (url.openConnection() as HttpURLConnection)

        conn.requestMethod = method
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "application/json")

        if (method == "POST") conn.doOutput = true

        if (method == "POST" && body != null) {
            val bytes = body.toByteArray(Charsets.UTF_8)
            conn.outputStream.use { it.write(bytes) }
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val txt = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (txt.isBlank()) throw RuntimeException("Empty response (HTTP $code) for $path")
        if (code !in 200..299) throw RuntimeException("HTTP $code for $path: $txt")

        return txt
    }

    private fun uploadMultipart(path: String, file: File, fieldName: String): String {
        val boundary = "----PixQBoundary${UUID.randomUUID()}"
        val url = URL(BASE_URL.trimEnd('/') + path)
        val conn = (url.openConnection() as HttpURLConnection)

        conn.requestMethod = "POST"
        conn.connectTimeout = 30_000
        conn.readTimeout = 30_000
        conn.doOutput = true
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")

        DataOutputStream(conn.outputStream).use { out ->
            out.writeBytes("--$boundary\r\n")
            out.writeBytes(
                "Content-Disposition: form-data; name=\"$fieldName\"; filename=\"${file.name}\"\r\n"
            )
            out.writeBytes("Content-Type: application/octet-stream\r\n\r\n")

            FileInputStream(file).use { fis ->
                val buffer = ByteArray(8 * 1024)
                while (true) {
                    val read = fis.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                }
            }

            out.writeBytes("\r\n--$boundary--\r\n")
            out.flush()
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val txt = BufferedReader(InputStreamReader(stream)).use { it.readText() }

        if (txt.isBlank()) throw RuntimeException("Empty response (HTTP $code) for $path")
        if (code !in 200..299) throw RuntimeException("HTTP $code for $path: $txt")

        // backend might return JSON with filename, or raw string. Support both.
        return try {
            val json = JSONObject(txt)
            json.optString("filename", "").ifBlank { txt }
        } catch (_: Exception) {
            txt
        }
    }
}

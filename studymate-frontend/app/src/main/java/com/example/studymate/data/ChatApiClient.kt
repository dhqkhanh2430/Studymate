package com.example.studymate.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ChatConversationDto(
    val conversationId: String,
    val title: String,
    val createdAt: String = "",
    val updatedAt: String = ""
)

data class ChatMessageDto(
    val messageId: String = "",
    val conversationId: String = "",
    val role: String, // "user" | "assistant"
    val content: String,
    val createdAt: String = ""
)

data class ChatSendMessageResponseDto(
    val conversationId: String = "",
    val userMessage: ChatMessageDto,
    val botMessage: ChatMessageDto
)

object ChatApiClient {
    private val BASE_URL = ApiConfig.BASE_URL

    suspend fun listConversations(token: String): Result<List<ChatConversationDto>> =
        withContext(Dispatchers.IO) {
            request(
                method = "GET",
                path = "/api/chat/conversations",
                token = token,
                body = null
            ).mapCatching { raw ->
                val root = JSONObject(raw)
                val arr = root.optJSONArray("conversations") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(parseConversation(obj))
                    }
                }
            }
        }

    suspend fun createConversation(token: String, title: String? = null): Result<ChatConversationDto> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                if (!title.isNullOrBlank()) put("title", title.trim())
            }
            request(
                method = "POST",
                path = "/api/chat/conversations",
                token = token,
                body = payload.toString()
            ).mapCatching { raw ->
                val convObj = JSONObject(raw).optJSONObject("conversation") ?: JSONObject(raw)
                parseConversation(convObj)
            }
        }

    suspend fun renameConversation(token: String, conversationId: String, title: String): Result<ChatConversationDto> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("title", title.trim())
            }
            request(
                method = "PATCH",
                path = "/api/chat/conversations/$conversationId",
                token = token,
                body = payload.toString()
            ).mapCatching { raw ->
                val convObj = JSONObject(raw).optJSONObject("conversation") ?: JSONObject(raw)
                parseConversation(convObj)
            }
        }

    suspend fun deleteConversation(token: String, conversationId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            request(
                method = "DELETE",
                path = "/api/chat/conversations/$conversationId",
                token = token,
                body = null
            ).mapCatching { }
        }

    suspend fun getConversationMessages(token: String, conversationId: String): Result<List<ChatMessageDto>> =
        withContext(Dispatchers.IO) {
            request(
                method = "GET",
                path = "/api/chat/conversations/$conversationId/messages",
                token = token,
                body = null
            ).mapCatching { raw ->
                val root = JSONObject(raw)
                val arr = root.optJSONArray("messages") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(parseMessage(obj))
                    }
                }
            }
        }

    suspend fun getChatHistory(token: String, limit: Int = 30): Result<List<ChatMessageDto>> =
        withContext(Dispatchers.IO) {
            request(
                method = "GET",
                path = "/api/chat/history?limit=$limit",
                token = token,
                body = null
            ).mapCatching { raw ->
                val root = JSONObject(raw)
                val arr = root.optJSONArray("messages") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(parseMessage(obj))
                    }
                }
            }
        }

    suspend fun clearHistory(token: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            request(
                method = "DELETE",
                path = "/api/chat/history",
                token = token,
                body = null
            ).mapCatching { }
        }

    suspend fun sendMessage(
        token: String,
        message: String,
        subjectId: String? = null,
        conversationId: String? = null
    ): Result<ChatSendMessageResponseDto> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("message", message.trim())
                if (!subjectId.isNullOrBlank()) put("subjectId", subjectId)
                if (!conversationId.isNullOrBlank()) put("conversationId", conversationId)
            }
            request(
                method = "POST",
                path = "/api/chat/message",
                token = token,
                body = payload.toString()
            ).mapCatching { raw ->
                val root = JSONObject(raw)
                val userObj = root.optJSONObject("userMessage") ?: JSONObject()
                val botObj = root.optJSONObject("botMessage") ?: JSONObject()
                val convId = root.optString("conversationId", conversationId.orEmpty())
                ChatSendMessageResponseDto(
                    conversationId = convId,
                    userMessage = parseMessage(userObj),
                    botMessage = parseMessage(botObj)
                )
            }
        }

    private fun parseConversation(obj: JSONObject): ChatConversationDto = ChatConversationDto(
        conversationId = obj.optString("conversationId", ""),
        title = obj.optString("title", "New Conversation"),
        createdAt = obj.optString("createdAt", ""),
        updatedAt = obj.optString("updatedAt", "")
    )

    private fun parseMessage(obj: JSONObject): ChatMessageDto = ChatMessageDto(
        messageId = obj.optString("messageId", ""),
        conversationId = obj.optString("conversationId", ""),
        role = obj.optString("role", "user"),
        content = obj.optString("content", ""),
        createdAt = obj.optString("createdAt", "")
    )

    private fun request(
        method: String,
        path: String,
        token: String,
        body: String?
    ): Result<String> {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(BASE_URL + path)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 25_000
                readTimeout = 25_000
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("Accept", "application/json")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
            }

            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val rawBody = stream?.let { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code in 200..299) {
                Result.success(rawBody)
            } else {
                val cleanErr = try {
                    JSONObject(rawBody).optString("detail", rawBody)
                } catch (_: Exception) {
                    rawBody
                }
                Result.failure(Exception(cleanErr.ifBlank { "HTTP $code" }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}

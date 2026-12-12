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

data class ChatMessageDto(
    val messageId: String = "",
    val role: String, // "user" | "assistant"
    val content: String,
    val createdAt: String = ""
)

data class ChatSendMessageResponseDto(
    val userMessage: ChatMessageDto,
    val botMessage: ChatMessageDto
)

object ChatApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"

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
        subjectId: String? = null
    ): Result<ChatSendMessageResponseDto> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("message", message.trim())
                if (!subjectId.isNullOrBlank()) put("subjectId", subjectId)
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
                ChatSendMessageResponseDto(
                    userMessage = parseMessage(userObj),
                    botMessage = parseMessage(botObj)
                )
            }
        }

    private fun parseMessage(obj: JSONObject): ChatMessageDto = ChatMessageDto(
        messageId = obj.optString("messageId", ""),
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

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
import java.net.URLEncoder

data class PostCommentDto(
    val commentId: String,
    val parentCommentId: String?,
    val replyToAuthorName: String?,
    val authorId: String,
    val authorName: String,
    val authorInitials: String,
    val content: String,
    val createdAt: String
)

data class PostGroupOptionDto(
    val groupId: String,
    val name: String,
    val description: String,
    val memberCount: Int
)

data class StudyPostDto(
    val postId: String,
    val authorId: String,
    val authorName: String,
    val authorInitials: String,
    val subjectId: String?,
    val subjectName: String,
    val title: String,
    val content: String,
    val imagesBase64: List<String>,
    val status: String,
    val visibility: String,
    val groupId: String?,
    val groupName: String?,
    val groupMemberCount: Int,
    val isGroupMember: Boolean,
    val likeCount: Int,
    val isLiked: Boolean,
    val commentCount: Int,
    val comments: List<PostCommentDto>,
    val isOwner: Boolean,
    val createdAt: String,
    val updatedAt: String
)

data class StudyPostsResponseDto(
    val myPostsCount: Int,
    val myGroupPostsCount: Int,
    val posts: List<StudyPostDto>
)

data class PostNotificationDto(
    val notificationId: String,
    val type: String,
    val actorName: String,
    val actorInitials: String,
    val postId: String,
    val postTitle: String,
    val message: String,
    val previewText: String,
    val isRead: Boolean,
    val createdAt: String
)

data class PostNotificationsResponseDto(
    val unreadCount: Int,
    val notifications: List<PostNotificationDto>
)

data class PostReportDto(
    val reportId: String,
    val postId: String,
    val postTitle: String,
    val postContent: String,
    val postSubjectName: String,
    val postAuthorName: String,
    val reporterName: String,
    val reporterInitials: String,
    val reason: String,
    val details: String,
    val status: String, // PENDING | DISMISSED | REMOVED
    val adminNote: String,
    val createdAt: String
)

data class PostReportsResponseDto(
    val pendingCount: Int,
    val reports: List<PostReportDto>
)

object StudyPostApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"

    suspend fun listMyGroups(token: String): Result<List<PostGroupOptionDto>> =
        withContext(Dispatchers.IO) {
            request(method = "GET", path = "/api/posts/my-groups", token = token, body = null)
                .mapCatching { raw ->
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("groups") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val g = arr.optJSONObject(i) ?: continue
                            add(
                                PostGroupOptionDto(
                                    groupId = g.optString("groupId", ""),
                                    name = g.optString("name", "Study Group"),
                                    description = g.optString("description", ""),
                                    memberCount = g.optInt("memberCount", 1)
                                )
                            )
                        }
                    }
                }
        }

    suspend fun listPosts(
        token: String,
        tab: String = "latest",
        subject: String? = null
    ): Result<StudyPostsResponseDto> = withContext(Dispatchers.IO) {
        val params = buildList {
            add("tab=${URLEncoder.encode(tab, "UTF-8")}")
            if (!subject.isNullOrBlank() && subject != "All subjects") {
                add("subject=${URLEncoder.encode(subject, "UTF-8")}")
            }
        }
        val query = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""

        request(method = "GET", path = "/api/posts$query", token = token, body = null)
            .mapCatching { raw ->
                val root = JSONObject(raw)
                val arr = root.optJSONArray("posts") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(parsePost(obj))
                    }
                }
                StudyPostsResponseDto(
                    myPostsCount = root.optInt("myPostsCount", 0),
                    myGroupPostsCount = root.optInt("myGroupPostsCount", 0),
                    posts = items
                )
            }
    }

    suspend fun reportPost(
        token: String,
        postId: String,
        reason: String,
        details: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("reason", reason.trim())
            put("details", details.trim())
        }
        request(
            method = "POST",
            path = "/api/posts/$postId/report",
            token = token,
            body = payload.toString()
        ).mapCatching { raw ->
            JSONObject(raw).optString("message", "Report submitted")
        }
    }

    suspend fun listPostReports(
        token: String,
        statusFilter: String = "ALL"
    ): Result<PostReportsResponseDto> = withContext(Dispatchers.IO) {
        val query = "?status_filter=${URLEncoder.encode(statusFilter, "UTF-8")}"
        request(method = "GET", path = "/api/posts/reports$query", token = token, body = null)
            .mapCatching { raw ->
                val root = JSONObject(raw)
                val arr = root.optJSONArray("reports") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val r = arr.optJSONObject(i) ?: continue
                        add(
                            PostReportDto(
                                reportId = r.optString("reportId", ""),
                                postId = r.optString("postId", ""),
                                postTitle = r.optString("postTitle", "Untitled post"),
                                postContent = r.optString("postContent", ""),
                                postSubjectName = r.optString("postSubjectName", "General"),
                                postAuthorName = r.optString("postAuthorName", "Student"),
                                reporterName = r.optString("reporterName", "Student"),
                                reporterInitials = r.optString("reporterInitials", "ST"),
                                reason = r.optString("reason", ""),
                                details = r.optString("details", ""),
                                status = r.optString("status", "PENDING"),
                                adminNote = r.optString("adminNote", ""),
                                createdAt = r.optString("createdAt", "")
                            )
                        )
                    }
                }
                PostReportsResponseDto(
                    pendingCount = root.optInt("pendingCount", 0),
                    reports = items
                )
            }
    }

    suspend fun resolvePostReport(
        token: String,
        reportId: String,
        action: String, // DISMISS | REMOVE_POST
        adminNote: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("action", action)
            put("adminNote", adminNote.trim())
        }
        request(
            method = "POST",
            path = "/api/posts/reports/$reportId/resolve",
            token = token,
            body = payload.toString()
        ).mapCatching { raw ->
            JSONObject(raw).optString("message", "Resolved")
        }
    }

    suspend fun joinGroupFromPost(token: String, postId: String): Result<StudyPostDto> =
        withContext(Dispatchers.IO) {
            request(
                method = "POST",
                path = "/api/posts/$postId/join-group",
                token = token,
                body = "{}"
            ).mapCatching { raw ->
                val obj = JSONObject(raw).optJSONObject("post") ?: JSONObject(raw)
                parsePost(obj)
            }
        }

    suspend fun listNotifications(token: String): Result<PostNotificationsResponseDto> =
        withContext(Dispatchers.IO) {
            request(method = "GET", path = "/api/posts/notifications", token = token, body = null)
                .mapCatching { raw ->
                    val root = JSONObject(raw)
                    val arr = root.optJSONArray("notifications") ?: JSONArray()
                    val items = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(
                                PostNotificationDto(
                                    notificationId = obj.optString("notificationId", ""),
                                    type = obj.optString("type", "POST_COMMENT"),
                                    actorName = obj.optString("actorName", "Student"),
                                    actorInitials = obj.optString("actorInitials", "ST"),
                                    postId = obj.optString("postId", ""),
                                    postTitle = obj.optString("postTitle", ""),
                                    message = obj.optString("message", ""),
                                    previewText = obj.optString("previewText", ""),
                                    isRead = obj.optBoolean("isRead", false),
                                    createdAt = obj.optString("createdAt", "")
                                )
                            )
                        }
                    }
                    PostNotificationsResponseDto(
                        unreadCount = root.optInt("unreadCount", 0),
                        notifications = items
                    )
                }
        }

    suspend fun markNotificationsRead(token: String, notificationId: String? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            val query = if (!notificationId.isNullOrBlank()) {
                "?notificationId=${URLEncoder.encode(notificationId, "UTF-8")}"
            } else {
                ""
            }
            request(
                method = "POST",
                path = "/api/posts/notifications/read$query",
                token = token,
                body = "{}"
            ).mapCatching { }
        }

    suspend fun createPost(
        token: String,
        subjectId: String?,
        subjectName: String,
        title: String,
        content: String,
        imagesBase64: List<String>,
        status: String = "PUBLISHED",
        visibility: String = "PUBLIC",
        groupId: String? = null
    ): Result<StudyPostDto> = withContext(Dispatchers.IO) {
        val imagesArr = JSONArray().apply {
            imagesBase64.take(3).forEach { put(it) }
        }
        val payload = JSONObject().apply {
            if (!subjectId.isNullOrBlank()) put("subjectId", subjectId)
            put("subjectName", subjectName.trim())
            put("title", title.trim())
            put("content", content.trim())
            put("imagesBase64", imagesArr)
            put("status", status)
            put("visibility", visibility)
            if (!groupId.isNullOrBlank()) put("groupId", groupId.trim())
        }
        request(method = "POST", path = "/api/posts", token = token, body = payload.toString())
            .mapCatching { raw ->
                val obj = JSONObject(raw).optJSONObject("post") ?: JSONObject(raw)
                parsePost(obj)
            }
    }

    suspend fun updatePost(
        token: String,
        postId: String,
        subjectId: String?,
        subjectName: String,
        title: String,
        content: String,
        imagesBase64: List<String>,
        status: String,
        visibility: String = "PUBLIC",
        groupId: String? = null
    ): Result<StudyPostDto> = withContext(Dispatchers.IO) {
        val imagesArr = JSONArray().apply {
            imagesBase64.take(3).forEach { put(it) }
        }
        val payload = JSONObject().apply {
            put("subjectId", subjectId ?: "")
            put("subjectName", subjectName.trim())
            put("title", title.trim())
            put("content", content.trim())
            put("imagesBase64", imagesArr)
            put("status", status)
            put("visibility", visibility)
            put("groupId", groupId ?: "")
        }
        request(method = "PUT", path = "/api/posts/$postId", token = token, body = payload.toString())
            .mapCatching { raw ->
                val obj = JSONObject(raw).optJSONObject("post") ?: JSONObject(raw)
                parsePost(obj)
            }
    }

    suspend fun deletePost(token: String, postId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            request(method = "DELETE", path = "/api/posts/$postId", token = token, body = null)
                .mapCatching { }
        }

    suspend fun toggleLike(token: String, postId: String): Result<StudyPostDto> =
        withContext(Dispatchers.IO) {
            request(method = "POST", path = "/api/posts/$postId/like", token = token, body = "{}")
                .mapCatching { raw ->
                    val obj = JSONObject(raw).optJSONObject("post") ?: JSONObject(raw)
                    parsePost(obj)
                }
        }

    suspend fun addComment(
        token: String,
        postId: String,
        content: String,
        parentCommentId: String? = null,
        targetCommentId: String? = null,
        replyToAuthorName: String? = null
    ): Result<StudyPostDto> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("content", content.trim())
            if (!parentCommentId.isNullOrBlank()) put("parentCommentId", parentCommentId)
            if (!targetCommentId.isNullOrBlank()) put("targetCommentId", targetCommentId)
            if (!replyToAuthorName.isNullOrBlank()) put("replyToAuthorName", replyToAuthorName.trim())
        }
        request(
            method = "POST",
            path = "/api/posts/$postId/comments",
            token = token,
            body = payload.toString()
        ).mapCatching { raw ->
            val obj = JSONObject(raw).optJSONObject("post") ?: JSONObject(raw)
            parsePost(obj)
        }
    }

    private fun parsePost(obj: JSONObject): StudyPostDto {
        val imgArr = obj.optJSONArray("imagesBase64") ?: JSONArray()
        val images = buildList {
            for (i in 0 until imgArr.length()) {
                val str = imgArr.optString(i, "")
                if (str.isNotBlank()) add(str)
            }
        }

        val cmtArr = obj.optJSONArray("comments") ?: JSONArray()
        val comments = buildList {
            for (i in 0 until cmtArr.length()) {
                val c = cmtArr.optJSONObject(i) ?: continue
                add(
                    PostCommentDto(
                        commentId = c.optString("commentId", ""),
                        parentCommentId = if (c.isNull("parentCommentId")) null else c.optString("parentCommentId").takeIf { it.isNotBlank() },
                        replyToAuthorName = if (c.isNull("replyToAuthorName")) null else c.optString("replyToAuthorName").takeIf { it.isNotBlank() },
                        authorId = c.optString("authorId", ""),
                        authorName = c.optString("authorName", "Student"),
                        authorInitials = c.optString("authorInitials", "ST"),
                        content = c.optString("content", ""),
                        createdAt = c.optString("createdAt", "")
                    )
                )
            }
        }

        return StudyPostDto(
            postId = obj.optString("postId", ""),
            authorId = obj.optString("authorId", ""),
            authorName = obj.optString("authorName", "Student"),
            authorInitials = obj.optString("authorInitials", "ST"),
            subjectId = if (obj.isNull("subjectId")) null else obj.optString("subjectId"),
            subjectName = obj.optString("subjectName", "General"),
            title = obj.optString("title", ""),
            content = obj.optString("content", ""),
            imagesBase64 = images,
            status = obj.optString("status", "PUBLISHED"),
            visibility = obj.optString("visibility", "PUBLIC"),
            groupId = if (obj.isNull("groupId")) null else obj.optString("groupId").takeIf { it.isNotBlank() },
            groupName = if (obj.isNull("groupName")) null else obj.optString("groupName").takeIf { it.isNotBlank() },
            groupMemberCount = obj.optInt("groupMemberCount", 0),
            isGroupMember = obj.optBoolean("isGroupMember", false),
            likeCount = obj.optInt("likeCount", 0),
            isLiked = obj.optBoolean("isLiked", false),
            commentCount = obj.optInt("commentCount", comments.size),
            comments = comments,
            isOwner = obj.optBoolean("isOwner", false),
            createdAt = obj.optString("createdAt", ""),
            updatedAt = obj.optString("updatedAt", "")
        )
    }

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
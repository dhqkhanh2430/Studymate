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

data class GroupSubjectDto(
    val subjectId: String,
    val name: String,
    val colorHex: String
)

data class UserSearchDto(
    val userId: String,
    val fullName: String,
    val username: String,
    val email: String
)

data class GroupMemberDto(
    val userId: String,
    val fullName: String,
    val username: String,
    val email: String,
    val role: String,
    val joinedAt: String
)

data class GroupDto(
    val groupId: String,
    val name: String,
    val subjectId: String?,
    val subjectName: String?,
    val subjectColor: String?,
    val inviteCode: String,
    val leaderId: String,
    val role: String,
    val memberCount: Int,
    val members: List<GroupMemberDto>,
    val pendingTaskCount: Int,
    val totalTaskCount: Int,
    val createdAt: String
)

data class GroupTaskAssigneeDto(
    val userId: String,
    val fullName: String,
    val username: String
)

data class GroupTaskDto(
    val groupTaskId: String,
    val groupId: String,
    val title: String,
    val dueDate: String,
    val note: String?,
    val priority: String,
    val createdBy: String,
    val assignedTo: List<String>,
    val assignees: List<GroupTaskAssigneeDto>,
    val isCompleted: Boolean,
    val completedAt: String?,
    val createdAt: String
)

object GroupApiClient {
    private const val BASE_URL = "https://studymate-jwx2.onrender.com"

    suspend fun listMySubjects(token: String): Result<List<GroupSubjectDto>> =
        withContext(Dispatchers.IO) {
            request(method = "GET", path = "/api/subjects", token = token, body = null)
                .mapCatching { raw ->
                    val arr = JSONObject(raw).optJSONArray("subjects") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(
                                GroupSubjectDto(
                                    subjectId = obj.optString("subjectId", ""),
                                    name = obj.optString("name", obj.optString("subjectName", "")),
                                    colorHex = obj.optString("colorHex", "#8B1DF6")
                                )
                            )
                        }
                    }
                }
        }

    suspend fun searchUsers(token: String, query: String = ""): Result<List<UserSearchDto>> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            request(
                method = "GET",
                path = "/api/groups/users/search?q=$encoded",
                token = token,
                body = null
            ).mapCatching { raw ->
                val arr = JSONObject(raw).optJSONArray("users") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            UserSearchDto(
                                userId = obj.optString("userId", ""),
                                fullName = obj.optString("fullName", ""),
                                username = obj.optString("username", ""),
                                email = obj.optString("email", "")
                            )
                        )
                    }
                }
            }
        }

    suspend fun listMyGroups(token: String): Result<List<GroupDto>> =
        withContext(Dispatchers.IO) {
            request(method = "GET", path = "/api/groups", token = token, body = null)
                .mapCatching { raw ->
                    val arr = JSONObject(raw).optJSONArray("groups") ?: JSONArray()
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(parseGroup(obj))
                        }
                    }
                }
        }

    suspend fun createGroup(
        token: String,
        name: String,
        subjectId: String? = null,
        memberIds: List<String> = emptyList()
    ): Result<GroupDto> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("name", name.trim())
            if (!subjectId.isNullOrBlank()) put("subjectId", subjectId.trim())
            put("memberIds", JSONArray(memberIds))
        }
        request(method = "POST", path = "/api/groups", token = token, body = payload.toString())
            .mapCatching { raw ->
                val groupObj = JSONObject(raw).optJSONObject("group") ?: JSONObject(raw)
                parseGroup(groupObj)
            }
    }

    suspend fun joinGroup(token: String, inviteCode: String): Result<GroupDto> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("inviteCode", inviteCode.trim().uppercase())
            }
            request(
                method = "POST",
                path = "/api/groups/join",
                token = token,
                body = payload.toString()
            ).mapCatching { raw ->
                val groupObj = JSONObject(raw).optJSONObject("group") ?: JSONObject(raw)
                parseGroup(groupObj)
            }
        }

    suspend fun listGroupTasks(token: String, groupId: String): Result<List<GroupTaskDto>> =
        withContext(Dispatchers.IO) {
            request(
                method = "GET",
                path = "/api/groups/$groupId/tasks",
                token = token,
                body = null
            ).mapCatching { raw ->
                val arr = JSONObject(raw).optJSONArray("tasks") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(parseGroupTask(obj))
                    }
                }
            }
        }

    suspend fun createGroupTask(
        token: String,
        groupId: String,
        title: String,
        dueDate: String,
        dueAt: String? = null,
        note: String? = null,
        priority: String = "medium",
        assignedTo: List<String> = emptyList()
    ): Result<GroupTaskDto> = withContext(Dispatchers.IO) {
        val cleanDueDate = dueDate.trim().split(" ", "T").firstOrNull()?.trim() ?: dueDate.trim()
        val payload = JSONObject().apply {
            put("title", title.trim())
            put("dueDate", cleanDueDate)
            if (!dueAt.isNullOrBlank()) put("dueAt", dueAt.trim())
            if (!note.isNullOrBlank()) put("note", note.trim())
            put("priority", priority.lowercase())
            put("assignedTo", JSONArray(assignedTo))
        }
        request(
            method = "POST",
            path = "/api/groups/$groupId/tasks",
            token = token,
            body = payload.toString()
        ).mapCatching { raw ->
            val taskObj = JSONObject(raw).optJSONObject("task") ?: JSONObject(raw)
            parseGroupTask(taskObj)
        }
    }

    suspend fun toggleGroupTask(
        token: String,
        groupId: String,
        groupTaskId: String
    ): Result<GroupTaskDto> = withContext(Dispatchers.IO) {
        request(
            method = "PATCH",
            path = "/api/groups/$groupId/tasks/$groupTaskId/toggle",
            token = token,
            body = null
        ).mapCatching { raw ->
            val taskObj = JSONObject(raw).optJSONObject("task") ?: JSONObject(raw)
            parseGroupTask(taskObj)
        }
    }

    private fun parseGroup(obj: JSONObject): GroupDto {
        val membersArr = obj.optJSONArray("members") ?: JSONArray()
        val members = buildList {
            for (i in 0 until membersArr.length()) {
                val m = membersArr.optJSONObject(i) ?: continue
                add(
                    GroupMemberDto(
                        userId = m.optString("userId", ""),
                        fullName = m.optString("fullName", "Unknown"),
                        username = m.optString("username", ""),
                        email = m.optString("email", ""),
                        role = m.optString("role", "MEMBER"),
                        joinedAt = m.optString("joinedAt", "")
                    )
                )
            }
        }
        return GroupDto(
            groupId = obj.optString("groupId", ""),
            name = obj.optString("name", ""),
            subjectId = if (obj.isNull("subjectId")) null else obj.optString("subjectId"),
            subjectName = if (obj.isNull("subjectName")) null else obj.optString("subjectName"),
            subjectColor = if (obj.isNull("subjectColor")) null else obj.optString("subjectColor"),
            inviteCode = obj.optString("inviteCode", ""),
            leaderId = obj.optString("leaderId", ""),
            role = obj.optString("role", "MEMBER"),
            memberCount = obj.optInt("memberCount", members.size),
            members = members,
            pendingTaskCount = obj.optInt("pendingTaskCount", 0),
            totalTaskCount = obj.optInt("totalTaskCount", 0),
            createdAt = obj.optString("createdAt", "")
        )
    }

    private fun parseGroupTask(obj: JSONObject): GroupTaskDto {
        val assignedArr = obj.optJSONArray("assignedTo") ?: JSONArray()
        val assignedIds = buildList {
            for (i in 0 until assignedArr.length()) {
                add(assignedArr.optString(i, ""))
            }
        }
        val assigneesArr = obj.optJSONArray("assignees") ?: JSONArray()
        val assignees = buildList {
            for (i in 0 until assigneesArr.length()) {
                val a = assigneesArr.optJSONObject(i) ?: continue
                add(
                    GroupTaskAssigneeDto(
                        userId = a.optString("userId", ""),
                        fullName = a.optString("fullName", "Unknown"),
                        username = a.optString("username", "")
                    )
                )
            }
        }
        return GroupTaskDto(
            groupTaskId = obj.optString("groupTaskId", ""),
            groupId = obj.optString("groupId", ""),
            title = obj.optString("title", ""),
            dueDate = obj.optString("dueDate", ""),
            note = if (obj.isNull("note")) null else obj.optString("note"),
            priority = obj.optString("priority", "medium"),
            createdBy = obj.optString("createdBy", ""),
            assignedTo = assignedIds,
            assignees = assignees,
            isCompleted = obj.optBoolean("isCompleted", false),
            completedAt = if (obj.isNull("completedAt")) null else obj.optString("completedAt"),
            createdAt = obj.optString("createdAt", "")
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
                Result.failure(Exception("HTTP $code: $rawBody"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}
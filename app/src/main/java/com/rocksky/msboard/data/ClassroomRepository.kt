package com.rocksky.msboard.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.ClassMessage
import com.rocksky.msboard.model.ClassSection
import com.rocksky.msboard.model.DeliveryStatus
import com.rocksky.msboard.model.SharedMaterial
import com.rocksky.msboard.model.StudentProfile
import com.rocksky.msboard.utils.PptxExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

interface ClassroomBackend {
    suspend fun fetchStudents(endpointUrl: String, classId: String): Result<List<StudentProfile>>
    suspend fun upsertStudent(endpointUrl: String, student: StudentProfile): Boolean
    suspend fun postMessage(endpointUrl: String, message: ClassMessage): DeliveryStatus
    suspend fun fetchMessages(endpointUrl: String, classId: String): List<ClassMessage> = emptyList()
    suspend fun sendPptFile(endpointUrl: String, classId: String, fileName: String, bytes: ByteArray): Result<String>
}

class RestClassroomBackend : ClassroomBackend {
    override suspend fun fetchStudents(endpointUrl: String, classId: String): Result<List<StudentProfile>> =
        withContext(Dispatchers.IO) {
            if (endpointUrl.isBlank()) {
                return@withContext Result.failure(IllegalStateException("No Classroom Backend URL configured."))
            }
            return@withContext runCatching {
                val base = endpointUrl.trimEnd('/')
                val conn = (URL("$base/students?classId=$classId").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                conn.disconnect()
                if (code !in 200..299) throw IllegalStateException("Backend returned HTTP $code")
                val arr = JSONArray(body)
                val list = mutableListOf<StudentProfile>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        StudentProfile(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            rollNumber = o.optInt("rollNumber", i + 1),
                            classId = classId,
                            present = o.optBoolean("online", o.optBoolean("present", false)),
                            performancePct = o.optInt("performancePct", 85),
                            remarks = o.optString("remarks", "")
                        )
                    )
                }
                list
            }
        }

    override suspend fun upsertStudent(endpointUrl: String, student: StudentProfile): Boolean =
        withContext(Dispatchers.IO) {
            if (endpointUrl.isBlank()) return@withContext false
            return@withContext runCatching {
                val base = endpointUrl.trimEnd('/')
                val payload = JSONObject().apply {
                    put("id", student.id)
                    put("name", student.name)
                    put("rollNumber", student.rollNumber)
                    put("classId", student.classId)
                    put("online", student.present)
                    put("present", student.present)
                    put("performancePct", student.performancePct)
                    put("remarks", student.remarks)
                }.toString()
                val conn = (URL("$base/students").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.disconnect()
                code in 200..299
            }.getOrDefault(false)
        }

    override suspend fun postMessage(endpointUrl: String, message: ClassMessage): DeliveryStatus =
        withContext(Dispatchers.IO) {
            if (endpointUrl.isBlank()) return@withContext DeliveryStatus.BACKEND_NOT_CONFIGURED
            return@withContext runCatching {
                val base = endpointUrl.trimEnd('/')
                val payload = JSONObject().apply {
                    put("id", message.id)
                    put("classId", message.classId)
                    put("sender", message.sender)
                    put("text", message.text)
                    message.attachmentName?.let { put("attachmentName", it) }
                    put("timestampMs", message.timestampMs)
                }.toString()
                val conn = (URL("$base/messages").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) DeliveryStatus.SYNCED_TO_BACKEND else DeliveryStatus.LOCAL_ONLY
            }.getOrDefault(DeliveryStatus.LOCAL_ONLY)
        }

    override suspend fun sendPptFile(endpointUrl: String, classId: String, fileName: String, bytes: ByteArray): Result<String> =
        withContext(Dispatchers.IO) {
            if (endpointUrl.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Saved to local database (no Firebase/API URL configured)."))
            }
            return@withContext runCatching {
                val base = endpointUrl.trimEnd('/')
                val encName = URLEncoder.encode(fileName, "UTF-8")
                val conn = (URL("$base/materials/upload?classId=$classId&fileName=$encName").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 20000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/octet-stream")
                }
                conn.outputStream.use { it.write(bytes) }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) "Delivered '$fileName' to $classId students" else throw IllegalStateException("Upload failed (HTTP $code)")
            }
        }
}

class FirebaseClassroomBackend(
    private val authSecretProvider: () -> String
) : ClassroomBackend {

    private fun rtdbUrl(baseUrl: String, path: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val cleanPath = path.trimStart('/')
        val auth = authSecretProvider().trim()
        val authQuery = if (auth.isNotEmpty()) "?auth=${URLEncoder.encode(auth, "UTF-8")}" else ""
        return "$cleanBase/$cleanPath.json$authQuery"
    }

    private fun extractFirebaseProjectId(baseUrl: String): String? {
        val host = runCatching { URL(baseUrl.trim()).host }.getOrNull() ?: return null
        return when {
            host.contains("-default-rtdb") -> host.substringBefore("-default-rtdb")
            host.endsWith(".firebaseio.com") -> host.substringBefore(".firebaseio.com")
            host.endsWith(".firebasedatabase.app") -> host.substringBefore(".firebasedatabase.app").substringBeforeLast(".")
            else -> null
        }?.takeIf { it.isNotBlank() }
    }

    override suspend fun fetchStudents(endpointUrl: String, classId: String): Result<List<StudentProfile>> =
        withContext(Dispatchers.IO) {
            return@withContext runCatching {
                val conn = (URL(rtdbUrl(endpointUrl, "classes/$classId/students")).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                conn.disconnect()
                if (code !in 200..299) throw IllegalStateException("Firebase HTTP $code: $body")
                val trimmed = body.trim()
                if (trimmed == "null" || trimmed.isEmpty()) return@runCatching emptyList()

                val list = mutableListOf<StudentProfile>()
                if (trimmed.startsWith("[")) {
                    val arr = JSONArray(trimmed)
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        list.add(parseStudentJson(o.optString("id", "S_${classId}_$i"), o, classId, i + 1))
                    }
                } else if (trimmed.startsWith("{")) {
                    val obj = JSONObject(trimmed)
                    val keys = obj.keys()
                    var idx = 1
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val o = obj.optJSONObject(key) ?: continue
                        list.add(parseStudentJson(o.optString("id", key), o, classId, idx++))
                    }
                }
                list.sortedBy { it.rollNumber }
            }
        }

    private fun parseStudentJson(id: String, o: JSONObject, classId: String, fallbackRoll: Int): StudentProfile {
        return StudentProfile(
            id = id,
            name = o.optString("name", "Student"),
            rollNumber = o.optInt("rollNumber", fallbackRoll),
            classId = classId,
            present = o.optBoolean("online", o.optBoolean("present", true)),
            performancePct = o.optInt("performancePct", 85),
            remarks = o.optString("remarks", "")
        )
    }

    override suspend fun upsertStudent(endpointUrl: String, student: StudentProfile): Boolean =
        withContext(Dispatchers.IO) {
            return@withContext runCatching {
                val payload = JSONObject().apply {
                    put("id", student.id)
                    put("name", student.name)
                    put("rollNumber", student.rollNumber)
                    put("classId", student.classId)
                    put("online", student.present)
                    put("present", student.present)
                    put("performancePct", student.performancePct)
                    put("remarks", student.remarks)
                }.toString()
                val conn = (URL(rtdbUrl(endpointUrl, "classes/${student.classId}/students/${student.id}")).openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"
                    connectTimeout = 7000
                    readTimeout = 7000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.disconnect()
                code in 200..299
            }.getOrDefault(false)
        }

    override suspend fun postMessage(endpointUrl: String, message: ClassMessage): DeliveryStatus =
        withContext(Dispatchers.IO) {
            return@withContext runCatching {
                val payload = JSONObject().apply {
                    put("id", message.id)
                    put("classId", message.classId)
                    put("sender", message.sender)
                    put("text", message.text)
                    message.attachmentName?.let { put("attachmentName", it) }
                    put("timestampMs", message.timestampMs)
                }.toString()
                val conn = (URL(rtdbUrl(endpointUrl, "classes/${message.classId}/messages/${message.id}")).openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"
                    connectTimeout = 7000
                    readTimeout = 7000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) DeliveryStatus.SYNCED_TO_BACKEND else DeliveryStatus.LOCAL_ONLY
            }.getOrDefault(DeliveryStatus.LOCAL_ONLY)
        }

    override suspend fun fetchMessages(endpointUrl: String, classId: String): List<ClassMessage> =
        withContext(Dispatchers.IO) {
            return@withContext runCatching {
                val conn = (URL(rtdbUrl(endpointUrl, "classes/$classId/messages")).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                val code = conn.responseCode
                val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                conn.disconnect()
                if (code !in 200..299 || body.trim() == "null" || body.isBlank()) return@runCatching emptyList()
                val obj = JSONObject(body)
                val list = mutableListOf<ClassMessage>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val o = obj.optJSONObject(key) ?: continue
                    list.add(
                        ClassMessage(
                            id = o.optString("id", key),
                            classId = classId,
                            sender = o.optString("sender", "Teacher"),
                            text = o.optString("text", ""),
                            attachmentName = if (o.has("attachmentName")) o.optString("attachmentName") else null,
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                            status = DeliveryStatus.SYNCED_TO_BACKEND
                        )
                    )
                }
                list.sortedBy { it.timestampMs }
            }.getOrDefault(emptyList())
        }

    override suspend fun sendPptFile(endpointUrl: String, classId: String, fileName: String, bytes: ByteArray): Result<String> =
        withContext(Dispatchers.IO) {
            return@withContext runCatching {
                val matId = "MAT_${System.currentTimeMillis()}"
                val projectId = extractFirebaseProjectId(endpointUrl)
                var downloadUrl: String? = null

                // 1. Try Firebase Storage upload (works if Storage bucket is enabled)
                if (projectId != null) {
                    val objPath = URLEncoder.encode("msboard/$classId/${System.currentTimeMillis()}_$fileName", "UTF-8")
                    for (bucket in listOf("$projectId.appspot.com", "$projectId.firebasestorage.app")) {
                        val uploadRes = runCatching {
                            val storageUrl = "https://firebasestorage.googleapis.com/v0/b/$bucket/o?uploadType=media&name=$objPath"
                            val conn = (URL(storageUrl).openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"
                                connectTimeout = 10000
                                readTimeout = 30000
                                doOutput = true
                                setRequestProperty("Content-Type", "application/vnd.openxmlformats-officedocument.presentationml.presentation")
                            }
                            conn.outputStream.use { it.write(bytes) }
                            val code = conn.responseCode
                            val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                            conn.disconnect()
                            if (code in 200..299) {
                                val json = JSONObject(resp)
                                val tok = json.optString("downloadTokens", "")
                                if (tok.isNotBlank()) {
                                    "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$objPath?alt=media&token=$tok"
                                } else {
                                    "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$objPath?alt=media"
                                }
                            } else null
                        }.getOrNull()
                        if (uploadRes != null) {
                            downloadUrl = uploadRes
                            break
                        }
                    }
                }

                // 2. Write material record (with Storage URL or inline Base64 fallback <= 4 MB for Spark RTDB) into Firebase RTDB
                val matPayload = JSONObject().apply {
                    put("id", matId)
                    put("classId", classId)
                    put("title", fileName)
                    put("sizeBytes", bytes.size)
                    put("timestampMs", System.currentTimeMillis())
                    if (downloadUrl != null) {
                        put("downloadUrl", downloadUrl)
                    } else if (bytes.size <= 4 * 1024 * 1024) {
                        put("base64Content", Base64.encodeToString(bytes, Base64.NO_WRAP))
                    }
                }.toString()

                val conn = (URL(rtdbUrl(endpointUrl, "classes/$classId/materials/$matId")).openConnection() as HttpURLConnection).apply {
                    requestMethod = "PUT"
                    connectTimeout = 10000
                    readTimeout = 25000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(matPayload.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val errBody = if (code !in 200..299) conn.errorStream?.bufferedReader()?.readText() ?: "" else ""
                conn.disconnect()
                if (code !in 200..299) {
                    throw IllegalStateException("Firebase RTDB HTTP $code: $errBody")
                }
                if (downloadUrl != null) {
                    "Delivered '$fileName' to Firebase Storage & RTDB ($classId)"
                } else {
                    "Delivered '$fileName' to Firebase RTDB ($classId)"
                }
            }
        }
}

class ClassroomRepository(private val context: Context) {
    private val db = ClassroomDatabaseHelper(context.applicationContext)
    private val restBackend = RestClassroomBackend()
    private val firebaseBackend = FirebaseClassroomBackend {
        BoardRepository.loadConfig(context, "firebase_auth_secret")
    }

    val classes = listOf(
        ClassSection("C9", "9th", "Class", "Teacher"),
        ClassSection("C10", "10th", "Class", "Teacher"),
        ClassSection("C11", "11th", "Class", "Teacher"),
        ClassSection("C12", "12th", "Class", "Teacher")
    )
    val students = mutableListOf<StudentProfile>()
    val messages = mutableListOf<ClassMessage>()
    val materials = mutableListOf<SharedMaterial>()

    init {
        reloadFromDb()
    }

    private fun isFirebaseUrl(url: String): Boolean {
        val u = url.lowercase()
        return u.contains("firebaseio.com") || u.contains("firebasedatabase.app")
    }

    private fun activeBackend(endpoint: String): ClassroomBackend =
        if (isFirebaseUrl(endpoint)) firebaseBackend else restBackend

    fun reloadFromDb() {
        students.clear()
        students.addAll(db.getAllStudents())
        messages.clear()
        messages.addAll(db.getAllMessages())
        materials.clear()
        materials.addAll(db.getAllMaterials())
    }

    suspend fun refreshStudents(classId: String): Result<Int> {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        if (endpoint.isBlank()) {
            reloadFromDb()
            return Result.success(students.count { it.classId == classId })
        }
        val backend = activeBackend(endpoint)
        val res = backend.fetchStudents(endpoint, classId)
        res.onSuccess { fetched ->
            if (fetched.isNotEmpty()) {
                db.replaceStudentsForClass(classId, fetched)
                reloadFromDb()
            } else if (isFirebaseUrl(endpoint)) {
                // Seed local students up to Firebase on first connection if node is empty
                val localForClass = students.filter { it.classId == classId }
                localForClass.forEach { backend.upsertStudent(endpoint, it) }
            }
            val remoteMsgs = backend.fetchMessages(endpoint, classId)
            remoteMsgs.forEach { db.insertMessage(it) }
            reloadFromDb()
        }
        return res.map { students.count { s -> s.classId == classId } }
    }

    suspend fun addStudent(classId: String, name: String, rollNumber: Int): StudentProfile {
        val student = StudentProfile(
            id = "S_${classId}_${System.currentTimeMillis()}",
            name = name.trim(),
            rollNumber = rollNumber,
            classId = classId,
            present = true,
            performancePct = 85,
            remarks = "Enrolled"
        )
        db.upsertStudent(student)
        reloadFromDb()
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        if (endpoint.isNotBlank()) {
            activeBackend(endpoint).upsertStudent(endpoint, student)
        }
        return student
    }

    suspend fun toggleAttendance(studentId: String) {
        val existing = students.firstOrNull { it.id == studentId } ?: return
        val updated = existing.copy(present = !existing.present)
        db.upsertStudent(updated)
        reloadFromDb()
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        if (endpoint.isNotBlank()) {
            activeBackend(endpoint).upsertStudent(endpoint, updated)
        }
    }

    fun deleteStudent(studentId: String) {
        db.deleteStudent(studentId)
        reloadFromDb()
    }

    suspend fun sendMessage(classId: String, sender: String, text: String, attachmentName: String? = null): ClassMessage {
        val msg = ClassMessage(
            id = "MSG_${System.nanoTime()}",
            classId = classId,
            sender = sender,
            text = text,
            attachmentName = attachmentName
        )
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        val status = if (endpoint.isNotBlank()) activeBackend(endpoint).postMessage(endpoint, msg) else DeliveryStatus.LOCAL_ONLY
        val finalMsg = msg.copy(status = status)
        db.insertMessage(finalMsg)
        reloadFromDb()
        return finalMsg
    }

    suspend fun sendPptUri(classId: String, uri: Uri): Result<String> {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        val fileName = resolveFileName(uri)
        val bytes = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
        }
        if (bytes.isEmpty()) {
            return Result.failure(IllegalStateException("Could not read selected PPT file."))
        }
        return deliverPptBytes(endpoint, classId, fileName, bytes)
    }

    suspend fun sendBoardPagesAsPptx(classId: String, pages: List<BoardPage>, deckTitle: String): Result<String> {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        val safeName = deckTitle.trim().ifBlank { "Class_${classId}_Notes" }.replace(Regex("""[\\/:*?"<>|]"""), "_")
        val fileName = if (safeName.endsWith(".pptx", ignoreCase = true)) safeName else "$safeName.pptx"
        val outDir = File(context.filesDir, "shared_ppts").apply { mkdirs() }
        val outFile = File(outDir, "${System.currentTimeMillis()}_$fileName")
        val bytes = withContext(Dispatchers.IO) {
            PptxExporter.exportSlidesToPptxFile(pages, outFile)
            outFile.readBytes()
        }
        return deliverPptBytes(endpoint, classId, fileName, bytes)
    }

    private suspend fun deliverPptBytes(
        endpoint: String,
        classId: String,
        fileName: String,
        bytes: ByteArray
    ): Result<String> {
        withContext(Dispatchers.IO) {
            val outDir = File(context.filesDir, "shared_ppts").apply { mkdirs() }
            File(outDir, fileName).writeBytes(bytes)
        }
        val ext = fileName.substringAfterLast('.', "pptx").uppercase()
        val remoteRes = if (endpoint.isNotBlank()) activeBackend(endpoint).sendPptFile(endpoint, classId, fileName, bytes) else null
        val status = if (remoteRes?.isSuccess == true) DeliveryStatus.SYNCED_TO_BACKEND else DeliveryStatus.LOCAL_ONLY

        val mat = SharedMaterial(
            id = "MAT_${System.nanoTime()}",
            classId = classId,
            title = fileName,
            fileType = ext,
            status = status
        )
        db.insertMaterial(mat)

        val chatMsg = ClassMessage(
            id = "MSG_${System.nanoTime()}",
            classId = classId,
            sender = "Teacher",
            text = "Shared presentation: $fileName",
            attachmentName = fileName,
            status = status
        )
        db.insertMessage(chatMsg)
        if (endpoint.isNotBlank()) {
            activeBackend(endpoint).postMessage(endpoint, chatMsg)
        }
        reloadFromDb()

        return if (remoteRes != null) {
            remoteRes.fold(
                onSuccess = { Result.success(it) },
                onFailure = { Result.success("Saved '$fileName' locally (Firebase/API sync error: ${it.message})") }
            )
        } else {
            Result.success("Saved '$fileName' to Class DB (Add Firebase URL in API to sync online)")
        }
    }

    fun resolveFileName(uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "presentation.pptx"
            }
        }
        return uri.lastPathSegment ?: "presentation.pptx"
    }
}

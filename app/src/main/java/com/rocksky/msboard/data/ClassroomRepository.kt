package com.rocksky.msboard.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.rocksky.msboard.model.ClassMessage
import com.rocksky.msboard.model.ClassSection
import com.rocksky.msboard.model.DeliveryStatus
import com.rocksky.msboard.model.SharedMaterial
import com.rocksky.msboard.model.StudentProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

interface ClassroomBackend {
    suspend fun fetchStudents(endpointUrl: String, classId: String): Result<List<StudentProfile>>
    suspend fun postMessage(endpointUrl: String, message: ClassMessage): DeliveryStatus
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
                            present = o.optBoolean("online", false),
                            performancePct = o.optInt("performancePct", 0),
                            remarks = o.optString("remarks", "")
                        )
                    )
                }
                list
            }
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
                return@withContext Result.failure(IllegalStateException("Student backend URL not configured. File was NOT delivered."))
            }
            return@withContext runCatching {
                val base = endpointUrl.trimEnd('/')
                val conn = (URL("$base/materials/upload?classId=$classId&fileName=$fileName").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/octet-stream")
                }
                conn.outputStream.use { it.write(bytes) }
                val code = conn.responseCode
                conn.disconnect()
                if (code in 200..299) "Delivered '$fileName' to $classId" else throw IllegalStateException("Upload failed (HTTP $code)")
            }
        }
}

class ClassroomRepository(private val context: Context) {
    private val storeFile = File(context.filesDir, "classroom_control_v2.json")
    private val backend: ClassroomBackend = RestClassroomBackend()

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
        load()
    }

    private fun load() {
        if (!storeFile.exists()) return
        runCatching {
            val root = JSONObject(storeFile.readText(Charsets.UTF_8))
            students.clear()
            val sArr = root.optJSONArray("students") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val o = sArr.getJSONObject(i)
                students.add(
                    StudentProfile(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        rollNumber = o.optInt("rollNumber", i + 1),
                        classId = o.getString("classId"),
                        present = o.optBoolean("present", false),
                        performancePct = o.optInt("performancePct", 0),
                        remarks = o.optString("remarks", "")
                    )
                )
            }
            messages.clear()
            val mArr = root.optJSONArray("messages") ?: JSONArray()
            for (i in 0 until mArr.length()) {
                val o = mArr.getJSONObject(i)
                messages.add(
                    ClassMessage(
                        id = o.getString("id"),
                        classId = o.getString("classId"),
                        sender = o.getString("sender"),
                        text = o.getString("text"),
                        timestampMs = o.getLong("timestampMs"),
                        status = runCatching { DeliveryStatus.valueOf(o.getString("status")) }.getOrDefault(DeliveryStatus.LOCAL_ONLY)
                    )
                )
            }
        }
    }

    fun save() {
        val root = JSONObject()
        val sArr = JSONArray()
        students.forEach {
            sArr.put(
                JSONObject().put("id", it.id).put("name", it.name).put("rollNumber", it.rollNumber)
                    .put("classId", it.classId).put("present", it.present)
                    .put("performancePct", it.performancePct).put("remarks", it.remarks)
            )
        }
        root.put("students", sArr)

        val mArr = JSONArray()
        messages.forEach {
            mArr.put(
                JSONObject().put("id", it.id).put("classId", it.classId).put("sender", it.sender)
                    .put("text", it.text).put("timestampMs", it.timestampMs).put("status", it.status.name)
            )
        }
        root.put("messages", mArr)
        storeFile.writeText(root.toString(), Charsets.UTF_8)
    }

    suspend fun refreshStudents(classId: String): Result<Int> {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        val res = backend.fetchStudents(endpoint, classId)
        res.onSuccess { fetched ->
            students.removeAll { it.classId == classId }
            students.addAll(fetched)
            save()
        }
        return res.map { it.size }
    }

    suspend fun sendMessage(classId: String, sender: String, text: String): ClassMessage {
        val msg = ClassMessage(
            id = "MSG_${System.nanoTime()}",
            classId = classId,
            sender = sender,
            text = text
        )
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        val status = backend.postMessage(endpoint, msg)
        val finalMsg = msg.copy(status = status)
        messages.add(finalMsg)
        save()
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
        return backend.sendPptFile(endpoint, classId, fileName, bytes)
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

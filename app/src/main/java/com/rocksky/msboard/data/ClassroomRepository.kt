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
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat
import android.graphics.pdf.PdfDocument
import android.graphics.Canvas
import android.graphics.Bitmap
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
                    if (student.phone.isNotBlank()) put("phone", student.phone)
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
                if (code in 200..299) {
                    DeliveryStatus.SYNCED_TO_BACKEND
                } else DeliveryStatus.LOCAL_ONLY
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
        val lastSeenMs = o.optLong("lastSeenMs", 0L)
        val isOnline = if (lastSeenMs > 0L) {
            (System.currentTimeMillis() - lastSeenMs) < 15_000L
        } else {
            o.optBoolean("online", o.optBoolean("present", false))
        }
        val phoneVal = o.optString("phone", "")
            .ifBlank { o.optString("mobile", "") }
            .ifBlank { o.optString("phoneNumber", "") }
            .ifBlank { o.optString("number", "") }
            .ifBlank { if (id.filter { it.isDigit() }.length >= 10) id else "" }
        return StudentProfile(
            id = id,
            name = o.optString("name", "Student"),
            rollNumber = o.optInt("rollNumber", fallbackRoll),
            classId = classId,
            present = isOnline,
            performancePct = o.optInt("performancePct", 85),
            remarks = o.optString("remarks", ""),
            phone = phoneVal
        )
    }

    suspend fun setTypingStatus(
        endpointUrl: String,
        classId: String,
        senderKey: String,
        senderName: String,
        isTyping: Boolean
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(rtdbUrl(endpointUrl, "classes/$classId/typing/$senderKey"))
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = if (isTyping) "PUT" else "DELETE"
                connectTimeout = 4000
                readTimeout = 4000
                if (isTyping) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
            }
            if (isTyping) {
                val payload = JSONObject().apply {
                    put("name", senderName)
                    put("typing", true)
                    put("updatedAt", System.currentTimeMillis())
                }.toString()
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            }
            conn.responseCode
            conn.disconnect()
        }
    }

    suspend fun fetchTypingUsers(
        endpointUrl: String,
        classId: String,
        excludeKey: String = "TEACHER"
    ): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(rtdbUrl(endpointUrl, "classes/$classId/typing")).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4000
                readTimeout = 4000
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
            conn.disconnect()
            if (code !in 200..299 || body.trim() == "null" || !body.trim().startsWith("{")) {
                return@runCatching emptyList()
            }
            val now = System.currentTimeMillis()
            val obj = JSONObject(body)
            val names = mutableListOf<String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k == excludeKey) continue
                val o = obj.optJSONObject(k) ?: continue
                val typing = o.optBoolean("typing", false)
                val updatedAt = o.optLong("updatedAt", 0L)
                if (typing && (now - updatedAt) < 4500L) {
                    val name = o.optString("name", "Student").trim()
                    if (name.isNotBlank()) names.add(name)
                }
            }
            names
        }.getOrDefault(emptyList())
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


    private fun trimOldMessages(endpointUrl: String, classId: String, keep: Int = 40) {
        runCatching {
            val conn = (URL(rtdbUrl(endpointUrl, "classes/$classId/messages")).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
            conn.disconnect()
            if (code !in 200..299 || body.trim() == "null" || body.isBlank()) return
            val obj = JSONObject(body)
            val items = mutableListOf<Pair<String, Long>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = obj.optJSONObject(k) ?: continue
                items.add(k to o.optLong("timestampMs", 0L))
            }
            if (items.size <= keep) return
            val toDelete = items.sortedBy { it.second }.take(items.size - keep)
            for ((k, _) in toDelete) {
                val delConn = (URL(rtdbUrl(endpointUrl, "classes/$classId/messages/$k")).openConnection() as HttpURLConnection).apply {
                    requestMethod = "DELETE"
                    connectTimeout = 4000
                    readTimeout = 4000
                }
                delConn.responseCode
                delConn.disconnect()
            }
        }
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
                            status = DeliveryStatus.SYNCED_TO_BACKEND,
                            senderPhone = o.optString("senderPhone", "")
                                .ifBlank { o.optString("phone", "") }
                                .ifBlank { o.optString("mobile", "") },
                            senderId = o.optString("senderId", "")
                        )
                    )
                }
                list.sortedBy { it.timestampMs }
            }.getOrDefault(emptyList())
        }

    suspend fun uploadRichPdfMaterial(
        endpointUrl: String,
        classId: String,
        title: String,
        fileName: String,
        pageCount: Int,
        quality: String,
        previewBase64: String,
        pdfBytes: ByteArray,
        fileType: String = "PDF"
    ): Result<String> = withContext(Dispatchers.IO) {
        return@withContext runCatching {
            val matId = "MAT_${System.currentTimeMillis()}"
            val now = Date()
            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(now)
            val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
            // 1. Try Firebase Storage first for large multi-page PDFs (avoids RTDB 16MB JSON limit)
            var downloadUrl: String? = null
            val projectId = extractFirebaseProjectId(endpointUrl)
            if (projectId != null && pdfBytes.size > 1_500_000) {
                val objPath = URLEncoder.encode("msboard/$classId/${matId}_$fileName", "UTF-8")
                for (bucket in listOf("$projectId.appspot.com", "$projectId.firebasestorage.app")) {
                    val uploadRes = runCatching {
                        val storageUrl = "https://firebasestorage.googleapis.com/v0/b/$bucket/o?uploadType=media&name=$objPath"
                        val sConn = (URL(storageUrl).openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 12000
                            readTimeout = 45000
                            doOutput = true
                            setFixedLengthStreamingMode(pdfBytes.size)
                            setRequestProperty("Content-Type", "application/pdf")
                        }
                        sConn.outputStream.use { it.write(pdfBytes) }
                        val sCode = sConn.responseCode
                        val sResp = (if (sCode in 200..299) sConn.inputStream else sConn.errorStream)?.bufferedReader()?.readText().orEmpty()
                        sConn.disconnect()
                        if (sCode in 200..299) {
                            val j = JSONObject(sResp)
                            val tok = j.optString("downloadTokens", "")
                            if (tok.isNotBlank()) "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$objPath?alt=media&token=$tok"
                            else "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$objPath?alt=media"
                        } else null
                    }.getOrNull()
                    if (uploadRes != null) {
                        downloadUrl = uploadRes
                        break
                    }
                }
            }

            val pdfB64 = if (downloadUrl == null) android.util.Base64.encodeToString(pdfBytes, android.util.Base64.NO_WRAP) else ""
            val chunkSize = 512 * 1024 // 512 KB per RTDB chunk
            val useChunks = downloadUrl == null && pdfB64.length > 2_000_000
            var chunkCount = 0

            if (useChunks) {
                var offset = 0
                while (offset < pdfB64.length) {
                    val end = minOf(offset + chunkSize, pdfB64.length)
                    val part = pdfB64.substring(offset, end)
                    val chunkJson = JSONObject.quote(part).toByteArray(Charsets.UTF_8)
                    val cConn = (URL(rtdbUrl(endpointUrl, "classes/$classId/materials/$matId/chunks/$chunkCount")).openConnection() as HttpURLConnection).apply {
                        requestMethod = "PUT"
                        connectTimeout = 12000
                        readTimeout = 30000
                        doOutput = true
                        setFixedLengthStreamingMode(chunkJson.size)
                        setRequestProperty("Content-Type", "application/json")
                    }
                    cConn.outputStream.use { it.write(chunkJson) }
                    val cCode = cConn.responseCode
                    val cErr = if (cCode !in 200..299) cConn.errorStream?.bufferedReader()?.readText().orEmpty() else ""
                    cConn.disconnect()
                    if (cCode !in 200..299) {
                        throw IllegalStateException("Firebase RTDB chunk $chunkCount HTTP $cCode: $cErr")
                    }
                    chunkCount++
                    offset = end
                }
            }

            val payloadObj = JSONObject().apply {
                put("id", matId)
                put("classId", classId)
                put("title", title)
                put("fileName", fileName)
                put("fileType", fileType)
                put("sender", "Teacher")
                put("pageCount", pageCount)
                put("quality", quality)
                put("dateStr", dateStr)
                put("timeStr", timeStr)
                put("timestampMs", System.currentTimeMillis())
                put("previewBase64", previewBase64)
                put("sizeBytes", pdfBytes.size)
                if (downloadUrl != null) {
                    put("downloadUrl", downloadUrl)
                } else if (useChunks) {
                    put("chunkCount", chunkCount)
                } else {
                    put("pdfBase64", pdfB64)
                }
            }
            val payloadBytes = payloadObj.toString().toByteArray(Charsets.UTF_8)
            val endpoint = if (useChunks) rtdbUrl(endpointUrl, "classes/$classId/materials/$matId") else rtdbUrl(endpointUrl, "classes/$classId/materials/$matId")
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = if (useChunks) "PATCH" else "PUT"
                connectTimeout = 12000
                readTimeout = 30000
                doOutput = true
                setFixedLengthStreamingMode(payloadBytes.size)
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(payloadBytes) }
            val code = conn.responseCode
            val errBody = if (code !in 200..299) conn.errorStream?.bufferedReader()?.readText().orEmpty() else ""
            conn.disconnect()
            if (code !in 200..299) {
                throw IllegalStateException("Firebase RTDB HTTP $code: $errBody")
            }

            // Auto-trim old materials (>10) in Firebase RTDB so storage never fills up
            runCatching {
                val baseList = rtdbUrl(endpointUrl, "classes/$classId/materials")
                val sep = if (baseList.contains("?")) "&" else "?"
                val listConn = (URL("${baseList}${sep}shallow=true").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                if (listConn.responseCode in 200..299) {
                    val body = listConn.inputStream.bufferedReader().readText().trim()
                    if (body.startsWith("{")) {
                        val keys = JSONObject(body).keys().asSequence().toList().sorted()
                        if (keys.size > 10) {
                            keys.dropLast(10).forEach { oldKey ->
                                runCatching {
                                    val del = (URL(rtdbUrl(endpointUrl, "classes/$classId/materials/$oldKey")).openConnection() as HttpURLConnection).apply {
                                        requestMethod = "DELETE"
                                        connectTimeout = 4000
                                        readTimeout = 4000
                                    }
                                    del.responseCode
                                    del.disconnect()
                                }
                            }
                        }
                    }
                }
                listConn.disconnect()
            }
            "Delivered '$title' ($quality PDF, $pageCount pages) to $classId!"
        }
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
    companion object {
        const val DEFAULT_FIREBASE_URL = "https://msboard-app-default-rtdb.firebaseio.com"
    }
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
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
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
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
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
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
        if (endpoint.isNotBlank()) {
            activeBackend(endpoint).upsertStudent(endpoint, updated)
        }
    }

    fun deleteStudent(studentId: String) {
        db.deleteStudent(studentId)
        reloadFromDb()
    }

    suspend fun setTypingStatus(classId: String, senderKey: String, senderName: String, isTyping: Boolean) {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
        if (isFirebaseUrl(endpoint)) {
            firebaseBackend.setTypingStatus(endpoint, classId, senderKey, senderName, isTyping)
        }
    }

    suspend fun fetchTypingUsers(classId: String, excludeKey: String = "TEACHER"): List<String> {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
        return if (isFirebaseUrl(endpoint)) {
            firebaseBackend.fetchTypingUsers(endpoint, classId, excludeKey)
        } else emptyList()
    }

    suspend fun refreshLiveChatAndPresence(classId: String): List<String> {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
        if (!isFirebaseUrl(endpoint)) return emptyList()
        val fetched = firebaseBackend.fetchStudents(endpoint, classId).getOrNull()
        if (fetched != null && fetched.isNotEmpty()) {
            db.replaceStudentsForClass(classId, fetched)
        }
        val remoteMsgs = firebaseBackend.fetchMessages(endpoint, classId)
        remoteMsgs.forEach { db.insertMessage(it) }
        reloadFromDb()
        return firebaseBackend.fetchTypingUsers(endpoint, classId, "TEACHER")
    }

    suspend fun sendMessage(classId: String, sender: String, text: String, attachmentName: String? = null): ClassMessage {
        val msg = ClassMessage(
            id = "MSG_${System.nanoTime()}",
            classId = classId,
            sender = sender,
            text = text,
            attachmentName = attachmentName
        )
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
        val status = if (endpoint.isNotBlank()) activeBackend(endpoint).postMessage(endpoint, msg) else DeliveryStatus.LOCAL_ONLY
        val finalMsg = msg.copy(status = status)
        db.insertMessage(finalMsg)
        reloadFromDb()
        return finalMsg
    }

    suspend fun sendPptUri(classId: String, uri: Uri): Result<String> {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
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
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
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

    suspend fun sendBoardPagesAsCompressedPdf(
        classId: String,
        pages: List<com.rocksky.msboard.model.BoardPage>,
        titleInput: String,
        qualityP: Int = 480,
        srcWidthPx: Int = 0,
        srcHeightPx: Int = 0,
        onProgress: (current: Int, total: Int, stage: String) -> Unit = { _, _, _ -> }
    ): Result<String> = withContext(Dispatchers.IO) {
        if (pages.isEmpty()) return@withContext Result.failure(IllegalStateException("Board has no pages to send."))
        val cleanTitle = titleInput.trim().ifBlank { "Class_${classId}_Notes" }
        val safeFile = cleanTitle.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "Notes" } + ".pdf"
        val largeDeck = pages.size > 12
        val outW = when {
            qualityP >= 720 && pages.size > 18 -> 1024
            qualityP >= 720 -> 1280
            largeDeck -> 800
            else -> 960
        }
        val outH = when {
            qualityP >= 720 && pages.size > 18 -> 576
            qualityP >= 720 -> 720
            largeDeck -> 450
            else -> 540
        }
        val jpegQ = when {
            qualityP >= 720 && pages.size > 18 -> 62
            qualityP >= 720 -> 72
            largeDeck -> 54
            else -> 62
        }

        val pdfBytes = ByteArrayOutputStream()
        var previewB64 = ""
        val doc = PdfDocument()
        val total = pages.size
        try {
            pages.forEachIndexed { idx, page ->
                withContext(Dispatchers.Main) {
                    onProgress(idx + 1, total, "Preparing slide ${idx + 1} / $total...")
                }
                kotlinx.coroutines.yield()
                val rawBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(rawBmp)
                com.rocksky.msboard.utils.BoardExporter.drawPageToCanvas(
                    canvas = canvas,
                    page = page,
                    w = outW,
                    h = outH,
                    srcWidthPx = srcWidthPx,
                    srcHeightPx = srcHeightPx
                )

                val jpgOut = ByteArrayOutputStream()
                rawBmp.compress(Bitmap.CompressFormat.JPEG, jpegQ, jpgOut)
                val jpgBytes = jpgOut.toByteArray()

                if (idx == 0) {
                    val thumb = Bitmap.createScaledBitmap(rawBmp, 384, 216, true)
                    val tOut = ByteArrayOutputStream()
                    thumb.compress(Bitmap.CompressFormat.JPEG, 65, tOut)
                    previewB64 = android.util.Base64.encodeToString(tOut.toByteArray(), android.util.Base64.NO_WRAP)
                    thumb.recycle()
                }

                val compBmp = android.graphics.BitmapFactory.decodeByteArray(jpgBytes, 0, jpgBytes.size)
                val pageInfo = PdfDocument.PageInfo.Builder(outW, outH, idx + 1).create()
                val pdfPage = doc.startPage(pageInfo)
                pdfPage.canvas.drawBitmap(compBmp, null, android.graphics.Rect(0, 0, outW, outH), null)
                doc.finishPage(pdfPage)
                compBmp.recycle()
                rawBmp.recycle()
            }
            doc.writeTo(pdfBytes)
        } finally {
            doc.close()
        }

        withContext(Dispatchers.Main) {
            onProgress(total, total, "Uploading to Class...")
        }
        val bytes = pdfBytes.toByteArray()
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
        if (!isFirebaseUrl(endpoint)) {
            return@withContext Result.failure(IllegalStateException("Set Firebase RTDB URL first."))
        }
        val res = firebaseBackend.uploadRichPdfMaterial(
            endpointUrl = endpoint,
            classId = classId,
            title = cleanTitle,
            fileName = safeFile,
            pageCount = pages.size,
            quality = "${qualityP}p",
            previewBase64 = previewB64,
            pdfBytes = bytes
        )
        res.onSuccess {
            sendMessage(classId, "Teacher", "Shared PDF: $cleanTitle (${pages.size}p, ${qualityP}p)", safeFile)
        }
        res
    }

    suspend fun sendPickedOtherFile(
        classId: String,
        uri: android.net.Uri,
        titleInput: String,
        qualityP: Int = 480
    ): Result<String> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "Attachment"
        resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val n = c.getString(0)
                if (!n.isNullOrBlank()) displayName = n
            }
        }
        val mime = resolver.getType(uri).orEmpty().lowercase()
        val lower = displayName.lowercase()
        val outW = if (qualityP >= 720) 1280 else 854
        val outH = if (qualityP >= 720) 720 else 480
        val jpegQ = if (qualityP >= 720) 72 else 58
        val cleanTitle = titleInput.trim().ifBlank { displayName.substringBeforeLast('.').ifBlank { "Class_${classId}_File" } }
        val safeBase = cleanTitle.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "File" }

        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { DEFAULT_FIREBASE_URL }
        if (!isFirebaseUrl(endpoint)) {
            return@withContext Result.failure(IllegalStateException("Set Firebase RTDB URL first."))
        }

        val isPngOrImg = mime.startsWith("image/") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")
        val isPptx = mime.contains("presentation") || lower.endsWith(".pptx")
        val isPdf = mime == "application/pdf" || lower.endsWith(".pdf")

        if (!isPngOrImg && !isPptx && !isPdf) {
            return@withContext Result.failure(IllegalStateException("Only .png, .pptx, and .pdf files are supported."))
        }

        var previewB64 = ""
        var outBytes: ByteArray
        var outFileName: String
        var outFileType = "PDF"
        var pageCount = 1

        if (isPngOrImg) {
            val rawBmp = resolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                ?: return@withContext Result.failure(IllegalStateException("Could not decode image."))
            val scale = minOf(outW.toFloat() / rawBmp.width.coerceAtLeast(1), outH.toFloat() / rawBmp.height.coerceAtLeast(1), 1f)
            val tw = (rawBmp.width * scale).toInt().coerceAtLeast(1)
            val th = (rawBmp.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (scale < 0.99f) Bitmap.createScaledBitmap(rawBmp, tw, th, true) else rawBmp

            val imgOut = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, if (qualityP >= 720) 80 else 68, imgOut)
            outBytes = imgOut.toByteArray()

            val thumb = Bitmap.createScaledBitmap(scaled, 384, (384f * th / tw).toInt().coerceIn(140, 260), true)
            val tOut = ByteArrayOutputStream()
            thumb.compress(Bitmap.CompressFormat.JPEG, 60, tOut)
            previewB64 = android.util.Base64.encodeToString(tOut.toByteArray(), android.util.Base64.NO_WRAP)
            thumb.recycle()
            if (scaled !== rawBmp) scaled.recycle()
            rawBmp.recycle()

            outFileName = "$safeBase.jpg"
            outFileType = "IMAGE"
            pageCount = 1
        } else if (isPptx) {
            val mediaMap = mutableMapOf<String, ByteArray>()
            val relsMap = mutableMapOf<Int, List<String>>()
            val slidesMap = sortedMapOf<Int, String>()

            resolver.openInputStream(uri)?.use { ins ->
                java.util.zip.ZipInputStream(ins).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory) {
                            val data = zis.readBytes()
                            when {
                                name.startsWith("ppt/media/") -> {
                                    mediaMap[name.substringAfter("ppt/media/")] = data
                                }
                                name.matches(Regex("ppt/slides/slide(\\d+)\\.xml")) -> {
                                    val idx = Regex("slide(\\d+)\\.xml").find(name)?.groupValues?.get(1)?.toIntOrNull()
                                    if (idx != null) slidesMap[idx] = String(data, Charsets.UTF_8)
                                }
                                name.matches(Regex("ppt/slides/_rels/slide(\\d+)\\.xml\\.rels")) -> {
                                    val idx = Regex("slide(\\d+)\\.xml\\.rels").find(name)?.groupValues?.get(1)?.toIntOrNull()
                                    if (idx != null) {
                                        val relXml = String(data, Charsets.UTF_8)
                                        val targets = Regex("Target=\"([^\"]*media/([^\"]+))\"").findAll(relXml).map { it.groupValues[2] }.toList()
                                        relsMap[idx] = targets
                                    }
                                }
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            if (slidesMap.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No slides found inside .pptx file."))
            }

            val pdfOut = ByteArrayOutputStream()
            val doc = PdfDocument()
            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#0F172A")
                textSize = if (qualityP >= 720) 28f else 20f
            }
            val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.parseColor("#0369A1")
                textSize = if (qualityP >= 720) 34f else 24f
                isFakeBoldText = true
            }

            try {
                var pNum = 0
                for ((slideIdx, xml) in slidesMap) {
                    pNum++
                    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    canvas.drawColor(android.graphics.Color.WHITE)

                    val mediaNames = relsMap[slideIdx].orEmpty()
                    val firstImgBytes = mediaNames.firstNotNullOfOrNull { mediaMap[it] }
                    var textTopY = 56f
                    if (firstImgBytes != null) {
                        val imgBmp = android.graphics.BitmapFactory.decodeByteArray(firstImgBytes, 0, firstImgBytes.size)
                        if (imgBmp != null) {
                            val maxImgH = outH * 0.62f
                            val sc = minOf((outW - 48f) / imgBmp.width.coerceAtLeast(1), maxImgH / imgBmp.height.coerceAtLeast(1))
                            val dw = imgBmp.width * sc
                            val dh = imgBmp.height * sc
                            val left = (outW - dw) / 2f
                            val dest = android.graphics.RectF(left, 24f, left + dw, 24f + dh)
                            canvas.drawBitmap(imgBmp, null, dest, null)
                            imgBmp.recycle()
                            textTopY = 36f + dh + 18f
                        }
                    }

                    val texts = Regex("<a:t[^>]*>([^<]+)</a:t>").findAll(xml).map {
                        it.groupValues[1]
                            .replace("&amp;", "&")
                            .replace("&lt;", "<")
                            .replace("&gt;", ">")
                            .trim()
                    }.filter { it.isNotEmpty() }.toList()

                    var y = textTopY
                    texts.forEachIndexed { tIdx, line ->
                        if (y < outH - 28f) {
                            val paint = if (tIdx == 0 && firstImgBytes == null) titlePaint else textPaint
                            val clipped = if (line.length > 74) line.take(71) + "..." else line
                            canvas.drawText(clipped, 36f, y, paint)
                            y += paint.textSize * 1.45f
                        }
                    }

                    val jpgOut = ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, jpegQ, jpgOut)
                    val jpgBytes = jpgOut.toByteArray()

                    if (pNum == 1) {
                        val thumb = Bitmap.createScaledBitmap(bmp, 384, 216, true)
                        val tOut = ByteArrayOutputStream()
                        thumb.compress(Bitmap.CompressFormat.JPEG, 60, tOut)
                        previewB64 = android.util.Base64.encodeToString(tOut.toByteArray(), android.util.Base64.NO_WRAP)
                        thumb.recycle()
                    }

                    val compBmp = android.graphics.BitmapFactory.decodeByteArray(jpgBytes, 0, jpgBytes.size)
                    val pageInfo = PdfDocument.PageInfo.Builder(outW, outH, pNum).create()
                    val pdfPage = doc.startPage(pageInfo)
                    pdfPage.canvas.drawBitmap(compBmp, 0f, 0f, null)
                    doc.finishPage(pdfPage)
                    compBmp.recycle()
                    bmp.recycle()
                }
                doc.writeTo(pdfOut)
                pageCount = pNum
            } finally {
                doc.close()
            }
            outBytes = pdfOut.toByteArray()
            outFileName = "$safeBase.pdf"
            outFileType = "PDF"
        } else {
            val rawPdfBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalStateException("Could not read PDF."))
            val tmpFile = java.io.File(context.cacheDir, "pick_${System.currentTimeMillis()}.pdf")
            tmpFile.writeBytes(rawPdfBytes)
            try {
                val pfd = android.os.ParcelFileDescriptor.open(tmpFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = android.graphics.pdf.PdfRenderer(pfd)
                pageCount = renderer.pageCount.coerceAtLeast(1)

                renderer.openPage(0).use { pg ->
                    val tb = Bitmap.createBitmap(384, 216, Bitmap.Config.ARGB_8888)
                    tb.eraseColor(android.graphics.Color.WHITE)
                    pg.render(tb, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val tOut = ByteArrayOutputStream()
                    tb.compress(Bitmap.CompressFormat.JPEG, 60, tOut)
                    previewB64 = android.util.Base64.encodeToString(tOut.toByteArray(), android.util.Base64.NO_WRAP)
                    tb.recycle()
                }

                if (rawPdfBytes.size <= 2_200_000) {
                    outBytes = rawPdfBytes
                } else {
                    val compOut = ByteArrayOutputStream()
                    val doc = PdfDocument()
                    try {
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { pg ->
                                val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                pg.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val jpgOut = ByteArrayOutputStream()
                                bmp.compress(Bitmap.CompressFormat.JPEG, jpegQ, jpgOut)
                                val jb = jpgOut.toByteArray()
                                val compBmp = android.graphics.BitmapFactory.decodeByteArray(jb, 0, jb.size)
                                val info = PdfDocument.PageInfo.Builder(outW, outH, i + 1).create()
                                val pdfPg = doc.startPage(info)
                                pdfPg.canvas.drawBitmap(compBmp, 0f, 0f, null)
                                doc.finishPage(pdfPg)
                                compBmp.recycle()
                                bmp.recycle()
                            }
                        }
                        doc.writeTo(compOut)
                    } finally {
                        doc.close()
                    }
                    outBytes = compOut.toByteArray()
                }
                renderer.close()
                pfd.close()
            } finally {
                tmpFile.delete()
            }
            outFileName = "$safeBase.pdf"
            outFileType = "PDF"
        }

        val res = firebaseBackend.uploadRichPdfMaterial(
            endpointUrl = endpoint,
            classId = classId,
            title = cleanTitle,
            fileName = outFileName,
            pageCount = pageCount,
            quality = "${qualityP}p",
            previewBase64 = previewB64,
            pdfBytes = outBytes,
            fileType = outFileType
        )
        res.onSuccess {
            val mat = SharedMaterial(
                id = "MAT_${System.currentTimeMillis()}",
                classId = classId,
                title = "$cleanTitle (${outBytes.size / 1024} KB)",
                fileType = outFileType,
                timestampMs = System.currentTimeMillis(),
                status = DeliveryStatus.SYNCED_TO_BACKEND
            )
            db.insertMaterial(mat)
            reloadFromDb()
        }
        res
    }

}

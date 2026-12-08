package com.rocksky.msboard.data

import android.content.Context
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
    suspend fun postAnnouncement(endpointUrl: String, message: ClassMessage): DeliveryStatus
}

class RestClassroomBackend : ClassroomBackend {
    override suspend fun postAnnouncement(endpointUrl: String, message: ClassMessage): DeliveryStatus =
        withContext(Dispatchers.IO) {
            if (endpointUrl.isBlank()) return@withContext DeliveryStatus.BACKEND_NOT_CONFIGURED
            return@withContext runCatching {
                val payload = JSONObject().apply {
                    put("id", message.id)
                    put("classId", message.classId)
                    put("sender", message.sender)
                    put("text", message.text)
                    put("timestampMs", message.timestampMs)
                }.toString()
                val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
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
}

class ClassroomRepository(private val context: Context) {
    private val storeFile = File(context.filesDir, "classroom_records.json")
    private val backend: ClassroomBackend = RestClassroomBackend()

    val classes = mutableListOf<ClassSection>()
    val students = mutableListOf<StudentProfile>()
    val messages = mutableListOf<ClassMessage>()
    val materials = mutableListOf<SharedMaterial>()

    init {
        load()
    }

    private fun load() {
        if (!storeFile.exists()) {
            // Seed default Class 1..12 structure (no fake student records)
            for (c in 1..12) {
                classes.add(ClassSection(id = "C${c}_A", className = "Class $c", section = "A", assignedTeacher = "Teacher"))
            }
            save()
            return
        }
        runCatching {
            val root = JSONObject(storeFile.readText(Charsets.UTF_8))
            classes.clear()
            val cArr = root.optJSONArray("classes") ?: JSONArray()
            for (i in 0 until cArr.length()) {
                val o = cArr.getJSONObject(i)
                classes.add(ClassSection(o.getString("id"), o.getString("className"), o.getString("section"), o.optString("assignedTeacher", "Teacher")))
            }
            students.clear()
            val sArr = root.optJSONArray("students") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val o = sArr.getJSONObject(i)
                students.add(
                    StudentProfile(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        rollNumber = o.getInt("rollNumber"),
                        classId = o.getString("classId"),
                        present = o.optBoolean("present", true),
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
        val cArr = JSONArray()
        classes.forEach {
            cArr.put(JSONObject().put("id", it.id).put("className", it.className).put("section", it.section).put("assignedTeacher", it.assignedTeacher))
        }
        root.put("classes", cArr)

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

    fun addClassSection(className: String, section: String, teacher: String): ClassSection {
        val id = "${className.replace(" ", "")}_${section.uppercase()}_${System.currentTimeMillis() % 1000}"
        val cs = ClassSection(id, className, section.uppercase(), teacher)
        classes.add(cs)
        save()
        return cs
    }

    fun addStudent(name: String, rollNumber: Int, classId: String): StudentProfile {
        val sp = StudentProfile(
            id = "STU_${System.nanoTime()}",
            name = name,
            rollNumber = rollNumber,
            classId = classId,
            present = true,
            performancePct = 0,
            remarks = ""
        )
        students.add(sp)
        save()
        return sp
    }

    fun toggleAttendance(studentId: String) {
        val idx = students.indexOfFirst { it.id == studentId }
        if (idx >= 0) {
            students[idx] = students[idx].copy(present = !students[idx].present)
            save()
        }
    }

    suspend fun sendAnnouncement(classId: String, sender: String, text: String): ClassMessage {
        val msg = ClassMessage(
            id = "MSG_${System.nanoTime()}",
            classId = classId,
            sender = sender,
            text = text
        )
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        val status = backend.postAnnouncement(endpoint, msg)
        val finalMsg = msg.copy(status = status)
        messages.add(0, finalMsg)
        save()
        return finalMsg
    }

    fun shareMaterial(classId: String, title: String, fileType: String): SharedMaterial {
        val endpoint = BoardRepository.loadConfig(context, "classroom_api_url")
        val mat = SharedMaterial(
            id = "MAT_${System.nanoTime()}",
            classId = classId,
            title = title,
            fileType = fileType,
            status = if (endpoint.isBlank()) DeliveryStatus.BACKEND_NOT_CONFIGURED else DeliveryStatus.LOCAL_ONLY
        )
        materials.add(0, mat)
        return mat
    }
}

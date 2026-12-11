package com.rocksky.msboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.rocksky.msboard.model.ClassMessage
import com.rocksky.msboard.model.ClassSection
import com.rocksky.msboard.model.DeliveryStatus
import com.rocksky.msboard.model.SharedMaterial
import com.rocksky.msboard.model.StudentProfile

class ClassroomDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "msboard_classroom.db"
        private const val DB_VERSION = 1

        private const val T_CLASSES = "classes"
        private const val T_STUDENTS = "students"
        private const val T_MESSAGES = "messages"
        private const val T_MATERIALS = "shared_materials"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $T_CLASSES (
                id TEXT PRIMARY KEY,
                class_name TEXT NOT NULL,
                section TEXT NOT NULL,
                assigned_teacher TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $T_STUDENTS (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                roll_number INTEGER NOT NULL,
                class_id TEXT NOT NULL,
                present INTEGER NOT NULL DEFAULT 1,
                performance_pct INTEGER NOT NULL DEFAULT 80,
                remarks TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $T_MESSAGES (
                id TEXT PRIMARY KEY,
                class_id TEXT NOT NULL,
                recipient_student_id TEXT,
                sender TEXT NOT NULL,
                text TEXT NOT NULL,
                attachment_name TEXT,
                timestamp_ms INTEGER NOT NULL,
                status TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $T_MATERIALS (
                id TEXT PRIMARY KEY,
                class_id TEXT NOT NULL,
                title TEXT NOT NULL,
                file_type TEXT NOT NULL,
                timestamp_ms INTEGER NOT NULL,
                status TEXT NOT NULL
            )
            """.trimIndent()
        )

        seedDefaultData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
        if (oldVersion < 3) {
            db.delete(T_STUDENTS, "id LIKE 'S_9_%' OR id LIKE 'S_10_%' OR id LIKE 'S_11_%' OR id LIKE 'S_12_%'", null)
        }
    }

    private fun seedDefaultData(db: SQLiteDatabase) {
        val defaultClasses = listOf(
            ClassSection("C9", "9th", "Class", "Teacher"),
            ClassSection("C10", "10th", "Class", "Teacher"),
            ClassSection("C11", "11th", "Class", "Teacher"),
            ClassSection("C12", "12th", "Class", "Teacher")
        )
        for (c in defaultClasses) {
            val cv = ContentValues().apply {
                put("id", c.id)
                put("class_name", c.className)
                put("section", c.section)
                put("assigned_teacher", c.assignedTeacher)
            }
            db.insertWithOnConflict(T_CLASSES, null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }

    }

    fun getAllStudents(): List<StudentProfile> {
        val list = mutableListOf<StudentProfile>()
        val db = readableDatabase
        db.rawQuery(
            "SELECT id, name, roll_number, class_id, present, performance_pct, remarks FROM $T_STUDENTS ORDER BY class_id, roll_number ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    StudentProfile(
                        id = c.getString(0),
                        name = c.getString(1),
                        rollNumber = c.getInt(2),
                        classId = c.getString(3),
                        present = c.getInt(4) == 1,
                        performancePct = c.getInt(5),
                        remarks = c.getString(6) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun replaceStudentsForClass(classId: String, students: List<StudentProfile>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(T_STUDENTS, "class_id = ?", arrayOf(classId))
            for (s in students) {
                val cv = ContentValues().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("roll_number", s.rollNumber)
                    put("class_id", classId)
                    put("present", if (s.present) 1 else 0)
                    put("performance_pct", s.performancePct)
                    put("remarks", s.remarks)
                }
                db.insertWithOnConflict(T_STUDENTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun upsertStudent(student: StudentProfile) {
        val cv = ContentValues().apply {
            put("id", student.id)
            put("name", student.name)
            put("roll_number", student.rollNumber)
            put("class_id", student.classId)
            put("present", if (student.present) 1 else 0)
            put("performance_pct", student.performancePct)
            put("remarks", student.remarks)
        }
        writableDatabase.insertWithOnConflict(T_STUDENTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteStudent(studentId: String) {
        writableDatabase.delete(T_STUDENTS, "id = ?", arrayOf(studentId))
    }

    fun getAllMessages(): List<ClassMessage> {
        val list = mutableListOf<ClassMessage>()
        readableDatabase.rawQuery(
            "SELECT id, class_id, recipient_student_id, sender, text, attachment_name, timestamp_ms, status FROM $T_MESSAGES ORDER BY timestamp_ms ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    ClassMessage(
                        id = c.getString(0),
                        classId = c.getString(1),
                        recipientStudentId = c.getString(2),
                        sender = c.getString(3),
                        text = c.getString(4),
                        attachmentName = c.getString(5),
                        timestampMs = c.getLong(6),
                        status = runCatching { DeliveryStatus.valueOf(c.getString(7)) }.getOrDefault(DeliveryStatus.LOCAL_ONLY)
                    )
                )
            }
        }
        return list
    }

    fun insertMessage(msg: ClassMessage) {
        val cv = ContentValues().apply {
            put("id", msg.id)
            put("class_id", msg.classId)
            put("recipient_student_id", msg.recipientStudentId)
            put("sender", msg.sender)
            put("text", msg.text)
            put("attachment_name", msg.attachmentName)
            put("timestamp_ms", msg.timestampMs)
            put("status", msg.status.name)
        }
        writableDatabase.insertWithOnConflict(T_MESSAGES, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllMaterials(): List<SharedMaterial> {
        val list = mutableListOf<SharedMaterial>()
        readableDatabase.rawQuery(
            "SELECT id, class_id, title, file_type, timestamp_ms, status FROM $T_MATERIALS ORDER BY timestamp_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    SharedMaterial(
                        id = c.getString(0),
                        classId = c.getString(1),
                        title = c.getString(2),
                        fileType = c.getString(3),
                        timestampMs = c.getLong(4),
                        status = runCatching { DeliveryStatus.valueOf(c.getString(5)) }.getOrDefault(DeliveryStatus.LOCAL_ONLY)
                    )
                )
            }
        }
        return list
    }

    fun insertMaterial(mat: SharedMaterial) {
        val cv = ContentValues().apply {
            put("id", mat.id)
            put("class_id", mat.classId)
            put("title", mat.title)
            put("file_type", mat.fileType)
            put("timestamp_ms", mat.timestampMs)
            put("status", mat.status.name)
        }
        writableDatabase.insertWithOnConflict(T_MATERIALS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }
}

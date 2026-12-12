package com.rocksky.msboard.model

enum class UserRole(val label: String) {
    TEACHER("Teacher"),
    ADMIN("School Admin")
}

enum class DeliveryStatus(val label: String) {
    LOCAL_ONLY("Saved Locally (Offline)"),
    SYNCED_TO_BACKEND("Delivered via Backend"),
    BACKEND_NOT_CONFIGURED("Pending (No Backend URL)")
}

const val DEVELOPER_PHONE = "9931313628"

fun isDeveloperPhone(phone: String?): Boolean {
    val digits = phone.orEmpty().filter { it.isDigit() }
    return digits == DEVELOPER_PHONE || digits.endsWith(DEVELOPER_PHONE)
}

data class ClassSection(
    val id: String,
    val className: String,
    val section: String,
    val assignedTeacher: String
)

data class StudentProfile(
    val id: String,
    val name: String,
    val rollNumber: Int,
    val classId: String,
    val present: Boolean,
    val performancePct: Int,
    val remarks: String,
    val phone: String = ""
)

data class ClassMessage(
    val id: String,
    val classId: String,
    val recipientStudentId: String? = null,
    val sender: String,
    val text: String,
    val attachmentName: String? = null,
    val timestampMs: Long = System.currentTimeMillis(),
    val status: DeliveryStatus = DeliveryStatus.LOCAL_ONLY,
    val senderPhone: String = "",
    val senderId: String = ""
)

data class SharedMaterial(
    val id: String,
    val classId: String,
    val title: String,
    val fileType: String,
    val timestampMs: Long = System.currentTimeMillis(),
    val status: DeliveryStatus = DeliveryStatus.LOCAL_ONLY
)

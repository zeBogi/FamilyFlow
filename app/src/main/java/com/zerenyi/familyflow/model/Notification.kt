package com.zerenyi.familyflow.model

data class Notification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "",
    val eventId: String = "",
    val familyId: String = "",
    val joinRequestId: String = "",
    val requesterUserId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
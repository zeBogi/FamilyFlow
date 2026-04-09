package com.zerenyi.familyflow.model

data class JoinRequest(
    val id: String = "",
    val familyId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userRole: String = "",
    val status: String = "pending",
    val createdAt: Long = System.currentTimeMillis(),
    val approvedBy: String = "",
    val approvedAt: Long = 0L
)
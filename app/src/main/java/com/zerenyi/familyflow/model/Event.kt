package com.zerenyi.familyflow.model

data class Event(
    val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val status: String = "pending",
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val time: String = "",
    val participants: List<String> = emptyList()
)
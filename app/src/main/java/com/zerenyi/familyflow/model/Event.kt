package com.zerenyi.familyflow.model

data class Event(
    val id: String = "",
    val familyId: String = "",
    val createdBy: String = "",
    val status: String = "pending",
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val location: String = "",
    val startTime: String = "",
    val endTime: String = "",
    val requiredParticipants: List<String> = emptyList(),
    val optionalParticipants: List<String> = emptyList(),
    val optionalResponses: Map<String, String> = emptyMap()
)
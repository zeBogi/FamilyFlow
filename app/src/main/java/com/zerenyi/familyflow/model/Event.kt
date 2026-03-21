package com.zerenyi.familyflow.model

data class Event(
    val id: String = "",
    val familyId: String = "",
    val title: String = "",
    val description: String = "",
    val date: String = "",
    val time: String = "",
    val participants: List<String> = emptyList()
)
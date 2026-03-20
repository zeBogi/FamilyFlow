package com.zerenyi.familyflow.model

data class Profile(
    val id: String = "",
    val familyId: String = "",
    val userId: String? = null,
    val type: String = "",
    val name: String = ""
)
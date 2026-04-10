package com.zerenyi.familyflow.model

data class Profile(
    val id: String = "",
    val familyId: String = "",
    val userId: String? = null,
    val type: String = "",
    val name: String = "",

    val schoolOrWork: String = "",
    val favorites: String = "",

    val breed: String = "",
    val birthDate: String = "",
    val note: String = "",

    val photoUrl: String = ""
)
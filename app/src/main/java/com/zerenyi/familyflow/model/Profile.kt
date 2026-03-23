package com.zerenyi.familyflow.model

data class Profile(
    val id: String = "",
    val familyId: String = "",
    val userId: String? = null,
    val type: String = "",
    val name: String = "",

    val schoolOrWork: String = "",
    val favorites: String = "",

    val breed: String = "",          // fajta
    val birthDate: String = "",      // születési dátum
    val note: String = ""            // megjegyzés
)
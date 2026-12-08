package com.majasociet.nafusitemobileapp.features.profile.domain.models

data class User(
    val id: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val dateOfBirth: String = "",
    val preferences: List<String> = emptyList(),
    val profileImgUrl: String? = null
)
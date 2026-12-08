package com.majasociet.nafusitemobileapp.features.profile.data.models

import com.majasociet.nafusitemobileapp.features.profile.domain.models.User

/**
 * Firebase Realtime Database shape of a user.
 * Needs default values and a no-arg constructor so Firebase can build it by reflection.
 * The id is the node key, so it is not stored in the database value.
 */
data class UserDto(
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val dateOfBirth: String = "",
    val preferences: List<String> = emptyList(),
    val profileImgUrl: String? = null,
)

/** Maps the database model to the domain model, using the node key as the user id. */
fun UserDto.toDomain(id: String): User = User(
    id = id,
    email = email,
    firstName = firstName,
    lastName = lastName,
    dateOfBirth = dateOfBirth,
    preferences = preferences,
    profileImgUrl = profileImgUrl,
)

/** Maps the domain model to the database model (the id lives in the node key). */
fun User.toDto(): UserDto = UserDto(
    email = email,
    firstName = firstName,
    lastName = lastName,
    dateOfBirth = dateOfBirth,
    preferences = preferences,
    profileImgUrl = profileImgUrl,
)

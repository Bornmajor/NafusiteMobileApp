package com.majasociet.nafusitemobileapp.features.profile.data.model

import com.majasociet.nafusitemobileapp.features.profile.domain.model.User

/**
 * Firebase Realtime Database shape of a user.
 * Needs default values and a no-arg constructor so Firebase can build it by reflection.
 * The id is the node key, so it is not stored in the database value.
 */
data class UserRemote(
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val dateOfBirth: String = "",
    val preferences: List<String> = emptyList(),
    val profileImgUrl: String? = null,
)

/** Maps the database model to the domain model, using the node key as the user id. */
fun UserRemote.toDomain(id: String): User = User(
    id = id,
    email = email,
    firstName = firstName,
    lastName = lastName,
    dateOfBirth = dateOfBirth,
    preferences = preferences,
    profileImgUrl = profileImgUrl,
)

/** Maps the domain model to the database model (the id lives in the node key). */
fun User.toRemote(): UserRemote = UserRemote(
    email = email,
    firstName = firstName,
    lastName = lastName,
    dateOfBirth = dateOfBirth,
    preferences = preferences,
    profileImgUrl = profileImgUrl,
)

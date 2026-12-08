package com.majasociet.nafusitemobileapp.features.profile.domain.models

/**
 * A signed-up customer's profile.
 *
 * @param id Firebase user id
 * @param email email address
 * @param firstName first name
 * @param lastName last name
 * @param dateOfBirth date of birth as dd/MM/yyyy
 * @param preferences product categories the user picked while registering
 * @param profileImgUrl url of the profile picture, null when none was uploaded
 */
data class User(
    val id: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val dateOfBirth: String = "",
    val preferences: List<String> = emptyList(),
    val profileImgUrl: String? = null
)
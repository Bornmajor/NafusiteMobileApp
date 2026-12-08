package com.majasociet.nafusitemobileapp.features.auth.domain.repository

/**
 * Account operations: registration, login and logout. Failures are returned as [Result.failure] rather than thrown.
 */
interface AuthRepository {
    /**
     * Register new user
     * @param email - user email
     *  @param firstName - user first name
     *  @param lastName - user last name
     *  @param dateOfBirth - user date of birth
     *  @param password - user password
     */
    suspend fun registerNewUser(
        email: String,
        firstName: String,
        lastName: String,
        dateOfBirth: String,
        password: String,
        preferences: List<String>
    ): Result<Unit>

    /**
     * Login user
     * @param email - user email
     * @param password - user password
     * @return - result of login
     */
    suspend fun loginUser(
        email: String,
        password: String
    ): Result<String>

    /**
     * Sign out of Firebase, so per-user data stops following the previous account.
     */
    fun logout()
}

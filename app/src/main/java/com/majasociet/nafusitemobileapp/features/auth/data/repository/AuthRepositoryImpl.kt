package com.majasociet.nafusitemobileapp.features.auth.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.auth.domain.repository.AuthRepository
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Firebase implementation of [AuthRepository]: accounts live in Firebase Authentication and the profile is stored under users/{uid} in the Realtime Database.
 * Every function returns a [Result] whose failure is a user-facing exception.
 *
 * @param auth Firebase Authentication client
 * @param database Firebase Realtime Database client
 * @param sessionProvider holds the session steady while an account is being created or signed in
 */
class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val database: FirebaseDatabase,
    private val sessionProvider: SessionProvider,
) : AuthRepository {

    override suspend fun registerNewUser(
        email: String,
        firstName: String,
        lastName: String,
        dateOfBirth: String,
        password: String,
        preferences: List<String>
    ): Result<Unit> = safeCall(REGISTER_FAILED) {
        sessionProvider.holdWhile {
            try {
                val authResult = auth.createUserWithEmailAndPassword(
                    email.trim(),
                    password
                ).await()
                val firebaseUuid = authResult.user?.uid
                    ?: throw UserFacingException(REGISTER_FAILED)

                val newUser = mapOf(
                    "userId" to firebaseUuid,
                    "firstName" to firstName.trim(),
                    "lastName" to lastName.trim(),
                    "email" to email.trim(),
                    "dateOfBirth" to dateOfBirth,
                    "createdAt" to System.currentTimeMillis(),
                    "preferences" to preferences
                )

                database.reference
                    .child("users")
                    .child(firebaseUuid)
                    .setValue(newUser)
                    .await()
            } finally {
                // Firebase signs the new user in. Sign out again: on success the user continues to the login
                // screen, and on failure no half-created account stays signed in.
                auth.signOut()
            }
        }
        Unit
    }

    override suspend fun loginUser(
        email: String,
        password: String
    ): Result<String> = safeCall(LOGIN_FAILED) {
        sessionProvider.holdWhile {
            val authResult = auth.signInWithEmailAndPassword(
                email.trim(),
                password
            ).await()

            try {
                val firebaseUuid = authResult.user?.uid
                    ?: throw UserFacingException(LOGIN_FAILED)

                // Check if the user's profile exists in Realtime Database
                val snapshot = database.reference
                    .child("users")
                    .child(firebaseUuid)
                    .get()
                    .await()

                if (!snapshot.exists()) {
                    // User exists in Authentication but not in Database
                    throw UserFacingException("User profile not found. Please contact support.")
                }

                firebaseUuid
            } catch (e: Throwable) {
                // Signed in to Firebase but the sign-in did not finish, so do not leave the user signed in
                auth.signOut()
                throw e
            }
        }
    }

    override fun logout() {
        auth.signOut()
    }

    private companion object {
        const val REGISTER_FAILED = "We couldn't create your account. Please try again."
        const val LOGIN_FAILED = "We couldn't sign you in. Please try again."
    }
}

package com.majasociet.nafusitemobileapp.features.profile.data.repository

import android.net.Uri
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.profile.data.model.UserRemote
import com.majasociet.nafusitemobileapp.features.profile.data.model.toDomain
import com.majasociet.nafusitemobileapp.features.profile.data.model.toRemote
import com.majasociet.nafusitemobileapp.features.profile.domain.model.User
import com.majasociet.nafusitemobileapp.features.profile.domain.repository.ProfileRepository
import com.majasociet.nafusitemobileapp.shared.errors.ErrorKind
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Firebase implementation of [ProfileRepository]; profile data is stored under users/{uid} and images are uploaded through Cloudinary.
 * Every function returns a [Result] whose failure is a user-facing exception.
 *
 * @param database Firebase Realtime Database client
 * @param cloudinaryRepository used to upload profile pictures
 */
class ProfileRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val cloudinaryRepository: CloudinaryRepository
) : ProfileRepository {

    override suspend fun getUserProfile(userId: String): Result<User> =
        safeCall("We couldn't load your profile.") {
            val snapshot = database.reference.child("users").child(userId).get().await()
            val dto = snapshot.getValue(UserRemote::class.java)
                ?: throw UserFacingException("We couldn't find your profile.", ErrorKind.NotFound)
            dto.toDomain(id = snapshot.key ?: userId)
        }

    override suspend fun updateUserProfile(user: User): Result<Unit> =
        safeCall("We couldn't save your profile. Please try again.") {
            // Guard against empty or missing IDs before updating
            if (user.id.isBlank()) {
                throw UserFacingException("We couldn't save your profile. Please try again.")
            }

            // Write the database model; its property names are the keys stored in Firebase
            database.reference
                .child("users")
                .child(user.id)
                .setValue(user.toRemote())
                .await()
            Unit
        }

    override suspend fun uploadProfileImage(imageUri: Uri): Result<String> {
        return cloudinaryRepository.uploadImage(imageUri)
    }
}

package com.majasociet.nafusitemobileapp.features.profile.data.repository

import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import javax.inject.Inject
import android.net.Uri
import com.google.firebase.database.FirebaseDatabase
import com.majasociet.nafusitemobileapp.features.profile.data.models.UserDto
import com.majasociet.nafusitemobileapp.features.profile.data.models.toDomain
import com.majasociet.nafusitemobileapp.features.profile.data.models.toDto
import com.majasociet.nafusitemobileapp.features.profile.domain.models.User
import com.majasociet.nafusitemobileapp.features.profile.domain.repository.ProfileRepository
import kotlinx.coroutines.tasks.await

/**
 * Firebase implementation of [ProfileRepository]; profile data is stored under users/{uid} and images are uploaded through Cloudinary.
 *
 * @param database Firebase Realtime Database client
 * @param cloudinaryRepository used to upload profile pictures
 */
class ProfileRepositoryImpl @Inject constructor(
    private val database: FirebaseDatabase,
    private val cloudinaryRepository: CloudinaryRepository
) : ProfileRepository {
    override suspend fun getUserProfile(userId: String): Result<User> {
        return try {
            val snapshot = database.reference.child("users").child(userId).get().await()
            val dto = snapshot.getValue(UserDto::class.java)
            if (dto != null) {
                Result.success(dto.toDomain(id = snapshot.key ?: userId))
            } else {
                Result.failure(UserFacingException("We couldn't find your profile."))
            }

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateUserProfile(user: User): Result<Unit> {
        return try {
            // 1. Guard against empty or missing IDs before updating
            if (user.id.isBlank()) {
                return Result.failure(UserFacingException("We couldn't save your profile. Please try again."))
            }

            // 2. Target the specific user node path using the object's ID
            database.reference
                .child("users")
                .child(user.id)
                // 3. Write the database model; its property names are the keys stored in Firebase
                .setValue(user.toDto())
                .await()

            Result.success(Unit)
        } catch (e: Exception) {
            // Catch any network timeouts, write-permission rules rejections, or database drops
            Result.failure(e)
        }
    }

    override suspend fun uploadProfileImage(imageUri: Uri): Result<String> {
        return cloudinaryRepository.uploadImage(imageUri)
    }

}
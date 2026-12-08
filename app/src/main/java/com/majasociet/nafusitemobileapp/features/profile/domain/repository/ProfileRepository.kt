package com.majasociet.nafusitemobileapp.features.profile.domain.repository

import android.net.Uri
import com.majasociet.nafusitemobileapp.features.profile.domain.models.User

/**
 * Reads and updates the user's profile and uploads profile pictures. Failures are returned as [Result.failure] rather than thrown.
 */
interface ProfileRepository {
    /**
     * Get user profile
     * @param userId - user id
     * @return - result of getting user profile
     */
    suspend fun getUserProfile(userId: String): Result<User>
    /**
     * Saves the user's profile.
     * @param user the profile to store
     * @return success, or a failure
     */
    /**
     * Saves the user's profile.
     * @param user the profile to store
     * @return success, or a failure
     */
    suspend fun updateUserProfile(user: User): Result<Unit>
    /**
     * Uploads a picked image and returns where it is hosted.
     * @param imageUri content:// URI of the image
     * @return the url of the uploaded image, or a failure
     */
    /**
     * Uploads a picked image and returns where it is hosted.
     * @param imageUri content:// URI of the image
     * @return the url of the uploaded image, or a failure
     */
    suspend fun uploadProfileImage(imageUri: Uri):Result<String>


}
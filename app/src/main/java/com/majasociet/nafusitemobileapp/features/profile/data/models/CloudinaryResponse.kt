package com.majasociet.nafusitemobileapp.features.profile.data.models

import com.google.gson.annotations.SerializedName

/**
 * Cloudinary's reply to an image upload.
 *
 * @param secureUrl https url of the uploaded image
 * @param publicId Cloudinary's id for the image, if returned
 */
data class CloudinaryResponse(
    @SerializedName("secure_url")
    val secureUrl: String,
    @SerializedName("public_id")
    val publicId: String? = null,
)

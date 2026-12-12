package com.majasociet.nafusitemobileapp.features.profile.data.service

import com.majasociet.nafusitemobileapp.features.profile.data.model.UploadRemote
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

/**
 * Retrofit definition of the Cloudinary upload endpoint.
 */
interface CloudinaryService {
    @Multipart
    @POST("image/upload")
    suspend fun uploadImage(
        @Part file: MultipartBody.Part,
        @Part("upload_preset") uploadPreset: RequestBody
    ): Response<UploadRemote>
}
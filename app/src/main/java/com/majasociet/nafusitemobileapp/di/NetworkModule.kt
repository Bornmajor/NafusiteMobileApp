package com.majasociet.nafusitemobileapp.di

import com.majasociet.nafusitemobileapp.BuildConfig
import com.majasociet.nafusitemobileapp.features.profile.data.remote.api.CloudinaryApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

/** Provides the HTTP stack used to talk to Cloudinary. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val CLOUDINARY_BASE_URL = "https://api.cloudinary.com/v1_1/yaal5uun/"

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val credentials = Credentials.basic(
                BuildConfig.CLOUDINARY_API_KEY,
                BuildConfig.CLOUDINARY_API_SECRET
            )
            chain.proceed(
                chain.request().newBuilder().header("Authorization", credentials).build()
            )
        }

        return OkHttpClient.Builder()
            .apply {
                // Request/response bodies and headers (including credentials) are logged in debug builds only.
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
                }
            }
            .addInterceptor(authInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideCloudinaryApiService(okHttpClient: OkHttpClient): CloudinaryApiService =
        Retrofit.Builder()
            .baseUrl(CLOUDINARY_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CloudinaryApiService::class.java)
}

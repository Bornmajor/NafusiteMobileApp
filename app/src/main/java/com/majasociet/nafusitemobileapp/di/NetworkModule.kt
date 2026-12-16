package com.majasociet.nafusitemobileapp.di

import com.majasociet.nafusitemobileapp.BuildConfig
import com.majasociet.nafusitemobileapp.features.profile.data.service.CloudinaryService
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
import com.majasociet.nafusitemobileapp.features.payments.data.service.PaymentsService
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

/** Provides the HTTP stack used to talk to Cloudinary. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val CLOUDINARY_BASE_URL = "https://api.cloudinary.com/v1_1/yaal5uun/"

    /**
     * Builds the [OkHttpClient] for Cloudinary: adds basic-auth credentials from BuildConfig, and body logging in debug builds only.
     *
     * @return the singleton HTTP client
     */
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

    /**
     * Builds the Retrofit [CloudinaryService] for image uploads.
     *
     * @param okHttpClient the HTTP client to send requests with
     * @return the singleton Cloudinary API service
     */
    @Provides
    @Singleton
    fun provideCloudinaryApiService(okHttpClient: OkHttpClient): CloudinaryService =
        Retrofit.Builder()
            .baseUrl(CLOUDINARY_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CloudinaryService::class.java)

    /**
     * Builds the HTTP client for our payments server. It is separate from the Cloudinary client on purpose: that one
     * adds the Cloudinary key and secret to every request, which must never be sent to our own server. Payment bodies
     * and the login header are never logged.
     *
     * @return the HTTP client used only for payments
     */
    @Provides
    @Singleton
    @Named("payments")
    fun providePaymentsOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .apply {
                if (BuildConfig.DEBUG) {
                    // Basic level logs only the address and the result; the Authorization header is hidden anyway.
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BASIC
                            redactHeader("Authorization")
                        }
                    )
                }
            }
            // The server talks to the card gateway before it answers, so it may take a while.
            .readTimeout(45, TimeUnit.SECONDS)
            .build()

    /**
     * Builds the Retrofit [PaymentsService] for our payments server.
     *
     * @param okHttpClient the payments HTTP client
     * @return the singleton payments API service
     */
    @Provides
    @Singleton
    fun providePaymentsService(@Named("payments") okHttpClient: OkHttpClient): PaymentsService =
        Retrofit.Builder()
            .baseUrl(BuildConfig.PAYMENTS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PaymentsService::class.java)
}

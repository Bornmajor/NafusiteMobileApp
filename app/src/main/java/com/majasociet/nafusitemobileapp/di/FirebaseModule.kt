package com.majasociet.nafusitemobileapp.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Provides the Firebase singletons used by the data layer. */
@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    /**
     * Provides the shared [FirebaseAuth] instance used for sign-in, sign-up and sign-out.
     */
    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    /**
     * Provides the shared [FirebaseDatabase] instance used for the catalog and per-user data.
     */
    @Provides
    @Singleton
    fun provideFirebaseDatabase(): FirebaseDatabase = FirebaseDatabase.getInstance()
}

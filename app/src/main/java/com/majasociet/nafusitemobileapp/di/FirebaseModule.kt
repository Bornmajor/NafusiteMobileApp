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
     * Provides the shared [FirebaseDatabase] instance used for the catalog and per-user data, with the on-disk cache
     * turned on.
     */
    @Provides
    @Singleton
    fun provideFirebaseDatabase(): FirebaseDatabase =
        FirebaseDatabase.getInstance().apply {
            // Keeps data the app has loaded on the phone, so it still shows offline and edits queue until the
            // connection returns. This must run once, before the first read or write.
            setPersistenceEnabled(true)
        }
}

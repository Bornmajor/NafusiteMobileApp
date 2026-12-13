package com.majasociet.nafusitemobileapp

import android.app.Application
import android.util.Log
import com.majasociet.nafusitemobileapp.shared.firebase.SyncKeeper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import timber.log.Timber

/**
 * Application class for the app. Hilt generates the app-level dependency container from it.
 */
@HiltAndroidApp
class NafusiteApplication : Application() {

    @Inject
    lateinit var syncKeeper: SyncKeeper

    override fun onCreate() {
        super.onCreate()
        // Keep addresses, cart and delivery settings ready offline
        syncKeeper.start()
        Log.d("NafusiteApplication", "onCreate called")

        // Plant the tree EXACTLY ONCE globally here!
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
            Timber.d("Timber has been planted in Debug mode")
        }
    }
}

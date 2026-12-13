package com.majasociet.nafusitemobileapp.features.settings.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.majasociet.nafusitemobileapp.features.settings.domain.model.ThemeMode
import com.majasociet.nafusitemobileapp.features.settings.domain.repository.SettingsRepository
import com.majasociet.nafusitemobileapp.shared.errors.safeCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

/**
 * [SettingsRepository] backed by Jetpack DataStore, a small file on the phone.
 *
 * @param dataStore where the settings are stored
 */
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val themeMode: Flow<ThemeMode> = dataStore.data
        // An unreadable settings file must not break the app: fall back to the default
        .catch { error -> if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw error }
        .map { ThemeMode.fromValue(it[THEME_KEY]) }

    override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> =
        safeCall("We couldn't save your theme choice.") {
            dataStore.edit { it[THEME_KEY] = mode.name }
            Unit
        }

    private companion object {
        val THEME_KEY = stringPreferencesKey("theme_mode")
    }
}

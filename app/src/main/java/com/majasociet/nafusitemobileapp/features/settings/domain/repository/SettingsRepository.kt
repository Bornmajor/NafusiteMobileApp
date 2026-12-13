package com.majasociet.nafusitemobileapp.features.settings.domain.repository

import com.majasociet.nafusitemobileapp.features.settings.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/** The app's settings kept on this phone. They are not tied to an account. */
interface SettingsRepository {

    /** The chosen theme, live; [ThemeMode.SYSTEM] until the customer picks one. */
    val themeMode: Flow<ThemeMode>

    /**
     * Saves the theme choice.
     *
     * @param mode the theme to use from now on
     * @return a failure with a user-facing message if it could not be saved
     */
    suspend fun setThemeMode(mode: ThemeMode): Result<Unit>
}

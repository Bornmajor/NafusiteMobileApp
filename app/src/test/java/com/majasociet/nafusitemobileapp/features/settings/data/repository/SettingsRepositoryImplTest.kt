package com.majasociet.nafusitemobileapp.features.settings.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.settings.domain.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsRepositoryImplTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val dataStore by lazy {
        PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "settings.preferences_pb") }
    }
    private val repository by lazy { SettingsRepositoryImpl(dataStore) }

    @After
    fun tearDown() = scope.cancel()

    @Test
    fun `the theme is system until one is chosen`() = runTest {
        repository.themeMode.test {
            assertEquals(ThemeMode.SYSTEM, awaitItem())
        }
    }

    @Test
    fun `a chosen theme is saved and emitted live`() = runTest {
        repository.themeMode.test {
            assertEquals(ThemeMode.SYSTEM, awaitItem())

            assertTrue(repository.setThemeMode(ThemeMode.DARK).isSuccess)
            assertEquals(ThemeMode.DARK, awaitItem())

            repository.setThemeMode(ThemeMode.LIGHT)
            assertEquals(ThemeMode.LIGHT, awaitItem())
        }
    }

    @Test
    fun `an unrecognised stored value reads as system`() = runTest {
        dataStore.edit { it[stringPreferencesKey("theme_mode")] = "PURPLE" }

        repository.themeMode.test {
            assertEquals(ThemeMode.SYSTEM, awaitItem())
        }
    }
}

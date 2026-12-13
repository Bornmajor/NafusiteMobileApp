package com.majasociet.nafusitemobileapp.features.settings.presentation.viewmodel

import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.settings.domain.model.ThemeMode
import com.majasociet.nafusitemobileapp.features.settings.domain.repository.SettingsRepository
import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val repository: SettingsRepository = mockk()
    private val theme = MutableStateFlow(ThemeMode.SYSTEM)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.themeMode } returns theme
        coEvery { repository.setThemeMode(any()) } returns Result.success(Unit)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `state follows the saved theme`() {
        val vm = SettingsViewModel(repository)
        assertEquals(ThemeMode.SYSTEM, vm.state.value.themeMode)

        theme.value = ThemeMode.DARK

        assertEquals(ThemeMode.DARK, vm.state.value.themeMode)
    }

    @Test
    fun `picking a theme saves it`() {
        SettingsViewModel(repository).onThemeSelected(ThemeMode.LIGHT)

        coVerify { repository.setThemeMode(ThemeMode.LIGHT) }
    }

    @Test
    fun `a failed save shows a message`() = runTest {
        coEvery { repository.setThemeMode(any()) } returns Result.failure(UserFacingException("Couldn't save"))
        val vm = SettingsViewModel(repository)

        vm.effects.test {
            vm.onThemeSelected(ThemeMode.DARK)
            assertEquals(SettingsEffect.ShowMessage("Couldn't save"), awaitItem())
        }
    }
}

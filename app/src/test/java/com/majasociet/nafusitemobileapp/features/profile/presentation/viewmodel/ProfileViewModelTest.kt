package com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel

import com.majasociet.nafusitemobileapp.shared.errors.UserFacingException
import android.net.Uri
import app.cash.turbine.test
import com.majasociet.nafusitemobileapp.features.profile.domain.model.User
import com.majasociet.nafusitemobileapp.features.profile.domain.repository.ProfileRepository
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.every
import io.mockk.coVerify
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import com.majasociet.nafusitemobileapp.shared.auth.Session
import com.majasociet.nafusitemobileapp.shared.auth.SessionProvider
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private lateinit var viewModel: ProfileViewModel
    private val profileRepository: ProfileRepository = mockk()
    private val session = MutableStateFlow<Session>(Session.Loading)
    private val sessionProvider: SessionProvider = mockk { every { this@mockk.session } returns this@ProfileViewModelTest.session }
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = ProfileViewModel(profileRepository, sessionProvider)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `getUserProfile success updates state with user`() = runTest {
        // Given
        val userId = "user123"
        val user = User(id = userId, firstName = "John", lastName = "Doe")
        coEvery { profileRepository.getUserProfile(userId) } returns Result.success(user)

        // When
        viewModel.getUserProfile(userId)
        advanceUntilIdle()

        // Then
        assertEquals(user, viewModel.state.value.user)
        assertEquals(false, viewModel.state.value.isLoading)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun `getUserProfile failure updates state with error and emits event`() = runTest {
        // Given
        val userId = "user123"
        val errorMessage = "User not found"
        coEvery { profileRepository.getUserProfile(userId) } returns Result.failure(UserFacingException(errorMessage))

        // When & Then
        viewModel.effects.test {
            viewModel.getUserProfile(userId)
            val event = awaitItem()
            assert(event is ProfileEffect.LoadFailed)
            assertEquals(errorMessage, (event as ProfileEffect.LoadFailed).message)
        }

        assertEquals(errorMessage, viewModel.state.value.error)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    private fun TestScope.loadUser(user: User) {
        coEvery { profileRepository.getUserProfile(user.id) } returns Result.success(user)
        viewModel.getUserProfile(user.id)
        advanceUntilIdle()
    }

    @Test
    fun `loading the profile fills the form`() = runTest {
        loadUser(User(id = "user123", firstName = "John", lastName = "Doe"))

        assertEquals("John", viewModel.state.value.form.firstName)
        assertEquals("Doe", viewModel.state.value.form.lastName)
        assertEquals(true, viewModel.state.value.form.canSave)
    }

    @Test
    fun `typing updates the form and an empty name disables save`() = runTest {
        loadUser(User(id = "user123", firstName = "John", lastName = "Doe"))

        viewModel.onFirstNameChange("")
        assertEquals(false, viewModel.state.value.form.canSave)

        viewModel.onFirstNameChange("Jane")
        assertEquals("Jane", viewModel.state.value.form.firstName)
        assertEquals(true, viewModel.state.value.form.canSave)
    }

    @Test
    fun `saveProfile without a photo saves the edited names`() = runTest {
        val user = User(id = "user123", firstName = "John", lastName = "Doe", email = "j@d.com")
        loadUser(user)
        val edited = user.copy(firstName = "Jane")
        coEvery { profileRepository.updateUserProfile(edited) } returns Result.success(Unit)

        viewModel.onFirstNameChange("Jane")
        viewModel.effects.test {
            viewModel.saveProfile()
            assertEquals(ProfileEffect.ProfileUpdated, awaitItem())
        }

        assertEquals(edited, viewModel.state.value.user)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    @Test
    fun `saveProfile with a photo uploads it first and then clears the picked photo`() = runTest {
        val user = User(id = "user123", firstName = "John", lastName = "Doe")
        loadUser(user)
        val imageUri: Uri = mockk()
        val url = "https://cloudinary.com/image.jpg"
        val updated = user.copy(profileImgUrl = url)
        coEvery { profileRepository.uploadProfileImage(imageUri) } returns Result.success(url)
        coEvery { profileRepository.updateUserProfile(updated) } returns Result.success(Unit)

        viewModel.onImagePicked(imageUri)
        viewModel.effects.test {
            viewModel.saveProfile()
            assertEquals(ProfileEffect.ProfileUpdated, awaitItem())
        }

        assertEquals(updated, viewModel.state.value.user)
        assertEquals(null, viewModel.state.value.form.imageUri)
    }

    @Test
    fun `saveProfile with a failed upload reports the friendly message`() = runTest {
        val user = User(id = "user123", firstName = "John", lastName = "Doe")
        loadUser(user)
        val imageUri: Uri = mockk()
        coEvery { profileRepository.uploadProfileImage(imageUri) } returns Result.failure(UserFacingException("Upload failed"))

        viewModel.onImagePicked(imageUri)
        viewModel.effects.test {
            viewModel.saveProfile()
            assertEquals(ProfileEffect.UpdateFailed("Upload failed"), awaitItem())
        }

        assertEquals("Upload failed", viewModel.state.value.error)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    @Test
    fun `saveProfile does nothing before the profile is loaded or with an empty name`() = runTest {
        viewModel.saveProfile()
        advanceUntilIdle()
        coVerify(exactly = 0) { profileRepository.updateUserProfile(any()) }

        loadUser(User(id = "user123", firstName = "John", lastName = "Doe"))
        viewModel.onLastNameChange("")
        viewModel.saveProfile()
        advanceUntilIdle()
        coVerify(exactly = 0) { profileRepository.updateUserProfile(any()) }
    }

    @Test
    fun `loads the profile of whoever is signed in, also after a restart`() = runTest {
        val user = User(id = "uid1", firstName = "John", lastName = "Doe")
        coEvery { profileRepository.getUserProfile("uid1") } returns Result.success(user)

        session.value = Session.SignedIn("uid1")
        advanceUntilIdle()

        assertEquals(user, viewModel.state.value.user)
        assertEquals("John", viewModel.state.value.form.firstName)
    }

    @Test
    fun `signing out clears the profile and the form`() = runTest {
        val user = User(id = "uid1", firstName = "John", lastName = "Doe")
        coEvery { profileRepository.getUserProfile("uid1") } returns Result.success(user)
        session.value = Session.SignedIn("uid1")
        advanceUntilIdle()

        session.value = Session.SignedOut
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.user)
        assertEquals(ProfileForm(), viewModel.state.value.form)
    }

    @Test
    fun `does nothing while the session is still loading`() = runTest {
        advanceUntilIdle()

        coVerify(exactly = 0) { profileRepository.getUserProfile(any()) }
        assertEquals(null, viewModel.state.value.user)
    }
}

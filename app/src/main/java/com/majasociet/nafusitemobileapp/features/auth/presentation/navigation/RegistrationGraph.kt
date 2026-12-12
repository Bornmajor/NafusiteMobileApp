package com.majasociet.nafusitemobileapp.features.auth.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.majasociet.nafusitemobileapp.features.auth.presentation.screen.AppSplashScreen
import com.majasociet.nafusitemobileapp.features.auth.presentation.screen.BasicInfoRegistrationScreen
import com.majasociet.nafusitemobileapp.features.auth.presentation.screen.PasswordSetupScreen
import com.majasociet.nafusitemobileapp.features.auth.presentation.screen.UserPreferenceSelectionScreen
import com.majasociet.nafusitemobileapp.features.auth.presentation.screen.WelcomeRegistrationScreen
import com.majasociet.nafusitemobileapp.features.auth.presentation.screen.LoginScreen
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.AuthViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel.ProfileViewModel
import com.majasociet.nafusitemobileapp.navigation.RegistrationGraph
import com.majasociet.nafusitemobileapp.navigation.Screen
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.composable
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.RegistrationViewModel

/**
 * Adds the registration flow to the nav graph: welcome, basic info, preference selection, password setup and login.
 *
 * @param navController controller used to move between registration steps and into the app after login
 * @param authViewModel handles registration and login requests
 * @param profileViewModel loads the user's profile after a successful login
 */
fun NavGraphBuilder.registrationGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    profileViewModel: ProfileViewModel
) {
    navigation<RegistrationGraph>(
        startDestination = Screen.WelcomeRegistrationScreen
    ) {
        composable<Screen.AppSplashScreen> {
            AppSplashScreen()
        }

        composable<Screen.LoginScreen> {
            LoginScreen(
                authViewModel = authViewModel,
                profileViewModel = profileViewModel,
                navigateRegistrationScreen = {
                    navController.navigate(Screen.WelcomeRegistrationScreen)
                }
            )
        }

        composable<Screen.WelcomeRegistrationScreen> {
            WelcomeRegistrationScreen(
                navigateRegistrationOnboarding = {
                    navController.navigate(Screen.BasicInfoRegistrationScreen)
                },
                navigateLogin = {
                    navController.navigate(Screen.LoginScreen)
                }
            )
        }

        composable<Screen.BasicInfoRegistrationScreen> { stepEntry ->
            BasicInfoRegistrationScreen(
                viewModel = rememberRegistrationViewModel(navController, stepEntry),
                navigateNext = { navController.navigate(Screen.UserPreferenceSelectionScreen) }
            )
        }

        composable<Screen.UserPreferenceSelectionScreen> { stepEntry ->
            UserPreferenceSelectionScreen(
                viewModel = rememberRegistrationViewModel(navController, stepEntry),
                navigateNext = { navController.navigate(Screen.PasswordSetupScreen) }
            )
        }

        composable<Screen.PasswordSetupScreen> { stepEntry ->
            PasswordSetupScreen(
                viewModel = rememberRegistrationViewModel(navController, stepEntry),
                navigateLogin = { navController.navigate(Screen.LoginScreen) }
            )
        }
    }
}

/**
 * The one registration ViewModel shared by every step. It is tied to the registration graph, not to a single
 * step, so going back keeps what was typed and no step needs navigation arguments.
 *
 * @param navController controller that owns the graph
 * @param stepEntry the back stack entry of the step being shown
 */
@Composable
private fun rememberRegistrationViewModel(
    navController: NavHostController,
    stepEntry: NavBackStackEntry
): RegistrationViewModel {
    val graphEntry = remember(stepEntry) { navController.getBackStackEntry<RegistrationGraph>() }
    return hiltViewModel(graphEntry)
}

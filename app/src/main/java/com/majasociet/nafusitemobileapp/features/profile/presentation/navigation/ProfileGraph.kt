package com.majasociet.nafusitemobileapp.features.profile.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.navigation
import com.majasociet.nafusitemobileapp.features.profile.presentation.screen.ProfileMainScreen
import com.majasociet.nafusitemobileapp.navigation.ProfileGraph
import com.majasociet.nafusitemobileapp.navigation.Screen
import androidx.navigation.compose.composable
import com.majasociet.nafusitemobileapp.features.auth.presentation.viewmodel.AuthViewModel
import com.majasociet.nafusitemobileapp.features.profile.presentation.screen.UpdateProfileScreen
import com.majasociet.nafusitemobileapp.features.profile.presentation.viewmodel.ProfileViewModel


/**
 * Adds the profile and edit-profile screens to the nav graph.
 *
 * @param navController controller used for navigation and logout
 * @param profileViewModel supplies and updates the profile
 * @param authViewModel used to log out
 */
fun NavGraphBuilder.profileGraph(
    navController: NavHostController,
    profileViewModel: ProfileViewModel,
    authViewModel: AuthViewModel
){

    navigation<ProfileGraph>(
        startDestination = Screen.ProfileMainScreen
    ) {

        composable<Screen.ProfileMainScreen> {
            ProfileMainScreen(
                navigateEditProfile = {
                    navController.navigate(Screen.UpdateProfileScreen)
                },
                navigateAddresses = {
                    navController.navigate(Screen.AddressListScreen)
                },
                navigateOrders = {
                    navController.navigate(Screen.OrdersScreen) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                logout = {
                    authViewModel.logoutUser()
                },
                profileViewModel = profileViewModel,
                navigateBack = {
                    navController.popBackStack()
                },
                navigateToSearch = {
                    navController.navigate(Screen.SearchScreen)
                }
            )
        }
        composable<Screen.UpdateProfileScreen> {
            UpdateProfileScreen(
                profileViewModel = profileViewModel,
                navigateBack = {
                    navController.popBackStack()
                },
                navigateToSearch = {
                    navController.navigate(Screen.SearchScreen)
                }
            )
        }
    }
}

package com.majasociet.nafusitemobileapp.features.addresses.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.majasociet.nafusitemobileapp.features.addresses.presentation.screen.AddressFormScreen
import com.majasociet.nafusitemobileapp.features.addresses.presentation.screen.AddressListScreen
import com.majasociet.nafusitemobileapp.navigation.Screen

/**
 * Adds the delivery address list and the add/edit form to the nav graph.
 *
 * @param navController controller used for navigation
 */
/** Key of the result the address form leaves for the previous screen: the id of the address just saved. */
const val NEW_ADDRESS_ID = "newAddressId"

fun NavGraphBuilder.addressesGraph(navController: NavHostController) {
    composable<Screen.AddressListScreen> {
        AddressListScreen(
            navigateBack = { navController.popBackStack() },
            navigateToSearch = { navController.navigate(Screen.SearchScreen) },
            navigateToForm = { id -> navController.navigate(Screen.AddressFormScreen(id)) },
        )
    }
    composable<Screen.AddressFormScreen> {
        AddressFormScreen(
            navigateBack = { navController.popBackStack() },
            onSaved = { addressId ->
                // Lets the screen we came from, such as checkout, select the address that was just saved
                navController.previousBackStackEntry?.savedStateHandle?.set(NEW_ADDRESS_ID, addressId)
                navController.popBackStack()
            },
            navigateToSearch = { navController.navigate(Screen.SearchScreen) },
        )
    }
}
